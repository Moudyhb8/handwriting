const { PGlite } = require("@electric-sql/pglite")
const assert = require("node:assert/strict")
const fs = require("node:fs")
const path = require("node:path")

async function test() {
  const db = new PGlite()
  try {
    const a = "00000000-0000-4000-8000-000000000001"
    const b = "00000000-0000-4000-8000-000000000002"
    await db.exec(`create role anon;
      create role authenticated;
      create schema auth;
      create table auth.users(id uuid primary key);
      create function auth.uid() returns uuid language sql stable as $$
        select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid
      $$;
      grant usage on schema auth to authenticated;
      insert into auth.users values ('${a}'), ('${b}');`)
    await db.exec(fs.readFileSync(path.join(__dirname, "../migrations/20261216010000_accounts.sql"), "utf8"))
    const denied = sql => assert.rejects(db.query(sql), {code: "42501"})
    const identity = id => db.exec(`reset role; set role authenticated; set request.jwt.claim.sub = '${id}'`)
    for (const [table, key, column] of [["profiles","id","display_name"], ["account_settings","user_id","language"]]) {
      await db.exec("reset role; set role anon")
      await denied(`select * from ${table}`)
      await identity(a)
      await denied(`insert into ${table} (${key}) values ('${b}')`)
      for (const id of [a,b]) {
        await identity(id)
        await db.exec(`insert into ${table} default values`)
        const value = id === a ? "de" : "en"
        assert.equal((await db.query(`update ${table} set ${column}='${value}'`)).affectedRows, 1)
        assert.deepEqual((await db.query(`select * from ${table}`)).rows, [{[key]:id,[column]:value}])
        await denied(`update ${table} set ${key}='${a}'`)
        await denied(`delete from ${table}`)
      }
      await identity(a)
      assert.equal((await db.query(`update ${table} set ${column}='de' where ${key}='${b}'`)).affectedRows, 0)
      assert.deepEqual((await db.query(`select * from ${table}`)).rows, [{[key]:a,[column]:"de"}])
    }
    await db.exec(`reset role; delete from auth.users where id='${a}'`)
    for (const table of ["profiles","account_settings"]) {
      assert.deepEqual((await db.query(`select * from ${table}`)).rows.map(Object.values), [[b,"en"]])
    }
    console.log("PostgreSQL RLS passed for 2 identities and anon, both tables, including cascade")
  } finally { await db.close() }
}
test().catch(error => { console.error(error); process.exitCode = 1 })
