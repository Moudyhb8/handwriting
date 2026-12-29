// Run only with an isolated, in-memory PGlite. No network or user credentials.
const {PGlite}=require("@electric-sql/pglite")
const assert=require("node:assert/strict")
const fs=require("node:fs")
const path=require("node:path")

async function suite(){
  const db=new PGlite()
  const a="00000000-0000-4000-8000-000000000001"
  const b="00000000-0000-4000-8000-000000000002"
  const run=sql=>db.exec(sql)
  const scalar=async(sql,...args)=>(await db.query("select "+sql+" as result",args)).rows[0].result
  const role=name=>run("reset role; set role "+name)
  const prepare=(verify,owner=a,environment="license-test")=>
    scalar("play_prepare($1,$2,$3)",owner,environment,verify)
  try {
    await run(`create role anon; create role authenticated; create role service_role bypassrls;
      create schema auth; create table auth.users(id uuid primary key);
      insert into auth.users values ('${a}'), ('${b}');`)
    for(const name of ["20261229010000_play_binding.sql","20261229030000_play_verify.sql"])
      await run(fs.readFileSync(path.join(__dirname,"../migrations",name),"utf8"))
    for(const name of ["anon","authenticated"]){
      await role(name)
      await assert.rejects(prepare(false),{code:"42501"})
      await assert.rejects(prepare(true),{code:"42501"})
    }
    await role("service_role")
    assert.equal(await prepare(false),null)
    await assert.rejects(db.query("select verify_count from play_accounts"),{code:"42501"})
    await run(`reset role; insert into play_offers values ('license-test','demo','year',true),
      ('license-test','demo','month',true),('license-test','demo','hidden',false),('production','demo','month',false)`)
    await role("service_role")
    assert.equal(await prepare(true,a,"production"),null)
    const result=await prepare(false)
    assert.deepEqual(result.offers,[{productId:"demo",basePlanId:"month"},{productId:"demo",basePlanId:"year"}])
    assert.equal(result.account,await scalar("play_account_id($1)",a))
    assert.notEqual(result.account,a)
    assert.notEqual(result.account,(await prepare(false,b)).account)
    const attempts=await Promise.all(Array.from({length:15},()=>prepare(true)))
    assert.equal(attempts.filter(x=>x.limited).length,3)
    assert.equal((await prepare(false)).account,result.account)
    assert.ok((await prepare(true,b)).account)
    await run(`reset role; update play_accounts set verify_window=now()-interval '61 seconds' where owner='${a}'`)
    await role("service_role")
    assert.deepEqual(await prepare(true),result)
    const fp="f".repeat(64)
    const ticket=await scalar("play_begin($1,$2,'license-test')",a,fp)
    assert.equal(ticket.account,result.account)
    await run("reset role; update play_offers set enabled=false")
    await role("service_role")
    assert.equal(await scalar(`play_settle($1,$2,'license-test',$3,'active','demo','month',
       now()+interval '1 month',false)`,a,fp,ticket.ticket),false)
    assert.equal(await scalar("play_binding_current($1,'license-test')",a),false)
    assert.equal(await prepare(false),null)
    await run(`reset role; delete from auth.users where id='${a}'`)
    assert.equal(await scalar("(select count(*) from play_accounts where owner=$1)",a),0)
    console.log("OK Play catalog, opaque IDs, service-only permissions, 12/15 checks, independent owners, reset, disabled offer and deletion")
  }finally{await db.close()}
}
suite().catch(err=>{console.error(err);process.exitCode=1})
