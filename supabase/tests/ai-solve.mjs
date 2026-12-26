import assert from "node:assert/strict"
import { solveWorksheet } from "../functions/ai-solve/handler.ts"

const me = "00000000-0000-4000-8000-000000000001"
const answer = {
  schemaVersion: 1,
  documentId: "doc-1",
  detectedLanguage: "de",
  subject: "history",
  exercises: [{
    exerciseId: "1",
    recognizedQuestion: "Wann begann der Erste Weltkrieg?",
    steps: [{stepNumber: 1, explanation: "Der Krieg begann 1914."}],
    finalResult: "1914",
    sourcePage: 1,
  }],
  warnings: [],
}

for (const state of ["method", "missing", "empty", "ok", "upstream"]) {
  const calls = []
  const req = new Request("https://example.invalid", {
    method: state === "method" ? "GET" : "POST",
    headers: state === "missing" ? {} : {Authorization: "Bearer user-token", "Content-Type": "application/json"},
    body: state === "method" || state === "missing" ? undefined : JSON.stringify({
      documentText: state === "empty" ? "x" : "1) Wann begann der Erste Weltkrieg?",
      languageHint: "de",
    }),
  })
  const response = await solveWorksheet(req, "https://local.invalid", "server-test", "model-test", "gpt-4o-mini", async (url, opts) => {
    calls.push(String(url))
    if (String(url).includes("/auth/v1/user")) return Response.json({id: me})
    if (state === "upstream") return new Response("no", {status: 500})
    return Response.json({choices: [{message: {content: JSON.stringify(answer)}}]})
  })
  if (state === "ok") {
    assert.equal(response.status, 200)
    assert.equal((await response.json()).exercises[0].finalResult, "1914")
    assert.equal(calls.length, 2)
  } else {
    assert.notEqual(response.status, 200)
  }
}
console.log("ai-solve scenarios passed")
