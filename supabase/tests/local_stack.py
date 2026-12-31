"""Exercise an isolated Supabase CLI project on loopback. Never print tokens or links."""
import base64
import hashlib
import html
import http.client
import json
import os
import re
import secrets
from pathlib import Path
from contextlib import contextmanager
import socket
import subprocess
import time
from urllib.parse import urlsplit, parse_qs, quote

ORIGIN = "http://127.0.0.1:54321"
MAIL = "http://127.0.0.1:54324"
CALLBACK = "com.handscript.app.debug.auth://callback/"
PROJECT = "hw-sb-220b2f7-lab"


def settings():
    lab = os.environ["HW_SUPABASE_LAB"]
    cli = os.environ.get("HW_SUPABASE_CLI", "supabase")
    raw = subprocess.check_output([cli, "status", "-o", "env"], cwd=lab, stderr=subprocess.DEVNULL).decode()
    env = dict(re.findall(r'^([A-Z_]+)="([^"]*)"', raw, re.M))
    assert env["API_URL"] == ORIGIN and env["MAILPIT_URL"] == MAIL
    with open(os.path.join(lab, "supabase", "config.toml"), encoding="utf-8") as config:
        assert f'project_id = "{PROJECT}"' in config.read()
    return env


def request(url, data=None, method=None, token=None, key=None, expected=(200,)):
    dest = urlsplit(url)
    assert dest.scheme == "http" and dest.hostname in ("localhost", "127.0.0.1") and dest.port in (54321,54324,55431)
    headers = {"Content-Type": "application/json", "Prefer": "return=representation"}
    if key:
        headers["apikey"] = key
    if token:
        headers["Authorization"] = "Bearer " + token
    conn = http.client.HTTPConnection("127.0.0.1", dest.port, timeout=15)
    try:
        conn.request(method or ("GET" if data is None else "POST"),
                     dest.path + ("?" + dest.query if dest.query else ""),
                     None if data is None else json.dumps(data), headers)
        res = conn.getresponse()
        raw = res.read()
        if res.status not in expected:
            raise RuntimeError(f"{dest.path} HTTP {res.status}")
        if res.status in (302,303):
            return res.getheader("Location")
        if res.status >= 400:
            return res.status
        return json.loads(raw) if raw else None
    finally:
        conn.close()


def link_for(email, kind):
    for _ in range(40):
        mails = request(MAIL+"/api/v1/messages")["messages"]
        for item in mails:
            if email not in [to["Address"] for to in item["To"]]:
                continue
            content = request(MAIL+"/api/v1/message/"+item["ID"])
            for href in re.findall(r'href="([^"]+)"', content["HTML"]):
                href = html.unescape(href)
                if parse_qs(urlsplit(href).query).get("type") == [kind]:
                    assert urlsplit(href).path == "/auth/v1/verify"
                    return href
        time.sleep(.25)
    raise RuntimeError("Mailpit confirmation missing")


def b64(value):
    return base64.urlsafe_b64encode(value).decode().rstrip("=")


@contextmanager
def local_edge():
    """Only permit this fallback for the disposable CLI project checked in settings()."""
    if os.environ.get("HW_LOCAL_DENO") != "1":
        yield ORIGIN
        return
    env = settings()
    exe = os.environ.get("HW_DENO","deno")
    run = [exe, "run", "--no-prompt", "--allow-net=127.0.0.1:54321,127.0.0.1:55431",
           "--allow-env=SUPABASE_SERVICE_ROLE_KEY", str(Path(__file__).with_name("local_delete.ts"))]
    with subprocess.Popen(run, env={**os.environ,"SUPABASE_SERVICE_ROLE_KEY":env["SERVICE_ROLE_KEY"]},
                          stdout=subprocess.DEVNULL) as process:
        try:
            for _ in range(60):
                if process.poll() is not None:
                    raise RuntimeError("Deno runner failed")
                try:
                    with socket.create_connection(("127.0.0.1",55431),timeout=.2):
                        break
                except OSError:
                    time.sleep(.1)
            else:
                raise RuntimeError("Deno runner unavailable")
            yield "http://127.0.0.1:55431"
        finally:
            process.terminate()


def main(edge):
    env = settings()
    key = env["PUBLISHABLE_KEY"]
    def auth(path, data=None, **kw):
        return request(ORIGIN+"/auth/v1/"+path, data, key=key, **kw)

    def verify(email, secret, reset=False):
        verifier = secrets.token_urlsafe(48)
        body = dict(email=email, code_challenge_method="s256",
                    code_challenge=b64(hashlib.sha256(verifier.encode()).digest()))
        if not reset:
            body["password"] = secret
        callback = CALLBACK + ("reset" if reset else "confirm")
        auth(("recover" if reset else "signup")+"?redirect_to="+quote(callback, safe=""), body)
        if not reset:
            login(email, secret, denied=True)
        link = link_for(email, "recovery" if reset else "signup")
        redirect = request(link, expected=(302,303))
        assert redirect.split("?")[0] == callback, "callback origin"
        code = parse_qs(urlsplit(redirect).query)["code"][0]
        exchange = dict(auth_code=code, code_verifier=verifier)
        session = auth("token?grant_type=pkce", exchange)
        auth("token?grant_type=pkce", exchange, expected=(400,401,403,404,422))
        # A consumed email link must never issue a second code.
        repeated = request(link, expected=(302,303,400,403))
        if isinstance(repeated,str):
            target = urlsplit(repeated)
            repeated_params = parse_qs(target.query) | parse_qs(target.fragment)
            assert "code" not in repeated_params and "error" in repeated_params
        user = auth("user", token=session["access_token"])
        assert user["email"] == email
        return session

    def login(email, password, denied=False):
        return auth("token?grant_type=password", dict(email=email,password=password),
                    expected=(400,401,403) if denied else (200,))

    people = []
    for _ in range(2):
        email = secrets.token_hex(10)+"@example.com"
        secret = secrets.token_urlsafe(24)
        first = verify(email,secret)
        auth("logout?scope=local",{},token=first["access_token"],expected=(200,204))
        auth("token?grant_type=refresh_token",dict(refresh_token=first["refresh_token"]),expected=(400,401,403))
        old = login(email,secret)
        refreshed = auth("token?grant_type=refresh_token",dict(refresh_token=old["refresh_token"]))
        assert refreshed["user"]["id"] == first["user"]["id"]
        reset = verify(email,secret,True)
        changed = secrets.token_urlsafe(24)
        auth("user",dict(password=changed),method="PUT",token=reset["access_token"])
        login(email,secret,denied=True)
        session = login(email,changed)
        people.append((email, changed, session["user"]["id"], session["access_token"]))
    print("Auth OK: 2 signups, local mail, PKCE, replay rejection, logout, refresh, reset, password login")

    tables = [("profiles","id","display_name"),("account_settings","user_id","language")]
    for table, ident, field in tables:
        url = ORIGIN+"/rest/v1/"+table
        for i, (_,_,uid,token) in enumerate(people):
            other = people[1-i][2]
            request(url,{ident:other,field:"en"},token=token,key=key,expected=(403,))
            # Account rows are now provisioned atomically by the Auth trigger.
            initial = request(url,token=token,key=key)
            assert len(initial)==1 and initial[0][ident]==uid
            request(url,{field:"en"},token=token,key=key,expected=(403,))
            own = request(url+"?"+ident+"=eq."+uid,{field:"de"},method="PATCH",token=token,key=key)
            assert len(own)==1 and own[0][ident]==uid and own[0][field]=="de"
        for i, (_,_,uid,token) in enumerate(people):
            other = people[1-i][2]
            assert [r[ident] for r in request(url,token=token,key=key)] == [uid]
            foreign = url+"?"+ident+"=eq."+other
            assert request(foreign,token=token,key=key)==[]
            assert request(foreign,{field:"en"},method="PATCH",token=token,key=key)==[]
            assert request(url,token=token,key=key)[0][field]=="de"
    print("PostgREST OK: both tables, automatic creation and own update, cross read/insert/update denied")

    delete = edge+"/functions/v1/delete-account"
    request(delete,{},key=key,expected=(401,403))
    for i,(email,password,uid,token) in enumerate(people):
        assert request(delete,dict(id=people[1-i][2]),token=token,key=key) == {"deleted":True}
        login(email,password,denied=True)
        for table, ident, _ in tables:
            # Read as local admin solely to distinguish a cascade from an invisible RLS row.
            admin = env["SERVICE_ROLE_KEY"]
            rows = request(ORIGIN+"/rest/v1/"+table+"?select="+ident,token=admin,key=admin)
            assert {r[ident] for r in rows} & {p[2] for p in people} == {p[2] for p in people[i+1:]}
    print("Delete handler OK: anonymous refused, owner from JWT, both logins rejected after deletion, both cascades verified")


if __name__ == "__main__":
    with local_edge() as edge:
        main(edge)
