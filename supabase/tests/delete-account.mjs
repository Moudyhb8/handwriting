import assert from "node:assert/strict"
import { removeAccount } from "../functions/delete-account/handler.ts"

const me = "00000000-0000-4000-8000-000000000001"
const other = "00000000-0000-4000-8000-000000000002"
for (const state of ["method", "missing", "invalid", "badId", "unavailable", "stale", "wrong", "noRpc", "refused", "ok"]) {
  const calls = []
  const req = new Request("https://example.invalid", {
    method: state === "method" ? "PUT" : "POST", body: JSON.stringify({id: other}),
    headers: state === "missing" ? {} : {Authorization:"Bearer user-token"}
  })
  const response = await removeAccount(req, "https://local.invalid", "server-test", async (url, opts) => {
    calls.push([url, opts.method, opts.headers.Authorization])
    if (state === "unavailable") throw new Error()
    if (calls.length === 1) return Response.json({id: state === "badId" ? "../x" : me}, {status: state === "invalid" ? 401 : 200})
    if (calls.length === 2) return Response.json(state === "stale" ? null : state === "wrong" ? other : me, {status:state==="noRpc"?404:200})
    return Response.json({}, {status: state === "refused" ? 403 : 200})
  })
  assert.equal((await response.json()).deleted, state === "ok")
  assert.equal(calls.length, ["method", "missing"].includes(state) ? 0 : ["refused", "ok"].includes(state) ? 3 : ["stale", "wrong", "noRpc"].includes(state) ? 2 : 1)
  if (calls.length) assert.deepEqual(calls[0], ["https://local.invalid/auth/v1/user", undefined, "Bearer user-token"])
  if (calls.length >= 2) assert.deepEqual(calls[1], ["https://local.invalid/rest/v1/rpc/handwriting_delete_identity","POST","Bearer user-token"])
  if (calls.length === 3) assert.deepEqual(calls[2], ["https://local.invalid/auth/v1/admin/users/" + me, "DELETE", "Bearer server-test"])
}
console.log("10 delete-account scenarios passed (mock fetch)")
