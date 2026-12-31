"""Isolated GoTrue process for adverse SMTP and notification tests. Only local disposable users."""
import base64
from contextlib import contextmanager
import hashlib
import secrets
import time
from urllib.parse import parse_qs, quote, urlsplit
from uuid import UUID

from lab import (CALLBACK, HERE, MAIL, ORIGIN, PREFIX, docker, ensure, launch, notification_config,
                 own, settings, sql)
from lab_accounts import auth, link_for, login, request

TEST = "http://127.0.0.1:56328"
USER = "auth02-check-"
admin = None

@contextmanager
def worker(**overrides):
    """Match the isolated lab service, without changing its running configuration or rate limits."""
    name="authchecks"
    ensure(not docker("ps","-aq","--filter","name=^/"+PREFIX+name+"$").strip(),"Check worker already exists")
    env=dict(item.split("=",1) for item in own("auth")["Config"]["Env"]
             if item.startswith(("GOTRUE_","API_EXTERNAL_URL=")))
    notification_config(env)
    env.update(overrides)
    launch(name,env,ports=("-p","127.0.0.1:56328:9999"))
    try:
        binding=own(name)["NetworkSettings"]["Ports"]["9999/tcp"]
        ensure(binding==[dict(HostIp="127.0.0.1",HostPort="56328")])
        for _ in range(50):
            try:
                request(TEST+"/health")
                break
            except OSError:
                time.sleep(.15)
        else:
            raise RuntimeError("Local checker not ready")
        yield
    finally:
        own(name)
        docker("stop",PREFIX+name)
        docker("rm",PREFIX+name)

def address():
    return USER+secrets.token_hex(10)+"@example.com"

def remove(uid,email):
    uid=str(UUID(uid))
    user=auth("admin/users/"+uid,token=admin,expected=(200,404))
    if user!=404:
        ensure(user["id"]==uid and email.startswith(USER) and user["email"] in (email,email.replace("@","-new@")))
        auth("admin/users/"+uid,token=admin,method="DELETE",expected=(200,204))

def notice(email,kind,language):
    subject=(HERE.parent/"email-templates"/language/(kind+".subject.txt")).read_text(encoding="utf-8-sig").strip()
    for _ in range(30):
        for row in request(MAIL+"/api/v1/messages?limit=100")["messages"]:
            if email not in [to["Address"] for to in row["To"]] or row["Subject"]!=subject:
                continue
            content=request(MAIL+"/api/v1/message/"+row["ID"])
            ensure(f'lang="{language}"' in content["HTML"] and "HANDWRITING" in content["HTML"])
            ensure("/auth/v1/verify" not in content["HTML"])
            print("PASS security notification",kind,language,flush=True)
            return
        time.sleep(.1)
    raise RuntimeError("Security notification missing "+kind+" "+language)

def notifications(language):
    email=address()
    new=email.replace("@","-new@")
    password=secrets.token_urlsafe(34)
    uid=auth("admin/users",dict(email=email,password=password,email_confirm=True,
             user_metadata=dict(language=language)),token=admin)["id"]
    try:
        user=login(email,password)
        token=user["access_token"]
        password=secrets.token_urlsafe(32)
        request(TEST+"/user",dict(password=password),method="PUT",token=token)
        notice(email,"password_changed",language)
        token=login(email,password)["access_token"]
        verifier=secrets.token_urlsafe(48)
        body=dict(email=new,code_challenge_method="s256",
                  code_challenge=base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip("="))
        request(TEST+"/user?redirect_to="+quote(CALLBACK+"email",safe=""),body,method="PUT",token=token)
        for recipient in [email,new]:
            href=link_for(recipient,"email_change",language)
            ensure(href.startswith(ORIGIN+"/auth/v1/verify?"))
            # Replay only the local routing layer on the checker process, preserving the original query.
            response=request(TEST+"/verify?"+urlsplit(href).query,expected=(302,303))
        ensure("code" in parse_qs(urlsplit(response).query))
        ensure(login(new,password)["user"]["id"]==uid)
        notice(email,"email_changed",language)
    finally:
        remove(uid,email)

def malformed_mail():
    email=address()
    password=secrets.token_urlsafe(32)
    result=request(TEST+"/signup",dict(email=email,password=password),expected=(500,))
    ensure(result==500)
    login(email,password,denied=True)
    ensure(sql(f"select count(*) from auth.users where email='{email}';")=="0")
    print("PASS SMTP connection refused, account creation rolled back and login denied")

def resend():
    email=address()
    password=secrets.token_urlsafe(32)
    verifier=secrets.token_urlsafe(48)
    callback=quote(CALLBACK+"confirm",safe="")
    body=dict(email=email,password=password,code_challenge_method="s256",data={"language":"de"},
              code_challenge=base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip("="))
    user=request(TEST+"/signup?redirect_to="+callback,body)
    try:
        original=link_for(email,"signup","de")
        kwargs=dict(type="signup",email=email)
        endpoint=TEST+"/resend?redirect_to="+callback
        request(endpoint,kwargs,expected=(429,))
        print("PASS rapid resend returned 429")
        time.sleep(2.2)
        verifier=secrets.token_urlsafe(48)
        body["code_challenge"]=base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip("=")
        request(endpoint,{**kwargs,"code_challenge":body["code_challenge"],"code_challenge_method":"s256"})
        latest=link_for(email,"signup","de")
        ensure(latest!=original)
        redirect=request(latest,expected=(302,303))
        params=parse_qs(urlsplit(redirect).query)
        ensure("code" in params and not urlsplit(redirect).fragment,"Resend must issue a PKCE code only")
        session=auth("token?grant_type=pkce",dict(auth_code=params["code"][0],code_verifier=verifier))
        ensure(session["user"]["id"]==user["id"])
        print("PASS resend with fresh PKCE challenge, no credentials in fragment")
        duplicate=request(TEST+"/signup?redirect_to="+callback,body)
        ensure("access_token" not in duplicate and "refresh_token" not in duplicate)
        ensure(login(email,password)["user"]["id"]==user["id"])
        print("PASS duplicate registration does not grant a session or change owner")
        auth("admin/users/"+user["id"],dict(ban_duration="1h"),method="PUT",token=admin)
        login(email,password,denied=True)
        print("PASS banned local account denied")
    finally:
        remove(user["id"],email)

def old_link():
    email=address()
    password=secrets.token_urlsafe(34)
    verifier=secrets.token_urlsafe(48)
    callback=quote(CALLBACK+"confirm",safe="")
    body=dict(email=email,password=password,code_challenge_method="s256",data={"language":"en"},
              code_challenge=base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip("="))
    user=request(TEST+"/signup?redirect_to="+callback,body)
    try:
        href=link_for(email,"signup","en")
        time.sleep(2.2)
        response=request(TEST+"/verify?"+urlsplit(href).query,expected=(302,303))
        redirect=urlsplit(response)
        params=parse_qs(redirect.query)|parse_qs(redirect.fragment)
        ensure("error" in params and "code" not in params and "access_token" not in params,"Expected expired confirmation")
        login(email,password,denied=True)
        print("PASS expired signup link rejected after local GoTrue OTP expiry, login remains blocked")
    finally:
        remove(user["id"],email)

def main():
    global admin
    admin=settings()["SERVICE_ROLE_KEY"]
    with worker():
        notifications("de")
        notifications("en")
        resend()
    with worker(GOTRUE_MAILER_OTP_EXP="1"):
        old_link()
    with worker(GOTRUE_SMTP_PORT="1"):
        malformed_mail()

if __name__=="__main__":
    main()
