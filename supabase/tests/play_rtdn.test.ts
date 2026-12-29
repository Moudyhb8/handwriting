import assert from "node:assert/strict"
import { receivePlayNotification, type RtdnServer } from "../functions/_shared/play_rtdn.ts"

const timestamp = Date.parse("2026-12-29T12:00:00Z")
const account = "00000000-0000-4000-8000-000000000001"
const lease = "00000000-0000-4000-8000-000000000002"
const product = { productId: "demo", basePlanId: "month" }
const subscription = "projects/fixture/subscriptions/fixture"
const audience = "https://local.invalid/push"
const serviceAccount = "push@fixtures.invalid"
const credential = "Bearer local-fixture"
const token = "local-receipt-for-offline-tests"
const envelope = {
  version: "1.0",
  packageName: "com.handscript.app",
  eventTimeMillis: String(timestamp - 1000),
  subscriptionNotification: { version: "1.0", notificationType: 2, purchaseToken: token },
}
function encode(value: unknown) {
  return new TextEncoder().encode(JSON.stringify(value))
}
function event(body: unknown = envelope, id = "12", name = subscription) {
  return encode({
    subscription: name,
    message: { messageId: id, data: btoa(JSON.stringify(body)), attributes: { extra: "ok" } },
  })
}

function fixture() {
  const identity = {
    iss: "https://accounts.google.com",
    email: serviceAccount,
    email_verified: true,
    aud: audience,
    iat: timestamp / 1000 - 60,
    exp: timestamp / 1000 + 60,
  }
  const snapshot = {
    subscriptionState: "SUBSCRIPTION_STATE_ACTIVE",
    testPurchase: {},
    acknowledgementState: "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED",
    startTime: "2026-01-01T00:00:00Z",
    externalAccountIdentifiers: { obfuscatedExternalAccountId: account },
    lineItems: [{
      ...product,
      offerDetails: { basePlanId: product.basePlanId },
      latestSuccessfulOrderId: "local-order",
      expiryTime: "2027-01-01T00:00:00Z",
      autoRenewingPlan: { autoRenewEnabled: true },
    }],
  }
  const done = new Set<string>()
  const records: Parameters<RtdnServer["record"]>[1][] = []
  const calls: string[] = []
  let open: string | undefined
  const server: RtdnServer = {
    subscription,
    audience,
    serviceAccount,
    verifyIdentity: (jwt) => Promise.resolve(jwt === "local-fixture" ? identity : null),
    publisher: {
      environment: "license-test",
      offers: [product],
      now: () => timestamp,
      accessToken: () => Promise.resolve("local"),
      send: (url, opts) => {
        calls.push("publisher")
        if (
          !String(url).endsWith("/com.handscript.app/purchases/subscriptionsv2/tokens/" + token) ||
          opts?.method !== "GET" || opts?.redirect !== "error"
        ) throw Error("wrong lookup")
        return Promise.resolve(Response.json(snapshot))
      },
    },
    begin: ({ messageId, fingerprint }) => {
      calls.push("begin")
      assert.match(fingerprint, /^[0-9a-f]{64}$/)
      if (done.has(messageId)) return Promise.resolve("duplicate")
      if (open) return Promise.resolve("busy")
      open = messageId
      return Promise.resolve({ account, lease, ownership: "same_account" })
    },
    record: (ticket, result) => {
      calls.push("record")
      if (!open || ticket !== lease) return Promise.resolve(false)
      done.add(open)
      open = undefined
      records.push(result)
      return Promise.resolve(true)
    },
    release: () => {
      calls.push("release")
      open = undefined
      return Promise.resolve()
    },
  }
  return { server, snapshot, identity, calls, records }
}

Deno.test("RTDN rejects unverified transport, wrong sender, audience, issuer and expired claims", async () => {
  for (
    const field of [{ email: "other" }, { aud: "other" }, { iss: "other" }, { email_verified: false }, {
      exp: timestamp / 1000,
    }, { iat: timestamp / 1000 + 1 }]
  ) {
    const f = fixture()
    Object.assign(f.identity, field)
    assert.equal(await receivePlayNotification(event(), credential, f.server), "rejected")
    assert.deepEqual(f.calls, [])
  }
  const f = fixture()
  for (const auth of ["", "Bearer unverified"]) {
    assert.equal(await receivePlayNotification(event(), auth, f.server), "rejected")
  }
  f.server.verifyIdentity = () => Promise.reject(Error("offline"))
  assert.equal(await receivePlayNotification(event(), credential, f.server), "retry")
  assert.deepEqual(f.calls, [])
})

Deno.test("RTDN test messages have no side effects, unknown product notifications require other handling", async () => {
  const f = fixture()
  const { subscriptionNotification: _, ...head } = envelope
  const test = { ...head, testNotification: { version: "1.0" } }
  assert.equal(await receivePlayNotification(event(test), credential, f.server), "test")
  for (
    const kind of [
      "voidedPurchaseNotification",
      "oneTimeProductNotification",
      "pendingRefundReviewNotification",
    ]
  ) {
    assert.equal(
      await receivePlayNotification(
        event({ ...head, [kind]: { purchaseToken: token } }),
        credential,
        f.server,
      ),
      "unsupported",
    )
  }
  assert.deepEqual(f.calls, [])
})

Deno.test("RTDN rejects other packages, subscriptions, ambiguous events and bad or excessive bytes", async () => {
  const f = fixture()
  for (
    const bytes of [
      event({ ...envelope, packageName: "com.handscript.app.debug" }),
      event(envelope, "id", "projects/fixture/subscriptions/other"),
      event({ ...envelope, testNotification: { version: "1.0" } }),
      event({
        ...envelope,
        subscriptionNotification: { version: "1.0", notificationType: 2, purchaseToken: "" },
      }),
      event({ ...envelope, eventTimeMillis: "not-time" }),
      encode({
        subscription,
        message: { messageId: "1", message_id: "2", data: btoa(JSON.stringify(envelope)) },
      }),
      encode({ subscription, message: { messageId: "1", data: "****" } }),
      encode({ subscription, message: { messageId: "1", data: "/w==" } }),
      new Uint8Array(32769),
      new Uint8Array(),
    ]
  ) assert.equal(await receivePlayNotification(bytes, credential, f.server), "rejected")
  assert.deepEqual(f.calls, [])
})

Deno.test("RTDN uses a fresh Publisher status, not message content, timestamps or claims of premium", async () => {
  const f = fixture()
  const forged = {
    ...envelope,
    owner: account,
    environment: "production",
    premium: true,
    status: "active",
    subscriptionNotification: { ...envelope.subscriptionNotification, productId: "arbitrary" },
  }
  f.snapshot.subscriptionState = "SUBSCRIPTION_STATE_ON_HOLD"
  assert.equal(await receivePlayNotification(event(forged), credential, f.server), "rechecked")
  assert.deepEqual(f.records, [{ kind: "blocked", reason: "inactive" }])
  assert.equal(await receivePlayNotification(event(forged), credential, f.server), "duplicate")
  assert.deepEqual(f.calls, ["begin", "publisher", "record", "begin"])
  f.snapshot.subscriptionState = "SUBSCRIPTION_STATE_ACTIVE"
  const late = {
    ...envelope,
    eventTimeMillis: timestamp - 100000,
    subscriptionNotification: { ...envelope.subscriptionNotification, notificationType: 13 },
  }
  assert.equal(await receivePlayNotification(event(late, "13"), credential, f.server), "rechecked")
  assert.equal(f.calls.filter((v) => v === "publisher").length, 2)
  assert.deepEqual(f.records[1], {
    kind: "requires_atomic_binding",
    environment: "license-test",
    productId: "demo",
    basePlanId: "month",
    status: "active",
    acknowledgementPending: false,
    expiresAtMs: Date.parse("2027-01-01T00:00:00Z"),
  })
  assert.ok(!JSON.stringify(f.records).includes(token))
})

Deno.test("RTDN cannot create a first purchase binding or reassign a mismatched purchase", async () => {
  for (
    const pending of [null, "busy", { account, lease, ownership: "unclaimed" }, {
      account,
      lease,
      ownership: "revoked",
    }]
  ) {
    const f = fixture()
    f.server.begin = () => Promise.resolve(pending)
    assert.equal(await receivePlayNotification(event(), credential, f.server), "retry")
    assert.deepEqual(f.calls, [])
  }
  const f = fixture()
  f.snapshot.externalAccountIdentifiers.obfuscatedExternalAccountId = "other-account"
  assert.equal(await receivePlayNotification(event(), credential, f.server), "retry")
  assert.deepEqual(f.calls, ["begin", "publisher", "release"])
  assert.deepEqual(f.records, [])
})

Deno.test("RTDN releases failed checks and retries without reusing stale Publisher results", async () => {
  const f = fixture()
  const { send } = f.server.publisher
  f.server.publisher.send = () => Promise.reject(Error(token))
  assert.equal(await receivePlayNotification(event(), credential, f.server), "retry")
  f.server.publisher.send = send
  const { record } = f.server
  f.server.record = () => Promise.resolve(false)
  assert.equal(await receivePlayNotification(event(), credential, f.server), "retry")
  assert.deepEqual(f.records, [])
  f.server.record = record
  assert.equal(await receivePlayNotification(event(), credential, f.server), "rechecked")
  assert.deepEqual(f.calls, [
    "begin",
    "release",
    "begin",
    "publisher",
    "release",
    "begin",
    "publisher",
    "record",
  ])
})

Deno.test("RTDN overlapping deliveries never issue two simultaneous lookups for the same event", async () => {
  const f = fixture()
  const { send } = f.server.publisher
  const waiting = Promise.withResolvers<void>()
  const done = Promise.withResolvers<void>()
  f.server.publisher.send = async (url, options) => {
    waiting.resolve()
    await done.promise
    return send(url, options)
  }
  const first = receivePlayNotification(event(), credential, f.server)
  await Promise.race([
    waiting.promise,
    first.then(() => {
      throw Error("provider was not called")
    }),
  ])
  try {
    assert.equal(await receivePlayNotification(event(), credential, f.server), "retry")
  } finally {
    done.resolve()
  }
  assert.equal(await first, "rechecked")
  assert.equal(f.records.length, 1)
  assert.deepEqual(f.calls, ["begin", "begin", "publisher", "record"])
})
