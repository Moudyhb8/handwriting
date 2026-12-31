import { z } from "npm:zod@4.1.12"
import { receivePlayNotification } from "../_shared/play_rtdn.ts"
import { readBoundedJson } from "../_shared/bounded_json.ts"
import { publisherCredentials } from "../_shared/play_publisher.ts"
import { googlePushIdentity } from "./identity.ts"

export type PushConfig = {
  origin: string
  role: string
  environment: string
  publisher: string
  subscription: string
  email: string
}
const respond = (status: number) => new Response(null, { status, headers: { "Cache-Control": "no-store" } })
const offer = z.object({ productId: z.string().min(1).max(150), basePlanId: z.string().min(1).max(150) })
export function makePushHandler(config: PushConfig, send: typeof fetch = fetch) {
  const { origin, role, environment, subscription, email } = config
  const verifyIdentity = googlePushIdentity(send)
  const credentials = publisherCredentials(config.publisher, send)
  const audience = origin + "/functions/v1/play-rtdn"
  return async (request: Request) => {
    if (request.method !== "POST") return respond(405)
    if (
      !/^https:\/\/[a-z0-9]{20}\.supabase\.co$/.test(origin) || !role || /\s/.test(role) ||
      !/^projects\/[a-z0-9-]+\/subscriptions\/[A-Za-z0-9._~-]+$/.test(subscription) ||
      !/^[a-z0-9._-]+@[a-z0-9.-]+\.iam\.gserviceaccount\.com$/.test(email) ||
      (environment !== "license-test" && environment !== "production")
    ) return respond(503)
    const publisher = await credentials
    if (!publisher) return respond(503)
    const auth = request.headers.get("authorization")
    if (!auth) return respond(401)
    const signal = AbortSignal.any([request.signal, AbortSignal.timeout(15000)])
    const input = await readBoundedJson(request, 32768, signal).catch(() => null)
    if (!input) return respond(400)
    const rpc = async (name: string, args: Record<string, unknown>, deadline: AbortSignal) => {
      const url = origin + "/rest/v1/rpc/" + name
      const res = await send(url, {
        method: "POST",
        signal: deadline,
        redirect: "error",
        cache: "no-store",
        headers: { apikey: role, Authorization: "Bearer " + role, "Content-Type": "application/json" },
        body: JSON.stringify(args),
      })
      if (res.status !== 200 || res.redirected || (res.url && res.url !== url)) throw Error()
      return readBoundedJson(res, 32768, deadline)
    }
    const offers: z.infer<typeof offer>[] = []
    const raw = new TextEncoder().encode(JSON.stringify(input))
    const result = await receivePlayNotification(raw, auth, {
      audience,
      serviceAccount: email,
      subscription,
      verifyIdentity,
      publisher: { ...publisher, environment, offers },
      begin: async (event, abort) => {
        const bytes = new TextEncoder().encode(JSON.stringify([environment, subscription, event.messageId]))
        const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", bytes))
        const hash = Array.from(digest, (b) => b.toString(16).padStart(2, "0")).join("")
        const pending = await rpc("play_notice_begin", {
          p_environment: environment,
          p_fingerprint: event.fingerprint,
          p_event: hash,
        }, abort)
        if (pending === "duplicate") return pending
        const batch = z.object({ offers: z.array(offer).min(1).max(32) }).parse(pending)
        offers.push(...batch.offers)
        return pending
      },
      record: async (lease, check, abort) => {
        const active = check.kind === "requires_atomic_binding" ? check : null
        return await rpc("play_notice_record", {
          p_lease: lease,
          p_status: active?.status ?? "inactive",
          p_product: active?.productId ?? null,
          p_base_plan: active?.basePlanId ?? null,
          p_expires_at: active ? new Date(active.expiresAtMs).toISOString() : null,
          p_ack_pending: active?.acknowledgementPending ?? null,
        }, abort) === true
      },
      release: async (lease, abort) => {
        await rpc("play_notice_release", { p_lease: lease }, abort)
      },
    }, signal)
    // Acknowledge only recorded subscriptions and tests. Route other payloads to bounded retries/DLQ.
    if (["test", "rechecked", "duplicate"].includes(result)) return respond(204)
    return respond(result === "rejected" ? 401 : 503)
  }
}
