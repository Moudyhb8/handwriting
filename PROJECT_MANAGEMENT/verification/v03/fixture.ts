// Test-only adapter. No network transport, real credentials or paid mode exists here.
import { solveWorksheet } from "../../../supabase/functions/ai-solve/handler.ts"
import { homeworkPrompt } from "../../../supabase/functions/ai-solve/prompt.ts"
import assert from "node:assert/strict"

const fixture = await new Response(Deno.stdin.readable).json()
const page = fixture.page
const offline = "https://offline.invalid"
const owner = "20000000-0000-4000-8000-000000000001"
const run = "20000000-0000-4000-8000-000000000002"
const requestId = "20000000-0000-4000-8000-000000000003"

function exercise(part: string, steps: string[], result: string, table: string[][] = []) {
  return {
    sourcePage: 1,
    number: "?",
    part,
    question: "Lokaler Prüffall",
    steps: steps.map((explanation) => ({ explanation, mathLatex: "" })),
    result,
    unit: "",
    uncertainty: "",
    formula: "",
    table,
  }
}
const example = {
  language: "de",
  safe: true,
  exercises: [
    exercise("a", ["12 + 6 + 24 + 8 = 50 min"], "08:28 Uhr", [
      ["Abschnitt", "Beginn", "Dauer", "Ende"],
      ["Fußweg", "07:38", "12 min", "07:50"],
      ["Wartezeit", "07:50", "6 min", "07:56"],
      ["Bus", "07:56", "24 min", "08:20"],
      ["Fußweg", "08:20", "8 min", "08:28"],
    ]),
    exercise("b", ["24 min = 0,4 h", "12 km : 0,4 h"], "30 km/h"),
    exercise("c", ["08:28 Uhr + 9 min = 08:37 Uhr"], "Die Ankunft um 08:37 Uhr ist 2 Minuten zu spät."),
  ],
}
let reserved = false, calls = 0, settlements = 0
let digest = ""
const fake: typeof fetch = async (target, options) => {
  const url = String(target)
  if (url === offline + "/auth/v1/user") return Response.json({ id: owner, email_confirmed_at: "fixture" })
  const raw = String(options?.body)
  const data = JSON.parse(raw)
  if (url === offline + "/rest/v1/rpc/reserve_ai_once") {
    assert.equal(data.p_owner, owner)
    assert.equal(data.p_action, "homework")
    assert.match(data.p_fingerprint, /^[0-9a-f]{64}$/)
    if (reserved) return Response.json("duplicate_request")
    reserved = true
    return Response.json(run)
  }
  if (url === offline + "/rest/v1/rpc/finish_ai") {
    assert.equal(data.p_run, run)
    assert.equal(data.p_owner, owner)
    assert.equal(data.p_completed, true)
    assert.equal(data.p_input, null)
    assert.equal(data.p_output, null)
    settlements++
    return Response.json(true)
  }
  assert.equal(url, "https://api.openai.com/v1/responses")
  assert.equal(reserved, true)
  assert.equal(calls, 0)
  assert.equal(data.model, "gpt-6-luna")
  assert.equal(data.service_tier, "default")
  assert.equal(data.max_output_tokens, 12000)
  assert.equal(data.store, false)
  assert.deepEqual(data.tools, [])
  assert.equal(data.instructions, homeworkPrompt("de", page.text, "working"))
  assert.deepEqual(data.input, [{
    role: "user",
    content: [
      { type: "input_text", text: JSON.stringify({ page: 1, text: page.text }) },
      { type: "input_image", image_url: "data:image/jpeg;base64," + page.image, detail: "high" },
    ],
  }])
  digest = Array.from(
    new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(raw))),
    (n) => n.toString(16).padStart(2, "0"),
  ).join("")
  calls++
  // No synthetic token counts. The server must treat usage as unknown.
  return Response.json({
    status: "completed",
    output: [
      { type: "message", content: [{ type: "output_text", text: JSON.stringify(example) }] },
    ],
  })
}
function attempt() {
  const request = new Request(offline, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "Authorization": "Bearer fixture",
      "Idempotency-Key": requestId,
    },
    body: JSON.stringify({ action: "homework", language: "de", pages: [page] }),
  })
  return solveWorksheet(request, offline, "fixture", "fixture", fake)
}
const first = await attempt()
assert.equal(first.status, 200)
const repeated = await attempt()
assert.equal(repeated.status, 409)
assert.equal(calls, 1)
assert.equal(settlements, 1)
console.log(
  JSON.stringify({
    offline: true,
    request_sha256: digest,
    mock_calls: calls,
    duplicate_status: repeated.status,
    solution: await first.json(),
  }),
)
