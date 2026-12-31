// Server library only. No listener, JWT decoder, account creation or premium grant.
// A notification is a hint to look up an already bound purchase. Never persist its raw body.
import { z } from "npm:zod@4.1.12"
import { checkPlaySubscription, type PlayCheck, type PlayServer } from "./play_subscription.ts"

const packageName = "com.handscript.app"
const claims = z.object({
  iss: z.enum(["https://accounts.google.com", "accounts.google.com"]),
  email: z.string().min(1),
  email_verified: z.literal(true),
  aud: z.string().min(1),
  exp: z.number().int().positive(),
  iat: z.number().int().positive(),
})
const messageId = z.string().regex(/^[A-Za-z0-9._-]{1,128}$/)
const push = z.object({
  subscription: z.string().min(1),
  message: z.object({
    messageId: messageId.optional(),
    message_id: messageId.optional(),
    data: z.string().min(4).max(24 * 1024).regex(/^[a-zA-Z0-9+/]+={0,2}$/),
  }),
})
const timestamp = z.union([z.number(), z.string().regex(/^\d{1,16}$/).transform(Number)])
  .refine((value) => Number.isSafeInteger(value) && value > 0)
const notice = z.object({
  version: z.literal("1.0"),
  packageName: z.literal(packageName),
  eventTimeMillis: timestamp,
  testNotification: z.object({ version: z.literal("1.0") }).optional(),
  subscriptionNotification: z.object({
    version: z.literal("1.0"),
    notificationType: z.number().int().positive(),
    purchaseToken: z.string().regex(/^[\x21-\x7e]{1,4096}$/).refine((t) => t !== "." && t !== ".."),
  }).optional(),
  voidedPurchaseNotification: z.unknown().optional(),
  pendingRefundReviewNotification: z.unknown().optional(),
  oneTimeProductNotification: z.unknown().optional(),
})
const reservation = z.object({
  lease: z.uuid(),
  account: z.uuid(),
  ownership: z.literal("same_account"),
})

type Rechecked =
  | Extract<PlayCheck, { kind: "requires_atomic_binding" }>
  | { kind: "blocked"; reason: "inactive" | "pending" }
type EventKey = {
  environment: PlayServer["environment"]
  subscription: string
  messageId: string
  fingerprint: string
}
export interface RtdnServer {
  // All configuration and dependencies must come from an internal worker.
  publisher: PlayServer
  subscription: string
  audience: string
  serviceAccount: string
  // A trusted OIDC verifier must validate Google's signature and token validity
  // before returning claims. Return null for invalid tokens, throw on outages.
  verifyIdentity: (jwt: string, signal: AbortSignal) => Promise<unknown>
  // Atomically deduplicate by (environment, subscription, messageId), then lease
  // only an existing, non-revoked account binding for this purchase fingerprint.
  // Never create a first purchase binding from a notification. Leases must expire.
  begin: (event: EventKey, signal: AbortSignal) => Promise<unknown>
  // Commit only under the current lease and unchanged account mapping. A true
  // result means the recheck was recorded and the event id marked done atomically.
  record: (lease: string, check: Rechecked, signal: AbortSignal) => Promise<boolean>
  release: (lease: string, signal: AbortSignal) => Promise<void>
}

export type RtdnResult = "rejected" | "test" | "unsupported" | "duplicate" | "retry" | "rechecked"

function decode(bytes: Uint8Array) {
  return JSON.parse(new TextDecoder("utf-8", { fatal: true }).decode(bytes))
}

function parsePush(input: Uint8Array, subscription: string) {
  try {
    const envelope = push.parse(decode(input))
    if (envelope.subscription !== subscription) return null
    const m = envelope.message
    const id = m.messageId ?? m.message_id
    if (!id || (m.message_id && m.message_id !== id)) return null
    const raw = atob(m.data)
    if (btoa(raw) !== m.data) return null
    const body = notice.parse(decode(Uint8Array.from(raw, (c) => c.charCodeAt(0))))
    const kinds = [
      body.subscriptionNotification,
      body.testNotification,
      body.voidedPurchaseNotification,
      body.pendingRefundReviewNotification,
      body.oneTimeProductNotification,
    ]
    if (kinds.filter((value) => value !== undefined).length !== 1) return null
    return { id, body }
  } catch {
    return null
  }
}

// The HTTP gateway must also enforce the byte cap while reading the request stream.
export async function receivePlayNotification(
  body: Uint8Array,
  authorization: string,
  server: RtdnServer,
  cancel?: AbortSignal,
): Promise<RtdnResult> {
  const credential = /^Bearer ([^\s]{1,8192})$/i.exec(authorization)
  if (!credential || !body.byteLength || body.byteLength > 32 * 1024) return "rejected"
  const timer = AbortSignal.timeout(12000)
  const signal = cancel ? AbortSignal.any([cancel, timer]) : timer
  let lease: string | undefined
  try {
    signal.throwIfAborted()
    const auth = claims.safeParse(await server.verifyIdentity(credential[1], signal))
    const now = Math.floor((server.publisher.now?.() ?? Date.now()) / 1000)
    if (
      !auth.success || !Number.isSafeInteger(now) || auth.data.email !== server.serviceAccount ||
      auth.data.aud !== server.audience || auth.data.exp <= now || auth.data.iat > now
    ) return "rejected"
    signal.throwIfAborted()
    const event = parsePush(body, server.subscription)
    if (!event) return "rejected"
    if (event.body.testNotification) return "test"
    // A refund can concern a past renewal. Only a fresh subscription lookup determines access.
    const voided = z.object({
      productType: z.literal(1),
      orderId: z.string().min(1),
      refundType: z.union([z.literal(1), z.literal(2)]),
      purchaseToken: z.string().regex(/^[\x21-\x7e]{1,4096}$/).refine((t) => t !== "." && t !== ".."),
    }).safeParse(event.body.voidedPurchaseNotification)
    const token = event.body.subscriptionNotification?.purchaseToken ??
      (voided.success ? voided.data.purchaseToken : undefined)
    if (!token) return "unsupported"
    const hash = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(token)))
    const fingerprint = Array.from(hash, (n) => n.toString(16).padStart(2, "0")).join("")
    signal.throwIfAborted()
    const pending = await server.begin({
      subscription: server.subscription,
      messageId: event.id,
      environment: server.publisher.environment,
      fingerprint,
    }, signal)
    if (pending === "duplicate") return "duplicate"
    const bound = reservation.safeParse(pending)
    if (!bound.success) return "retry"
    lease = bound.data.lease
    const checked = await checkPlaySubscription(
      token,
      {
        expectedAccountId: bound.data.account,
        ownership: bound.data.ownership,
      },
      server.publisher,
      signal,
    )
    signal.throwIfAborted()
    let review: Rechecked
    if (checked.kind === "blocked") {
      if (checked.reason !== "inactive" && checked.reason !== "pending") return "retry"
      review = { kind: "blocked", reason: checked.reason }
    } else review = checked
    if (await server.record(lease, review, signal) !== true) return "retry"
    lease = undefined
    return "rechecked"
  } catch {
    return "retry"
  } finally {
    if (lease) {
      // Only a still-open lease may be released, even after an uncertain write.
      try {
        await server.release(lease, AbortSignal.timeout(2000))
      } catch { /* expiry handles loss */ }
    }
  }
}
