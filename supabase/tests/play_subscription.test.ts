import assert from "node:assert/strict"
import {
  type AccountBinding,
  checkPlaySubscription,
  type PlayCheck,
  type PlayServer,
} from "../functions/_shared/play_subscription.ts"

// In-memory fixtures. These tests run with Deno's default network and env permissions denied.
const binding: AccountBinding = { expectedAccountId: "owner_A", ownership: "same_account" }
const monthly = { productId: "demo_pro", basePlanId: "demo-month" }
const annual = { productId: "demo_pro", basePlanId: "demo-year" }
const now = Date.parse("2026-12-29T09:00:00Z")
const line = {
  productId: monthly.productId,
  expiryTime: "2027-01-15T10:00:00.123456789Z",
  latestSuccessfulOrderId: "fixture-order",
  offerDetails: { basePlanId: monthly.basePlanId },
  autoRenewingPlan: { autoRenewEnabled: true },
}
const snapshot = {
  subscriptionState: "SUBSCRIPTION_STATE_ACTIVE",
  startTime: "2026-12-15T10:00:00Z",
  acknowledgementState: "ACKNOWLEDGEMENT_STATE_PENDING",
  externalAccountIdentifiers: { obfuscatedExternalAccountId: binding.expectedAccountId },
  lineItems: [line],
  testPurchase: null,
  linkedPurchaseToken: null,
}
const server: PlayServer = {
  accessToken: () => Promise.resolve("fixture"),
  environment: "production",
  offers: [monthly, annual],
  now: () => now,
  send: () => Promise.resolve(Response.json(snapshot)),
}
function query(body: unknown, changes: Partial<PlayServer> = {}) {
  return checkPlaySubscription("fake", binding, {
    ...server,
    send: () => Promise.resolve(Response.json(body)),
    ...changes,
  })
}
function reason(result: PlayCheck, expected: string) {
  assert.deepEqual(result, { kind: "blocked", reason: expected })
}

Deno.test("Only a fixed package GET, escaped path segment and server credential are used", async () => {
  let calls = 0
  let credentialSignal: AbortSignal | undefined
  const result = await checkPlaySubscription("xy/z?q=1#d", { ...binding, ownership: "unclaimed" }, {
    ...server,
    accessToken(signal) {
      credentialSignal = signal
      return Promise.resolve("fixture")
    },
    send(url, init) {
      calls++
      assert.equal(
        String(url),
        "https://androidpublisher.googleapis.com/androidpublisher/v3/applications/com.handscript.app/purchases/subscriptionsv2/tokens/xy%2Fz%3Fq%3D1%23d",
      )
      assert.equal(init?.method, "GET")
      assert.equal(init?.redirect, "error")
      assert.equal(init?.cache, "no-store")
      assert.equal(init?.body, undefined)
      assert.ok(credentialSignal && credentialSignal === init?.signal)
      assert.equal(new Headers(init?.headers).get("authorization"), "Bearer fixture")
      return Promise.resolve(Response.json(snapshot))
    },
  })
  assert.equal(calls, 1)
  assert.deepEqual(result, {
    kind: "requires_atomic_binding",
    environment: "production",
    ...monthly,
    expiresAtMs: Date.parse("2027-01-15T10:00:00.123Z"),
    status: "active",
    acknowledgementPending: true,
  })
})

Deno.test("Yearly plan and previously acknowledged restore are candidates only", async () => {
  const x = await query({
    ...snapshot,
    acknowledgementState: "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED",
    lineItems: [{ ...line, offerDetails: { basePlanId: annual.basePlanId } }],
  })
  assert.equal(x.kind, "requires_atomic_binding")
  assert.equal(x.basePlanId, annual.basePlanId)
  assert.equal(x.acknowledgementPending, false)
})

Deno.test("Grace retains paid access until Google expiry", async () => {
  const x = await query({ ...snapshot, subscriptionState: "SUBSCRIPTION_STATE_IN_GRACE_PERIOD" })
  assert.equal(x.kind, "requires_atomic_binding")
  assert.equal(x.status, "grace")
})

Deno.test("Cancellation uses paid-through expiry with a timezone offset", async () => {
  const raw = {
    ...snapshot,
    subscriptionState: "SUBSCRIPTION_STATE_CANCELED",
    lineItems: [
      { ...line, autoRenewingPlan: { autoRenewEnabled: false }, expiryTime: "2026-12-29T10:00:01+01:00" },
    ],
  }
  const x = await query(raw)
  assert.equal(x.kind, "requires_atomic_binding")
  assert.equal(x.status, "canceled")
  assert.equal(x.expiresAtMs, now + 1000)
  reason(await query(raw, { now: () => now + 1000 }), "outside_period")
})

for (
  const [status, error] of [
    ["PENDING", "pending"],
    ["ON_HOLD", "inactive"],
    ["PAUSED", "inactive"],
    ["EXPIRED", "inactive"],
    ["PENDING_PURCHASE_CANCELED", "inactive"],
    ["UNSPECIFIED", "unsupported_state"],
    ["NEW_STATE", "unsupported_state"],
  ]
) {
  Deno.test("No subscription approval for " + status, async () => {
    reason(await query({ ...snapshot, subscriptionState: "SUBSCRIPTION_STATE_" + status }), error)
  })
}

for (
  const [title, patch, error] of [
    ["foreign package", { packageName: "sample.debug" }, "invalid_response"],
    [
      "mismatched billing account",
      { externalAccountIdentifiers: { obfuscatedExternalAccountId: "owner_B" } },
      "binding_conflict",
    ],
    ["missing account", { externalAccountIdentifiers: null }, "invalid_response"],
    [
      "profile alone",
      { externalAccountIdentifiers: { obfuscatedExternalProfileId: "owner_A" } },
      "invalid_response",
    ],
    ["test purchase in production", { testPurchase: {} }, "environment_mismatch"],
    ["unresolved plan replacement", { linkedPurchaseToken: "prior-fixture" }, "linked_review"],
    ["invalid acknowledgement", { acknowledgementState: "UNSPECIFIED" }, "invalid_response"],
    ["future purchase", { startTime: "2027-01-02T00:00:00Z" }, "outside_period"],
    ["invalid calendar date", { startTime: "2026-02-29T00:00:00Z" }, "invalid_response"],
    ["no lines", { lineItems: [] }, "invalid_response"],
    ["ambiguous bundle", { lineItems: [line, line] }, "invalid_response"],
    ["canceled but auto-renewing", { subscriptionState: "SUBSCRIPTION_STATE_CANCELED" }, "invalid_response"],
  ] as const
) Deno.test("Reject " + title, async () => reason(await query({ ...snapshot, ...patch }), error))

for (
  const [title, patch, error] of [
    ["different product", { productId: "other" }, "wrong_offer"],
    ["different plan", { offerDetails: { basePlanId: "other" } }, "wrong_offer"],
    ["missing base plan", { offerDetails: {} }, "invalid_response"],
    ["missing paid order", { latestSuccessfulOrderId: " " }, "invalid_response"],
    ["unsupported prepaid item", { prepaidPlan: {} }, "invalid_response"],
    ["inactive renewal", { autoRenewingPlan: { autoRenewEnabled: false } }, "invalid_response"],
    ["no timezone", { expiryTime: "2027-01-01T12:00:00" }, "invalid_response"],
    ["missing seconds", { expiryTime: "2027-01-01T12:00Z" }, "invalid_response"],
    ["expired exactly now", { expiryTime: "2026-12-29T09:00:00Z" }, "outside_period"],
    ["expired in past", { expiryTime: "2026-12-01T09:00:00Z" }, "outside_period"],
  ] as const
) {
  Deno.test("Reject line with " + title, async () => {
    reason(await query({ ...snapshot, lineItems: [{ ...line, ...patch }] }), error)
  })
}

Deno.test("License purchase is segregated from real plans both ways", async () => {
  reason(await query(snapshot, { environment: "license-test" }), "environment_mismatch")
  const x = await query({ ...snapshot, testPurchase: {} }, { environment: "license-test" })
  assert.equal(x.kind, "requires_atomic_binding")
  assert.equal(x.environment, "license-test")
})

for (const ownership of ["revoked", "other_account", "replaced"] as const) {
  Deno.test("Server binding " + ownership + " blocks before any request", async () => {
    let calls = 0
    const x = await checkPlaySubscription("fake", { ...binding, ownership }, {
      ...server,
      accessToken: () => {
        calls++
        return Promise.resolve("fixture")
      },
    })
    reason(x, ownership === "other_account" ? "binding_conflict" : "revoked")
    assert.equal(calls, 0)
  })
}

Deno.test("Invalid caller input fails before acquiring a credential", async () => {
  let calls = 0
  const options = {
    ...server,
    accessToken: () => {
      calls++
      return Promise.resolve("fixture")
    },
  }
  for (const value of ["", ".", "..", "  ", "x\n", "a".repeat(4097)]) {
    reason(await checkPlaySubscription(value, binding, options), "invalid_input")
  }
  reason(await checkPlaySubscription("fake", { ...binding, expectedAccountId: "" }, options), "invalid_input")
  reason(await checkPlaySubscription("fake", binding, { ...options, offers: [] }), "invalid_input")
  assert.equal(calls, 0)
})

for (
  const [status, error] of [
    [302, "unavailable"],
    [400, "unavailable"],
    [401, "publisher_denied"],
    [403, "publisher_denied"],
    [404, "not_found"],
    [410, "not_found"],
    [429, "unavailable"],
    [500, "unavailable"],
  ] as const
) {
  Deno.test("Never trust body of HTTP " + status, async () => {
    reason(await query(null, { send: () => Promise.resolve(Response.json(snapshot, { status })) }), error)
  })
}

Deno.test("Exception messages and credentials never leave lookup", async () => {
  reason(await query(null, { send: () => Promise.reject(Error("sensitive exception")) }), "unavailable")
  reason(await query(null, { accessToken: () => Promise.reject(Error("sensitive exception")) }), "unavailable")
  reason(await query(null, { accessToken: () => Promise.resolve("") }), "unavailable")
  reason(await query(null, { accessToken: () => Promise.resolve("bad header") }), "unavailable")
})

Deno.test("Truncated, wrong MIME and oversized publisher responses are blocked", async () => {
  for (
    const response of [
      new Response("{", { headers: { "content-type": "application/json" } }),
      new Response(JSON.stringify(snapshot)),
      Response.json(snapshot, { headers: { "content-length": "65537" } }),
      Response.json({ ...snapshot, unused: "z".repeat(65537) }),
    ]
  ) reason(await query(null, { send: () => Promise.resolve(response) }), "invalid_response")
})

Deno.test("Cancellation stops credential work and never accepts a response after cancellation", async () => {
  const c = new AbortController()
  let credentialCalls = 0
  const config: PlayServer = {
    ...server,
    accessToken() {
      credentialCalls++
      return Promise.resolve("fixture")
    },
    send() {
      c.abort()
      return Promise.resolve(Response.json(snapshot))
    },
  }
  reason(await checkPlaySubscription("fake", binding, config, c.signal), "unavailable")
  reason(await checkPlaySubscription("fake", binding, config, c.signal), "unavailable")
  assert.equal(credentialCalls, 1)
})

Deno.test("A failed server clock cannot produce an eligibility candidate", async () => {
  reason(await query(snapshot, { now: () => Number.NaN }), "outside_period")
})

Deno.test("Unrelated Google Account fields are discarded, never used for identity or returned", async () => {
  const x = await query({
    ...snapshot,
    subscribeWithGoogleInfo: { emailAddress: "unused@example.invalid", givenName: "Unused" },
    unexpectedNestedField: { identifier: "opaque" },
  })
  assert.deepEqual(x, await query(snapshot))
})
