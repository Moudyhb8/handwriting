import { z } from "npm:zod@4.1.12"
import { verifyAndBind } from "../_shared/play_binding.ts"
import { acknowledgeDeliveredSubscription } from "../_shared/play_acknowledge.ts"
import { playJson, publisherCredentials } from "../_shared/play_publisher.ts"

const input = z.discriminatedUnion("action", [
  z.strictObject({ action: z.literal("entitlement") }),
  z.strictObject({ action: z.literal("account") }),
  z.strictObject({
    action: z.literal("verify"),
    purchaseToken: z.string().regex(/^[\x21-\x7e]{1,4096}$/)
      .refine((t) => t !== "." && t !== ".."),
  }),
])
const owner = z.object({
  id: z.uuid(),
  email_confirmed_at: z.string().trim().min(1),
  is_anonymous: z.literal(false).optional(),
})
const ready = z.object({
  account: z.uuid(),
  offers: z.array(z.object({
    productId: z.string().trim().min(1).max(150),
    basePlanId: z.string().trim().min(1).max(150),
  })).min(1).max(32),
})
const reply = (status: number, data: unknown) =>
  Response.json(data, { status, headers: { "Cache-Control": "no-store" } })
const fail = (status: number, error: string) => reply(status, { error })
const offline = () => fail(503, "play_unavailable")

export interface PlayConfig {
  supabaseUrl: string
  serviceRoleKey: string
  environment: string
  planEnvironment?: string
  serviceAccountJson: string
}

// Only the function process creates this handler. Never take config from an HTTP request.
export function makePlayHandler(config: PlayConfig, send: typeof fetch = fetch) {
  const origin = config.supabaseUrl.replace(/\/$/, "")
  const service = config.serviceRoleKey
  const environment = config.environment
  const planEnvironment = config.planEnvironment
  const configured = /^https:\/\/[a-z0-9]{20}\.supabase\.co$/.test(origin) &&
    Boolean(service) && !/\s/.test(service) && config.serviceAccountJson.length > 0
  const credentials = configured ? publisherCredentials(config.serviceAccountJson, send) : null

  return async function verify(request: Request): Promise<Response> {
    if (request.method !== "POST") return fail(405, "method")
    if (!credentials || (environment !== "license-test" && environment !== "production")) return offline()
    if (planEnvironment && planEnvironment !== environment) return offline()
    const auth = request.headers.get("authorization") ?? ""
    if (!/^Bearer [^\s]{1,8192}$/i.test(auth)) return fail(401, "unauthorized")
    const signal = AbortSignal.any([request.signal, AbortSignal.timeout(18000)])
    try {
      const data = input.safeParse(await playJson(request, 16384, signal).catch(() => null))
      signal.throwIfAborted()
      if (!data.success) return fail(400, "invalid_input")
      const publisher = await credentials
      if (!publisher) return offline()
      const headers = { apikey: service, Authorization: auth, Accept: "application/json" }
      const url = origin + "/auth/v1/user"
      const user = await send(url, { method: "GET", redirect: "error", cache: "no-store", headers, signal })
      if (user.status !== 200 || user.redirected || (user.url && user.url !== url)) {
        await user.body?.cancel()
        return user.status === 401 || user.status === 403 ? fail(401, "unauthorized") : offline()
      }
      const identity = owner.safeParse(await playJson(user, 65536, signal))
      if (!identity.success) return fail(401, "unauthorized")
      const userId = identity.data.id

      const rpc = async (
        name:
          | "play_prepare"
          | "play_begin"
          | "play_settle"
          | "play_deliver"
          | "play_entitlement"
          | "play_reserve_ack",
        args: Record<string, unknown>,
      ) => {
        signal.throwIfAborted()
        const path = origin + "/rest/v1/rpc/" + name
        const response = await send(path, {
          method: "POST",
          redirect: "error",
          cache: "no-store",
          signal,
          headers: {
            apikey: service,
            Authorization: "Bearer " + service,
            "Content-Type": "application/json",
            Accept: "application/json",
          },
          body: JSON.stringify({ ...args, p_owner: userId, p_environment: environment }),
        })
        if (response.status !== 200 || response.redirected || (response.url && response.url !== path)) {
          await response.body?.cancel()
          throw Error()
        }
        return playJson(response, 65536, signal)
      }
      if (data.data.action === "entitlement") {
        if (!planEnvironment) return offline()
        const cap = z.number().int().nonnegative()
        const rights = z.strictObject({
          plan: z.enum(["free", "pro"]),
          pages: cap.max(150),
          remaining: cap.max(150),
          profiles: cap.min(1).max(5),
          localPdfs: cap.nullable(),
          paper: cap.nullable(),
          ink: cap.nullable(),
          advanced: z.boolean(),
          export: z.literal(true),
          ads: z.literal(false),
        }).safeParse(await rpc("play_entitlement", {}))
        if (!rights.success || rights.data.remaining > rights.data.pages) return offline()
        return reply(200, rights.data)
      }
      const context = await rpc("play_prepare", { p_verify: data.data.action === "verify" })
      if (z.strictObject({ limited: z.literal(true) }).safeParse(context).success) return fail(429, "limit")
      const catalog = ready.safeParse(context)
      if (!catalog.success) return offline()
      if (data.data.action === "account") return reply(200, { accountId: catalog.data.account })

      const trusted = {
        ...publisher,
        environment: environment as "license-test" | "production",
        offers: catalog.data.offers,
      }
      const token = data.data.purchaseToken
      const result = await verifyAndBind(userId, token, trusted, rpc, signal)
      signal.throwIfAborted()
      if (result.kind === "blocked") {
        if (result.reason === "invalid_input") return fail(400, "invalid_input")
        if (result.reason === "not_eligible") return fail(409, "verification_required")
        return offline()
      }
      // Only a separately enabled plan may deliver rights. No flag from Android can enable this.
      if (planEnvironment) {
        const bytes = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(token)))
        const fingerprint = Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("")
        if (await rpc("play_deliver", { p_fingerprint: fingerprint }) !== true) return offline()
        if (result.acknowledgementPending) {
          const outcome = await acknowledgeDeliveredSubscription(
            userId,
            token,
            trusted,
            rpc,
            async (key) => {
              if (key.fingerprint !== fingerprint) return false
              return await rpc("play_reserve_ack", {
                p_fingerprint: fingerprint,
                p_product: key.product,
                p_base_plan: key.basePlan,
                p_expires_at: key.expiresAt,
              }) === true
            },
            signal,
          )
          if (outcome !== "confirmed") return offline()
          return reply(200, { recorded: true, acknowledgementPending: false })
        }
      }
      // A check result is never a premium flag. Entitlements require an independent server lookup.
      return reply(200, { recorded: true, acknowledgementPending: result.acknowledgementPending })
    } catch {
      return signal.aborted ? fail(504, "timeout") : offline()
    }
  }
}
