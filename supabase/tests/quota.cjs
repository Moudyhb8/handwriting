// Load the account + Luna migrations and the new opt-in RPC in an isolated database.
const {PGlite}=require("@electric-sql/pglite")
const assert=require("node:assert/strict")
const fs=require("node:fs")
const path=require("node:path")

async function suite(){
  const db=new PGlite()
  const a="00000000-0000-4000-8000-000000000001"
  const b="00000000-0000-4000-8000-000000000002"
  const c="00000000-0000-4000-8000-000000000003"
  const run=sql=>db.exec(sql)
  const scalar=async sql=>Object.values((await db.query("select "+sql)).rows[0])[0]
  const role=name=>run("reset role; set role "+name)
  const reserve=(owner,ch)=>scalar(`reserve_ai('${owner}','homework',repeat('${ch}',64))`)
  const keyed=(owner,ch,key)=>scalar(`reserve_ai_once('${owner}','homework',repeat('${ch}',64),repeat('${key}',64))`)
  const finish=(owner,id,input=100,output=20,completed=true)=>
    scalar(`finish_ai('${owner}','${id}',${input},${output},${completed})`)
  const flag=(owner,id,category)=>scalar(`flag_ai('${owner}','${id}','${category}')`)
  const day=() => scalar("committed from ai_daily_cost where day=(now() at time zone 'UTC')::date")
  try {
    await run(`create role anon; create role authenticated; create role service_role bypassrls;
      create schema auth; create table auth.users(id uuid primary key);
      insert into auth.users values ('${a}'), ('${b}'), ('${c}');
      create function auth.uid() returns uuid language sql stable as $$
        select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid $$;
      grant usage on schema auth to authenticated;`)
    for(const name of ["20261216010000_accounts.sql","20261226010000_luna.sql","20261229020000_ai_request_id.sql"])
      await run(fs.readFileSync(path.join(__dirname,"../migrations",name),"utf8"))
    assert.equal(await scalar("count(*) from pg_class where relnamespace='public'::regnamespace and relrowsecurity"),7)
    for(const name of ["anon","authenticated"]){
      await role(name)
      for(const table of ["ai_runs","ai_usage","ai_budget","ai_reports","ai_daily_cost"]){
        await assert.rejects(db.query("select * from "+table),{code:"42501"})
        await assert.rejects(db.query("insert into "+table+" default values"),{code:"42501"})
      }
      await assert.rejects(reserve(a,"a"),{code:"42501"})
      await assert.rejects(keyed(a,"a","b"),{code:"42501"})
      await assert.rejects(finish(a,b),{code:"42501"})
      await assert.rejects(flag(a,b,"other"),{code:"42501"})
    }
    await role("service_role")
    await assert.rejects(db.query("update ai_budget set enabled=false"),{code:"42501"})
    const first=await reserve(a,"a")
    assert.ok(first)
    assert.equal(await reserve(a,"b"),null)
    const second=await reserve(b,"a")
    assert.ok(second)
    assert.equal(await reserve(c,"c"),null)
    assert.equal(await day(),800000)
    assert.equal(await finish(b,first),false)
    assert.equal(await flag(b,first,"harm"),false)
    assert.equal(await finish(a,first),true)
    assert.equal(await day(),400044)
    assert.equal(await finish(a,first),false)
    assert.equal(await day(),400044)
    assert.equal(await flag(a,first,"harm"),true)
    assert.equal(await flag(a,first,"other"),true)
    assert.equal(await scalar("category from ai_reports"),"harm")
    assert.equal(await finish(b,second,null,null,false),true)
    assert.equal(await scalar(`state from ai_runs where id='${second}'`),"uncertain")
    assert.equal(await day(),400044)
    console.log("OK RLS, RPC permissions, owner binding, parallel and cost limits, idempotent finish/report")
    assert.equal(await reserve(a,"c"),null)
    await run("update ai_usage set last_call=now()-interval '6 seconds'")
    assert.equal(await reserve(a,"a"),null)
    await run("update ai_usage set attempts=20")
    assert.equal(await reserve(a,"d"),null)
    await run("update ai_usage set window_start=now()-interval '25 hours'")
    const third=await reserve(a,"d")
    assert.ok(third)
    assert.equal(await scalar(`attempts from ai_usage where owner='${a}'`),1)
    assert.equal(await reserve(c,"c"),null) // Daily limit although only one active job
    assert.equal(await finish(a,third,1050000,12000),true)
    assert.equal(await day(),400044+298650)
    await run("reset role; update ai_budget set daily_limit=9000000, monthly_limit=900000")
    await role("service_role")
    assert.equal(await reserve(c,"c"),null)
    await run("reset role; update ai_budget set enabled=false, monthly_limit=9000000")
    await role("service_role")
    assert.equal(await reserve(c,"c"),null)
    await run("reset role; update ai_budget set enabled=true")
    await role("service_role")
    assert.ok(await reserve(c,"c"))
    await run("update ai_runs set created_at=now()-interval '16 minutes' where state='reserved'; update ai_usage set last_call=now()-interval '16 minutes'")
    assert.ok(await reserve(c,"d"))
    console.log("OK rate, duplicate, 24-hour reset, daily/monthly caps, disabled state, stale slots")
    const total=await day()
    await run(`reset role; delete from auth.users where id='${a}'`)
    assert.equal(await scalar(`count(*) from ai_runs where owner='${a}'`),0)
    assert.equal(await scalar(`count(*) from ai_usage where owner='${a}'`),0)
    assert.equal(await scalar("count(*) from ai_reports"),0)
    assert.equal(await scalar(`count(*) from ai_runs where owner='${b}'`),1)
    assert.equal(await day(),total)
    console.log("OK account cascade and anonymous aggregate preservation")
    // Independent scenario. Restore the original budget and keep two slots.
    await run(`truncate ai_usage,ai_runs,ai_reports,ai_daily_cost;
      update ai_budget set daily_limit=1000000,monthly_limit=5000000;
      insert into auth.users values ('${a}')`)
    await role("service_role")
    await assert.rejects(keyed(a,"a","g"),{code:"P0001"})
    assert.equal(await scalar("count(*) from ai_usage"),0)
    const burst=await Promise.all(Array.from({length:16},()=>keyed(a,"a","f")))
    const ids=burst.filter(v=>v!=="duplicate_request")
    assert.equal(ids.length,1)
    assert.match(ids[0],/^[0-9a-f-]{36}$/)
    assert.equal(await scalar(`attempts from ai_usage where owner='${a}'`),1)
    assert.equal(await day(),400000)
    assert.equal(await keyed(a,"b","f"),"duplicate_request")
    assert.equal(await keyed(a,"b","a"),null)
    const other=await keyed(b,"a","f")
    assert.match(other,/^[0-9a-f-]{36}$/)
    assert.notEqual(other,ids[0])
    assert.equal(await keyed(c,"b","a"),null)
    assert.equal(await day(),800000)
    const settlements=await Promise.all([finish(a,ids[0]),finish(a,ids[0]),finish(b,other,null,null,false)])
    assert.deepEqual(settlements.sort(),[false,true,true])
    assert.equal(await day(),400044)
    await run("update ai_usage set last_call=now()-interval '6 seconds'")
    assert.equal(await keyed(a,"a","c"),null) // A new key cannot skip fingerprint protection.
    await run("update ai_runs set created_at=now()-interval '2 days'")
    assert.equal(await keyed(a,"a","f"),"duplicate_request")
    assert.equal(await keyed(b,"a","f"),"duplicate_request")
    assert.equal(await day(),400044)
    assert.match(await keyed(c,"b","a"),/^[0-9a-f-]{36}$/) // Previously denied, so no key was consumed.
    assert.equal(await day(),800044)
    await run(`reset role; delete from auth.users where id='${a}'`)
    assert.equal(await scalar(`count(*) from ai_runs where request_hash=repeat('f',64)`),1)
    assert.equal(await day(),800044)
    console.log("OK request key, 16 queued submissions, owner isolation, retries after 48h, uncertain and refused jobs")
    // PGlite queues transactions on one connection. Submit all calls together,
    // hold the accepted jobs open, and verify limits before settling any of them.
    await run(`truncate ai_usage,ai_runs,ai_reports,ai_daily_cost;
      insert into auth.users values ('${a}')`)
    await role("service_role")
    const queued=await Promise.all(Array.from({length:36},async(_,i)=>{
      const owner=[a,b,c][i%3]
      const hash=Math.floor(i/3).toString(16)
      return {owner,id:await keyed(owner,hash,hash)}
    }))
    const active=queued.filter(job=>job.id!==null)
    assert.equal(active.length,2)
    assert.equal(new Set(active.map(job=>job.owner)).size,2)
    assert.equal(await day(),800000)
    assert.equal(await scalar("sum(attempts) from ai_usage"),2)
    const outcomes=await Promise.all(active.flatMap(job=>[finish(job.owner,job.id),finish(job.owner,job.id)]))
    assert.equal(outcomes.filter(Boolean).length,2)
    assert.equal(await day(),88)
    assert.equal(await scalar("count(*) from ai_runs where state='reserved'"),0)
    console.log("OK 36 queued requests with unique keys per owner, two open jobs, two successful settlements, 88 micro-USD")
  }finally{await db.close()}
}
suite().catch(err=>{console.error(err); process.exitCode=1})
