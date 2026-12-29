import assert from "node:assert/strict"
import {normalize} from "../functions/ai-solve/schema.ts"
import {homeworkPrompt} from "../functions/ai-solve/prompt.ts"

const input={action:"homework" as const,language:"de" as const,pages:[{number:1,text:"Bestimme die Matrix."}]}
function example(formula:string){
  return normalize(input,{safe:true,language:"de",exercises:[{
    number:"3",part:"b",sourcePage:1,question:input.pages[0].text,steps:[],result:"A",formula,table:[],unit:"",uncertainty:""
  }]},"fixture")
}
Deno.test("Rectangular matrices, column vectors and subscripted values survive normalization",()=>{
  for (const formula of ["\\begin{pmatrix}-12 & 1 \\\\ 3 & 4\\end{pmatrix}","\\begin{bmatrix}1\\\\2\\\\3\\end{bmatrix}","x_{1}=2"]) {
    const doc=example(formula)
    assert.ok(doc.exercises)
    assert.equal(doc.exercises[0].finalMathLatex,formula)
  }
  for(const cells of ["1 & 2 \\\\ 3","1 &","untrusted text","1&2&3&4&5&6&7","2 \\unknown","1 2"]) {
    assert.throws(()=>example("\\begin{pmatrix}"+cells+"\\end{pmatrix}"))
  }
  assert.throws(()=>example("\\begin{matrix}1\\end{pmatrix}"))
})
Deno.test("Hints are scoped to relevant subject matter",()=>{
  const text=homeworkPrompt("de","Nenne den Begriff.")
  for(const [question,hint] of [["Berechne die Matrix.","pmatrix"],["Beweise die Aussage.","assumptions"],["Diagramm auswerten","axis labels"]]) {
    assert.ok(homeworkPrompt("de",question).includes(hint))
    assert.ok(!text.includes(hint))
  }
})
