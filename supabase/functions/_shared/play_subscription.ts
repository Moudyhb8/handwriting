// Server-only Play Publisher lookup. This module cannot persist, unlock or acknowledge a purchase.
// The caller must take all options and the account binding from trusted server configuration.
// Never deserialize them from Android, a webhook payload or a local entitlement flag.
import { z } from "npm:zod@4.1.12"

const app = "com.handscript.app"
const origin = "https://androidpublisher.googleapis.com/androidpublisher/v3/applications/"
const maximumBytes = 64 * 1024
const timestamp = z.iso.datetime({ offset: true })
  .regex(/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,9})?(?:Z|[+-]\d{2}:\d{2})$/)
const item = z.object({
  productId: z.string().min(1),
  offerDetails: z.object({ basePlanId: z.string().min(1) }),
  expiryTime: timestamp,
  latestSuccessfulOrderId: z.string().trim().min(1),
  autoRenewingPlan: z.object({ autoRenewEnabled: z.boolean() }),
  prepaidPlan: z.null().optional(),
})
// SubscriptionPurchaseV2 does not normally echo packageName. The fixed lookup path binds
// the package. Check any future echoed value and ignore unrelated fields, including PII.
const summary = z.object({
  packageName: z.literal(app).optional(),
  subscriptionState: z.string(),
  testPurchase: z.object({}).nullish(),
  linkedPurchaseToken: z.string().min(1).nullish(),
  externalAccountIdentifiers: z.object({ obfuscatedExternalAccountId: z.string().min(1) }),
})
const eligible = z.object({
  startTime: timestamp,
  acknowledgementState: z.enum(["ACKNOWLEDGEMENT_STATE_PENDING", "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED"]),
  lineItems: z.array(item).length(1),
})

export interface PlayServer {
  // Inject a server-side OAuth credential provider and a trusted HTTPS fetch implementation.
  accessToken: (signal: AbortSignal) => Promise<string>
  send: typeof fetch
  environment: "license-test" | "production"
  offers: readonly { productId: string; basePlanId: string }[]
  now?: () => number
}

export interface AccountBinding {
  expectedAccountId: string // server-generated opaque identifier for the signed-in user
  // Authoritative local check before lookup. Repeat atomically when consuming a candidate.
  ownership: "unclaimed" | "same_account" | "other_account" | "revoked" | "replaced"
}

type Failure =
  | "invalid_input"
  | "binding_conflict"
  | "revoked"
  | "unavailable"
  | "publisher_denied"
  | "not_found"
  | "invalid_response"
  | "environment_mismatch"
  | "pending"
  | "inactive"
  | "unsupported_state"
  | "wrong_offer"
  | "outside_period"
  | "linked_review"

export type PlayCheck =
  | { kind: "blocked"; reason: Failure }
  | {
    kind: "requires_atomic_binding"
    environment: PlayServer["environment"]
    productId: string
    basePlanId: string
    expiresAtMs: number
    status: "active" | "grace" | "canceled"
    acknowledgementPending: boolean
  }

function block(reason: Failure): PlayCheck {
  return { kind: "blocked", reason }
}

async function boundedJSON(response: Response): Promise<unknown> {
  const size = response.headers.get("content-length")
  const mime = response.headers.get("content-type")?.split(";")[0].trim().toLowerCase()
  if (!response.body || mime !== "application/json" || (size && Number(size) > maximumBytes)) {
    await response.body?.cancel()
    return null
  }
  const reader = response.body.getReader()
  const bytes = new Uint8Array(maximumBytes)
  let length = 0
  try {
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      if (length + value.length > maximumBytes) {
        await reader.cancel()
        return null
      }
      bytes.set(value, length)
      length += value.length
    }
  } finally {
    reader.releaseLock()
  }
  try {
    return JSON.parse(new TextDecoder("utf-8", { fatal: true }).decode(bytes.subarray(0, length)))
  } catch {
    return null
  }
}

function inspect(raw: unknown, account: string, rules: PlayServer): PlayCheck {
  const header = summary.safeParse(raw)
  if (!header.success) return block("invalid_response")
  const p = header.data
  if (p.externalAccountIdentifiers.obfuscatedExternalAccountId !== account) return block("binding_conflict")
  if ((p.testPurchase != null) !== (rules.environment === "license-test")) return block("environment_mismatch")
  let status: "active" | "grace" | "canceled"
  switch (p.subscriptionState) {
    case "SUBSCRIPTION_STATE_ACTIVE":
      status = "active"
      break
    case "SUBSCRIPTION_STATE_IN_GRACE_PERIOD":
      status = "grace"
      break
    case "SUBSCRIPTION_STATE_CANCELED":
      status = "canceled"
      break
    case "SUBSCRIPTION_STATE_PENDING":
      return block("pending")
    case "SUBSCRIPTION_STATE_PENDING_PURCHASE_CANCELED":
    case "SUBSCRIPTION_STATE_ON_HOLD":
    case "SUBSCRIPTION_STATE_EXPIRED":
    case "SUBSCRIPTION_STATE_PAUSED":
      return block("inactive")
    default:
      return block("unsupported_state")
  }
  // An upgrade must first reconcile the previous token and its owner. No raw token escapes.
  if (p.linkedPurchaseToken != null) return block("linked_review")
  const data = eligible.safeParse(raw)
  if (!data.success) return block("invalid_response")
  const purchase = data.data
  const line = purchase.lineItems[0]
  if (
    !rules.offers.some((x) => x.productId === line.productId && x.basePlanId === line.offerDetails.basePlanId)
  ) {
    return block("wrong_offer")
  }
  if (line.autoRenewingPlan.autoRenewEnabled !== (status !== "canceled")) return block("invalid_response")
  const now = rules.now ? rules.now() : Date.now()
  const start = Date.parse(purchase.startTime)
  const expiresAtMs = Date.parse(line.expiryTime)
  if (
    !Number.isSafeInteger(now) || !Number.isFinite(start) || !Number.isFinite(expiresAtMs) ||
    start > now || expiresAtMs <= now
  ) return block("outside_period")
  return {
    kind: "requires_atomic_binding",
    environment: rules.environment,
    productId: line.productId,
    basePlanId: line.offerDetails.basePlanId,
    expiresAtMs,
    status,
    acknowledgementPending: purchase.acknowledgementState === "ACKNOWLEDGEMENT_STATE_PENDING",
  }
}

// Only public entry point. A client cannot supply a purchase JSON document or choose the origin.
// Never log the URL, response, credential, account ID, provider exceptions or purchase token.
export async function checkPlaySubscription(
  purchaseToken: string,
  binding: AccountBinding,
  server: PlayServer,
  cancel?: AbortSignal,
): Promise<PlayCheck> {
  if (binding.ownership === "revoked" || binding.ownership === "replaced") return block("revoked")
  if (binding.ownership !== "unclaimed" && binding.ownership !== "same_account") {
    return block("binding_conflict")
  }
  const account = binding.expectedAccountId
  if (
    typeof account !== "string" || !/^[a-zA-Z0-9_-]{1,64}$/.test(account) ||
    typeof purchaseToken !== "string" || !/^[\x21-\x7e]{1,4096}$/.test(purchaseToken) ||
    purchaseToken === "." || purchaseToken === ".." ||
    !["license-test", "production"].includes(server.environment) || !server.offers.length
  ) {
    return block("invalid_input")
  }
  const url = origin + app + "/purchases/subscriptionsv2/tokens/" + encodeURIComponent(purchaseToken)
  try {
    const deadline = AbortSignal.timeout(8000)
    const signal = cancel ? AbortSignal.any([cancel, deadline]) : deadline
    if (signal.aborted) return block("unavailable")
    const access = await server.accessToken(signal)
    if (typeof access !== "string" || !access || /\s/.test(access) || signal.aborted) {
      return block("unavailable")
    }
    const response = await server.send(url, {
      method: "GET",
      signal,
      redirect: "error",
      cache: "no-store",
      headers: { Authorization: "Bearer " + access, Accept: "application/json" },
    })
    if (response.redirected || (response.url && response.url !== url) || response.status !== 200) {
      await response.body?.cancel()
      if (response.status === 401 || response.status === 403) return block("publisher_denied")
      if (response.status === 404 || response.status === 410) return block("not_found")
      return block("unavailable")
    }
    const raw = await boundedJSON(response)
    if (signal.aborted) return block("unavailable")
    return inspect(raw, account, server)
  } catch {
    return block("unavailable")
  }
}
