"""Run a private, ephemeral, networkless PostgreSQL. No DSN or credential input."""
import pathlib
import subprocess
import sys

IMAGE = "public.ecr.aws/supabase/postgres:17.11.0.006"
ROOT = pathlib.Path(__file__).resolve().parents[1]
SQL = "\n".join(p.read_text(encoding="utf-8-sig") for p in sorted((ROOT / "migrations").glob("*.sql")))
BOOT = r"""
set -euo pipefail
export PGDATA=/tmp/pg PGHOST=/tmp/socket PGDATABASE=postgres PGUSER=postgres LC_ALL=C
mkdir -m 700 "$PGHOST"
initdb --no-locale -E UTF8 --auth-local=trust --auth-host=reject --no-sync -D "$PGDATA" >/dev/null
pg_ctl -D "$PGDATA" -o "-c listen_addresses='' -k $PGHOST -c fsync=off -c jit=off -c shared_buffers=16MB" -l /tmp/db.log -w start >/dev/null || { tail -n 10 /tmp/db.log; exit 1; }
trap 'pg_ctl -D "$PGDATA" -m immediate -w stop >/dev/null' EXIT
sql() { psql -X -v ON_ERROR_STOP=1 -Atq "$@"; }
sql <<'BOOTSTRAP'
create role anon;
create role authenticated;
create role service_role bypassrls;
create schema auth;
create table auth.users(id uuid primary key, raw_user_meta_data jsonb);
create function auth.uid() returns uuid language sql stable as $$ select null::uuid $$;
grant usage on schema auth to authenticated;
insert into auth.users select ('00000000-0000-4000-8000-'||lpad(i::text,12,'0'))::uuid from generate_series(1,16) i;
"""
CHECK = r"""
BOOTSTRAP
postgres --version
# Release each wave only after all 16 independent sessions are waiting on a real lock.
gate() {
  sql >/dev/null <<HOLD &
begin;
select pg_advisory_xact_lock(679432189);
\! touch /tmp/ready.$1; for i in \$(seq 1 400); do if [ -e /tmp/open.$1 ]; then break; fi; sleep .05; done
commit;
HOLD
  workers=$!
  for _ in $(seq 1 150); do if test -f "/tmp/ready.$1"; then break; fi; sleep .04; done
  test -f "/tmp/ready.$1"
}
open_gate() {
  for _ in $(seq 1 140); do
    count=$(sql -c "select count(*) from pg_locks where locktype='advisory' and not granted and objid=679432189")
    if [ "$count" = 16 ]; then break; fi
    sleep .04
  done
  test "$count" = 16
  touch "/tmp/open.$1"
  for worker in $workers; do wait "$worker"; done
}
expect() {
  observed=$(sql -c "$1")
  if [ "$observed" != "$2" ]; then echo "Mismatch $observed, expected $2"; exit 1; fi
}
owner='00000000-0000-4000-8000-000000000001'
gate key
for i in $(seq 1 16); do
  sql -c "set role service_role;select reserve_ai_once('$owner','homework',repeat('a',64),repeat('b',64));" > "/tmp/test.$i" &
  workers="$workers $!"
done
open_gate key
test "$(grep -hxc 'duplicate_request' /tmp/test.* | grep -c '^1$')" = 15
expect "select count(*),sum(committed) from ai_runs" "1|400000"
echo 'OK 16 overlapping transactions, 1 reservation and 15 duplicate rejections'
ticket=$(sql -c "select id from ai_runs")
gate settle
for i in $(seq 1 16); do
  sql -c "set role service_role;select finish_ai('$owner','$ticket',100,20,true);" > "/tmp/test.$i" &
  workers="$workers $!"
done
open_gate settle
test "$(grep -hxc 't' /tmp/test.* | grep -c '^1$')" = 1
expect "select sum(committed) from ai_daily_cost" 44
echo 'OK 16 overlapping settlements, 1 accepted, total 44 micro-USD'
gate global
for i in $(seq 1 16); do
  id=$(printf '00000000-0000-4000-8000-%012d' "$i")
  sql -c "set role service_role;select reserve_ai_once('$id','homework',repeat('c',64),repeat('d',64));" > "/tmp/test.$i" &
  workers="$workers $!"
done
open_gate global
expect "select count(*),count(distinct owner),sum(committed) from ai_runs where state='reserved'" "2|2|800000"
expect "select sum(committed) from ai_daily_cost" 800044
echo 'OK 16 accounts, 2 global slots, distinct owners, total 800044 micro-USD'
sql -c "update ai_runs set created_at=now()-interval '16 minutes'; update ai_usage set last_call=null"
expect "set role service_role;select reserve_ai('$owner','homework',repeat('e',64)) is null" t
echo 'OK no extra reservation beyond the original daily limit, even after slot expiry'
sql -c "select public.finish_ai(owner,id,100,20,true) from ai_runs where state='reserved'" >/dev/null
sql -c "update play_plans set enabled=true where environment='license-test'"
gate plans
for i in $(seq 1 16); do
  sql -c "set role service_role;select reserve_homework('$owner','license-test',5,lpad(to_hex($i),64,'a'),lpad(to_hex($i),64,'b'));" > "/tmp/test.$i" &
  workers="$workers $!"
done
open_gate plans
expect "select count(*),sum(quota_pages) from ai_runs where state='reserved'" "1|5"
expect "set role service_role;select play_entitlement('$owner','license-test')->>'remaining'" 0
expect "select sum(committed) from ai_daily_cost" 400132
echo 'OK 16 distinct requests, one owner, one reservation of 5 pages, 0 remaining'
# A retry can have a new lease on an old event. Concurrent cleanup must not
# retire the active event, but must remove a completed or expired reservation.
sql -c "insert into play_accounts(owner) values('$owner') on conflict do nothing;
  insert into play_offers values ('license-test','demo','month',true) on conflict do nothing;
  insert into play_bindings values(repeat('1',64),'$owner','license-test','demo','month',
     'active',now()+interval '1 hour',now(),false);
  insert into play_notifications(event_hash,fingerprint,lease,done,deadline,created_at)
  select repeat(k,64),repeat('1',64),gen_random_uuid(),k='b',
    case when k='c' then now()-interval '1 minute' else now()+interval '1 minute' end,
    case when k='d' then now() else now()-interval '7 days 1 second' end
  from unnest(array['a','b','c','d']) k"
gate prune
for i in $(seq 1 16); do
  # Unlike reservations, pruning has no built-in lock on the budget.
  # Wait in shared mode so all sessions can proceed together after the gate.
  sql -c "set role service_role;select pg_advisory_xact_lock_shared(679432189);select play_notice_prune();" > "/tmp/test.$i" &
  workers="$workers $!"
done
open_gate prune
expect "select string_agg(left(event_hash,1),'' order by event_hash) from play_notifications" ad
sql -c "update play_notifications set done=true where event_hash=repeat('a',64);
  set role service_role;select play_notice_prune();" >/dev/null
expect "select left(event_hash,1) from play_notifications" d
echo 'OK 16 concurrent pruners, active renewal retained, old finished or expired notices removed, fresh notice retained'
"""
if __name__ == "__main__":
    endpoint = "npipe:////./pipe/docker_engine" if sys.platform == "win32" else "unix:///var/run/docker.sock"
    command = ["docker", "-H", endpoint, "run", "--rm", "-i", "--pull=never", "--network=none",
               "--read-only", "--tmpfs", "/tmp:rw,noexec,nosuid,nodev,size=256m",
               "--user", "postgres", "--entrypoint", "/bin/bash", IMAGE, "-s"]
    data = (BOOT + SQL + "\n" + CHECK).encode("utf-8")
    raise SystemExit(subprocess.run(command, input=data, timeout=100).returncode)
