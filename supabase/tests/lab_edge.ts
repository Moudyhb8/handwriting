import { accountFile } from "../functions/account-file/handler.ts"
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
  if (input.text.format.name === "exercise_review") {
    const selection = JSON.parse(input.input)
    if (selection.taskId !== "1/b" || selection.question !== "12 km in 24 Minuten") throw Error("Unexpected exercise")
    const ask = input.instructions.includes("Explain only")
    const en = input.instructions.includes("Respond in en.")
    const reply = {taskId:selection.taskId,kind:ask?"explanation":"proposal",
      reason:ask?(en?"24 divided by 60 equals 0.4 hours.":"24 geteilt durch 60 sind 0,4 Stunden."):(en?"Unit rate":"Dreisatz"),
      steps:ask?[]:[en?"24 min covers 12 km":"24 min entsprechen 12 km",en?"1 min covers 0.5 km":"1 min entspricht 0,5 km",en?"60 min covers 30 km":"60 min entsprechen 30 km"],
      answer:ask?"":"30 km/h"}
    return Response.json({status:"completed",usage:{input_tokens:100,output_tokens:50},
      output:[{type:"message",content:[{type:"output_text",text:JSON.stringify(reply)}]}]})
  }
  const en = String(input.instructions).includes("Fallback language: en")
  const fields = input.input[0].content.filter((v: {type:string}) => v.type === "input_text")
    .map((v: {text:string}) => JSON.parse(v.text))
  const school = Deno.args.includes("--school") && fields.length===1 && fields[0].page===1
  const data = input.text.format.name === "handwriting"
    ? {safe:true, labels:fields.map((f:{crop:number}) => ({id:f.crop,label:"",uncertain:true,usable:false}))}
    : school ? {safe:true,language:en?"en":"de",exercises:[
      {sourcePage:1,number:"a",part:"",question:"Ankunft",steps:[{explanation:"12 + 6 + 24 + 8 = 50 min",mathLatex:""}],
        result:"08:28",unit:"",formula:"",uncertainty:"",table:[["07:38","07:50"],["07:50","07:56"],["07:56","08:20"],["08:20","08:28"]]},
      {sourcePage:1,number:"b",part:"",question:"12 km in 24 Minuten",
        steps:[{explanation:"24 min = 0,4 h",mathLatex:""},{explanation:"v = 12 km / 0,4 h = 30 km/h",mathLatex:""}],
        result:"30 km/h",unit:"",formula:"v = s / t",uncertainty:"",table:[]},
      {sourcePage:1,number:"c",part:"",question:"9 Minuten",steps:[{explanation:"08:28 + 9 min = 08:37",mathLatex:""}],
        result:"08:37",unit:"",formula:"",uncertainty:"",table:[]}
    ]} : {safe:true,language:en?"en":"de",exercises:[{
      sourcePage:fields[0].page,number:"1",part:"",question:en?"Local test":"Lokaler Test",
      steps:[],result:en?"Simulated response":"Simulierte Antwort",unit:"",formula:"",uncertainty:"",table:[]
    }]}
  return Response.json({status:"completed",usage:{input_tokens:100,output_tokens:20},
    output:[{type:"message",content:[{type:"output_text",text:JSON.stringify(data)}]}]})
}
Deno.serve({hostname:"127.0.0.1",port:56331}, request => {
  switch(new URL(request.url).pathname) {
    case "/functions/v1/account-file": return accountFile(request,api,key,local)
    case "/functions/v1/delete-account": return removeAccount(request,api,key,local)
    case "/functions/v1/ai-solve": return solveWorksheet(request,api,key,"local-simulation",local,"license-test")
    default: return new Response(null,{status:404})
  }
})
