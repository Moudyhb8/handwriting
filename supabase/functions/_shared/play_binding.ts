// Trusted worker only. This file defines no public endpoint and grants no client entitlement.
import { z } from "npm:zod@4.1.12"
import { checkPlaySubscription, type PlayServer } from "./play_subscription.ts"

const pendingCheck = z.object({
  ticket: z.uuid(),
  account: z.uuid(),
  ownership: z.enum(["unclaimed", "same_account"]),
})

export type PlayRpc = (
  name: "play_begin" | "play_settle",
  parameters: Record<string, string | boolean | null>,
) => Promise<unknown>

type Outcome =
  | { kind: "recorded"; acknowledgementPending: boolean }
  | { kind: "blocked"; reason: "invalid_input" | "not_eligible" | "not_committed" | "unavailable" }

// The owner MUST come from a verified server session. Do not bind a user ID supplied by Android.
// The RPC adapter must throw on transport/PostgREST errors and return only the scalar JSON result.
export async function verifyAndBind(
  owner: string,
  purchaseToken: string,
  trustedServer: PlayServer,
  rpc: PlayRpc,
  cancel?: AbortSignal,
): Promise<Outcome> {
  const valid = z.uuid().safeParse(owner).success && typeof purchaseToken === "string" &&
    /^[\x21-\x7e]{1,4096}$/.test(purchaseToken) && purchaseToken !== "." && purchaseToken !== ".."
  if (!valid) return { kind: "blocked", reason: "invalid_input" }
  if (cancel?.aborted) return { kind: "blocked", reason: "unavailable" }
  try {
    const input = new TextEncoder().encode(purchaseToken)
    const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", input))
    const key = {
      p_owner: owner,
      p_fingerprint: Array.from(digest, (n) => n.toString(16).padStart(2, "0")).join(""),
      p_environment: trustedServer.environment,
    }
    const pending = pendingCheck.safeParse(await rpc("play_begin", key))
    if (!pending.success) return { kind: "blocked", reason: "not_eligible" }
    const checked = await checkPlaySubscription(
      purchaseToken,
      {
        expectedAccountId: pending.data.account,
        ownership: pending.data.ownership,
      },
      trustedServer,
      cancel,
    )
    const request = { ...key, p_ticket: pending.data.ticket }
    if (checked.kind === "blocked" || cancel?.aborted || checked.environment !== key.p_environment) {
      // Only a definitive publisher state can suspend. Timeouts and account conflicts never do.
      const suspend = checked.kind === "blocked" &&
        (checked.reason === "inactive" || checked.reason === "pending") && !cancel?.aborted
      await rpc("play_settle", {
        ...request,
        p_status: suspend ? "inactive" : "aborted",
        p_product: null,
        p_base_plan: null,
        p_expires_at: null,
        p_ack_pending: null,
      })
      if (
        cancel?.aborted || (checked.kind === "blocked" &&
          ["unavailable", "publisher_denied", "invalid_response"].includes(checked.reason))
      ) {
        return { kind: "blocked", reason: "unavailable" }
      }
      return { kind: "blocked", reason: "not_eligible" }
    }
    const committed = await rpc("play_settle", {
      ...request,
      p_status: checked.status,
      p_product: checked.productId,
      p_base_plan: checked.basePlanId,
      p_expires_at: new Date(checked.expiresAtMs).toISOString(),
      p_ack_pending: checked.acknowledgementPending,
    })
    if (committed !== true) return { kind: "blocked", reason: "not_committed" }
    return { kind: "recorded", acknowledgementPending: checked.acknowledgementPending }
  } catch {
    // The receipt may have committed even if the HTTP response was lost. Never infer delivery here.
    return { kind: "blocked", reason: "unavailable" }
  }
}
