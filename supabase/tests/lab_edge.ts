import { solveWorksheet } from "../functions/ai-solve/handler.ts"
import { removeAccount } from "../functions/delete-account/handler.ts"

const api = "http://127.0.0.1:56321"
const key = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? ""
if (!key) throw Error("No local key")
const local: typeof fetch = async (target, options) => {
  const url = String(target)
  if (url.startsWith(api+"/")) return await fetch(target, options)
  if (url !== "https://api.openai.com/v1/responses") throw Error("Not a local endpoint")
  // The Deno runtime has no outbound network permission, even if this stub changes.
  const input = JSON.parse(String(options?.body))
  const en = String(input.instructions).includes("Fallback language: en")
  const fields = input.input[0].content.filter((v: {type:string}) => v.type === "input_text")
    .map((v: {text:string}) => JSON.parse(v.text))
  const data = input.text.format.name === "handwriting"
    ? {safe:true, labels:fields.map((f:{crop:number}) => ({id:f.crop,label:"",uncertain:true,usable:false}))}
    : {safe:true,language:en?"en":"de",exercises:[{
      sourcePage:fields[0].page,number:"1",part:"",question:en?"Local test":"Lokaler Test",
      steps:[],result:en?"Simulated response":"Simulierte Antwort",unit:"",formula:"",uncertainty:"",table:[]
    }]}
  return Response.json({status:"completed",usage:{input_tokens:100,output_tokens:20},
    output:[{type:"message",content:[{type:"output_text",text:JSON.stringify(data)}]}]})
}
Deno.serve({hostname:"127.0.0.1",port:56331}, request => {
  switch(new URL(request.url).pathname) {
    case "/functions/v1/delete-account": return removeAccount(request,api,key,local)
    case "/functions/v1/ai-solve": return solveWorksheet(request,api,key,"local-simulation",local,"license-test")
    default: return new Response(null,{status:404})
  }
})
