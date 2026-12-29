import { gated, hash, origin } from "./gate.ts"
const id="11000000-0000-4000-8000-000000000001"
const body=JSON.stringify({action:"homework",language:"de",pages:[{number:1,text:"5+7"}]})
const start=Date.now()-1
const sha=(s:string)=>hash(new TextEncoder().encode(s))
const scope={owner:await sha(id),body:await sha(body),start}
const request=(stage:string,data=body)=>new Request("https://example.invalid/",{
  method:"POST",headers:{authorization:"Bearer sample","x-v3-stage":stage},body:data})
function assert(value:boolean){if(!value) throw Error("gate check failed")}
function mock() {
  const count={auth:0,attempts:0,calls:0,settled:0}
  const send:typeof fetch=(url,options)=>{
    let value
    if(url===origin+"/auth/v1/user") {count.auth++;value={id,email_confirmed_at:"yes"}}
    else if(url===origin+"/rest/v1/rpc/reserve_ai") value=count.attempts++ ? null : "22000000-0000-4000-8000-000000000001"
    else if(url===origin+"/rest/v1/rpc/finish_ai") {count.settled++;value=true}
    else if(url==="https://api.openai.com/v1/responses"){
      assert(JSON.parse(String(options?.body)).model==="gpt-6-luna")
      count.calls++
      const result={safe:true,language:"de",exercises:[{number:"1",sourcePage:1,part:"",question:"5+7",
        steps:[{explanation:"Summe",mathLatex:"5+7=12"}],result:"12",formula:"",unit:"",uncertainty:"",table:[]}]}
      value={status:"completed",usage:{input_tokens:100,output_tokens:20,input_tokens_details:{cached_tokens:10}},
        output:[{type:"message",content:[{type:"output_text",text:JSON.stringify(result)}]}]}
    } else throw Error()
    return Promise.resolve(Response.json(value))
  }
  return {count,send}
}
Deno.test("inspection, owner mismatch, altered bytes, expiry, replay controls block model",async ()=>{
  const {count,send}=mock()
  for(const [req,policy,code] of [
    [request("check"),scope,418], [request("run"),{...scope,owner:await sha("other")},403],
    [request("run",body+" "),scope,403],[request("run"),{...scope,start:start-300000},403],
    [request("other"),scope,403],[request("run","a".repeat(200001)),scope,400]
  ] as const) {
    const response=await gated(req,policy,"sample","sample",send)
    assert(response.status===code)
  }
  assert(count.calls===0 && count.attempts===0)
})
Deno.test("concurrent duplicates hit the same locked reservation. Only one result has a receipt",async()=>{
  const {count,send}=mock()
  const responses=await Promise.all([0,1,2].map(()=>gated(request("run"),scope,"sample","sample",send)))
  const ok=responses.find(r=>r.status===200)
  assert(!!ok && ok.headers.get("X-Test-cached")==="10")
  assert(count.calls===1 && count.settled===1 && responses.filter(r=>r.status===429).length===2)
})
