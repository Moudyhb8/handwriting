import assert from "node:assert/strict"
import { makePlayHandler, type PlayConfig } from "../functions/play-verify/handler.ts"

const origin = "https://abcdefghijklmnopqrst.supabase.co"
const local = "https://local.invalid"
const publisher =
  "https://androidpublisher.googleapis.com/androidpublisher/v3/applications/com.handscript.app/purchases/subscriptionsv2/tokens/"
const oauth = "https://oauth2.googleapis.com/token"
const user = "00000000-0000-4000-8000-000000000001"
const account = "00000000-0000-4000-8000-000000000002"
const ticket = "00000000-0000-4000-8000-000000000003"
const receipt = "fake/receipt?redacted=true"
const offer = { productId: "demo", basePlanId: "month" }
const principal = "play@fixtures.iam.gserviceaccount.com"
const keys = await crypto.subtle.generateKey(
  {
    name: "RSASSA-PKCS1-v1_5",
    modulusLength: 2048,
    publicExponent: new Uint8Array([1, 0, 1]),
    hash: "SHA-256",
  },
  true,
  ["sign", "verify"],
)
const der = await crypto.subtle.exportKey("pkcs8", keys.privateKey)
const testConfig: PlayConfig = {
  supabaseUrl: origin,
  serviceRoleKey: "local-service",
  environment: "license-test",
  serviceAccountJson: JSON.stringify({
    type: "service_account",
    client_email: principal,
    private_key_id: "ephemeral",
    token_uri: oauth,
    private_key: "-----BEGIN PRIVATE KEY-----\n" + btoa(String.fromCharCode(...new Uint8Array(der))) +
      "\n-----END PRIVATE KEY-----\n",
  }),
}

function decode(value: string) {
  return Uint8Array.from(atob(value.replaceAll("-", "+").replaceAll("_", "/")), (c) => c.charCodeAt(0))
}

async function validRequest(init?: RequestInit) {
  const form = new URLSearchParams(String(init?.body))
  const [header, payload, signature] = String(form.get("assertion")).split(".")
  const data = JSON.parse(new TextDecoder().decode(decode(payload)))
  const algorithm = JSON.parse(new TextDecoder().decode(decode(header)))
  return init?.method === "POST" &&
    form.get("grant_type") === "urn:ietf:params:oauth:grant-type:jwt-bearer" &&
    algorithm.alg === "RS256" && algorithm.kid === "ephemeral" && data.iss === principal &&
    data.scope === "https://www.googleapis.com/auth/androidpublisher" && data.aud === oauth &&
    !("sub" in data) && Math.abs(Date.now() / 1000 - data.iat) < 10 && data.exp - data.iat === 300 &&
    await crypto.subtle.verify(
      "RSASSA-PKCS1-v1_5",
      keys.publicKey,
      decode(signature),
      new TextEncoder().encode(header + "." + payload),
    )
}

function fixture(config: Partial<PlayConfig> = {}) {
  const trace: string[] = []
  const calls: Record<string, unknown>[] = []
  const state = {
    identity: { id: user, email_confirmed_at: "ok", is_anonymous: false } as unknown,
    prepare: { account, offers: [offer] } as unknown,
    begin: { ticket, account, ownership: "same_account" } as unknown,
    committed: true,
    authStatus: 200,
    oauthStatus: 200,
    playStatus: 200,
    purchase: {
      subscriptionState: "SUBSCRIPTION_STATE_ACTIVE",
      testPurchase: {},
      startTime: "2020-01-10T00:00:00Z",
      acknowledgementState: "ACKNOWLEDGEMENT_STATE_PENDING",
      externalAccountIdentifiers: { obfuscatedExternalAccountId: account },
      lineItems: [{
        ...offer,
        offerDetails: { basePlanId: offer.basePlanId },
        latestSuccessfulOrderId: "local-order",
        expiryTime: "2099-01-10T00:00:00Z",
        autoRenewingPlan: { autoRenewEnabled: true },
      }],
    },
    signed: false,
  }
  const mock: typeof fetch = async (target, init) => {
    const url = String(target)
    const headers = new Headers(init?.headers)
    const auth = headers.get("authorization")
    if (init?.redirect !== "error" || init.cache !== "no-store" || !init.signal) throw Error()
    if (url === origin + "/auth/v1/user") {
      trace.push("user")
      if (
        auth !== "Bearer local-user" || headers.get("apikey") !== "local-service" || init.method !== "GET"
      ) throw Error()
      return Response.json(state.identity, { status: state.authStatus })
    }
    if (url.startsWith(origin + "/rest/v1/rpc/")) {
      const name = url.split("/").at(-1)!
      trace.push(name)
      const args = JSON.parse(String(init.body))
      calls.push(args)
      if (
        auth !== "Bearer local-service" || args.p_owner !== user || args.p_environment !== "license-test" ||
        headers.get("apikey") !== "local-service" || init.method !== "POST"
      ) throw Error()
      if (name === "play_prepare") return Response.json(state.prepare)
      if (name === "play_begin") return Response.json(state.begin)
      if (name === "play_settle") return Response.json(state.committed)
      throw Error()
    }
    if (headers.has("apikey")) throw Error()
    if (url === oauth) {
      trace.push("oauth")
      state.signed = !auth && await validRequest(init)
      if (!state.signed) throw Error()
      return Response.json({ access_token: "local-access", token_type: "Bearer", expires_in: 3600 }, {
        status: state.oauthStatus,
      })
    }
    if (url === publisher + encodeURIComponent(receipt)) {
      trace.push("publisher")
      if (auth !== "Bearer local-access" || init.method !== "GET" || init.body) throw Error()
      return Response.json(state.purchase, { status: state.playStatus })
    }
    throw Error("Unexpected route")
  }
  const handle = makePlayHandler({ ...testConfig, ...config }, mock)
  async function invoke(
    input: unknown = { action: "verify", purchaseToken: receipt },
    auth = "Bearer local-user",
  ) {
    const response = await handle(
      new Request(local, {
        method: "POST",
        headers: { authorization: auth, "Content-Type": "application/json" },
        body: JSON.stringify(input),
      }),
    )
    assert.equal(response.headers.get("cache-control"), "no-store")
    const output = await response.json()
    const result = JSON.stringify(output)
    assert.ok(!result.includes(user))
    for (
      const value of [receipt, "local-service", "local-access", "local-user", "PRIVATE KEY", "local-order"]
    ) {
      assert.ok(!result.includes(value) && !JSON.stringify(calls).includes(value))
    }
    return { status: response.status, output }
  }
  return { state, trace, calls, invoke }
}

Deno.test("Play entry obtains an opaque account before checkout and verifies with real signed OAuth form", async () => {
  const f = fixture()
  assert.deepEqual(await f.invoke({ action: "account" }), { status: 200, output: { accountId: account } })
  assert.deepEqual(f.trace, ["user", "play_prepare"])
  assert.equal(f.calls[0].p_verify, false)
  assert.deepEqual(await f.invoke(), {
    status: 200,
    output: { recorded: true, acknowledgementPending: true },
  })
  assert.equal(f.state.signed, true)
  assert.deepEqual(f.trace.slice(2), [
    "user",
    "play_prepare",
    "play_begin",
    "oauth",
    "publisher",
    "play_settle",
  ])
  assert.equal(f.calls[1].p_verify, true)
  assert.match(String(f.calls[2].p_fingerprint), /^[a-f0-9]{64}$/)
  assert.equal(f.calls[3].p_fingerprint, f.calls[2].p_fingerprint)
  assert.equal(f.calls[3].p_ticket, ticket)
  assert.equal(f.calls[3].p_product, offer.productId)
  assert.equal(f.calls[3].p_base_plan, offer.basePlanId)
  assert.equal(f.calls[3].p_status, "active")
  // The token cache never replaces a fresh Publisher call, including on restoration.
  f.state.purchase.acknowledgementState = "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED"
  assert.deepEqual(await f.invoke(), {
    status: 200,
    output: { recorded: true, acknowledgementPending: false },
  })
  assert.equal(f.trace.filter((t) => t === "oauth").length, 1)
  assert.equal(f.trace.filter((t) => t === "publisher").length, 2)
})

Deno.test("Play entry stays dormant with missing, malformed or redirected server configuration", async () => {
  for (
    const cfg of [
      { serviceRoleKey: "" },
      { supabaseUrl: "http://local.invalid" },
      { environment: "dev" },
      { serviceAccountJson: "" },
      { serviceAccountJson: "{}" },
      { serviceAccountJson: testConfig.serviceAccountJson.replace(oauth, local) },
    ]
  ) {
    const f = fixture(cfg)
    assert.equal((await f.invoke()).status, 503)
    assert.deepEqual(f.trace, [])
  }
})

Deno.test("Play entry accepts no client owner, offer, environment or entitlement and bounds input", async () => {
  const f = fixture()
  for (
    const extra of [
      { owner: user },
      { premium: true },
      { environment: "production" },
      { offers: [offer] },
      { accountId: account },
    ]
  ) {
    assert.equal((await f.invoke({ action: "verify", purchaseToken: receipt, ...extra })).status, 400)
  }
  for (const purchaseToken of [".", "..", "", "x".repeat(4097), "x".repeat(16385)]) {
    assert.equal((await f.invoke({ action: "verify", purchaseToken })).status, 400)
  }
  assert.equal((await f.invoke({ action: "account" }, "")).status, 401)
  assert.deepEqual(f.trace, [])
})

Deno.test("Play entry blocks anonymous sessions, disabled catalogues, excessive attempts and missing bindings", async () => {
  for (
    const identity of [{ id: user }, { id: user, email_confirmed_at: "ok", is_anonymous: true }, {
      id: "x",
      email_confirmed_at: "ok",
    }]
  ) {
    const f = fixture()
    f.state.identity = identity
    assert.equal((await f.invoke()).status, 401)
    assert.deepEqual(f.trace, ["user"])
  }
  for (const prepare of [null, { account, offers: [] }, { limited: true }]) {
    const f = fixture()
    f.state.prepare = prepare
    assert.equal((await f.invoke()).status, prepare && "limited" in prepare ? 429 : 503)
    assert.deepEqual(f.trace, ["user", "play_prepare"])
  }
  const f = fixture()
  f.state.begin = null
  assert.equal((await f.invoke()).status, 409)
  assert.deepEqual(f.trace, ["user", "play_prepare", "play_begin"])
})

Deno.test("Play entry never treats token or Publisher failure, changed account or lost ticket as delivery", async () => {
  const f = fixture()
  f.state.oauthStatus = 403
  assert.equal((await f.invoke()).status, 503)
  assert.equal(f.calls.at(-1)?.p_status, "aborted")
  f.state.oauthStatus = 200
  f.state.playStatus = 401
  assert.equal((await f.invoke()).status, 503)
  assert.equal(f.calls.at(-1)?.p_status, "aborted")
  f.state.playStatus = 200
  f.state.purchase.externalAccountIdentifiers.obfuscatedExternalAccountId = user
  assert.equal((await f.invoke()).status, 409)
  assert.equal(f.trace.filter((t) => t === "oauth").length, 3)
  assert.equal(f.calls.at(-1)?.p_status, "aborted")
  f.state.purchase.externalAccountIdentifiers.obfuscatedExternalAccountId = account
  f.state.committed = false
  assert.equal((await f.invoke()).status, 503)
})
