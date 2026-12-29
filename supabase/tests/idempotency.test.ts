import assert from "node:assert/strict"
import {solveWorksheet} from "../functions/ai-solve/handler.ts"

const endpoint="https://local.invalid"
const identity="10000000-0000-4000-8000-000000000001"
const key="10000000-0000-4000-8000-00000000000a"
const runId="10000000-0000-4000-8000-000000000003"
const question={sourcePage:1,number:"1",part:"",question:"1+2",steps:[],result:"3",unit:"",formula:"",uncertainty:"",table:[]}
const answer={safe:true,language:"de",exercises:[question]}

function send(fetcher:typeof fetch, requestKey:string|undefined,mode?:string) {
  const headers=new Headers({authorization:"Bearer local-fixture","content-type":"application/json"})
  if(requestKey!==undefined)headers.set("Idempotency-Key",requestKey)
  const request=new Request(endpoint,{method:"POST",headers,body:JSON.stringify({
    action:"homework", language:"de", answerMode:mode, pages:[{number:1,text:"synthetic private question"}]
  })})
  return solveWorksheet(request,endpoint,"test","test",fetcher)
}

Deno.test("overlapping requests for one action settle once without replaying personal content",async()=>{
  const keys=new Set<string>()
  const started=Promise.withResolvers<void>()
  const release=Promise.withResolvers<void>()
  let submitted=0,settled=0
  const mock:typeof fetch=async (url,options)=>{
    const target=String(url)
    if(target.endsWith("/user"))return Response.json({id:identity,email_confirmed_at:"ok"})
    const body=String(options?.body)
    assert.ok(!body.toLowerCase().includes(key))
    const args=JSON.parse(body)
    if(target.endsWith("reserve_ai_once")){
      assert.equal(args.p_owner,identity)
      assert.match(args.p_request_hash,/^[0-9a-f]{64}$/)
      assert.ok(!body.includes("private"))
      if(keys.has(args.p_request_hash))return Response.json("duplicate_request")
      keys.add(args.p_request_hash)
      return Response.json(runId)
    }
    if(target.endsWith("finish_ai")){
      settled++
      assert.equal(args.p_run,runId)
      return Response.json(true)
    }
    assert.ok(target.endsWith("/responses"))
    submitted++
    started.resolve()
    await release.promise
    return Response.json({status:"completed",usage:{input_tokens:10,output_tokens:9},output:[
      {type:"message",content:[{type:"output_text",text:JSON.stringify(answer)}]}
    ]})
  }
  const first=send(mock,key)
  await Promise.race([started.promise,first.then(()=>{throw Error("first action did not reach provider")})])
  try {
    const concurrent=await Promise.all(Array.from({length:12},(_,i)=>
      send(mock,i%2?key:key.toUpperCase(),i%3?"working":"result")))
    for(const response of concurrent){
      assert.equal(response.status,409)
      assert.deepEqual(await response.json(),{error:"duplicate_request"})
    }
    assert.equal(submitted,1)
    assert.equal(settled,0)
  } finally {release.resolve()}
  assert.equal((await first).status,200)
  assert.equal((await send(mock,key)).status,409)
  assert.equal(submitted,1)
  assert.equal(settled,1)
})

Deno.test("legacy and keyed requests use one stable default fingerprint, no silent fallback",async()=>{
  const hashes:string[]=[]
  const routes:string[]=[]
  const mock:typeof fetch=(url,options)=>{
    const target=String(url)
    if(target.endsWith("/user"))return Promise.resolve(Response.json({id:identity,email_confirmed_at:"ok"}))
    const args=JSON.parse(String(options?.body))
    hashes.push(args.p_fingerprint)
    routes.push(target.split("/").at(-1)!)
    return Promise.resolve(target.endsWith("reserve_ai_once")?new Response(null,{status:404}):Response.json(null))
  }
  assert.equal((await send(mock,undefined)).status,429)
  assert.equal((await send(mock,undefined,"working")).status,429)
  assert.equal((await send(mock,key)).status,503)
  assert.equal((await send(mock,undefined,"detailed")).status,429)
  assert.deepEqual(routes,["reserve_ai","reserve_ai","reserve_ai_once","reserve_ai"])
  assert.equal(hashes[0],hashes[1])
  assert.equal(hashes[1],hashes[2])
  assert.notEqual(hashes[2],hashes[3])
})

Deno.test("bad client id never consumes a reservation or forwards data",async()=>{
  const routes:string[]=[]
  const mock:typeof fetch=(url)=>{
    routes.push(String(url).split("/").at(-1)!)
    return Promise.resolve(Response.json({id:identity,email_confirmed_at:"ok"}))
  }
  for(const value of ["","personal identifier",key+","+key,key.replace("-4000-","-0000-"),key.replace("-8000-","-0000-")]){
    assert.equal((await send(mock,value)).status,400)
  }
  assert.deepEqual(routes,Array(5).fill("user"))
})
