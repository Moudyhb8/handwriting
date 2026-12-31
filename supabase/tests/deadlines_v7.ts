// Standalone due to actual wall time. No network permissions, fake streams and an in-memory RPC.
import assert from "node:assert/strict"
import { solveWorksheet } from "../functions/ai-solve/handler.ts"
import { removeAccount } from "../functions/delete-account/handler.ts"

const base = "https://local.invalid"
const user = "00000000-0000-4000-8000-000000000001"
const run = "00000000-0000-4000-8000-000000000002"
const request = () =>
  new Request(base, {
    method: "POST",
    headers: { "content-type": "application/json", authorization: "Bearer synthetic" },
    body: JSON.stringify({ action: "homework", language: "de", pages: [{ number: 1, text: "1 + 1" }] }),
  })
async function deadline(phase: "identity" | "provider" | "settlement", expected: number) {
  const started = performance.now()
  let cancelled = 0, settled = 0, sent = 0
  const stuck = () =>
    new Response(
      new ReadableStream({
        cancel() {
          cancelled++
        },
      }),
      { headers: { "content-type": "application/json" } },
    )
  const mock: typeof fetch = (url, init) => {
    const endpoint = String(url).split("/").at(-1)
    if (endpoint === "user") {
      return Promise.resolve(
        phase === "identity" ? stuck() : Response.json({ id: user, email_confirmed_at: "ok" }),
      )
    }
    if (endpoint === "reserve_ai") return Promise.resolve(Response.json(run))
    if (endpoint === "responses") {
      sent++
      return Promise.resolve(phase === "provider" ? stuck() : Response.json({ status: "incomplete" }))
    }
    if (endpoint === "finish_ai") {
      settled++
      assert.deepEqual(JSON.parse(String(init?.body)), {
        p_owner: user,
        p_run: run,
        p_input: null,
        p_output: null,
        p_completed: false,
      })
      assert.equal(init?.signal?.aborted, false)
      return Promise.resolve(phase === "settlement" ? stuck() : Response.json(true))
    }
    throw Error("Unexpected route")
  }
  const response = phase === "identity"
    ? await removeAccount(request(), base, "test", mock)
    : await solveWorksheet(request(), base, "test", "test", mock)
  const elapsed = Math.round(performance.now() - started)
  assert.equal(response.status, 504)
  assert.ok(elapsed >= expected - 100 && elapsed < expected + 6000)
  assert.equal(cancelled, 1)
  assert.equal(sent, phase === "identity" ? 0 : 1)
  assert.equal(settled, sent)
  assert.equal(response.headers.get("cache-control"), "no-store")
  assert.deepEqual(await response.json(), phase === "identity" ? { deleted: false } : { error: "timeout" })
  console.log(phase, elapsed, "ms, 504, stream cancelled, settlement attempts", settled)
}
const guard = setTimeout(() => {
  throw Error("Stuck beyond safety deadline")
}, 95000)
try {
  await Promise.all([
    deadline("identity", 15000),
    deadline("provider", 85000),
    deadline("settlement", 4000),
  ])
} finally {
  clearTimeout(guard)
}
