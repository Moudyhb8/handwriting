import { makePlayHandler } from "./handler.ts"

Deno.serve(makePlayHandler({
  supabaseUrl: Deno.env.get("SUPABASE_URL") ?? "",
  serviceRoleKey: Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "",
  environment: Deno.env.get("PLAY_ENVIRONMENT") ?? "",
  planEnvironment: Deno.env.get("PLAY_PLAN_ENVIRONMENT") ?? "",
  serviceAccountJson: Deno.env.get("PLAY_SERVICE_ACCOUNT_JSON") ?? "",
}))
