const { PGlite } = require("@electric-sql/pglite")
const fs = require("node:fs")
const path = require("node:path")
const assert = require("node:assert/strict")

async function suite() {
  const db = new PGlite()
  const run = text => db.exec(text)
  const migration = file => run(fs.readFileSync(path.join(__dirname, "../migrations", file), "utf8"))
  const value = async text => (await db.query("select " + text)).rows[0]
  const id = n => "00000000-0000-4000-8000-" + n.toString().padStart(12, "0")
  const [a,b,c,first,second] = [1,2,3,4,5].map(id)
  const denied = statement => assert.rejects(db.query(statement), {code: "42501"})
  const caller = (uid, session, age=0) => run(`
    reset role;
    do $$begin
      perform set_config('request.jwt.claims', jsonb_build_object(
        'sub','${uid}','session_id','${session}','amr',jsonb_build_array(jsonb_build_object(
          'method','password','timestamp',extract(epoch from now())-${age})))::text,false);
    end $$;
    set role authenticated;`)
  try {
    await run(`
      create role anon;
      create role authenticated;
      create role service_role bypassrls;
      create schema auth;
      create table auth.users(id uuid primary key, raw_user_meta_data jsonb);
      create table auth.sessions(id uuid primary key, user_id uuid references auth.users on delete cascade, not_after timestamptz);
      create function auth.jwt() returns jsonb language sql stable as $$
        select nullif(current_setting('request.jwt.claims',true),'')::jsonb
      $$;
      create function auth.uid() returns uuid language sql stable as $$ select (auth.jwt()->>'sub')::uuid $$;
      grant usage on schema auth to authenticated;
      insert into auth.users values ('${a}','{"display_name":"Old","language":"de"}'), ('${b}',null);
      insert into auth.sessions values ('${first}','${a}',null), ('${second}','${b}',null);`)
    await migration("20261216010000_accounts.sql")
    await run(`insert into public.profiles(id,display_name) values ('${a}','Preserved')`)
    await migration("20261230030000_account_preferences.sql")
    await migration("20261230040000_account_sessions.sql")
    assert.deepEqual(await value(`display_name, language from profiles join account_settings on user_id=id where id='${a}'`),
      {display_name:"Preserved", language:"de"})
    assert.deepEqual(await value(`display_name, language from profiles join account_settings on user_id=id where id='${b}'`),
      {display_name:"", language:"system"})
    await run(`insert into auth.users values ('${c}', '{"language":false,"display_name":["test"]}');
      update auth.users set raw_user_meta_data=raw_user_meta_data||'{"unused":1}' where id='${a}';`)
    assert.equal((await value(`display_name from profiles where id='${a}'`)).display_name,"Preserved")
    assert.deepEqual(await value(`display_name, language from profiles join account_settings on user_id=id where id='${c}'`),
      {display_name:"", language:"system"})
    await run(`update auth.users set raw_user_meta_data='{"language":"en","display_name":" Test "}' where id='${c}';`)
    assert.deepEqual(await value(`display_name, language from profiles join account_settings on user_id=id where id='${c}'`),
      {display_name:"Test", language:"en"})
    console.log("PASS backfill, pre-existing profile, invalid and changed metadata")
    await run("set role anon")
    await denied("select handwriting_delete_identity()")
    await denied("select handwriting_session_active()")
    await caller(a,first)
    assert.equal((await value("handwriting_delete_identity() as uid")).uid, a)
    assert.deepEqual((await db.query("select id from profiles")).rows,[{id:a}])
    await denied("insert into profiles default values")
    await denied("delete from account_settings")
    await denied("update profiles set updated_at=now()")
    await denied("select * from auth.sessions")
    await caller(a,first,301)
    assert.equal((await value("handwriting_delete_identity() as uid")).uid,null)
    assert.equal((await value("handwriting_session_active() as active")).active,true)
    await caller(a,second)
    assert.equal((await value("handwriting_delete_identity() as uid")).uid,null)
    assert.equal((await db.query("select * from profiles")).rows.length,0)
    await run(`reset role; delete from auth.sessions where id='${first}'`)
    await caller(a,first)
    assert.equal((await value("handwriting_delete_identity() as uid")).uid,null)
    assert.equal((await db.query("select * from account_settings")).rows.length,0)
    await run(`reset role; delete from auth.users where id='${b}'`)
    assert.equal((await value(`count(*)::int as n from profiles where id='${b}'`)).n,0)
    console.log("PASS active caller, stale AMR, owner mismatch, logout, cascade, permissions")
  } finally { await db.close() }
}
suite().catch(err => { console.error(err.name, err.code || "failure"); process.exitCode = 1 })
