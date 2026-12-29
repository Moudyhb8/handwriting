import assert from "node:assert/strict"
import {normalize, type Input} from "../functions/ai-solve/schema.ts"

Deno.test("handwriting crops retain single math symbols and reject entire expressions", () => {
  const request: Input = {action:"handwriting", language:"de", crops:[{id:1,image:""}]}
  const result = (label:string) => normalize(request, {
    safe:true, labels:[{id:1,label,usable:true,uncertain:false}]
  }, "test")
  for (const label of ["√","π","=","(","×","÷","∞","α","²"]) {
    assert.deepEqual(result(label), {runId:"test",labels:[{id:1,label,usable:true,uncertain:false}]})
  }
  for (const label of ["2=2","√4","a+b","αβ"]) assert.throws(() => result(label))
})
