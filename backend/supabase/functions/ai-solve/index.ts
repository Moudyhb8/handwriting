// Supabase Edge Function: secure OpenAI proxy for exercise solving.
// Deploy only after setting OPENAI_API_KEY as a secret.
// Never embed the OpenAI key in the Android app.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type, x-idempotency-key",
};

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
    const supabaseAnon = Deno.env.get("SUPABASE_ANON_KEY")!;
    const serviceRole = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
    const openaiKey = Deno.env.get("OPENAI_API_KEY");
    if (!openaiKey) {
      return json({ error: "OPENAI_API_KEY not configured" }, 503);
    }

    const authHeader = req.headers.get("Authorization");
    if (!authHeader) return json({ error: "Missing Authorization" }, 401);

    const supabase = createClient(supabaseUrl, supabaseAnon, {
      global: { headers: { Authorization: authHeader } },
    });
    const { data: userData, error: userError } = await supabase.auth.getUser();
    if (userError || !userData.user) return json({ error: "Unauthorized" }, 401);

    const body = await req.json();
    const documentText = String(body.documentText ?? "").slice(0, 20000);
    const pageEstimate = Math.min(Math.max(Number(body.pageEstimate ?? 1) || 1, 1), 20);
    const idempotencyKey = req.headers.get("x-idempotency-key") ?? crypto.randomUUID();

    if (!documentText.trim()) {
      return json({ error: "documentText is required" }, 400);
    }

    const { data: existing } = await supabase
      .from("ai_requests")
      .select("response, status")
      .eq("user_id", userData.user.id)
      .eq("idempotency_key", idempotencyKey)
      .maybeSingle();
    if (existing?.status === "completed" && existing.response) {
      return json(existing.response, 200);
    }

    const admin = serviceRole
      ? createClient(supabaseUrl, serviceRole)
      : supabase;

    // Atomic-ish deduction: read → check → update with remaining guard.
    const { data: sub } = await admin
      .from("subscriptions")
      .select("pages_remaining, status, monthly_page_allowance")
      .eq("user_id", userData.user.id)
      .maybeSingle();
    if (!sub || sub.pages_remaining < pageEstimate) {
      return json({ error: "Page allowance exhausted" }, 402);
    }

    const model = Deno.env.get("OPENAI_MODEL") ?? "gpt-4.1-mini";
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 85_000);
    let openaiResponse: Response;
    try {
      openaiResponse = await fetch("https://api.openai.com/v1/chat/completions", {
        method: "POST",
        signal: controller.signal,
        headers: {
          Authorization: `Bearer ${openaiKey}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          model,
          response_format: { type: "json_object" },
          messages: [
            {
              role: "system",
              content:
                "You are an educational tutor. Return JSON with schemaVersion, documentId, detectedLanguage, subject, exercises[], warnings[]. Each exercise needs exerciseId, recognizedQuestion, assumptions[], steps[{stepNumber, explanation, mathLatex}], finalResult, finalMathLatex, verification, uncertainty, warnings[]. Support multiple exercises when present. Be careful and mark uncertainty. Do not claim absolute correctness.",
            },
            {
              role: "user",
              content: JSON.stringify({
                documentText,
                subjectHint: body.subjectHint ?? null,
                languageHint: body.languageHint ?? null,
              }),
            },
          ],
        }),
      });
    } catch (err) {
      clearTimeout(timeout);
      return json({ error: "Upstream AI timeout/network", detail: String(err) }, 504);
    } finally {
      clearTimeout(timeout);
    }

    if (!openaiResponse.ok) {
      const errText = await openaiResponse.text();
      const status = openaiResponse.status === 429 ? 429 : 502;
      return json({ error: "Upstream AI failure", detail: errText.slice(0, 500) }, status);
    }

    const completion = await openaiResponse.json();
    const content = completion.choices?.[0]?.message?.content ?? "{}";
    let parsed: Record<string, unknown>;
    try {
      parsed = JSON.parse(content);
    } catch {
      return json({ error: "Malformed AI JSON" }, 502);
    }

    if (!Array.isArray(parsed.exercises) || parsed.exercises.length === 0) {
      return json({ error: "AI response missing exercises" }, 502);
    }

    const inputTokens = completion.usage?.prompt_tokens ?? 0;
    const outputTokens = completion.usage?.output_tokens ?? completion.usage?.completion_tokens ?? 0;

    // Deduct pages only after a valid response. Guard against concurrent overspend.
    const { data: deducted, error: deductError } = await admin
      .from("subscriptions")
      .update({
        pages_remaining: sub.pages_remaining - pageEstimate,
        updated_at: new Date().toISOString(),
      })
      .eq("user_id", userData.user.id)
      .gte("pages_remaining", pageEstimate)
      .select("pages_remaining")
      .maybeSingle();

    if (deductError || !deducted) {
      return json({ error: "Usage deduction failed" }, 409);
    }

    await admin.from("usage_events").insert({
      user_id: userData.user.id,
      event_type: "ai_solve",
      pages_delta: -pageEstimate,
      metadata: { idempotency_key: idempotencyKey, model },
    });

    await supabase.from("ai_requests").upsert({
      user_id: userData.user.id,
      idempotency_key: idempotencyKey,
      model,
      input_tokens: inputTokens,
      output_tokens: outputTokens,
      status: "completed",
      response: parsed,
    });

    return json(parsed, 200);
  } catch (error) {
    return json({ error: "Unexpected error", detail: String(error) }, 500);
  }
});

function json(payload: unknown, status = 200) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}
