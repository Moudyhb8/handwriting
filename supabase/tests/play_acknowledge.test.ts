import assert from "node:assert/strict"
import { acknowledgeDeliveredSubscription } from "../functions/_shared/play_acknowledge.ts"
import type { PlayServer } from "../functions/_shared/play_subscription.ts"
import type { PlayRpc } from "../functions/_shared/play_binding.ts"

const owner = "00000000-0000-4000-8000-000000000001"
const account = "00000000-0000-4000-8000-000000000002"
const ticket = "00000000-0000-4000-8000-000000000003"
const receipt = "offline/receipt#only"
const offer = { productId: "demo", basePlanId: "month" }

async function fixture(scenario: string) {
  const events: string[] = []
  let acknowledged = scenario === "already"
  const publisher: PlayServer = {
    environment: "license-test",
    offers: [offer],
    now: () => Date.parse("2026-12-29T00:00:00Z"),
    accessToken: () => Promise.resolve("local"),
    send: (url, init) => {
      if (init?.method === "POST") {
        events.push("post")
        if (
          String(url) !==
            "https://androidpublisher.googleapis.com/androidpublisher/v3/applications/com.handscript.app" +
              "/purchases/subscriptions/demo/tokens/" + encodeURIComponent(receipt) + ":acknowledge" ||
          init.body !== "{}" || init.redirect !== "error"
        ) throw Error()
        if (scenario === "uncertain") throw Error("transport")
        acknowledged = scenario !== "unchanged"
        return Promise.resolve(new Response(null, { status: 204 }))
      }
      events.push("get")
      return Promise.resolve(Response.json({
        subscriptionState: scenario === "pending"
          ? "SUBSCRIPTION_STATE_PENDING"
          : "SUBSCRIPTION_STATE_ACTIVE",
        testPurchase: {},
        externalAccountIdentifiers: { obfuscatedExternalAccountId: account },
        startTime: "2026-01-01T00:00:00Z",
        acknowledgementState: acknowledged
          ? "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED"
          : "ACKNOWLEDGEMENT_STATE_PENDING",
        lineItems: [{
          productId: offer.productId,
          offerDetails: { basePlanId: offer.basePlanId },
          latestSuccessfulOrderId: "local-order",
          expiryTime: "2027-01-01T00:00:00Z",
          autoRenewingPlan: { autoRenewEnabled: true },
        }],
      }))
    },
  }
  const rpc: PlayRpc = (name, args) => {
    events.push(name)
    if (name === "play_begin") return Promise.resolve({ account, ticket, ownership: "same_account" })
    return Promise.resolve(scenario !== "lost" && args.p_status === "active")
  }
  const outcome = await acknowledgeDeliveredSubscription(owner, receipt, publisher, rpc, (key) => {
    events.push("delivery")
    if (
      key.owner !== owner || key.product !== "demo" || key.basePlan !== "month" ||
      key.environment !== "license-test" ||
      !/^[0-9a-f]{64}$/.test(key.fingerprint) || JSON.stringify(key).includes(receipt)
    ) throw Error()
    return Promise.resolve(scenario !== "undelivered")
  })
  return { events, outcome }
}

Deno.test("ACK only after active binding and explicit delivery proof, then verify and settle again", async () => {
  const { events, outcome } = await fixture("ok")
  assert.equal(outcome, "confirmed")
  assert.deepEqual(events, [
    "play_begin",
    "get",
    "play_settle",
    "delivery",
    "post",
    "play_begin",
    "get",
    "play_settle",
  ])
})
Deno.test("No ACK for already confirmed, pending, uncommitted or undelivered receipts", async () => {
  for (const name of ["already", "pending", "lost", "undelivered"]) {
    const { events, outcome } = await fixture(name)
    assert.ok(!events.includes("post"))
    assert.equal(outcome, name === "already" ? "confirmed" : name === "lost" ? "retry" : "skipped")
  }
})
Deno.test("Unknown ACK state never causes blind retries or optimistic confirmation", async () => {
  for (const name of ["uncertain", "unchanged"]) {
    const { events, outcome } = await fixture(name)
    assert.equal(outcome, "retry")
    assert.equal(events.filter((x) => x === "post").length, 1)
  }
})
