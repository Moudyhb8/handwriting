// Internal worker only. No HTTP entry point, no delivery flag from a client or notification.
// Never acknowledge from a receipt alone. The grant system must first prove durable delivery.
import { type PlayRpc, verifyAndBind } from "./play_binding.ts"
import type { PlayServer } from "./play_subscription.ts"

export type DeliveryKey = {
  owner: string
  fingerprint: string
  environment: PlayServer["environment"]
  product: string
  basePlan: string
  expiresAt: string
}

// The trusted implementation must atomically recheck the active account and exact Play
// binding, require a durable delivered entitlement, and reserve an exclusive, expiring
// acknowledgement attempt. It must not issue an entitlement or transfer ownership.
export type ReserveAfterDelivery = (key: DeliveryKey, signal: AbortSignal) => Promise<boolean>

export async function acknowledgeDeliveredSubscription(
  owner: string,
  purchaseToken: string,
  publisher: PlayServer,
  rpc: PlayRpc,
  reserveAfterDelivery: ReserveAfterDelivery,
  cancel?: AbortSignal,
): Promise<"confirmed" | "skipped" | "retry"> {
  const timeout = AbortSignal.timeout(24000)
  const signal = cancel ? AbortSignal.any([cancel, timeout]) : timeout
  try {
    let key: DeliveryKey | undefined
    const checkedRpc: PlayRpc = async (name, args) => {
      const result = await rpc(name, args)
      if (
        name === "play_settle" && result === true && args.p_status === "active" &&
        args.p_ack_pending === true && typeof args.p_product === "string" &&
        typeof args.p_base_plan === "string" && typeof args.p_expires_at === "string" &&
        typeof args.p_fingerprint === "string"
      ) {
        key = {
          owner,
          environment: publisher.environment,
          product: args.p_product,
          basePlan: args.p_base_plan,
          expiresAt: args.p_expires_at,
          fingerprint: args.p_fingerprint,
        }
      }
      return result
    }
    const before = await verifyAndBind(owner, purchaseToken, publisher, checkedRpc, signal)
    if (before.kind === "blocked") return before.reason === "not_eligible" ? "skipped" : "retry"
    if (!before.acknowledgementPending) return "confirmed"
    if (!key || key.product === "." || key.product === "..") return "skipped"
    const product = encodeURIComponent(key.product)
    const access = await publisher.accessToken(signal)
    if (!access || /\s/.test(access)) return "retry"
    signal.throwIfAborted()
    if (await reserveAfterDelivery(key, signal) !== true) return "skipped"
    signal.throwIfAborted()
    const url =
      "https://androidpublisher.googleapis.com/androidpublisher/v3/applications/com.handscript.app" +
      "/purchases/subscriptions/" + product + "/tokens/" + encodeURIComponent(purchaseToken) +
      ":acknowledge"
    const response = await publisher.send(url, {
      method: "POST",
      body: "{}",
      redirect: "error",
      cache: "no-store",
      signal,
      headers: { "Content-Type": "application/json", "Authorization": "Bearer " + access },
    })
    await response.body?.cancel()
    if (
      response.redirected || (response.url && response.url !== url) ||
      (response.status !== 200 && response.status !== 204)
    ) return "retry"
    // A successful POST alone is insufficient. Verify again even on a later retry after timeout.
    const after = await verifyAndBind(owner, purchaseToken, publisher, rpc, signal)
    return after.kind === "recorded" && !after.acknowledgementPending ? "confirmed" : "retry"
  } catch {
    return "retry"
  }
}
