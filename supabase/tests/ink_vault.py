"""Disposable Supabase integration. Run with -B and HW_AUTH02_LAB pointing to the PyJWT library."""

import base64
from concurrent.futures import ThreadPoolExecutor
from contextlib import contextmanager
import http.client
import json
import os
from pathlib import Path
import secrets
import socket
import subprocess
import sys
import tempfile
import time
import traceback
from uuid import UUID

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/scripts"))
import lab
from lab import docker, ensure, sql


@contextmanager
def temporary_stack():
    # Reuse the local Auth02 harness with private names and ephemeral volumes. Do not start
    # or change existing installations. The harness limits Docker to a local context.
    for port in (56321, 56324):
        with socket.socket() as test:
            ensure(test.connect_ex(("127.0.0.1", port)) != 0, "Test ports in use")
    suffix = secrets.token_hex(8)
    lab.PROJECT = "hw-ink-" + suffix
    lab.PREFIX = lab.PROJECT + "-"
    lab.LABEL = "auth02=" + lab.PROJECT
    lab.PRIVATE = lab.PREFIX + "private"
    lab.NET = lab.PREFIX + "loopback"
    original_launch = lab.launch

    def launch(name, *args, **kwargs):
        if name == "gateway":
            # Allow the private 16 MiB object test. Each RPC enforces its own smaller limit.
            gateway = lab.LAB / "gateway.conf"
            source = gateway.read_text("utf-8")
            ensure(source.count("http {") == 1)
            gateway.write_text(source.replace("http {", "http {\n client_max_body_size 17m;"), "utf-8")
            # Copy these two inputs instead of exposing host directories to the test network.
            cid = docker("create", "--pull=never", "--log-driver", "none", "--network", lab.PRIVATE,
                         "--network-alias", name, "--name", lab.PREFIX + name, "--label", lab.LABEL,
                         "--entrypoint", "nginx", *kwargs["ports"], "public.ecr.aws/supabase/" + lab.IMAGES[name],
                         *kwargs["command"]).strip()
            docker("cp", str(gateway), cid + ":/tmp/gateway.conf")
            docker("cp", str(lab.HERE.parent / "email-templates/auto"), cid + ":/templates")
            docker("network", "connect", "--alias", name, lab.NET, cid)
            docker("start", cid)
            return
        original_launch(name, *args, **kwargs)

    with tempfile.TemporaryDirectory(prefix=lab.PREFIX) as folder:
        lab.LAB = Path(folder)
        lab.launch = launch
        try:
            lab.start()
            ensure(sql("select count(*) from auth.users") == "0")
            yield
        finally:
            lab.launch = original_launch
            for name in ("gateway", "auth", "rest", "mail", "db"):
                container = lab.PREFIX + name
                if docker("ps", "-aq", "--filter", "label=" + lab.LABEL,
                          "--filter", "name=^/" + container + "$").strip():
                    # Check all three: exact name, random label, expected local image.
                    instance = lab.own(name)
                    docker("rm", "--force", "--volumes", instance["Id"])
            for network in (lab.PRIVATE, lab.NET):
                if network in docker("network", "ls", "--filter", "label=" + lab.LABEL,
                                     "--format", "{{.Name}}").splitlines():
                    info = json.loads(docker("network", "inspect", network))[0]
                    ensure(info["Labels"].get("auth02") == lab.PROJECT and not info.get("Containers"))
                    docker("network", "rm", info["Id"])
            print("PASS isolated containers, test volumes and networks removed", flush=True)


ROUTES = {action: "/rest/v1/rpc/hw_ink_" + action for action in ("list", "save", "get", "delete")}


def client(session):
    def call(method: str, path: str, body_bytes: bytes) -> tuple[int, bytes]:
        ensure((method == "GET" and path == "/auth/v1/user") or (method == "POST" and path in ROUTES.values()))
        conn = http.client.HTTPConnection("127.0.0.1", 56321, timeout=15)
        try:
            headers = {"Content-Type": "application/json"}
            if session:
                headers["Authorization"] = "Bearer " + session["access_token"]
            conn.request(method, path, body_bytes or None, headers)
            res = conn.getresponse()
            return res.status, res.read()
        finally:
            conn.close()
    return call


def rpc(session, action, expected=200, **args):
    code, raw = client(session)("POST", ROUTES[action], json.dumps(args).encode())
    if code != expected:
        raise RuntimeError(f"{action} HTTP {code}")
    return json.loads(raw)


def denied(session, code, target):
    for action, args in [("list", {}), ("save", dict(p_name="Denied", p_payload="YQ==")),
                         ("get", dict(p_id=target)), ("delete", dict(p_id=target))]:
        rpc(session, action, code, **args)


def check_sql(session, own, other):
    # Use only synthetic subject and session identifiers to test policies directly,
    # independently of the explicit owner filters in the RPCs.
    import jwt
    data = jwt.decode(session["access_token"], lab.env_db()["JWT_SECRET"], algorithms=["HS256"],
                      audience="authenticated")
    uid, sid = str(UUID(data["sub"])), str(UUID(data["session_id"]))
    claims = json.dumps(dict(sub=uid, session_id=sid, amr=[{"method": "password"}]))
    ensure(sql(f"""
      begin;
      set local role authenticated;
      set local request.jwt.claims = '{claims}';
      select has_table_privilege('authenticated','hw_ink.versions','update') is false
         and not has_column_privilege('authenticated','hw_ink.versions','owner_id','insert')
         and not has_schema_privilege('anon','hw_ink','usage')
         and (select count(*)=1 and bool_and(id='{UUID(own)}') from hw_ink.versions);
      with removed as (delete from hw_ink.versions where id='{UUID(other)}' returning 1)
      select count(*)=0 from removed;
      rollback;
    """).splitlines() == ["t", "t"])
    for flag in ("email_confirmed_at = null", "is_anonymous = true", "banned_until = now()+interval '1 hour'"):
        sql(f"""
          begin;
          update auth.users set {flag} where id='{uid}';
          set local role authenticated;
          set local request.jwt.claims = '{claims}';
          do $$ begin
            perform public.hw_ink_list();
            raise exception 'Unexpected access';
          exception when insufficient_privilege then null;
          end $$;
          rollback;
        """)
    print("PASS direct RLS and grants, cross-account isolation, no unconfirmed, anonymous or banned account")


def check_limits(session):
    large = "A" * 2097152
    for name, value in [("", "YQ=="), ("  ", "YQ=="), ("A\nB", "YQ=="), ("X" * 61, "YQ=="),
                        ("Test", None), ("Test", ""), ("Test", "XXX!"), ("Test", "YQ=====!"),
                        ("Test", "YQ==    "), ("Test", large + "AAAA")]:
        rpc(session, "save", 400, p_name=name, p_payload=value)
    item = rpc(session, "save", p_name="Ä" * 60, p_payload=large)["id"]
    ensure(rpc(session, "get", p_id=item) == dict(id=item, payload=large))
    ensure(rpc(session, "delete", p_id=item) == {"deleted": True})
    rpc(session, "delete", 404, p_id=item)
    rpc(session, "get", 404, p_id=item)
    print("PASS invalid names, invalid Base64, oversize, exact 2 MiB Base64 boundary, deletion and stale ids")

    def save(index):
        body = json.dumps(dict(p_name="Version " + str(index), p_payload="YQ==")).encode()
        status, response = client(session)("POST", ROUTES["save"], body)
        if status == 409:
            ensure(json.loads(response)["message"] == "ink_full")
        return status

    with ThreadPoolExecutor(max_workers=8) as pool:
        codes = list(pool.map(save, range(26)))
    ensure(codes.count(200) == 19 and codes.count(409) == 7)
    items = rpc(session, "list")["items"]
    ensure(len(items) == len({row["id"] for row in items}) == 20)
    ensure(rpc(session, "delete", p_id=items[0]["id"]) == {"deleted": True})
    ensure(rpc(session, "save", p_name="Replacement", p_payload="YQ==")["id"] != items[0]["id"])
    print("PASS 26 competing writes for 19 free slots, 19 saved, 7 rejected, deletion frees a slot")


@contextmanager
def deleter(*, start_only=False, local_settings=None, school=False):
    from lab_accounts import auth, request
    key = (local_settings or lab.settings())["SERVICE_ROLE_KEY"]
    if not os.getenv("HW_DENO"):
        def direct(session):
            auth("admin/users/" + str(UUID(session["user"]["id"])), method="DELETE",
                 token=key, expected=(200, 204))
        yield direct
        print("PASS GoTrue admin deletion in the disposable stack (edge handler omitted)")
        return
    with socket.socket() as test:
        ensure(test.connect_ex(("127.0.0.1", 56331)) != 0, "Test edge port in use")
    command = [os.environ["HW_DENO"], "run", "--cached-only", "--no-lock", "--no-prompt",
               "--allow-net=127.0.0.1:56321,127.0.0.1:56331", "--allow-env=SUPABASE_SERVICE_ROLE_KEY",
               str(ROOT / "supabase/tests/lab_edge.ts")]
    env = {k: v for k, v in os.environ.items() if not k.startswith(("SUPABASE_", "OPENAI_", "POSTGRES_", "GOTRUE_"))}
    env["SUPABASE_SERVICE_ROLE_KEY"] = key
    if school: command.append("--school")
    with subprocess.Popen(command, env=env, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL) as edge:
        try:
            for _ in range(60):
                ensure(edge.poll() is None)
                with socket.socket() as test:
                    if test.connect_ex(("127.0.0.1", 56331)) == 0:
                        break
                time.sleep(.1)
            else:
                raise RuntimeError("Deno unavailable")

            def remove(session):
                ensure(request(lab.EDGE + "/functions/v1/delete-account", {},
                               token=session["access_token"]) == {"deleted": True})
            yield remove
            if not start_only: print("PASS local Deno delete-account handler for both users")
        finally:
            edge.terminate()


def exercise():
    from lab_accounts import auth, login, pkce, request
    mails = ["ink-" + secrets.token_hex(12) + "@example.com" for _ in range(3)]
    passwords = [secrets.token_urlsafe(27) for _ in range(2)]
    first = pkce(mails[0], passwords[0], "de")
    second = pkce(mails[1], passwords[1], "en")
    a, b = [login(mails[i], passwords[i]) for i in range(2)]
    for session in (first, second, a, b):
        ensure(rpc(session, "list") == {"items": []})
    if "--swift" in sys.argv:
        sys.path.insert(0, str(ROOT / "PROJECT_MANAGEMENT/verification/accounts/swift"))
        import ink16
        # The second device uses an independent password sign-in for the same owner.
        other_session = login(mails[0], passwords[0])
        ensure(other_session["user"]["id"] == a["user"]["id"] and
               other_session["access_token"] != a["access_token"])
        second_device = False

        def transport(method, path, body):
            nonlocal second_device
            result = client(other_session if second_device else a)(method, path, body)
            if path == ROUTES["save"]:
                second_device = True
            if path == ROUTES["delete"]:
                second_device = False
            return result

        ink16.run(transport)
        ensure(rpc(a, "list") == {"items": []})
        print("PASS Swift integration completed, no versions left by the Swift client")
    payload = base64.b64encode(b'{"profile":"synthetic"}').decode()
    aid = rpc(first, "save", p_name="Meine Schrift", p_payload=payload)["id"]
    bid = rpc(b, "save", p_name="Meine Schrift", p_payload="Yg==")["id"]
    ensure(UUID(aid) != UUID(bid))
    for session, own, other, value in [(a, aid, bid, payload), (second, bid, aid, "Yg==")]:
        rows = rpc(session, "list")["items"]
        ensure(len(rows) == 1 and set(rows[0]) == {"id", "name", "created_at"})
        ensure(rows[0]["id"] == own and rows[0]["name"] == "Meine Schrift")
        ensure(rpc(session, "get", p_id=own) == dict(id=own, payload=value))
        for action in ("get", "delete"):
            ensure(rpc(session, action, 404, p_id=other)["message"] == "ink_not_found")
        request(lab.ORIGIN + "/rest/v1/versions", token=session["access_token"], expected=(404,))
        rpc(session, "save", 404, p_name="wrong", p_payload="YQ==", p_owner=second["user"]["id"])
    print("PASS two real accounts, independent sessions, metadata only, byte roundtrip and two-way foreign denials")
    denied(None, 401, aid)
    auth("logout?scope=local", {}, token=first["access_token"], expected=(200, 204))
    denied(first, 403, aid)
    check_sql(a, aid, bid)
    check_limits(a)
    ensure(len(rpc(b, "list")["items"]) == 1)
    time.sleep(2.1)
    recovery = pkce(mails[0], passwords[0], "de", "recovery")
    denied(recovery, 403, aid)
    rotated = auth("token?grant_type=refresh_token", {"refresh_token": recovery["refresh_token"]})
    denied(rotated, 403, aid)
    print("PASS anonymous caller, logged-out token, recovery and refreshed recovery denied on all four RPCs")
    changed = pkce(mails[1], passwords[1], "en", "email_change", token=b["access_token"], new_email=mails[2])
    ensure(rpc(changed, "get", p_id=bid)["payload"] == "Yg==")
    print("PASS same owner can access the version after both email confirmations")
    with deleter() as remove:
        remove(login(mails[0], passwords[0]))
        ensure(sql("select count(*) from hw_ink.versions") == "1")
        denied(a, 403, aid)
        ensure(rpc(changed, "get", p_id=bid)["payload"] == "Yg==")
        remove(login(mails[2], passwords[1]))
        ensure(sql("select count(*) from hw_ink.versions") == "0")
        ensure(sql("select count(*) from auth.users") == "0")
    print("PASS deletion cascades to the owner's versions only. No test accounts or versions left.")


if __name__ == "__main__":
    try:
        ensure(sys.argv[1:] in ([], ["--swift"]))
        with temporary_stack():
            exercise()
    except Exception as error:
        locations = [(Path(f.filename).name, f.lineno) for f in traceback.extract_tb(error.__traceback__)]
        raise SystemExit(f"FAIL {type(error).__name__} at {locations}") from None
