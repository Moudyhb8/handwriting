import assert from "node:assert/strict"
import { type PlayRpc, verifyAndBind } from "../functions/_shared/play_binding.ts"
import type { PlayServer } from "../functions/_shared/play_subscription.ts"

const owner = "00000000-0000-4000-8000-000000000001"
const account = "00000000-0000-4000-8000-000000000002"
const ticket = "00000000-0000-4000-8000-000000000003"
const attempt = { account, ticket, ownership: "same_account" }
const token = "fixture-unavailable-for-play"
const product = { productId: "demo", basePlanId: "month" }
const data = {
  subscriptionState: "SUBSCRIPTION_STATE_ACTIVE",
  testPurchase: {},
  startTime: "2026-01-10T00:00:00Z",
  acknowledgementState: "ACKNOWLEDGEMENT_STATE_PENDING",
  externalAccountIdentifiers: { obfuscatedExternalAccountId: account },
  lineItems: [{
    productId: product.productId,
    offerDetails: { basePlanId: product.basePlanId },
    latestSuccessfulOrderId: "fixture-order",
    expiryTime: "2027-01-10T00:00:00Z",
    autoRenewingPlan: { autoRenewEnabled: true },
  }],
}

async function fixture(options: {
  start?: unknown
  settled?: unknown
  snapshot?: unknown
  transportError?: boolean
  rpcError?: boolean
  accountOwner?: string
  receipt?: string
} = {}) {
  const events: string[] = []
  const calls: Parameters<PlayRpc>[1][] = []
  const rpc: PlayRpc = (name, parameters) => {
    events.push(name)
    calls.push(parameters)
    if (name === "play_begin") return Promise.resolve(options.start === undefined ? attempt : options.start)
    if (options.rpcError) return Promise.reject(Error(token))
    return Promise.resolve(options.settled === undefined ? true : options.settled)
  }
  const server: PlayServer = {
    environment: "license-test",
    offers: [product],
    now: () => Date.parse("2026-12-29T10:00:00Z"),
    accessToken: () => Promise.resolve("fixture"),
    send: () => {
      events.push("publisher")
      if (options.transportError) throw Error(token)
      return Promise.resolve(Response.json(options.snapshot ?? data))
    },
  }
  const result = await verifyAndBind(options.accountOwner ?? owner, options.receipt ?? token, server, rpc)
  assert.ok(!JSON.stringify({ result, calls }).includes(token))
  return { events, calls, result }
}

Deno.test("Publisher lookup is bracketed by an account-specific ticket and a matching settlement", async () => {
  const { events, calls, result } = await fixture()
  assert.deepEqual(events, ["play_begin", "publisher", "play_settle"])
  assert.match(String(calls[0].p_fingerprint), /^[a-f0-9]{64}$/)
  assert.equal(calls[0].p_owner, owner)
  assert.equal(calls[0].p_environment, "license-test")
  assert.deepEqual(calls[1], {
    ...calls[0],
    p_ticket: ticket,
    p_status: "active",
    p_product: product.productId,
    p_base_plan: product.basePlanId,
    p_ack_pending: true,
    p_expires_at: "2027-01-10T00:00:00.000Z",
  })
  assert.deepEqual(result, { kind: "recorded", acknowledgementPending: true })
})

Deno.test("Invalid inputs cannot trigger a database or Publisher call", async () => {
  assert.deepEqual((await fixture({ accountOwner: "fake" })).events, [])
  assert.deepEqual((await fixture({ receipt: "" })).events, [])
})

Deno.test("Absent, conflicting or invalid database mapping prevents Publisher request", async () => {
  for (const start of [null, {}, { ...attempt, ownership: "other_account" }, { ...attempt, ticket: "fake" }]) {
    const { events, result } = await fixture({ start })
    assert.deepEqual(events, ["play_begin"])
    assert.equal(result.kind, "blocked")
  }
})

Deno.test("Account switch spends the ticket without claiming or suspending another receipt", async () => {
  const { result, calls } = await fixture({
    snapshot: { ...data, externalAccountIdentifiers: { obfuscatedExternalAccountId: owner } },
  })
  assert.equal(result.kind, "blocked")
  assert.equal(calls[1].p_status, "aborted")
  assert.equal(calls[1].p_product, null)
})

Deno.test("Verified suspension deactivates whereas Publisher failure preserves prior receipt", async () => {
  const held = await fixture({ snapshot: { ...data, subscriptionState: "SUBSCRIPTION_STATE_ON_HOLD" } })
  assert.equal(held.result.kind, "blocked")
  assert.equal(held.calls[1].p_status, "inactive")
  const failed = await fixture({ transportError: true })
  assert.equal(failed.result.kind, "blocked")
  assert.equal(failed.calls[1].p_status, "aborted")
})

Deno.test("Failed DB response never counts as committed even after a successful Publisher check", async () => {
  for (const settled of [false, null, "true", 1, {}]) {
    const { result } = await fixture({ settled })
    assert.deepEqual(result, { kind: "blocked", reason: "not_committed" })
  }
  const interrupted = await fixture({ rpcError: true })
  assert.deepEqual(interrupted.result, { kind: "blocked", reason: "unavailable" })
})
