// Server-only credential source for the fixed Publisher request in play_subscription.ts.
// No user-supplied host, scope, JWT subject, key URL or refresh token is accepted.
import { z } from "npm:zod@4.1.12"

const oauthUrl = "https://oauth2.googleapis.com/token"
const scope = "https://www.googleapis.com/auth/androidpublisher"
const credentials = z.object({
  type: z.literal("service_account"),
  client_email: z.string().max(254).regex(/^[a-z0-9._-]+@[a-z0-9.-]+\.gserviceaccount\.com$/),
  private_key_id: z.string().regex(/^[a-zA-Z0-9_-]{1,128}$/),
  private_key: z.string().max(16000),
  token_uri: z.literal(oauthUrl),
  universe_domain: z.literal("googleapis.com").optional(),
})
const bearer = z.object({
  token_type: z.literal("Bearer"),
  access_token: z.string().min(1).max(8192).regex(/^[\x21-\x7e]+$/),
  expires_in: z.number().int().min(60).max(3600),
})

// Cancel streaming bodies on abort as well as bounding their total size.
export async function playJson(
  source: Request | Response,
  bytes: number,
  signal: AbortSignal,
): Promise<unknown> {
  signal.throwIfAborted()
  if (
    source.headers.get("content-type")?.split(";")[0].trim().toLowerCase() !== "application/json" ||
    !source.body || Number(source.headers.get("content-length")) > bytes
  ) throw Error()
  const reader = source.body.getReader()
  const stop = () => {
    void reader.cancel().catch(() => {})
  }
  signal.addEventListener("abort", stop, { once: true })
  const decoder = new TextDecoder("utf-8", { fatal: true })
  let length = 0, json = ""
  try {
    while (true) {
      const { done, value } = await reader.read()
      signal.throwIfAborted()
      if (done) break
      length += value.byteLength
      if (length > bytes) throw Error()
      json += decoder.decode(value, { stream: true })
    }
    return JSON.parse(json + decoder.decode())
  } finally {
    signal.removeEventListener("abort", stop)
    stop()
  }
}

function base64Url(input: Uint8Array) {
  return btoa(String.fromCharCode(...input)).replaceAll("+", "-").replaceAll("/", "_").replace(/=+$/, "")
}

export async function publisherCredentials(json: string, send: typeof fetch = fetch) {
  try {
    const key = credentials.parse(JSON.parse(json))
    const pem = /^-----BEGIN PRIVATE KEY-----\r?\n([A-Za-z0-9+/\r\n=]+)\r?\n-----END PRIVATE KEY-----\s*$/
      .exec(key.private_key)
    if (!pem) return null
    const pkcs8 = Uint8Array.from(atob(pem[1].replace(/\s/g, "")), (c) => c.charCodeAt(0))
    const signer = await crypto.subtle.importKey(
      "pkcs8",
      pkcs8,
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["sign"],
    )
    if ((signer.algorithm as RsaHashedKeyAlgorithm).modulusLength < 2048) return null
    const encoder = new TextEncoder()
    const part = (v: unknown) => base64Url(encoder.encode(JSON.stringify(v)))
    const header = part({ alg: "RS256", typ: "JWT", kid: key.private_key_id })
    const issuer = key.client_email
    let cached: { value: string; until: number } | undefined

    const accessToken = async (signal: AbortSignal): Promise<string> => {
      try {
        signal.throwIfAborted()
        const now = Math.floor(Date.now() / 1000)
        if (cached && cached.until > now) return cached.value
        const claims = part({ iss: issuer, scope, aud: oauthUrl, iat: now, exp: now + 300 })
        const unsigned = header + "." + claims
        const signed = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", signer, encoder.encode(unsigned))
        const body = new URLSearchParams({
          grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
          assertion: unsigned + "." + base64Url(new Uint8Array(signed)),
        })
        signal.throwIfAborted()
        const response = await send(oauthUrl, {
          method: "POST",
          body,
          redirect: "error",
          cache: "no-store",
          signal,
          headers: { "Content-Type": "application/x-www-form-urlencoded", "Accept": "application/json" },
        })
        if (response.status !== 200 || response.redirected || (response.url && response.url !== oauthUrl)) {
          await response.body?.cancel()
          throw Error()
        }
        const token = bearer.parse(await playJson(response, 16384, signal))
        cached = { value: token.access_token, until: now + token.expires_in - 60 }
        return cached.value
      } catch {
        throw Error("Play authentication unavailable")
      }
    }
    // A rejection invalidates the process-local cache for a subsequent explicit check.
    const publisherSend: typeof fetch = async (url, init) => {
      const response = await send(url, init)
      if (response.status === 401) cached = undefined
      return response
    }
    return { accessToken, send: publisherSend }
  } catch {
    return null
  }
}
