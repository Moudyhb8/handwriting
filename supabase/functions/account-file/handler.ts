const uuid = /^[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}$/i
const max = 16 * 1024 * 1024
const noCache = {"Cache-Control":"private, no-store", "X-Content-Type-Options":"nosniff"}
const json = (body:unknown,status=200) => Response.json(body,{status,headers:noCache})
class Failure extends Error {
  constructor(readonly status:number) { super() }
}

async function bytes(input:Request|Response, size:number) {
  if (!input.body || size < 12 || size > max || !Number.isSafeInteger(size)) throw new Failure(413)
  const data = new Uint8Array(size)
  let offset = 0
  const reader = input.body.getReader()
  try {
    while (true) {
      const part = await reader.read()
      if (part.done) break
      if (offset+part.value.byteLength>size) throw new Failure(413)
      data.set(part.value,offset)
      offset += part.value.byteLength
    }
  } finally { await reader.cancel().catch(()=>{}) }
  const decode = new TextDecoder()
  if (offset !== size || decode.decode(data.subarray(0,5)) !== "%PDF-" ||
      !decode.decode(data.subarray(Math.max(0,size-1024))).trimEnd().endsWith("%%EOF")) throw new Failure(422)
  return data
}

async function digest(data:Uint8Array<ArrayBuffer>) {
  const sha = await crypto.subtle.digest("SHA-256",data)
  return Array.from(new Uint8Array(sha),n=>n.toString(16).padStart(2,"0")).join("")
}

// The client never supplies a storage key, owner, URL or verified flag.
export async function accountFile(request:Request, api:string, key:string, send:typeof fetch=fetch) {
  const auth = request.headers.get("authorization") ?? ""
  if (!key || !api) return json({error:"unavailable"},503)
  if (!/^Bearer [^\s]+$/.test(auth)) return json({error:"authentication"},401)
  const admin = "Bearer "+key
  const object = api+"/storage/v1/object/hw-private-v1"
  const headers = {apikey:key,Authorization:admin}
  const signal = AbortSignal.timeout(60000)
  async function rpc(action:string,input:unknown,service=false) {
    const response = await send(api+"/rest/v1/rpc/hw_file"+(service?"_admin":""), {
      method:"POST",signal,redirect:"error",headers:{...headers,Authorization:service?admin:auth,
        "Content-Type":"application/json"},body:JSON.stringify({p_action:action,p_input:input})
    })
    if (!response.ok) {
      await response.body?.cancel()
      throw new Failure([400,401,403,404,409,413].includes(response.status)?response.status:503)
    }
    return await response.json()
  }
  try {
    if (request.method==="POST" && request.headers.get("x-file-job")==="collect") {
      // Authenticate the scheduler against PostgREST's service-only function.
      if (auth!==admin) throw new Failure(403)
      const pending:string[] = await rpc("collect",{},true)
      if (!Array.isArray(pending) || pending.length>100 || pending.some(id=>!uuid.test(id))) throw new Failure(503)
      if (pending.length) {
        const response = await send(object,{method:"DELETE",redirect:"error",signal,
          headers:{...headers,"Content-Type":"application/json"},body:JSON.stringify({prefixes:pending})})
        await response.body?.cancel()
        if (!response.ok) throw new Failure(503)
        for (const id of pending) await rpc("ack",{key:id},true)
      }
      return json({removed:pending.length})
    }
    const document = request.headers.get("x-document-id") ?? ""
    const file = request.headers.get("x-file-id") ?? ""
    if (!uuid.test(document) || !uuid.test(file)) throw new Failure(400)
    if (request.method==="DELETE") return json(await rpc("discard",{document,file}))
    const uploading = request.method==="POST"
    if (!uploading && request.method!=="GET") throw new Failure(405)
    const size = Number(request.headers.get("content-length"))
    const sha = request.headers.get("x-content-sha256")
    if (uploading && (request.headers.get("content-type")!=="application/pdf" ||
      !sha || !/^[0-9a-f]{64}$/.test(sha) || !Number.isInteger(size) || size<12 || size>max)) throw new Failure(400)
    const meta = uploading ? await rpc("stage",{document,file,bytes:size,sha256:sha})
                           : await rpc("fetch",{document,file})
    if (!uuid.test(meta.key) || !Number.isInteger(meta.bytes)) throw new Failure(503)
    const path = object+"/"+meta.key
    if (uploading) {
      const content = await bytes(request,size)
      if (await digest(content)!==sha) throw new Failure(422)
      if (!meta.checked) {
        const put = await send(path,{method:"POST",redirect:"error",signal,
          headers:{...headers,"Content-Type":"application/pdf","x-upsert":"false"},body:content})
        await put.body?.cancel()
        // A retry can encounter its own immutable upload after a process crash.
        if (!put.ok && put.status!==400 && put.status!==409) throw new Failure(503)
      }
    }
    const response = await send(path,{headers,signal,redirect:"error"})
    if (!response.ok) { await response.body?.cancel(); throw new Failure(503) }
    const stored = await bytes(response,meta.bytes)
    if (await digest(stored)!==meta.sha256) throw new Failure(422)
    if (uploading) {
      if (!meta.checked) await rpc("check",{key:meta.key,sha256:meta.sha256,bytes:meta.bytes},true)
      return json({file,bytes:meta.bytes,sha256:meta.sha256})
    }
    const live = await rpc("fetch",{document,file})
    if (live.key!==meta.key) throw new Failure(409)
    return new Response(stored,{headers:{...noCache,"Content-Type":"application/pdf",
      "Content-Disposition":"attachment","x-content-sha256":meta.sha256}})
  } catch (error) {
    const status = error instanceof Failure ? error.status : 503
    const code:Record<number,string> = {400:"invalid_input",401:"authentication",403:"access",
      404:"missing",405:"method",409:"conflict",413:"file_limit",422:"integrity"}
    return json({error:code[status] ?? "unavailable"},status)
  }
}
