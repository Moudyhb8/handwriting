// Pub/Sub signs the push identity with Google's keys. Fetch only the fixed OIDC JWKS endpoint.
import { z } from "npm:zod@4.1.12"
import { readBoundedJson } from "../_shared/bounded_json.ts"
const jwks = "https://www.googleapis.com/oauth2/v3/certs"
const kid = z.string().regex(/^[A-Za-z0-9_-]{1,128}$/)
const header = z.strictObject({ alg: z.literal("RS256"), kid, typ: z.literal("JWT").optional() })
const rsa = z.object({
  kid,
  kty: z.literal("RSA"),
  use: z.literal("sig"),
  alg: z.literal("RS256"),
  n: z.string().regex(/^[A-Za-z0-9_-]{342,1024}$/),
  e: z.literal("AQAB"),
})
const algorithm = { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }

function binary(segment: string) {
  const decoded = atob(segment.replaceAll("-", "+").replaceAll("_", "/"))
  if (btoa(decoded).replaceAll("+", "-").replaceAll("/", "_").replaceAll("=", "") !== segment) throw Error()
  return Uint8Array.from(decoded, (c) => c.charCodeAt(0))
}
function data(segment: string) {
  return JSON.parse(new TextDecoder("utf-8", { fatal: true }).decode(binary(segment)))
}

// Issuer, expiry, audience, issued-at, verified email and service identity are checked again by the adapter.
export function googlePushIdentity(send: typeof fetch) {
  let keys = new Map<string, CryptoKey>()
  let expiry = 0
  let refresh: Promise<void> | undefined
  async function load(signal: AbortSignal) {
    const res = await send(jwks, {
      method: "GET",
      signal,
      redirect: "error",
      cache: "no-store",
      headers: { Accept: "application/json" },
    })
    if (res.status !== 200 || res.redirected || (res.url && res.url !== jwks)) throw Error()
    const maxAge = Number(/max-age=(\d+)/i.exec(res.headers.get("cache-control") ?? "")?.[1] ?? 0)
    const age = Number(res.headers.get("age") ?? 0)
    const raw = z.object({ keys: z.array(z.unknown()).min(1).max(32) }).parse(
      await readBoundedJson(res, 65536, signal),
    )
    const available = new Map<string, CryptoKey>()
    for (const entry of raw.keys) {
      const key = rsa.safeParse(entry)
      if (!key.success) continue
      if (available.has(key.data.kid)) throw Error()
      const publicKey = await crypto.subtle.importKey("jwk", key.data, algorithm, false, ["verify"])
      if ((publicKey.algorithm as RsaHashedKeyAlgorithm).modulusLength < 2048) throw Error()
      available.set(key.data.kid, publicKey)
    }
    if (!available.size) throw Error()
    keys = available
    expiry = Date.now() + 1000 * Math.max(0, Math.min(300, maxAge - age))
  }
  return async (jwt: string, signal: AbortSignal) => {
    if (jwt.length > 8192 || !/^[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+$/.test(jwt)) return null
    const [head, payload, signature] = jwt.split(".")
    let id: string
    try {
      id = header.parse(data(head)).kid
    } catch {
      return null
    }
    if (!(expiry > Date.now())) {
      refresh ??= load(signal).finally(() => {
        refresh = undefined
      })
      await refresh
    }
    signal.throwIfAborted()
    const publicKey = keys.get(id)
    if (!publicKey) return null
    try {
      const valid = await crypto.subtle.verify(
        algorithm,
        publicKey,
        binary(signature),
        new TextEncoder().encode(head + "." + payload),
      )
      if (!valid) return null
      const value = data(payload)
      const now = Math.floor(Date.now() / 1000)
      if (
        !Number.isSafeInteger(value.iat) || !Number.isSafeInteger(value.exp) || value.exp <= now ||
        value.iat > now ||
        value.exp - value.iat > 3900 ||
        (value.nbf !== undefined && (!Number.isSafeInteger(value.nbf) || value.nbf > now))
      ) return null
      return value
    } catch {
      return null
    }
  }
}
