import { z } from "npm:zod@4.1.12"

const language = z.enum(["de","en"])
function jpeg(value: string, side: number) {
  if (value.length % 4 || !value.startsWith("/9j/") || !/^[A-Za-z0-9+/]+={0,2}$/.test(value)) return false
  let data: string
  try { data = atob(value) } catch { return false }
  if (!data.endsWith("\xff\xd9")) return false
  const word = (i:number) => (data.charCodeAt(i)<<8) + data.charCodeAt(i+1)
  for (let i=2; i+9<data.length;) {
    if (data.charCodeAt(i)!==255) return false
    const marker=data.charCodeAt(i+1), size=word(i+2)
    if (size<2 || i+2+size>data.length) return false
    if (marker===192 || marker===194) {
      const h=word(i+5), w=word(i+7)
      return h>0 && w>0 && h<=side && w<=side
    }
    i+=size+2
  }
  return false
}
const page = z.strictObject({
  number:z.number().int().min(1).max(6),
  text:z.string().max(16000),
  image:z.string().max(1200000).optional()
}).refine(p => p.image ? jpeg(p.image,1600) : !!p.text.trim())
const crop = z.strictObject({id:z.number().int().min(1).max(32),image:z.string().max(120000).refine(v=>jpeg(v,640))})
export const requestSchema = z.discriminatedUnion("action",[
  z.strictObject({action:z.literal("homework"),language,answerMode:z.enum(["result","working","detailed"]).optional(),pages:z.array(page).min(1).max(6)}),
  z.strictObject({action:z.literal("handwriting"),language,crops:z.array(crop).min(1).max(32)}),
  z.strictObject({action:z.literal("report"),runId:z.uuid(),category:z.enum(["harm","offensive","privacy","misleading","other"])})
])
export type Input = Exclude<z.infer<typeof requestSchema>,{action:"report"}>
export function valid(input:Input) {
  if(input.action==="handwriting") return new Set(input.crops.map(c=>c.id)).size===input.crops.length
  return input.pages.every((p,i)=>i===0 || p.number>input.pages[i-1].number) &&
    input.pages.reduce((n,p)=>n+p.text.length,0)<=32000
}

// Only the structural schema goes to the model. Enforce sizes and cross-field rules again locally.
const str=z.string()
const step=z.strictObject({explanation:str,mathLatex:str})
export const homework=z.strictObject({safe:z.boolean(),language,exercises:z.array(z.strictObject({
  sourcePage:z.int(),number:str,part:str,question:str,steps:z.array(step),
  result:str,unit:str,formula:str,uncertainty:str,table:z.array(z.array(str))
}))})
export const handwriting=z.strictObject({safe:z.boolean(),labels:z.array(z.strictObject({
  id:z.int(),label:str,uncertain:z.boolean(),usable:z.boolean()
}))})
export function format(input:Input) {
  const schema=z.toJSONSchema(input.action==="homework"?homework:handwriting)
  Reflect.deleteProperty(schema,"$schema")
  return {type:"json_schema",name:input.action,strict:true,schema}
}
export class Unsafe extends Error {}
function clean(s:string, max:number, required=false) {
  if(s.length>max || (required&&!s.trim()) || /[\u0000-\u001f\u007f\u2028-\u202e\u2066-\u2069]|\\[\[\]]/.test(s)) throw Error()
  return s.trim()
}
function math(s:string) {
  const v=clean(s,116)
  if (v.startsWith("\\begin{")) {
    const matrix=/^\\begin\{(p?matrix|bmatrix)\}(.+)\\end\{\1\}$/.exec(v)
    if (!matrix) throw Error()
    const rows=matrix[2].split("\\\\").map(row=>row.split("&"))
    if (rows.length>6 || rows[0].length>6 || rows.some(row=>row.length!==rows[0].length ||
        row.some(cell=>!/^[-+]?(?:[A-Za-z]|\d+(?:[.,]\d+)?)$/.test(cell.trim())))) throw Error()
    return v
  }
  if(v && !/^[0-9a-zA-Z_()+\-*/=^.,{}\s\\:×÷√²³%−≤≥<>·]+$/.test(v)) throw Error()
  const closing:Record<string,string>={"{":"}","(":")"}
  const stack:string[]=[]
  for(const c of v){
    if(c in closing) stack.push(closing[c])
    else if((c==="}" || c===")") && stack.pop()!==c) throw Error()
  }
  if(stack.length || /[=+÷×^]$/.test(v)) throw Error()
  return v || null
}
export function normalize(input:Input,raw:unknown,runId:string) {
  if(input.action==="handwriting"){
    const out=handwriting.parse(raw)
    if(!out.safe) throw new Unsafe()
    const ids=new Set(input.crops.map(c=>c.id))
    for(const c of out.labels){
      const mathSymbol=c.label.length===1 && "()[]+-=×÷/√²³π±·{}<>≤≥≠≈∞∑∫∆^∂θ°αβγ%".includes(c.label)
      if(!ids.delete(c.id) || (!mathSymbol && !/^(?:[A-Za-zÀ-ÖØ-öø-ɏ]{1,24}|[0-9:.,?!„“”])?$/.test(c.label))) throw Error()
      if(!c.label) {c.usable=false;c.uncertain=true}
    }
    if(ids.size) throw Error()
    return {runId,labels:out.labels}
  }
  const doc=homework.parse(raw)
  if(!doc.safe) throw new Unsafe()
  if(!doc.exercises.length || doc.exercises.length>60) throw Error()
  let prev=0
  const seen=new Set<string>()
  const exercises=doc.exercises.map(ex=>{
    if(!input.pages.some(p=>p.number===ex.sourcePage) || ex.sourcePage<prev) throw Error()
    prev=ex.sourcePage
    const exerciseId=clean(ex.number,16,true)+clean(ex.part,8)
    const key=prev+"-"+exerciseId
    if(seen.has(key)||ex.steps.length>12||ex.table.length>20) throw Error()
    seen.add(key)
    const table=ex.table.map(row=>{
      if(!row.length||row.length>10||row.length!==ex.table[0].length) throw Error()
      return row.map(value=>clean(value,32,true))
    })
    const steps=ex.steps.map((s,i)=>{
      const formula=math(s.mathLatex)
      // Preserve source code indentation and multiline paragraphs. Never execute them.
      if(s.explanation.length>400 || /[\u0000-\u0008\u000b-\u001f\u007f\u2028-\u202e\u2066-\u2069]/.test(s.explanation)) throw Error()
      const explanation=s.explanation.trimEnd() || formula
      if(!explanation) throw Error()
      return {stepNumber:i+1,explanation,mathLatex:formula}
    })
    const result=clean(ex.result,500), unit=clean(ex.unit,32), uncertainty=clean(ex.uncertainty,240)
    if(!result && (!uncertainty||unit||table.length||ex.formula)) throw Error()
    if(result && uncertainty) throw Error()
    if(!steps.length){
      steps.push({stepNumber:1,explanation:result || uncertainty,mathLatex:null})
    }
    return {exerciseId,sourcePage:prev,recognizedQuestion:clean(ex.question,500,true),steps,
      finalResult:unit && !result.endsWith(" "+unit) ? result+" "+unit : result,finalMathLatex:unit?null:math(ex.formula),
      uncertainty:uncertainty||null,table}
  })
  return {documentId:runId,cloudRunId:runId,detectedLanguage:doc.language,subject:"general",exercises}
}
