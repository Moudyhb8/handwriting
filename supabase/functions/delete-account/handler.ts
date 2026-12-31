import { readBoundedJson } from "../_shared/bounded_json.ts"

// The only source of the target id is the verified Supabase Auth response.
export async function removeAccount(request: Request, origin: string, key: string, send = fetch) {
  const headers = { "Cache-Control": "no-store" }
  const fail = (status: number) => Response.json({ deleted: false }, { status, headers })
  if (request.method !== "POST") return fail(405)
  const auth = request.headers.get("authorization")
  if (!auth || !/^Bearer [^\s]{1,8192}$/i.test(auth)) return fail(401)
  if (!origin || !key) return fail(503)
  const base = origin.replace(/\/$/, "") + "/auth/v1"
  const signal = AbortSignal.any([request.signal, AbortSignal.timeout(15000)])
  try {
    const user = await send(base + "/user", {
      headers: { apikey: key, Authorization: auth },
      redirect: "error",
      signal,
    })
    if (!user.ok) return fail(user.status >= 500 ? 503 : 401)
    const info = await readBoundedJson(user, 65536, signal)
    if (
      !info || typeof info !== "object" || !("id" in info) ||
      ("is_anonymous" in info && info.is_anonymous !== false)
    ) return fail(401)
    const { id } = info
    if (typeof id !== "string" || !/^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/i.test(id)) {
      return fail(401)
    }
    // Delegate signature verification, session revocation and recent AMR checks to
    // PostgREST + SQL. Never use the service identity as the caller of this RPC.
    const recent = await send(origin.replace(/\/$/, "") + "/rest/v1/rpc/handwriting_delete_identity", {
      method: "POST",
      headers: { apikey: key, Authorization: auth, "Content-Type": "application/json" },
      body: "{}",
      redirect: "error",
      signal,
    })
    if (!recent.ok) {
      await recent.body?.cancel()
      return fail(recent.status === 401 || recent.status === 403 ? 403 : 503)
    }
    if (await readBoundedJson(recent, 128, signal) !== id) return fail(403)
    const result = await send(base + "/admin/users/" + id, {
      method: "DELETE",
      redirect: "error",
      signal,
      headers: { apikey: key, Authorization: "Bearer " + key },
    })
    await result.body?.cancel()
    signal.throwIfAborted()
    if (result.status !== 200 && result.status !== 204) return fail(502)
    return Response.json({ deleted: true }, { headers })
  } catch {
    return fail(signal.aborted ? 504 : 503)
  }
}
