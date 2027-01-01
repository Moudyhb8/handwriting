import assert from "node:assert/strict"
import {solveWorksheet} from "../functions/ai-solve/handler.ts"
import {reviewRequest,reviewResult} from "../functions/ai-solve/review.ts"

const id="00000000-0000-4000-8000-000000000001"
const input={action:"ask",language:"de",taskId:"1/b",documentId:id,baseRevision:3,consent:true,
  instruction:"Wieso teilst du durch 0,4?"}
const explanation={kind:"explanation",taskId:"1/b",reason:"24 geteilt durch 60 sind 0,4 Stunden.",steps:[],answer:""}
const proposal={kind:"proposal",taskId:"1/b",reason:"Dreisatz",steps:["24 min → 12 km","1 min → 0,5 km","60 min → 30 km"],
  answer:"Der Bus fährt durchschnittlich 30 km/h."}
async function replay(action:string, reply:unknown, invalidAt=0) {
  let calls=0, contexts=0, finished=0
  const send:typeof fetch=async (target,options)=>{
    const url=String(target)
    if(url.endsWith("/auth/v1/user"))return Response.json({id,email_confirmed_at:"synthetic"})
    if(url.endsWith("/rpc/hw_flow")){
      contexts++
      assert.equal(new Headers(options?.headers).get("Authorization"),"Bearer synthetic-user")
      if(invalidAt===contexts)return Response.json({}, {status:409})
      return Response.json({id,revision:3,taskId:"1/b",question:"12 km in 24 Minuten",answer:"30 km/h",steps:[],formula:null,table:null})
    }
    if(url.endsWith("/rpc/reserve_ai_once")){
      assert.equal(JSON.parse(String(options?.body)).p_action,"homework")
      return Response.json(id)
    }
    if(url.endsWith("/rpc/finish_ai")){finished++;return Response.json(true)}
    assert.equal(url,"https://api.openai.com/v1/responses")
    calls++
    const payload=JSON.parse(String(options?.body))
    assert.equal(payload.store,false)
    assert.equal(payload.model,"gpt-6-luna")
    assert.equal(payload.input.includes(id),false)
    return Response.json({status:"completed",usage:{input_tokens:100,output_tokens:50},
      output:[{type:"message",content:[{type:"output_text",text:JSON.stringify(reply)}]}]})
  }
  const result=await solveWorksheet(new Request("https://offline.invalid",{method:"POST",
    headers:{authorization:"Bearer synthetic-user","content-type":"application/json","Idempotency-Key":id},
    body:JSON.stringify({...input,action})}),"https://offline.invalid","fixture","fixture",send)
  assert.equal(calls,invalidAt===1?0:1)
  assert.equal(finished,calls)
  return result
}
Deno.test("ask never changes an answer, revise returns a bounded replacement",async()=>{
  assert.equal((await replay("ask",explanation)).status,200)
  const next=await replay("revise",proposal)
  assert.equal(next.status,200)
  assert.deepEqual((await next.json()).steps,proposal.steps)
  assert.equal((await replay("ask",proposal)).status,502)
})
Deno.test("deleted or stale revision before and after the provider",async()=>{
  for(const n of [1,2])assert.equal((await replay("revise",proposal,n)).status,409)
})
Deno.test("fail closed on foreign task, markup controls, client context and absent consent",()=>{
  const parsed=reviewRequest.parse(input)
  for(const value of [{...explanation,taskId:"1/c"},{...explanation,reason:"test\u202e"},{...explanation,steps:["injected"]}])
    assert.throws(()=>reviewResult(parsed,value,id))
  for(const extra of [{consent:false},{context:{}},{instruction:" "},{instruction:"x".repeat(601)}])
    assert.equal(reviewRequest.safeParse({...input,...extra}).success,false)
})
