// Loopback-only runner for the production handler if the CLI Edge runtime is unavailable.
import { removeAccount } from "../functions/delete-account/handler.ts"

const key = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")
if (!key) throw new Error("Missing local service configuration")
Deno.serve({ hostname: "127.0.0.1", port: 55431, onListen: () => {} }, request =>
  new URL(request.url).pathname === "/functions/v1/delete-account"
    ? removeAccount(request, "http://127.0.0.1:54321", key)
    : new Response(null, {status: 404})
)
