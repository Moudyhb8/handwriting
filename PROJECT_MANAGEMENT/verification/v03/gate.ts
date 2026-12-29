// Copied alongside a pinned, short-lived test endpoint. Never imported by the production handler.
import { solveWorksheet } from "../../../supabase/functions/ai-solve/handler.ts"
import { requestSchema } from "../../../supabase/functions/ai-solve/schema.ts"

export type Window = { start:number, owner:string, body:string }
export const origin = "https://rxdujzuesgdrbpaaztwu.supabase.co"
const limitBytes = 200000
const encoder = new TextEncoder()
export async function hash(bytes:Uint8Array) {
  const digest = new Uint8Array(await crypto.subtle.digest("SHA-256",new Uint8Array(bytes)))
  return Array.from(digest,byte=>byte.toString(16).padStart(2,"0")).join("")
}

function reject(status:number,error:string) {
  return Response.json({error},{status,headers:{"Cache-Control":"no-store"}})
}

// A single fixed request fits the server's 10 minute locked duplicate window.
// No varying idempotency key and no client-controlled upstream URLs.
export async function gated(request:Request, scope:Window, service:string, key:string,
    send:typeof fetch=fetch, now:()=>number=Date.now) {
  const open = ()=>Number.isSafeInteger(scope.start) && now() >= scope.start && now()-scope.start < 300000
  const stage=request.headers.get("x-v3-stage")
  if (!open() || !service || !key || request.method!=="POST" ||
      !["check","run"].includes(stage??"") || request.headers.has("idempotency-key"))
    return reject(403,"closed")
  const auth=request.headers.get("authorization")??""
  if(!/^Bearer [^\s]{1,8192}$/i.test(auth)) return reject(401,"unauthorized")
  try {
    let count=0
    const stream=request.body?.pipeThrough(new TransformStream<Uint8Array,Uint8Array>({
      transform(chunk,controller) {
        count+=chunk.length
        if(count>limitBytes) throw Error()
        controller.enqueue(chunk)
      }
    }))
    if(!stream) return reject(400,"invalid_input")
    const body=new Uint8Array(await new Response(stream).arrayBuffer())
    if(await hash(body)!==scope.body) return reject(403,"wrong_input")
    const input=requestSchema.parse(JSON.parse(new TextDecoder("utf-8",{fatal:true}).decode(body)))
    if(input.action!=="homework" || input.language!=="de" || input.pages.length!==1 ||
       input.pages[0].number!==1 || input.pages[0].text.length>4000) return reject(400,"invalid_input")
    const user=await send(origin+"/auth/v1/user",{headers:{apikey:service,authorization:auth},
      signal:AbortSignal.timeout(10000),redirect:"error"})
    if(!user.ok) return reject(401,"unauthorized")
    const identity=await user.json()
    if(!identity?.email_confirmed_at || identity.is_anonymous===true ||
       typeof identity.id!=="string" || await hash(encoder.encode(identity.id))!==scope.owner)
      return reject(403,"wrong_account")
    if(stage==="check") return reject(418,"test_ready")
    let reserved=false, invoked=false
    const usage=new Headers()
    const forward:typeof fetch=async (url,options)=>{
      if(url===origin+"/auth/v1/user") return Response.json(identity)
      if(url===origin+"/rest/v1/rpc/finish_ai" && reserved) return send(url,options)
      if(!open()) throw Error()
      if(url===origin+"/rest/v1/rpc/reserve_ai" && !reserved) {
        const response=await send(url,options)
        reserved=response.ok
        return response
      }
      if(!reserved || invoked || url!=="https://api.openai.com/v1/responses" ||
         typeof options?.body!=="string" || encoder.encode(options.body).length>220000) throw Error()
      const payload=JSON.parse(options.body)
      if(payload.model!=="gpt-6-luna" || payload.service_tier!=="default" || payload.tools.length ||
         payload.store!==false || payload.max_output_tokens!==12000) throw Error()
      invoked=true
      const result=await send(url,options)
      if(result.ok) {
        const copy=await result.clone().json().catch(()=>null)
        const tokens=copy?.usage
        for(const [name,value] of Object.entries({input:tokens?.input_tokens,output:tokens?.output_tokens,
            cached:tokens?.input_tokens_details?.cached_tokens})) {
          if(typeof value==="number" && Number.isSafeInteger(value) && value>=0) usage.set("X-Test-"+name,String(value))
        }
      }
      return result
    }
    const clean=new Request(origin+"/functions/v1/ai-solve-v3-test",{method:"POST",
      headers:{authorization:auth,"Content-Type":"application/json"},body,signal:request.signal})
    const response=await solveWorksheet(clean,origin,service,key,forward)
    usage.forEach((v,k)=>response.headers.set(k,v))
    return response
  } catch { return reject(400,"invalid_input") }
}
