// In-memory PostgreSQL only. No Supabase credentials, files, service clients or network.
const {PGlite}=require("@electric-sql/pglite")
const assert=require("node:assert/strict")
const fs=require("node:fs")
const path=require("node:path")

async function suite() {
  const db=new PGlite()
  const a="00000000-0000-4000-8000-000000000001"
  const b="00000000-0000-4000-8000-000000000002"
  const demo="license-test", live="production"
  const one="1".repeat(64), two="2".repeat(64)
  const run=sql=>db.exec(sql)
  async function scalar(sql, ...params){
    const row=(await db.query("select "+sql,params)).rows[0]
    return Object.values(row)[0]
  }
  const role=name=>run("reset role; set role "+name)
  const account=owner=>scalar("play_account_id($1)",owner)
  const begin=(owner,fp=one,env=demo)=>scalar("play_begin($1,$2,$3)",owner,fp,env)
  const current=(owner,env=demo)=>scalar("play_binding_current($1,$2)",owner,env)
  const revoke=(owner,fp=one,env=demo)=>scalar("play_revoke($1,$2,$3)",owner,fp,env)
  const settle=(owner,ticket,opts={})=>{
    const v={fp:one,env:demo,status:"active",product:"demo",plan:"month",ack:false,
      expiry:new Date(Date.now()+3600000).toISOString(),...opts}
    return scalar("play_settle($1,$2,$3,$4,$5,$6,$7,$8,$9)",owner,v.fp,v.env,ticket,
      v.status,v.product,v.plan,v.expiry,v.ack)
  }
  const admin=async sql=>{
    await run("reset role")
    await run(sql)
    await role("service_role")
  }
  const denied=promise=>assert.rejects(promise,{code:"42501"})
  try {
    await run(`create role anon; create role authenticated; create role service_role bypassrls;
      create schema auth; create table auth.users(id uuid primary key);
      insert into auth.users values ('${a}'), ('${b}');
      create function auth.uid() returns uuid language sql stable as $$ select null::uuid $$;
      grant usage on schema auth to authenticated;`)
    for(const name of ["20261216010000_accounts.sql","20261226010000_luna.sql","20261229010000_play_binding.sql"])
      await run(fs.readFileSync(path.join(__dirname,"../migrations",name),"utf8"))
    assert.equal(await scalar("count(*) from pg_class where relnamespace='public'::regnamespace and relname like 'play_%' and relrowsecurity"),4)
    for(const name of ["anon","authenticated","service_role"]){
      await role(name)
      for(const table of ["play_accounts","play_offers","play_checks","play_bindings"]){
        await denied(db.query("select * from "+table))
        await denied(db.query("delete from "+table))
        await denied(db.query("insert into "+table+" default values"))
      }
      if(name==="service_role") continue
      await denied(account(a))
      await denied(begin(a))
      await denied(settle(a,b))
      await denied(revoke(a))
      await denied(current(a))
    }
    console.log("OK migrations, RLS, all table grants denied, service-only RPCs")
    assert.equal(await begin(a),null)
    const aid=await account(a)
    assert.equal(await account(a),aid)
    assert.notEqual(await account(b),aid)
    assert.equal(await begin(a),null)
    await admin("insert into play_offers values ('license-test','demo','month',true),('license-test','demo','year',true),('production','demo','month',false)")
    assert.equal(await begin(a,one,live),null)
    assert.equal(await begin(a,"bad"),null)
    assert.equal(await current(a),false)
    console.log("OK opaque account mapping, dormant offers and test/live isolation")

    const first=await begin(a)
    const rival=await begin(b)
    assert.equal(first.account,aid)
    assert.equal(first.ownership,"unclaimed")
    assert.equal(rival.ownership,"unclaimed")
    assert.equal(await settle(b,first.ticket),false)
    assert.equal(await settle(a,first.ticket,{fp:two}),false)
    assert.equal(await settle(a,first.ticket,{env:live}),false)
    assert.equal(await settle(a,first.ticket,{ack:true}),true)
    assert.equal(await current(a),false)
    assert.equal(await settle(b,rival.ticket),false)
    assert.equal(await current(b),false)
    assert.equal(await begin(b),null)
    assert.equal(await revoke(b),false)
    assert.equal(await settle(a,first.ticket),false)
    const next=await begin(a)
    assert.equal(next.ownership,"same_account")
    assert.equal(await settle(a,next.ticket),true)
    assert.equal(await current(a),true)
    assert.equal(await current(a,live),false)
    console.log("OK interleaved claims, ticket/owner/environment checks, one attribution, ack and replay")

    const old=await begin(a)
    const recent=await begin(a)
    assert.equal(await settle(a,old.ticket,{status:"inactive"}),false)
    assert.equal(await current(a),true)
    assert.equal(await settle(a,recent.ticket,{status:"grace"}),true)
    assert.equal(await current(a),true)
    assert.equal(await settle(a,(await begin(a)).ticket,{status:"canceled"}),true)
    assert.equal(await current(a),true)
    assert.equal(await settle(a,(await begin(a)).ticket,{status:"aborted"}),false)
    assert.equal(await current(a),true)
    for(const invalid of [{plan:"year"},{product:"other"},{expiry:"infinity"},{expiry:"2000-01-01"},
                            {expiry:null},{status:null},{status:"invented"},{ack:null}]) {
      const t=await begin(a)
      assert.equal(await settle(a,t.ticket,invalid),false)
      assert.equal(await settle(a,t.ticket),false)
    }
    assert.equal(await current(a),true)
    const late=await begin(a)
    await admin("update play_checks set deadline=now()-interval '1 second'")
    assert.equal(await settle(a,late.ticket),false)
    assert.equal(await settle(a,(await begin(a)).ticket,{status:"inactive"}),false)
    assert.equal(await current(a),false)
    assert.equal(await settle(a,(await begin(a)).ticket),true)
    assert.equal(await current(a),true)
    console.log("OK restored purchase, stale/late response, offer/expiry checks, grace, cancel, outage, hold and recovery")

    const stale=await begin(a)
    await admin("update play_offers set enabled=false")
    assert.equal(await current(a),false)
    assert.equal(await settle(a,stale.ticket),false)
    await admin("update play_offers set enabled=true where environment='license-test'; update play_bindings set expires_at=now()")
    assert.equal(await current(a),false)
    assert.equal(await settle(a,(await begin(a)).ticket),true)
    await admin("update play_bindings set verified_at=now()-interval '25 hours'")
    assert.equal(await current(a),false)
    assert.equal(await settle(a,(await begin(a)).ticket),true)
    assert.equal(await current(a),true)

    const delayed=await begin(a)
    assert.equal(await revoke(a),true)
    assert.equal(await current(a),false)
    assert.equal(await revoke(a),true)
    assert.equal(await settle(a,delayed.ticket),false)
    assert.equal(await begin(a),null)
    assert.equal(await begin(b),null)
    console.log("OK offer disabled in flight, time-based expiry, stale status and irreversible revocation")

    const second=await begin(b,two)
    assert.equal(await settle(b,second.ticket,{fp:two,plan:"year"}),true)
    assert.equal(await current(b),true)
    const third=await begin(a,"3".repeat(64))
    await admin(`delete from auth.users where id='${a}'`)
    assert.equal(await current(b),true)
    assert.equal(await begin(a),null)
    assert.equal(await settle(a,third.ticket,{fp:"3".repeat(64)}),false)
    await run("reset role")
    assert.equal(await scalar("count(*) from play_bindings"),1)
    assert.equal(await scalar("count(*) from play_accounts"),1)
    assert.equal(await scalar("count(*) from play_checks"),0)
    assert.equal(await scalar("count(*) from ai_runs"),0)
    assert.equal(await scalar("monthly_limit from ai_budget"),5000000)
    console.log("OK account cascade, unrelated yearly plan preserved, AI reservation and budget unchanged")
  } finally { await db.close() }
}
suite().catch(err=>{console.error(err); process.exitCode=1})
