import assert from "node:assert/strict"
import { solveWorksheet } from "../functions/ai-solve/handler.ts"
import { removeAccount } from "../functions/delete-account/handler.ts"

const base = "https://local.invalid"
const user = "00000000-0000-4000-8000-000000000001"
const run = "00000000-0000-4000-8000-000000000002"
const request = (withKey = true) =>
  new Request(base, {
    method: "POST",
    headers: {
      "content-type": "application/json",
      authorization: "Bearer synthetic",
      ...(withKey ? { "Idempotency-Key": run } : {}),
    },
    body: JSON.stringify({
      action: "homework",
      language: "de",
      pages: [{ number: 1, text: "synthetic-private-exercise" }, { number: 2, text: "second" }],
    }),
  })

Deno.test("Page reservation uses the parsed sheet, never a request-supplied count or plan", async () => {
  for (const key of [true, false]) {
    for (const result of [run, null, "not_ready", ...(key ? ["duplicate_request"] : [])]) {
      const trace: string[] = []
      let args: Record<string, unknown> = {}
      const reply = await solveWorksheet(request(key), base, "test", "test", (url, init) => {
        const id = String(url).split("/").at(-1)!
        trace.push(id)
        if (id === "user") return Promise.resolve(Response.json({ id: user, email_confirmed_at: "ok" }))
        if (id === "reserve_homework") {
          args = JSON.parse(String(init?.body))
          return Promise.resolve(Response.json(result))
        }
        if (id === "responses") return Promise.resolve(Response.json({ status: "incomplete" }))
        if (id === "finish_ai") return Promise.resolve(Response.json(true))
        throw Error()
      }, "license-test")
      assert.deepEqual(
        trace,
        result === run
          ? ["user", "reserve_homework", "responses", "finish_ai"]
          : ["user", "reserve_homework"],
      )
      assert.equal(
        reply.status,
        result === run ? 502 : result === null ? 429 : result === "duplicate_request" ? 409 : 503,
      )
      assert.deepEqual(Object.keys(args).sort(), [
        "p_environment",
        "p_fingerprint",
        "p_owner",
        "p_pages",
        "p_request_hash",
      ])
      assert.equal(args.p_owner, user)
      assert.equal(args.p_pages, 2)
      assert.equal(args.p_environment, "license-test")
      assert.ok(key ? /^[0-9a-f]{64}$/.test(String(args.p_request_hash)) : args.p_request_hash === null)
    }
  }
})

Deno.test("Bad plan configuration fails before consuming any quota or calling a model", async () => {
  let n = 0
  const result = await solveWorksheet(request(), base, "test", "test", () => {
    n++
    return Promise.resolve(Response.json({ id: user, email_confirmed_at: "ok" }))
  }, "typo")
  assert.equal(result.status, 503)
  assert.equal(n, 1)
})

Deno.test("Delete rejects oversized, anonymous and stalled auth responses before any deletion", async () => {
  for (const mode of ["oversize", "anonymous", "aborted", "invalid"]) {
    let n = 0
    const ctrl = new AbortController()
    const req = new Request(request(), { signal: ctrl.signal })
    const result = await removeAccount(req, base, "test", () => {
      n++
      if (mode === "aborted") {
        setTimeout(() => ctrl.abort(), 10)
        return Promise.resolve(
          new Response(new ReadableStream(), { headers: { "content-type": "application/json" } }),
        )
      }
      return Promise.resolve(
        Response.json(
          mode === "anonymous"
            ? { id: user, is_anonymous: true }
            : mode === "invalid"
            ? { id: [user] }
            : { id: user, details: "x".repeat(65536) },
        ),
      )
    })
    assert.equal(n, 1)
    assert.equal(result.status, mode === "aborted" ? 504 : mode === "oversize" ? 503 : 401)
    assert.deepEqual(await result.json(), { deleted: false })
  }
})

Deno.test("Delete accepts only a final success, never an accepted background job", async () => {
  for (const status of [200, 202, 204]) {
    let calls = 0
    const result = await removeAccount(
      request(),
      base,
      "test",
      () => Promise.resolve(++calls === 1 ? Response.json({ id: user }) : calls === 2 ? Response.json(user) : new Response(null, { status })),
    )
    assert.equal(calls, 3)
    assert.equal(result.status, status === 202 ? 502 : 200)
  }
})

Deno.test("Handler errors expose neither private exception text nor worksheet or authorization in application logs", async () => {
  const messages: unknown[] = []
  const capture = new Proxy(console, {
    get: (t, k) => {
      if (["log", "info", "warn", "error", "debug", "trace"].includes(String(k))) {
        return (...args: unknown[]) => messages.push(args)
      }
      return Reflect.get(t, k)
    },
  })
  const original = globalThis.console
  const observed: string[] = []
  try {
    globalThis.console = capture
    for (const stage of ["user", "reserve_ai_once", "responses", "finish_ai"]) {
      const reply = await solveWorksheet(request(), base, "private-service", "private-model", (url) => {
        const id = String(url).split("/").at(-1)!
        if (id === stage) throw Error("synthetic-private-exercise synthetic private-service private-model")
        return Promise.resolve(
          Response.json(
            id === "user"
              ? { id: user, email_confirmed_at: "ok" }
              : id === "reserve_ai_once"
              ? run
              : id === "responses"
              ? { status: "incomplete" }
              : true,
          ),
        )
      })
      observed.push(await reply.text())
      assert.equal(reply.headers.get("cache-control"), "no-store")
    }
    const deleted = await removeAccount(request(), base, "test", () => {
      throw Error("synthetic-private-exercise")
    })
    observed.push(await deleted.text())
  } finally {
    globalThis.console = original
  }
  assert.deepEqual(messages, [])
  assert.deepEqual(observed, [...Array(4).fill('{"error":"service_unavailable"}'), '{"deleted":false}'])
})
