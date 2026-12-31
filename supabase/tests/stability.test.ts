import assert from "node:assert/strict"
import {solveWorksheet} from "../functions/ai-solve/handler.ts"
import {removeAccount} from "../functions/delete-account/handler.ts"

const owner="00000000-0000-4000-8000-000000000001"
const runId="00000000-0000-4000-8000-000000000002"
const fake="https://local.invalid"
const page={number:1,text:"synthetic-private-page"}
const body={action:"homework",language:"de",pages:[page]}
const headers={authorization:"Bearer local-fixture","content-type":"application/json"}
type State={
  user?:unknown, input?:unknown, status?:number, result?:unknown, denied?:boolean,
  settle?:boolean, abort?:boolean, report?:boolean
}
async function call(state:State={}){
  const ctrl=new AbortController()
  const req=new Request(fake,{method:"POST",headers,signal:ctrl.signal,body:JSON.stringify(state.input??body)})
  let reservations=0, provider=0, reports=0
  const ends:Record<string,unknown>[]=[]
  const mock:typeof fetch=async (url,options)=>{
    const target=String(url)
    if(target.endsWith("/user")) return Response.json(state.user??{id:owner,email_confirmed_at:"ok"})
    const args=JSON.parse(String(options?.body))
    if(target.startsWith(fake)) {
      assert.equal(args.p_owner,owner)
      assert.ok(!JSON.stringify(args).includes(page.text))
      if(target.endsWith("flag_ai")){reports++;return Response.json(state.report===true)}
      if(target.endsWith("reserve_ai")){reservations++;return Response.json(state.denied?null:runId)}
      assert.ok(target.endsWith("finish_ai"))
      assert.equal(options?.signal?.aborted,false)
      ends.push(args)
      return Response.json(state.settle!==false)
    }
    provider++
    assert.deepEqual(args.tools,[])
    assert.equal(args.store,false)
    if(state.abort){ctrl.abort();throw Error("cancelled")}
    if(state.status)return new Response("private",{status:state.status})
    return Response.json(state.result??{status:"incomplete"})
  }
  const res=await solveWorksheet(req,fake,"test","test",mock)
  assert.equal(res.headers.get("cache-control"),"no-store")
  const data=await res.json()
  assert.ok(!JSON.stringify(data).includes("private"))
  return {status:res.status,error:data.error,reservations,provider,reports,ends}
}
Deno.test("verified owner required before reservation",async()=>{
  for(const user of [{id:owner},{id:owner,is_anonymous:true,email_confirmed_at:"ok"},
    {id:[owner],email_confirmed_at:"ok"},{id:owner,email_confirmed_at:true}]) {
    const r=await call({user})
    assert.equal(r.status,401)
    assert.equal(r.reservations,0)
    assert.equal(r.provider,0)
  }
})
Deno.test("page, character, JPEG and stream limits before reservation",async()=>{
  for(const input of [{...body,p_owner:owner},{...body,pages:[]},{...body,pages:[page,page]},
    {...body,pages:Array.from({length:7},(_,i)=>({...page,number:i+1}))},
    {...body,pages:[{...page,text:"x".repeat(16001)}]},
    {...body,pages:[1,2,3].map(number=>({number,text:"x".repeat(11000)}))},
    {...body,pages:[{...page,image:"AAAA"}]},
    {...body,pages:[{...page,image:"x".repeat(1200001)}]},
    {...body,pages:[{...page,image:"x".repeat(4500001)}]}]){
    const r=await call({input})
    assert.equal(r.status,400)
    assert.equal(r.reservations,0)
  }
})
Deno.test("quota refusal never sends material and reports are owner bound",async()=>{
  const r=await call({denied:true})
  assert.equal(r.status,429)
  assert.equal(r.provider,0)
  assert.equal(r.ends.length,0)
  for(const report of [true,false]){
    const r=await call({report,input:{action:"report",category:"harm",runId}})
    assert.equal(r.status,report?200:403)
    assert.equal(r.provider,0)
    assert.equal(r.reports,1)
  }
})
Deno.test("provider issues leave one conservative settlement without document data",async()=>{
  for(const state of [{status:401},{status:429},{status:500},{abort:true},
    {result:{status:"completed",output:[null],usage:{input_tokens:-1,output_tokens:100}}},
    {result:{status:"completed",output:[{type:"message",content:[{type:"refusal"}]}]}},
    {result:{status:"completed",output:[{type:"message",content:[{type:"output_text",text:"x".repeat(64001)}]}]}},
    {result:{status:"incomplete"}}]){
    const r=await call(state)
    assert.equal(r.provider,1)
    assert.equal(r.status,state.abort?504:state.status?503:r.error==="unsafe"?422:502)
    assert.deepEqual(r.ends,[{p_owner:owner,p_run:runId,p_input:null,p_output:null,p_completed:false}])
  }
})
Deno.test("a removed owner cannot receive a successful result after failed settlement",async()=>{
  const ex={sourcePage:1,number:"1",part:"",question:"x",steps:[],result:"1",unit:"",formula:"",uncertainty:"",table:[]}
  const text=JSON.stringify({safe:true,language:"de",exercises:[ex]})
  const r=await call({settle:false,result:{status:"completed",usage:{input_tokens:100,output_tokens:20},
    output:[{type:"message",content:[{type:"output_text",text}]}]}})
  assert.equal(r.status,503)
  assert.deepEqual(r.ends,[{p_owner:owner,p_run:runId,p_input:100,p_output:20,p_completed:true}])
})
Deno.test("an interrupted incoming stream is cancelled without reserving quota",async()=>{
  const ctrl=new AbortController()
  let cancelled=false,calls=0
  const body=new ReadableStream({cancel(){cancelled=true}})
  const req=new Request(fake,{method:"POST",headers,body,signal:ctrl.signal})
  const res=await solveWorksheet(req,fake,"test","test",()=>{
    calls++
    setTimeout(()=>ctrl.abort(),10)
    return Promise.resolve(Response.json({id:owner,email_confirmed_at:"ok"}))
  })
  assert.equal(res.status,504)
  assert.equal(calls,1)
  assert.equal(cancelled,true)
})
Deno.test("delete never trusts a caller-supplied target and suppresses caching",async()=>{
  const calls:string[]=[]
  const req=new Request(fake,{method:"POST",headers,body:JSON.stringify({id:runId})})
  const res=await removeAccount(req,fake,"test",(url)=>{
    calls.push(String(url))
    return Promise.resolve(Response.json(calls.length===2 ? owner : {id:owner}))
  })
  assert.deepEqual(calls,[fake+"/auth/v1/user",fake+"/rest/v1/rpc/handwriting_delete_identity",fake+"/auth/v1/admin/users/"+owner])
  assert.equal(res.headers.get("cache-control"),"no-store")
  assert.equal(res.status,200)
})
