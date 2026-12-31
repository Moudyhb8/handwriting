// No network permission. All responses, even the delayed streams, are synthetic.
import assert from "node:assert/strict"
import {solveWorksheet} from "../../../supabase/functions/ai-solve/handler.ts"

const host = "https://local.invalid"
const user = "00000000-0000-4000-8000-000000000001"
const run = "00000000-0000-4000-8000-000000000002"
type Lang = "de" | "en"

function exercise(language:Lang, i:number) {
  const x = 2 + i
  const y = 3 + (i % 7)
  const [lhs, value, unit] = [
    [x+" + "+y, x+y, ""],
    [x+" - "+y, x-y, ""],
    [x+" · "+y, x*y, ""],
    [x*y+" / "+y, x, ""],
    [x*y+" m / "+y+" s", x, "m/s"],
  ][i%5]
  const question = (language==="de" ? "Berechne " : "Calculate ")+lhs+"."
  return {sourcePage:1,number:String(i+1),part:"a",question,
    steps:[{explanation:String(lhs), mathLatex:""}],result:String(value),unit,formula:"",uncertainty:"",table:[]}
}

function slow(value:unknown, fail:boolean) {
  const bytes = new TextEncoder().encode(JSON.stringify(value))
  let offset = 0
  return new Response(new ReadableStream({
    async pull(controller) {
      await new Promise(resolve=>setTimeout(resolve,12))
      if (fail && offset > 120) {
        controller.error(new Error("synthetic disconnect"))
        return
      }
      controller.enqueue(bytes.slice(offset,offset+31))
      offset+=31
      if (offset >= bytes.byteLength) controller.close()
    },
  }))
}

async function submit(language:Lang, i:number, behaviour:"normal"|"paced"|"break"|"wrong") {
  const ex=exercise(language,i)
  let calls=0,settlements=0,completed:unknown
  const send:typeof fetch = async(url,init)=>{
    switch (String(url).split("/").at(-1)) {
      case "user": return Response.json({id:user,email_confirmed_at:"ok"})
      case "reserve_ai": return Response.json(run)
      case "responses": {
        calls++
        const output={safe:true,language,exercises:[behaviour==="wrong" ? {...ex,result:"9999"} : ex]}
        const envelope={status:"completed",usage:{input_tokens:10,output_tokens:8},output:[
          {type:"message",content:[{type:"output_text",text:JSON.stringify(output)}]},
        ]}
        return behaviour==="paced"||behaviour==="break" ? slow(envelope,behaviour==="break") : Response.json(envelope)
      }
      case "finish_ai":
        settlements++
        completed=JSON.parse(String(init?.body)).p_completed
        return Response.json(true)
      default: throw Error("Unexpected route")
    }
  }
  const req=new Request(host,{method:"POST",headers:{authorization:"Bearer synthetic","content-type":"application/json"},
    body:JSON.stringify({action:"homework",language,pages:[{number:1,text:ex.number+"a) "+ex.question}]})})
  const response=await solveWorksheet(req,host,"fixture","fixture",send)
  assert.equal(response.headers.get("cache-control"),"no-store")
  assert.equal(calls,1)
  assert.equal(settlements,1)
  assert.equal(completed,behaviour!=="break")
  const data=await response.json()
  if (behaviour==="break") {
    assert.equal(response.status,502)
    assert.deepEqual(data,{error:"invalid_output"})
    return
  }
  assert.equal(response.status,200)
  assert.equal(data.detectedLanguage,language)
  assert.equal(data.exercises.length,1)
  const item=data.exercises[0]
  assert.equal(item.sourcePage,1)
  assert.equal(item.exerciseId,ex.number+"a")
  assert.equal(item.recognizedQuestion,ex.question)
  if (behaviour==="wrong") {
    // Characterize the limit: this guard checks structure. Arithmetic must be checked on the device.
    assert.equal(item.finalResult,"9999")
    assert.notEqual(item.finalResult,ex.result)
    assert.equal(item.verification,undefined)
    return
  }
  assert.equal(item.finalResult,ex.result+(ex.unit ? " "+ex.unit : ""))
  assert.equal(item.steps[0].explanation,ex.steps[0].explanation)
}

for (const language of ["de","en"] as const) {
  for (let n=0;n<50;n++) Deno.test(language+" synthetic handler "+(n+1),()=>submit(language,n,"normal"))
  Deno.test(language+" successful paced offline byte stream",()=>submit(language,2,"paced"))
  Deno.test(language+" paced stream interrupted once",()=>submit(language,2,"break"))
  Deno.test(language+" a wrong but well-formed answer is not mathematically verified by the server",
    ()=>submit(language,0,"wrong"))
}
