// Offline only. Every endpoint is handled by the injected transport, including Auth and RPCs.
import assert from "node:assert/strict"
import { solveWorksheet } from "../functions/ai-solve/handler.ts"

const local = "https://worksheet.invalid"
const owner = "00000000-0000-4000-8000-000000000001"
const runId = "00000000-0000-4000-8000-000000000002"
const sample = { action: "homework", language: "de", pages: [{ number: 1, text: "1. Berechne 1 + 1." }] }
const question = {
  sourcePage: 1,
  number: "1",
  part: "",
  question: "1 + 1",
  steps: [],
  result: "2",
  unit: "",
  formula: "",
  uncertainty: "",
  table: [],
}
const answer = { safe: true, language: "de", exercises: [question] }
// A locally generated 2x2 white JPEG, not a writing sample.
const crop = {
  id: 1,
  image:
    "/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAgGBgcGBQgHBwcJCQgKDBQNDAsLDBkSEw8UHRofHh0aHBwgJC4nICIsIxwcKDcpLDAxNDQ0Hyc5PTgyPC4zNDL/wAALCAACAAIBAREA/8QAFAABAAAAAAAAAAAAAAAAAAAAB//EABQQAQAAAAAAAAAAAAAAAAAAAAD/2gAIAQEAAD8Af3//2Q==",
}
const writing = { action: "handwriting", language: "en", crops: [crop] }
const label = { id: 1, label: "a", usable: true, uncertain: false }
const report = { action: "report", runId, category: "privacy" }
const content = (text: string) => ({ type: "output_text", text })
const envelope = (...parts: unknown[]) => ({
  status: "completed",
  output: [{ type: "message", content: parts }],
})
const model = (object: unknown) => envelope(content(JSON.stringify(object)))
const success = model(answer)

type Plan = {
  auth?: string
  type?: string
  method?: string
  input?: unknown
  bytes?: Uint8Array<ArrayBuffer>
  serviceKey?: string
  modelKey?: string
  user?: () => Response
  reserve?: () => Response
  simulate?: (ctrl: AbortController) => Response
  response?: unknown
  settle?: () => Response
  flag?: () => Response
  usage?: [number, number]
  accepted?: boolean
}
const denied = (name: string, plan: Plan, status: number, error: string, route = "user") => {
  Deno.test(name, async () => {
    const control = new AbortController()
    const headers = {
      authorization: plan.auth ?? "Bearer offline-test",
      "content-type": plan.type ?? "application/json",
    }
    const request = new Request(local, {
      method: plan.method ?? "POST",
      headers,
      signal: control.signal,
      body: plan.method === "GET" ? undefined : (plan.bytes ?? JSON.stringify(plan.input ?? sample)),
    })
    const trace: string[] = []
    const settlements: unknown[] = []
    const rpcOwners: unknown[] = []
    const transport: typeof fetch = async (url, options) => {
      const endpoint = String(url).split("/").at(-1)!
      trace.push(endpoint)
      if (endpoint === "user") {
        return plan.user?.() ?? Response.json({ id: owner, email_confirmed_at: "2026-01-01" })
      }
      if (endpoint === "responses") {
        return plan.simulate?.(control) ?? Response.json(plan.response ?? success)
      }
      const args = JSON.parse(String(options?.body))
      rpcOwners.push(args.p_owner)
      if (endpoint === "flag_ai") return plan.flag?.() ?? Response.json(true)
      if (endpoint === "reserve_ai") return plan.reserve?.() ?? Response.json(runId)
      if (endpoint === "finish_ai") {
        settlements.push(args)
        return plan.settle?.() ?? Response.json(true)
      }
      throw Error("Unexpected route")
    }
    const result = await solveWorksheet(
      request,
      local,
      plan.serviceKey ?? "test",
      plan.modelKey ?? "test",
      transport,
    )
    assert.equal(result.status, status)
    assert.equal(result.headers.get("cache-control"), "no-store")
    assert.deepEqual(await result.json(), { error })
    assert.equal(trace.join(" "), route)
    assert.ok(rpcOwners.every((id) => id === owner))
    assert.deepEqual(
      settlements,
      route.includes("finish_ai")
        ? [{
          p_owner: owner,
          p_run: runId,
          p_input: plan.usage?.[0] ?? null,
          p_output: plan.usage?.[1] ?? null,
          p_completed: plan.accepted ?? false,
        }]
        : [],
    )
  })
}
const bad = (name: string, input: unknown) => denied(name, { input }, 400, "invalid_input")
const flow = "user reserve_ai responses finish_ai"
const invalid = (name: string, object: unknown, input: unknown = sample) =>
  denied(name, { input, response: model(object) }, 502, "invalid_output", flow)
const badExercise = (name: string, change: Record<string, unknown>) =>
  invalid(name, { ...answer, exercises: [{ ...question, ...change }] })

// Request envelope and authorisation
denied("01 GET is rejected before identity lookup", { method: "GET" }, 405, "method", "")
denied("02 missing server configuration", { serviceKey: "" }, 503, "service_unavailable", "")
denied(
  "03 token exceeds the header budget",
  { auth: "Bearer " + "x".repeat(8193) },
  401,
  "unauthorized",
  "",
)
denied("04 plain text masquerading as JSON", { type: "text/plain" }, 415, "invalid_input", "")
denied(
  "05 offline at identity lookup",
  {
    user: () => {
      throw new TypeError("disconnected")
    },
  },
  503,
  "service_unavailable",
)
denied("06 expired session from Auth", { user: () => new Response(null, { status: 401 }) }, 401, "auth")
denied(
  "07 Auth outage is not an expired session",
  { user: () => new Response(null, { status: 502 }) },
  503,
  "auth",
)
denied(
  "08 oversized Auth response",
  { user: () => Response.json({ id: owner, email_confirmed_at: "yes", padding: "x".repeat(65536) }) },
  503,
  "service_unavailable",
)
denied(
  "09 blank confirmation timestamp",
  { user: () => Response.json({ id: owner, email_confirmed_at: "   " }) },
  401,
  "unauthorized",
)
denied(
  "10 invalid UTF-8 in otherwise valid JSON",
  {
    bytes: new Uint8Array([
      ...new TextEncoder().encode('{"action":"homework","language":"de","pages":[{"number":1,"text":"'),
      0xff,
      ...new TextEncoder().encode('"}]}'),
    ]),
  },
  400,
  "invalid_input",
)

// Selection, image, report and quota boundaries
bad("11 unsupported requested language", { ...sample, language: "es" })
bad("12 pages reordered after selection", {
  ...sample,
  pages: [{ number: 2, text: "second" }, ...sample.pages],
})
bad("13 white space without a page image", { ...sample, pages: [{ number: 1, text: " \t" }] })
bad("14 crop ID appears twice", { ...writing, crops: [crop, crop] })
bad("15 invalid crop ID outside selection", { ...writing, crops: [{ ...crop, id: 33 }] })
bad("16 crop JPEG truncated at the end", {
  ...writing,
  crops: [{ ...crop, image: crop.image.slice(0, -4) }],
})
bad("17 unexpected attachment on report", { ...report, attachment: "private" })
bad("18 category outside report vocabulary", { ...report, category: "free text" })
denied(
  "19 wrong owner cannot report",
  { input: report, flag: () => Response.json(false) },
  403,
  "wrong_account",
  "user flag_ai",
)
denied(
  "20 report storage failure",
  { input: report, flag: () => new Response(null, { status: 503 }) },
  503,
  "service_unavailable",
  "user flag_ai",
)
denied("21 whitespace model configuration", { modelKey: " " }, 503, "missing_secret")
denied("22 reservation denied", { reserve: () => Response.json(null) }, 429, "limit", "user reserve_ai")
denied(
  "23 malformed reservation ID",
  { reserve: () => Response.json([runId]) },
  503,
  "service_unavailable",
  "user reserve_ai",
)
denied(
  "24 quota service response exceeds its own bound",
  { reserve: () => Response.json("x".repeat(1025)) },
  503,
  "service_unavailable",
  "user reserve_ai",
)

// Transport, billing and envelope faults. Failures after a reservation still trigger exactly one settlement.
denied(
  "25 upstream key rejected",
  { simulate: () => new Response(null, { status: 401 }) },
  503,
  "provider_key",
  flow,
)
denied(
  "26 provider reports insufficient quota",
  { simulate: () => Response.json({ error: { code: "insufficient_quota" } }, { status: 429 }) },
  503,
  "provider_unavailable",
  flow,
)
denied(
  "27 provider connection lost after reservation",
  {
    simulate: () => {
      throw new TypeError("connection reset")
    },
  },
  503,
  "service_unavailable",
  flow,
)
denied(
  "28 timeout signal while waiting for provider",
  {
    simulate: (ctrl) => {
      ctrl.abort(new DOMException("Deadline", "TimeoutError"))
      throw ctrl.signal.reason
    },
  },
  504,
  "timeout",
  flow,
)
denied(
  "29 cancelled while provider stream is incomplete",
  {
    simulate: (ctrl) =>
      new Response(
        new ReadableStream({
          start(c) {
            c.enqueue(new TextEncoder().encode('{"status":'))
          },
          pull() {
            ctrl.abort()
          },
        }),
      ),
  },
  504,
  "timeout",
  flow,
)
denied(
  "30 invalid provider JSON",
  { simulate: () => new Response('{"output":') },
  502,
  "invalid_output",
  flow,
)
denied(
  "31 oversized provider bytes without declared length",
  { simulate: () => new Response(new Uint8Array(900001)) },
  502,
  "invalid_output",
  flow,
)
denied(
  "32 incomplete response retains valid metering",
  {
    response: { status: "incomplete", usage: { input_tokens: 240, output_tokens: 12 } },
    usage: [240, 12],
  },
  502,
  "incomplete",
  flow,
)
denied(
  "33 unsafe usage values cannot release budget",
  { response: { status: "failed", usage: { input_tokens: 1, output_tokens: 12001 } } },
  502,
  "incomplete",
  flow,
)
denied(
  "34 multiple output parts",
  { response: envelope(content("{}"), content("{}")) },
  502,
  "invalid_output",
  flow,
)
denied(
  "35 refusal takes precedence over answer",
  { response: envelope(content(JSON.stringify(answer)), { type: "refusal" }) },
  422,
  "unsafe",
  flow,
)
denied(
  "36 truncated structured output",
  { response: envelope(content('{"exercises":[')) },
  502,
  "invalid_output",
  flow,
)
denied(
  "37 accounting unavailable after valid answer",
  { settle: () => new Response(null, { status: 500 }), accepted: true },
  503,
  "service_unavailable",
  flow,
)

// Content semantics and attribution
invalid("38 unknown model language", { ...answer, language: "fr" })
denied("39 rejected content", { response: model({ ...answer, safe: false }) }, 422, "unsafe", flow)
invalid("40 missing answers", { ...answer, exercises: [] })
invalid("41 repeated task ID on same page", { ...answer, exercises: [question, question] })
badExercise("42 reference to page not selected", { sourcePage: 2 })
badExercise("43 empty result without explanation", { result: "" })
badExercise("44 uncertainty conflicts with result", { uncertainty: "missing value" })
badExercise("45 uneven table rows", { table: [["x", "y"], ["1"]] })
badExercise("46 unbalanced expression", { formula: "(1+1" })
badExercise("47 directional override in explanation", {
  steps: [{ explanation: "one\u202etwo", mathLatex: "" }],
})
badExercise("48 too many solution steps", {
  steps: Array.from({ length: 13 }, () => ({ explanation: "a", mathLatex: "" })),
})
invalid("49 omitted selected handwriting crop", { safe: true, labels: [] }, writing)
invalid("50 response labels different crop", { safe: true, labels: [{ ...label, id: 2 }] }, writing)
