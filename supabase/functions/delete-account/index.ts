import { removeAccount } from "./handler.ts"

Deno.serve(request => removeAccount(request,
  Deno.env.get("SUPABASE_URL") ?? "",
  Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? ""
))
