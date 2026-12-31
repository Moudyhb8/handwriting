// Cancel streaming bodies on abort as well as bounding their total size.
export async function readBoundedJson(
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
