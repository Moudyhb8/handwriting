import { reviewPayload, reviewRequest, reviewResult } from "./review.ts"
import { boundary, homeworkPrompt } from "./prompt.ts"
import { format, type Input, normalize, requestSchema, Unsafe, valid } from "./schema.ts"

const uuid=/^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i
const fail=(status:number,error:string)=>Response.json({error},{status,headers:{"Cache-Control":"no-store"}})
const ok=(body:unknown)=>Response.json(body,{headers:{"Cache-Control":"no-store"}})

async function digestFields(fields:unknown[]) {
  const digest=await crypto.subtle.digest("SHA-256",new TextEncoder().encode(JSON.stringify(fields)))
  return Array.from(new Uint8Array(digest), byte=>byte.toString(16).padStart(2,"0")).join("")
}

async function bounded(source: Request|Response, limit:number, signal:AbortSignal) {
  signal.throwIfAborted()
  if(!source.body || Number(source.headers.get("content-length"))>limit) throw Error()
  const reader=source.body.getReader()
  const stop=()=>{ void reader.cancel().catch(()=>{}) }
  signal.addEventListener("abort",stop,{once:true})
  const decoder=new TextDecoder("utf-8",{fatal:true})
  let text="", size=0
  try {
    while(true){
      const {done,value}=await reader.read()
      signal.throwIfAborted()
      if(done) break
      size+=value.length
      if(size>limit) throw Error()
      text+=decoder.decode(value,{stream:true})
    }
    return JSON.parse(text+decoder.decode())
  } finally {
    signal.removeEventListener("abort",stop)
    stop()
  }
}

function payload(data:Input) {
  const content:Record<string,string>[]=[]
  const image=(jpeg:string)=>content.push({type:"input_image",image_url:"data:image/jpeg;base64,"+jpeg,detail:"high"})
  const text=(obj:unknown)=>content.push({type:"input_text",text:JSON.stringify(obj)})
  let task:string
  if(data.action==="homework"){
    task=homeworkPrompt(data.language,data.pages.map(p=>p.text).join(" "),data.answerMode)
    for(const page of data.pages){text({page:page.number,text:page.text});if(page.image) image(page.image)}
  }else{
    task=boundary+"\n"+"Transcribe each isolated handwriting crop exactly once by id. Return one Latin word (up to 24 letters), single letter, digit, punctuation or standalone math symbol (e.g. √, π, =). Preserve case and accents. Compare recurring strokes, joined pairs and complete words across selected crops for context. Crops may be unrelated. Never infer a missing letter from another crop. Repeated labels are separate real variants. Mark unclear readings uncertain. Set usable=false and empty label on illegible, unsuitable or signature-like crops. Never infer identity, invent strokes or complete missing text."
    for(const crop of data.crops){text({crop:crop.id});image(crop.image)}
  }
  return {model:"gpt-6-luna",service_tier:"default",store:false,tools:[],instructions:task,
    input:[{role:"user",content}],text:{format:format(data)},max_output_tokens:data.action==="homework"?12000:3500}
}

export async function solveWorksheet(request:Request,origin:string,serviceKey:string,modelKey:string,send=fetch,planEnvironment="") {
  if(request.method!=="POST") return fail(405,"method")
  if(!origin || !serviceKey) return fail(503,"service_unavailable")
  const auth=request.headers.get("authorization")??""
  if(!/^Bearer [^\s]{1,8192}$/i.test(auth)) return fail(401,"unauthorized")
  if(!/^application\/json(?:;|$)/i.test(request.headers.get("content-type")??"")) return fail(415,"invalid_input")
  const signal=AbortSignal.any([request.signal,AbortSignal.timeout(85000)])
  try {
    const userResponse=await send(origin+"/auth/v1/user",{headers:{apikey:serviceKey,authorization:auth},redirect:"error",signal})
    if(!userResponse.ok) return fail(userResponse.status>=500?503:401,"auth")
    const user=await bounded(userResponse,65536,signal)
    if(typeof user?.id!=="string"||!uuid.test(user.id)||user.is_anonymous===true||
      typeof user.email_confirmed_at!=="string"||!user.email_confirmed_at.trim()) return fail(401,"unauthorized")
    const rpc=async(name:string,args:Record<string,unknown>, rpcSignal=signal)=>{
      const response=await send(origin+"/rest/v1/rpc/"+name,{method:"POST",redirect:"error",signal:rpcSignal,
        headers:{apikey:serviceKey,Authorization:"Bearer "+serviceKey,"Content-Type":"application/json"},
        body:JSON.stringify({...args,p_owner:user.id})})
      if(!response.ok) throw Error()
      return bounded(response,1024,rpcSignal)
    }
    const raw=await bounded(request,4500000,signal).catch(()=>null)
    signal.throwIfAborted()
    const parsed=requestSchema.safeParse(raw)
    const review=reviewRequest.safeParse(raw)
    if(!parsed.success && !review.success) return fail(400,"invalid_input")
    const data=review.success?review.data:parsed.data!
    const getSelection=async()=>{
      if(!review.success) throw Error()
      const {documentId,baseRevision,taskId}=review.data
      const response=await send(origin+"/rest/v1/rpc/hw_flow",{method:"POST",redirect:"error",signal,
        headers:{apikey:serviceKey,Authorization:auth,"Content-Type":"application/json"},
        body:JSON.stringify({p_action:"review",p_input:{id:documentId,baseRevision,taskId}})})
      if(response.status===409||response.status===404||response.status===403) return null
      if(!response.ok) throw Error()
      return bounded(response,16000,signal)
    }
    if(data.action==="report"){
      const saved=await rpc("flag_ai",{p_run:data.runId,p_category:data.category})
      return saved===true?ok({reported:true}):fail(403,"wrong_account")
    }
    if(parsed.success && parsed.data.action!=="report" && !valid(parsed.data)) return fail(400,"invalid_input")
    let selected:unknown=null
    if(review.success){
      if(!request.headers.has("Idempotency-Key")) return fail(400,"invalid_input")
      selected=await getSelection()
      if(!selected) return fail(409,"revision_conflict")
      try { reviewPayload(review.data,selected) } catch { return fail(400,"invalid_input") }
    }
    if(!modelKey.trim()) return fail(503,"missing_secret")
    // Omission and explicit selection of the default mode are the same request.
    const material=data.action==="homework" && data.answerMode==="working" ? {...data,answerMode:undefined} : data
    const key=request.headers.get("Idempotency-Key")?.toLowerCase()
    if(key!==undefined && (!uuid.test(key) || key[14]!=="4" || !/[89ab]/.test(key[19]))) return fail(400,"invalid_input")
    const args={p_action:review.success?"homework":data.action,p_fingerprint:await digestFields([user.id,material])}
    const requestHash=key===undefined?null:await digestFields([user.id,key])
    let runId
    if((data.action==="homework" || review.success) && planEnvironment) {
      if(!["license-test","production"].includes(planEnvironment)) return fail(503,"service_unavailable")
      runId=await rpc("reserve_homework",{p_environment:planEnvironment,p_pages:data.action==="homework"?data.pages.length:1,
        p_fingerprint:args.p_fingerprint,p_request_hash:requestHash})
    }else{
      runId=requestHash===null ? await rpc("reserve_ai",args) :
        await rpc("reserve_ai_once",{...args,p_request_hash:requestHash})
    }
    if(key!==undefined && runId==="duplicate_request") return fail(409,"duplicate_request")
    if(runId===null) return fail(429,"limit")
    if(typeof runId!=="string"||!uuid.test(runId)) return fail(503,"service_unavailable")
    let inputTokens:number|null=null, outputTokens:number|null=null, completed=false
    try {
      const response=await send("https://api.openai.com/v1/responses",{method:"POST",redirect:"error",signal,
        headers:{"Content-Type":"application/json",Authorization:"Bearer "+modelKey},body:JSON.stringify(review.success?reviewPayload(review.data,selected):payload(data as Input))})
      if(response.status===401) return fail(503,"provider_key")
      if(!response.ok) return fail(503,"provider_unavailable")
      const result=await bounded(response,900000,signal).catch(()=>null)
      signal.throwIfAborted()
      if(!result || typeof result!=="object") return fail(502,"invalid_output")
      if(Number.isInteger(result.usage?.input_tokens) && result.usage.input_tokens>0 && result.usage.input_tokens<=1050000 &&
          Number.isInteger(result.usage.output_tokens) && result.usage.output_tokens>=0 && result.usage.output_tokens<=12000){
        inputTokens=result.usage.input_tokens
        outputTokens=result.usage.output_tokens
      }
      if(result.status!=="completed"||!Array.isArray(result.output)) return fail(502,"incomplete")
      const parts=result.output.filter((o:{type:string})=>o?.type==="message").flatMap((o:{content:unknown[]})=>o.content)
      if(parts.some((p:{type:string})=>p?.type==="refusal")) return fail(422,"unsafe")
      if(parts.length!==1||parts[0]?.type!=="output_text"||typeof parts[0].text!=="string"||parts[0].text.length>64000)
        return fail(502,"invalid_output")
      try {
        const output=JSON.parse(parts[0].text)
        const value=review.success?reviewResult(review.data,output,runId):normalize(data as Input,output,runId)
        if(review.success && !(await getSelection())) return fail(409,"revision_conflict")
        if(JSON.stringify(value).length>48000) return fail(502,"incomplete")
        completed=true
        return ok(value)
      } catch(e) {return e instanceof Unsafe?fail(422,"unsafe"):fail(502,"invalid_output")}
    } finally {
      // Preserve the full reservation on missing usage or interrupted settlement.
      const deadline=AbortSignal.timeout(4000)
      const settled=await rpc("finish_ai",{p_run:runId,p_input:inputTokens,p_output:outputTokens,p_completed:completed},
        deadline).catch(()=>{throw deadline.aborted?deadline.reason:Error()})
      // The owner may have been deleted while the provider was working.
      if(settled!==true) throw Error()
    }
  } catch(e) {return signal.aborted || (e instanceof DOMException && e.name==="TimeoutError")
    ?fail(504,"timeout"):fail(503,"service_unavailable")}
}
