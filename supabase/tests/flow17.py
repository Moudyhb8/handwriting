"""Two independent sign-ins and a stranger, in an isolated disposable Supabase."""
import secrets
import traceback
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from uuid import uuid4
from ink_vault import ROOT, client, ROUTES, temporary_stack, rpc, ensure, sql, deleter
from lab_accounts import auth, login, pkce

ROUTES["flow"] = "/rest/v1/rpc/hw_flow"


def uid():
    return str(uuid4())


def call(session, action="state", expected=200, **args):
    return rpc(session, "flow", expected, p_action=action, p_input=args)


def exercise():
    mail = uid() + "@example.com"
    pw = secrets.token_urlsafe(27)
    phone = pkce(mail, pw, "de")
    tablet = login(mail, pw)
    other = pkce(uid() + "@example.com", secrets.token_urlsafe(27), "en")
    ensure(phone["access_token"] != tablet["access_token"])
    import sys
    if "--swift" in sys.argv:
        sys.path.insert(0,str(ROOT/"PROJECT_MANAGEMENT/verification/accounts/swift"))
        import ink16
        count = 0

        def send(method, path, body):
            nonlocal count
            count += 1
            return client(tablet if 6 <= count <= 11 else phone)(method,path,body)
        ink16.run(send,flow=True)
        with deleter() as remove:
            remove(tablet)
            remove(other)
        return
    ensure(call(phone) == dict(schema=1, owner=phone["user"]["id"], cursor=0, items=[], intro=0, active=None))
    call(None, expected=401)
    call(phone, expected=400, owner=other["user"]["id"])
    call(phone, "intro", operation=uid())
    profile = dict(id=uid(), kind="profile", title="Probe", baseRevision=0, operation=uid(),
                   content={"format": 1, "glyphs": list("abcgtpqy")})
    first = call(phone, "put", **profile)
    ensure(call(tablet, "put", **profile) == first)
    call(phone, "put", 409, **dict(profile, title="Andere"))
    state = call(tablet)
    ensure(state["active"] == profile["id"] and state["intro"] == 1 and len(state["items"]) == 1)
    ensure("content" not in state["items"][0])
    ensure(call(tablet, "get", id=profile["id"])["content"] == profile["content"])
    print("PASS Mailpit PKCE DE/EN, independent logins, metadata, intro, active profile, replay and operation misuse")
    for action in ("get", "delete", "undo", "activate"):
        call(other, action, 404, id=profile["id"], baseRevision=1, operation=uid())
    ensure(call(other)["items"] == [])
    ensure(sql("select not has_schema_privilege('authenticated','hw_flow','usage') and "
               "not has_table_privilege('authenticated','hw_flow.versions','select') and "
               "not has_function_privilege('anon','public.hw_flow(text,jsonb)','execute')") == "t")
    print("PASS private schema, anon denied, mutable claims ignored, cross-account read/write denied")
    doc = dict(id=uid(), title="Test 03", baseRevision=0, kind="document", operation=uid(),
               content=dict(blocks=[dict(id="a", text="2"), dict(id="b", text="3")]))
    call(phone, "put", **doc)
    ensure(len(call(tablet, after=state["cursor"])["items"]) == 1)
    change = dict(doc, baseRevision=1, operation=uid(), content=dict(blocks=[dict(id="b", text="4")]))
    with ThreadPoolExecutor(max_workers=5) as pool:
        replies = list(pool.map(lambda _: call(tablet, "put", **change), range(5)))
    ensure(len({r["cursor"] for r in replies}) == 1 and replies[0]["revision"] == 2)
    call(phone, "put", 409, **dict(change, operation=uid()))
    ensure(call(phone, "get", id=doc["id"])["content"] == change["content"])
    call(phone, "undo", id=doc["id"], operation=uid(), baseRevision=2, revision=1)
    ensure(call(tablet, "get", id=doc["id"])["content"] == doc["content"])
    ensure(call(tablet, "get", id=doc["id"], revision=2)["content"] == change["content"])
    print("PASS phone to tablet and back, delta, 5 simultaneous retries, stale write, undo creates revision 3")
    exercises = [dict(exerciseId=k, recognizedQuestion="Bus", finalResult="30 km/h", steps=[]) for k in ("a","b","c")]
    structured = dict(doc, operation=uid(),baseRevision=3,content=dict(format="note/1",structure=dict(exercises=exercises)))
    call(phone, "put", **structured)
    context = dict(id=doc["id"], baseRevision=4, taskId="1/b")
    selection = call(tablet,"review",**context)
    ensure(selection["answer"]=="30 km/h" and selection["taskId"]=="1/b" and "exercises" not in selection)
    call(other,"review",409,**context)
    call(phone,"review",409,**dict(context,taskId="1/x"))
    call(tablet,"review",409,**dict(context,baseRevision=3))
    print("PASS only selected task context, wrong owner, missing task and stale revision refused")
    before = call(phone)["cursor"]
    call(tablet, "delete", id=doc["id"], operation=uid(), baseRevision=4)
    row = call(phone, after=before)["items"][0]
    ensure(row["deleted"] and not row["title"] and row["revision"] == 5)
    call(phone, "put", 410, **dict(doc, operation=uid()))
    call(phone, "get", 404, id=doc["id"], revision=1)
    call(phone,"review",409,**context)
    auth("logout?scope=local", {}, token=phone["access_token"], expected=(200, 204))
    call(phone, expected=403)
    ensure(call(tablet)["active"] == profile["id"])
    with deleter() as remove:
        remove(tablet)
        call(tablet, expected=403)
        remove(other)
    for table in ("accounts", "items", "operations", "versions"):
        ensure(sql("select count(*) from hw_flow." + table) == "0")
    print("PASS tombstone, old versions inaccessible, revoked session, account cascade, no remaining content")


if __name__ == "__main__":
    try:
        with temporary_stack():
            exercise()
    except Exception as error:
        locations = [(Path(f.filename).name, f.lineno) for f in traceback.extract_tb(error.__traceback__)]
        raise SystemExit(f"FAIL {type(error).__name__} at {locations}") from None
