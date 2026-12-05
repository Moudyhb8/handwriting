// Validates Play / RevenueCat style entitlement callbacks and updates subscriptions.
// Deploy with SUPABASE_SERVICE_ROLE_KEY. Do not expose this URL without a shared secret.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-webhook-secret",
};

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  const expected = Deno.env.get("BILLING_WEBHOOK_SECRET") ?? Deno.env.get("REVENUECAT_WEBHOOK_SECRET");
  const provided = req.headers.get("x-webhook-secret");
  if (!expected || provided !== expected) {
    return json({ error: "Unauthorized webhook" }, 401);
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
  const serviceRole = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!serviceRole) return json({ error: "Service role missing" }, 503);
  const admin = createClient(supabaseUrl, serviceRole);

  try {
    const body = await req.json();
    const userId = String(body.userId ?? body.app_user_id ?? "");
    const entitlement = String(body.entitlement ?? body.entitlement_id ?? "premium");
    const status = String(body.status ?? "active");
    const pages = Number(body.monthly_page_allowance ?? 40);
    if (!userId) return json({ error: "userId required" }, 400);

    if (status === "active" || status === "renewed") {
      await admin.from("subscriptions").upsert({
        user_id: userId,
        entitlement,
        provider: String(body.provider ?? "play"),
        provider_customer_id: body.provider_customer_id ?? null,
        status: "active",
        monthly_page_allowance: pages,
        pages_remaining: pages,
        current_period_end: body.current_period_end ?? null,
        updated_at: new Date().toISOString(),
      });
      await admin.from("usage_events").insert({
        user_id: userId,
        event_type: "subscription_renew",
        pages_delta: pages,
        metadata: body,
      });
    } else if (status === "expired" || status === "cancelled") {
      await admin.from("subscriptions").upsert({
        user_id: userId,
        entitlement: "free",
        provider: String(body.provider ?? "play"),
        status: "inactive",
        monthly_page_allowance: 3,
        pages_remaining: 3,
        updated_at: new Date().toISOString(),
      });
    }

    return json({ ok: true });
  } catch (error) {
    return json({ error: "Webhook failure", detail: String(error) }, 500);
  }
});

function json(payload: unknown, status = 200) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}
