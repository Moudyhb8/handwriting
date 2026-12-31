import { makePushHandler } from "./handler.ts"

Deno.serve(makePushHandler({
  origin: (Deno.env.get("SUPABASE_URL") ?? "").replace(/\/$/, ""),
  role: Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "",
  environment: Deno.env.get("PLAY_ENVIRONMENT") ?? "",
  publisher: Deno.env.get("PLAY_SERVICE_ACCOUNT_JSON") ?? "",
  subscription: Deno.env.get("PLAY_PUSH_SUBSCRIPTION") ?? "",
  email: Deno.env.get("PLAY_PUSH_SERVICE_ACCOUNT") ?? "",
}))
