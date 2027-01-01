import { accountFile } from "./handler.ts"

Deno.serve(request => accountFile(request,
  Deno.env.get("SUPABASE_URL") ?? "",
  Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? ""
))
