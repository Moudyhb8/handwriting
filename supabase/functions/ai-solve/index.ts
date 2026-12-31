import { solveWorksheet } from "./handler.ts"

Deno.serve(request => solveWorksheet(
  request,
  Deno.env.get("SUPABASE_URL") ?? "",
  Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "",
  Deno.env.get("OPENAI_API_KEY") ?? "",
  fetch,
  Deno.env.get("PLAY_PLAN_ENVIRONMENT") ?? "",
))
