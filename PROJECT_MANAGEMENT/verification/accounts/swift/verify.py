"""Run Swift account logic against the labelled Auth02 service via private process pipes."""
import base64
import hashlib
import http.client
import io
import json
from pathlib import Path
import re
import secrets
import socket
import ssl
import subprocess
import sys
import tarfile
import time
from urllib.parse import parse_qs, urlsplit
from uuid import UUID

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[3]
sys.path.insert(0, str(ROOT / 'PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/scripts'))
from lab import own, settings, sql, ensure
from lab_accounts import auth
import bridge


def app_request(req):
    url = urlsplit(req["url"])
    ensure(url.scheme == "https" and url.netloc == "localhost:56343")
    ensure(re.fullmatch(r"/auth/v1/(signup|token|user|logout|recover|resend)|/functions/v1/delete-account", url.path))
    headers = {"Content-Type": "application/json"}
    if req["authorization"]:
        headers["Authorization"] = req["authorization"]
    conn = http.client.HTTPSConnection("localhost", 56343, timeout=25,
                                      context=ssl.create_default_context(cafile=str(bridge.CERT)))
    # The lab listens on IPv4 only. Keep TLS hostname verification against localhost.
    conn._create_connection = lambda _, timeout, source: socket.create_connection(("127.0.0.1", 56343), timeout, source)
    try:
        conn.request(req["method"], url.path + ("?" + url.query if url.query else ""),
                     base64.b64decode(req["body"]), headers)
        result = conn.getresponse()
        print(req["method"], url.path, result.status, flush=True)
        return {"status": str(result.status), "data": base64.b64encode(result.read()).decode("ascii")}
    finally:
        conn.close()


def exchange(req, emails):
    action = req["action"]
    if action == "proof":
        # CryptoKit is Apple-only. Supply test S256 pairs via the same injection point as unit tests.
        verifier = secrets.token_urlsafe(32)
        challenge = base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip("=")
        return dict(verifier=verifier, challenge=challenge)
    if action == "fixture":
        return {"email": emails[0], "next": emails[1]}
    if action == "mail":
        ensure(req["email"] in emails)
        location = bridge.mail(req["email"], req["kind"]).decode("ascii")
        if req["kind"] == "email_change" and req["email"] == emails[0]:
            parts = urlsplit(location)
            for name, value in [("query", parts.query), ("fragment", parts.fragment)]:
                keys = set(parse_qs(value))
                ensure(not keys.intersection({"code", "access_token", "refresh_token"}))
                print("First email change", name, "contains a notice without credentials")
        return {"location": location}
    if action == "http":
        return app_request(req)
    if action == "cooldown":
        time.sleep(3)
    elif action == "failed":
        ensure(req["phase"].isdigit() and req["error"].isalpha())
        print("FAIL stage", int(req["phase"]), req["error"][:30])
    else:
        ensure(action == "done")
    return {}


def run():
    ensure(own('mail')['State']['Running'])
    config = dict(item.split("=", 1) for item in own("auth")["Config"]["Env"] if "=" in item)
    ensure(config["GOTRUE_SMTP_HOST"] == "mail" and config["GOTRUE_MAILER_AUTOCONFIRM"] == "false")
    emails = ["auth02-swift14-" + secrets.token_hex(14) + "@example.com" for _ in range(2)]
    for address in emails:
        ensure(sql(f"select not exists (select 1 from auth.users where email='{address}')") == "t")
    code = io.BytesIO()
    with tarfile.open(fileobj=code, mode="w") as archive:
        for path in [HERE / "Lifecycle.swift", *sorted((ROOT/"ios/Handwriting/Core").glob("Account*.swift"))]:
            archive.add(path, arcname=path.name)
    cid = subprocess.check_output(["docker", "create", "-i", "--network", "none", "--log-driver", "none",
                                   "--pull", "never", "-w", "/test", "swift:6.0.3-noble", "bash", "-ec",
                                   "swiftc -swift-version 5 *.swift -o checks && exec ./checks"], text=True).strip()
    ensure(re.fullmatch("[a-f0-9]{64}", cid))
    try:
        subprocess.run(["docker", "cp", "-", cid + ":/test"], input=code.getvalue(), check=True)
        proc = subprocess.Popen(["docker", "start", "-ai", cid], stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                stderr=subprocess.PIPE)
        try:
            finished = False
            for line in proc.stdout:
                req = json.loads(line)
                reply = exchange(req, emails)
                proc.stdin.write(json.dumps(reply).encode() + b"\n")
                proc.stdin.flush()
                if req["action"] in ("failed", "done"):
                    finished = req["action"] == "done"
                    break
            proc.stdin.close()
            result = proc.wait(timeout=30)
            if result or not finished:
                for line in proc.stderr.read().decode(errors="replace").splitlines():
                    if re.match(r"^\w+\.swift:\d+:\d+: error: ", line):
                        print(line[:200])
                raise RuntimeError("Swift")
        finally:
            if proc.poll() is None:
                proc.terminate()
        for address in emails:
            ensure(sql(f"select not exists (select 1 from auth.users where email='{address}')") == "t")
        print("PASS Swift registration, real Mailpit confirmation, replay rejected, profile persisted, other sessions signed out")
        print("PASS Password change, both email links, recovery restricted, reset, reauthentication and deletion")
        print("PASS Studio locked before verification, before cold restore, during/after reset, after logout and after deletion")
        print("PASS Verified session enables the studio. A later sign-in cannot revive an earlier export permit")
        print("PASS No test identities left. Linux transport, S256 proof and storage injected. Apple SDK checks outstanding.")
    finally:
        subprocess.run(["docker", "rm", "-f", cid], stdout=subprocess.DEVNULL, check=True)
        for address in emails:
            uid = sql(f"select id from auth.users where email='{address}'")
            if uid:
                path = "admin/users/" + str(UUID(uid))
                key = settings()["SERVICE_ROLE_KEY"]
                user = auth(path, token=key)
                ensure(user["id"] == uid and user["email"] == address)
                auth(path, method="DELETE", token=key, expected=(200, 204))


if __name__ == "__main__":
    try:
        run()
    except Exception as error:
        import traceback
        frame = [f.lineno for f in traceback.extract_tb(error.__traceback__) if f.filename == __file__]
        raise SystemExit(f"FAIL {type(error).__name__} at verify.py line {frame[-1]}") from None
