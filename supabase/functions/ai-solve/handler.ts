import { boundary, homeworkPrompt } from "./prompt.ts"
import { format, type Input, normalize, requestSchema, Unsafe, valid } from "./schema.ts"

const uuid=/^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i
const fail=(status:number,error:string)=>Response.json({error},{status,headers:{"Cache-Control":"no-store"}})
const ok=(body:unknown)=>Response.json(body,{headers:{"Cache-Control":"no-store"}})

async function bounded(source: Request|Response, limit:number) {
  if(!source.body || Number(source.headers.get("content-length"))>limit) throw Error()
  const reader=source.body.getReader()
  const decoder=new TextDecoder("utf-8",{fatal:true})
  let text="", size=0
  try {
    while(true){
      const {done,value}=await reader.read()
      if(done) break
      size+=value.length
      if(size>limit) throw Error()
      text+=decoder.decode(value,{stream:true})
    }
    return JSON.parse(text+decoder.decode())
  } finally { await reader.cancel().catch(()=>{}) }
}

function payload(data:Input) {
  const content:Record<string,string>[]=[]
  const image=(jpeg:string)=>content.push({type:"input_image",image_url:"data:image/jpeg;base64,"+jpeg,detail:"high"})
  const text=(obj:unknown)=>content.push({type:"input_text",text:JSON.stringify(obj)})
  let task:string
  if(data.action==="homework"){
    task=homeworkPrompt(data.language,data.pages.map(p=>p.text).join(" "))
    for(const page of data.pages){text({page:page.number,text:page.text});if(page.image) image(page.image)}
  }else{
    task=boundary+"\n"+"Transcribe each isolated handwriting crop exactly once by id. Return one Latin word (up to 24 letters), single letter, digit, punctuation or standalone math symbol (e.g. √, π, =). Preserve case and accents. Repeated labels are separate real variants. Mark unclear readings uncertain. Set usable=false and empty label on illegible, unsuitable or signature-like crops. Never infer identity, invent strokes or complete missing text."
    for(const crop of data.crops){text({crop:crop.id});image(crop.image)}
  }
  return {model:"gpt-6-luna",service_tier:"default",store:false,tools:[],instructions:task,
    input:[{role:"user",content}],text:{format:format(data)},max_output_tokens:data.action==="homework"?12000:3500}
}

export async function solveWorksheet(request:Request,origin:string,serviceKey:string,modelKey:string,send=fetch) {
  if(request.method!=="POST") return fail(405,"method")
  if(!origin || !serviceKey) return fail(503,"service_unavailable")
  const auth=request.headers.get("authorization")??""
  if(!/^Bearer [^\s]{1,8192}$/i.test(auth)) return fail(401,"unauthorized")
  if(!/^application\/json(?:;|$)/i.test(request.headers.get("content-type")??"")) return fail(415,"invalid_input")
  const signal=AbortSignal.any([request.signal,AbortSignal.timeout(85000)])
  try {
    const userResponse=await send(origin+"/auth/v1/user",{headers:{apikey:serviceKey,authorization:auth},redirect:"error",signal})
    if(!userResponse.ok) return fail(userResponse.status>=500?503:401,"auth")
    const user=await bounded(userResponse,65536)
    if(!uuid.test(user?.id)||user.is_anonymous===true||!user.email_confirmed_at) return fail(401,"unauthorized")
    const rpc=async(name:string,args:Record<string,unknown>, rpcSignal=signal)=>{
      const response=await send(origin+"/rest/v1/rpc/"+name,{method:"POST",redirect:"error",signal:rpcSignal,
        headers:{apikey:serviceKey,Authorization:"Bearer "+serviceKey,"Content-Type":"application/json"},
        body:JSON.stringify({...args,p_owner:user.id})})
      if(!response.ok) throw Error()
      return bounded(response,1024)
    }
    const raw=await bounded(request,4500000).catch(()=>null)
    const parsed=requestSchema.safeParse(raw)
    if(!parsed.success) return fail(400,"invalid_input")
    const data=parsed.data
    if(data.action==="report"){
      const saved=await rpc("flag_ai",{p_run:data.runId,p_category:data.category})
      return saved===true?ok({reported:true}):fail(403,"wrong_account")
    }
    if(!valid(data)) return fail(400,"invalid_input")
    if(!modelKey.trim()) return fail(503,"missing_secret")
    const digest=await crypto.subtle.digest("SHA-256",new TextEncoder().encode(JSON.stringify([user.id,data])))
    const fingerprint=Array.from(new Uint8Array(digest), byte=>byte.toString(16).padStart(2,"0")).join("")
    const runId=await rpc("reserve_ai",{p_action:data.action,p_fingerprint:fingerprint})
    if(runId===null) return fail(429,"limit")
    if(typeof runId!=="string"||!uuid.test(runId)) return fail(503,"service_unavailable")
    let inputTokens:number|null=null, outputTokens:number|null=null, completed=false
    try {
      const response=await send("https://api.openai.com/v1/responses",{method:"POST",redirect:"error",signal,
        headers:{"Content-Type":"application/json",Authorization:"Bearer "+modelKey},body:JSON.stringify(payload(data))})
      if(response.status===401) return fail(503,"provider_key")
      if(!response.ok) return fail(503,"provider_unavailable")
      const result=await bounded(response,900000)
      if(Number.isSafeInteger(result.usage?.input_tokens) && Number.isSafeInteger(result.usage?.output_tokens)){
        inputTokens=result.usage.input_tokens
        outputTokens=result.usage.output_tokens
      }
      if(result.status!=="completed"||!Array.isArray(result.output)) return fail(502,"incomplete")
      const parts=result.output.filter((o:{type:string})=>o.type==="message").flatMap((o:{content:unknown[]})=>o.content)
      if(parts.some((p:{type:string})=>p.type==="refusal")) return fail(422,"unsafe")
      if(parts.length!==1||parts[0]?.type!=="output_text"||typeof parts[0].text!=="string"||parts[0].text.length>64000)
        return fail(502,"invalid_output")
      try {
        const value=normalize(data,JSON.parse(parts[0].text),runId)
        if(JSON.stringify(value).length>48000) return fail(502,"incomplete")
        completed=true
        return ok(value)
      } catch(e) {return e instanceof Unsafe?fail(422,"unsafe"):fail(502,"invalid_output")}
    } finally {
      // Preserve the full reservation on missing usage or interrupted settlement.
      await rpc("finish_ai",{p_run:runId,p_input:inputTokens,p_output:outputTokens,p_completed:completed},
        AbortSignal.timeout(4000))
    }
  } catch {return signal.aborted?fail(504,"timeout"):fail(503,"service_unavailable")}
}
