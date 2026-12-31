"""Create, prove, and dispose only marked Auth02 identities on the dedicated local Supabase stack."""
import base64
import hashlib
import html
import http.client
import json
import re
import secrets
import sys
import time
from urllib.parse import parse_qs, quote, urlsplit
from uuid import UUID

from lab import CALLBACK, EDGE, LAB, MAIL, ORIGIN, ensure, settings, sql

registry = LAB / "fixture-registry.json"
env = None
fail = (400,401,403,422)
def request(url, data=None, method=None, token=None, expected=(200,)):
    dest=urlsplit(url)
    ensure(dest.scheme=="http" and dest.hostname=="127.0.0.1" and dest.port in (56321,56324,56328,56331),"Nonlocal URL")
    headers={"Content-Type":"application/json","Prefer":"return=representation"}
    if token:
        ensure(dest.port != 56324)
        headers["Authorization"]="Bearer "+token
    conn=http.client.HTTPConnection("127.0.0.1",dest.port,timeout=10)
    try:
        conn.request(method or ("GET" if data is None else "POST"),dest.path+("?"+dest.query if dest.query else ""),
                     None if data is None else json.dumps(data),headers)
        res=conn.getresponse()
        raw=res.read()
        ensure(res.status in expected,f"HTTP {res.status} for {dest.path.split('/')[1]}")
        if res.status in (302,303):
            return res.getheader("Location")
        if res.status >= 400:
            return res.status
        return json.loads(raw) if raw else None
    finally:
        conn.close()

def auth(path,*args,**kw):
    return request(ORIGIN+"/auth/v1/"+path,*args,**kw)

def link_for(email,kind,language):
    for _ in range(40):
        mails=request(MAIL+"/api/v1/messages?limit=100")["messages"]
        for item in mails:
            if email not in [to["Address"] for to in item["To"]]:
                continue
            content=request(MAIL+"/api/v1/message/"+item["ID"])
            for href in re.findall(r'href="([^"]+)"',content["HTML"]):
                href=html.unescape(href)
                target=urlsplit(href)
                if parse_qs(target.query).get("type")==[kind]:
                    ensure(target.path=="/auth/v1/verify" and href.startswith(ORIGIN+"/"),"Wrong verification route")
                    ensure("HANDWRITING" in content["HTML"] and "HANDWRITING" in item["Subject"],"Missing template")
                    ensure(f'lang="{language}"' in content["HTML"],"Language mismatch")
                    return href
        time.sleep(.2)
    raise RuntimeError("Mailpit confirmation missing")

def login(email,password,denied=False):
    return auth("token?grant_type=password",dict(email=email,password=password),expected=fail if denied else (200,))

def pkce(email,password,language,kind="signup",token=None,new_email=None):
    verifier=secrets.token_urlsafe(48)
    body=dict(email=new_email or email,code_challenge_method="s256",
              code_challenge=base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip("="))
    path,action={"signup":("signup","confirm"),"recovery":("recover","reset"),"email_change":("user","email")}[kind]
    if kind=="signup":
        body.update(password=password,data=dict(display_name="Auth test",language=language))
    callback=CALLBACK+action
    reply=auth(path+"?redirect_to="+quote(callback,safe=""),body,method="PUT" if token else "POST",token=token)
    if kind=="signup":
        ensure("access_token" not in reply)
        login(email,password,denied=True)
    link=link_for(email,kind,language)
    redirect=request(link,expected=(302,303))
    if new_email:
        first=urlsplit(redirect)
        ensure(redirect.startswith(callback),"Wrong first callback")
        params=parse_qs(first.query)|parse_qs(first.fragment)
        ensure("code" not in params and "access_token" not in params,"First confirmation already opened session")
        ensure(auth("user",token=token)["email"]==email,"First confirmation changed address")
        print("PASS first email change link alone grants no session and preserves old address",flush=True)
        link=link_for(new_email,kind,language)
        redirect=request(link,expected=(302,303))
    ensure(redirect.split("?")[0]==callback,"Wrong callback route")
    params=parse_qs(urlsplit(redirect).query)
    ensure("code" in params,"Missing PKCE code")
    exchange=dict(auth_code=params["code"][0],code_verifier=verifier)
    session=auth("token?grant_type=pkce",exchange)
    auth("token?grant_type=pkce",exchange,expected=(*fail,404))
    repeated=request(link,expected=(302,303,*fail))
    if isinstance(repeated,str):
        target=urlsplit(repeated)
        params=parse_qs(target.query)|parse_qs(target.fragment)
        ensure("code" not in params and "access_token" not in params and "error" in params)
    user=auth("user",token=session["access_token"])
    ensure(user["email"]==(new_email or email) and user.get("email_confirmed_at"))
    print(f"PASS {language} {kind} real SMTP, Mailpit, PKCE callback, used link and code denied",flush=True)
    return session

def marker():
    run=secrets.token_hex(8)
    path=LAB/"fixtures"/run
    path.mkdir(parents=True)
    return dict(run=run,users={})

def remember(manifest,n,email,uid):
    record=dict(email=email,uid=str(UUID(uid)))
    manifest["users"][str(n)]=record
    registry.write_text(json.dumps(manifest),encoding="utf-8")

def new_account(manifest,n,live):
    email=f"auth02-{manifest['run']}-{n:02d}@example.com"
    password=secrets.token_urlsafe(32)
    lang="en" if n==12 else "de"
    if live:
        session=pkce(email,password,lang)
        user=session["user"]
    elif n==1:
        user=auth("signup",dict(email=email,password=password,data={"language":lang}))
        ensure("access_token" not in user and not user.get("email_confirmed_at"))
        login(email,password,denied=True)
    else:
        user=auth("admin/users",dict(email=email,password=password,email_confirm=True,
                user_metadata={"language":lang,"display_name":f"Account {n:02d}"}),token=env["SERVICE_ROLE_KEY"])
    uid=user["id"]
    remember(manifest,n,email,uid)
    if live:
        rotated=auth("token?grant_type=refresh_token",dict(refresh_token=session["refresh_token"]))
        ensure(rotated["user"]["id"]==uid and rotated["refresh_token"]!=session["refresh_token"])
        auth("logout?scope=local",{},token=rotated["access_token"],expected=(200,204))
        auth("token?grant_type=refresh_token",dict(refresh_token=rotated["refresh_token"]),expected=fail)
        ensure(request(ORIGIN+"/rest/v1/profiles",token=rotated["access_token"])==[],"Logged out session saw profile")
        print(f"PASS {lang} refresh rotated, logout prevented refresh and profile access",flush=True)
        reset=pkce(email,password,lang,"recovery")
        request(EDGE+"/functions/v1/delete-account",{},token=reset["access_token"],expected=(403,))
        changed=secrets.token_urlsafe(32)
        auth("user",dict(password=changed),method="PUT",token=reset["access_token"])
        login(email,password,denied=True)
        password=changed
        after=login(email,password)
        print(f"PASS {lang} recovery session cannot delete, old password denied, new password accepted",flush=True)
        if n in (9,12):
            new_email=email.replace("@","-new@")
            pkce(email,password,lang,"email_change",after["access_token"],new_email)
            remember(manifest,n,new_email,uid)
            login(email,password,denied=True)
            email=new_email
            ensure(login(email,password)["user"]["id"]==uid)
            print("PASS double email confirmation, same identity, previous email denied",flush=True)
    return email,password,uid

def cleanup():
    if not registry.exists():
        return
    m=json.loads(registry.read_text(encoding="utf-8"))
    ensure(re.fullmatch(r"[a-f0-9]{16}",m["run"]),"Unknown run")
    count=0
    for n,record in m["users"].items():
        ensure(1<=int(n)<=12)
        uid=str(UUID(record["uid"]))
        expected=f"auth02-{m['run']}-{int(n):02d}@example.com"
        owned={expected,expected.replace("@","-new@")}
        ensure(record["email"] in owned)
        user=auth("admin/users/"+uid,token=env["SERVICE_ROLE_KEY"],expected=(200,404))
        if user==404:
            continue
        ensure(user["email"] in owned and user["id"]==uid,"Ownership mismatch")
        auth("admin/users/"+uid,method="DELETE",token=env["SERVICE_ROLE_KEY"],expected=(200,204))
        count+=1
    registry.unlink()
    print("CLEANUP verified and deleted local fixture accounts:",count,flush=True)

def seed():
    ensure(not registry.exists(),"Fixture registry exists, use reset")
    m=marker()
    accounts={}
    for n in [9,12,1,2,3,4,5,6,7,8,10,11]:
        accounts[n]=new_account(m,n,n in (9,12))
        print(f"PASS ACCOUNT_{n:02d} generated in local Auth",flush=True)
    exercise(m,accounts)

def main():
    global env
    env=settings()
    ensure(len(sys.argv)==2 and sys.argv[1] in ("seed","cleanup","reset"),"Choose seed, cleanup or reset")
    if sys.argv[1] in ("cleanup","reset"):
        cleanup()
    if sys.argv[1] in ("seed","reset"):
        seed()

def fixtures(run):
    import pymupdf as fitz
    profile=LAB/"fixtures"/run/"ACCOUNT_03"
    documents=LAB/"fixtures"/run/"ACCOUNT_04"
    profile.mkdir()
    documents.mkdir()
    # Portable TraceProfile format, invented geometric samples only.
    forms=[]
    for char,points in {"A":[0,100,30,0,60,100,48,55,12,55],
                        "L":[0,0,0,100,55,100],
                        "M":[0,100,0,0,36,65,68,0,68,100],
                        "N":[0,100,0,0,55,100,55,0]}.items():
        stroke=[n for x,y in zip(points[::2],points[1::2]) for n in (x,y,1)]
        forms.append(dict(label=char,sample=1,estimated=False,word=char,index=0,baseline=100,strokes=[stroke]))
    data=dict(format="handwriting/1",name="Auth 03",pen=6,slant=0,gap=8,space=30,forms=forms)
    (profile/"auth03.json").write_text(json.dumps(data),encoding="utf-8")
    for n in (1,2,3):
        file=documents/f"sheet-{n}.pdf"
        with fitz.open() as pdf:
            page=pdf.new_page()
            page.insert_text((65,75),f"Auth test {n} + 1 = ?")
            pdf.save(file)
        with fitz.open(file) as pdf:
            ensure(len(pdf)==1 and f"test {n}" in pdf[0].get_text())
    print("PASS local only ACCOUNT_03 portable synthetic handwriting profile and ACCOUNT_04 three readable PDFs",flush=True)

def exercise(m,accounts):
    fixtures(m["run"])
    def uid(n):
        return str(UUID(accounts[n][2]))
    def session(n):
        s=login(*accounts[n][:2])
        ensure(s["user"]["id"]==uid(n))
        return s
    def token(n):
        return session(n)["access_token"]
    def rights(n):
        return json.loads(sql(f"select public.play_entitlement('{uid(n)}','license-test');"))
    ids=",".join("'"+uid(n)+"'" for n in range(1,13))
    ensure(sql(f"""select count(*) from auth.users u join public.profiles p on p.id=u.id
        join public.account_settings a on a.user_id=u.id where u.id in ({ids})
        and p.created_at<=p.updated_at and a.created_at<=a.updated_at;""")=="12")
    print("PASS 12 unique Auth users with 12 profiles and 12 settings rows")
    expired=session(5)
    sql(f"update auth.sessions set not_after=now()-interval '10 seconds' where user_id='{uid(5)}';")
    auth("token?grant_type=refresh_token",dict(refresh_token=expired["refresh_token"]),expected=fail)
    ensure(request(ORIGIN+"/rest/v1/profiles",token=expired["access_token"])==[])
    print("PASS ACCOUNT_05 expired session denied refresh and no profile access")
    sql(f"""begin;
        update public.play_plans set enabled=true where environment='license-test';
        insert into public.play_offers values ('license-test','fixture','monthly',true) on conflict do nothing;
        insert into public.ai_runs(owner,action,fingerprint,budget_day,state,committed,quota_environment,quota_pages)
          values ('{uid(6)}','homework',repeat('a',64),timezone('UTC',now())::date,'completed',0,'license-test',5);
        commit;""")
    for n in (7,8,10):
        fp=secrets.token_hex(32)
        expiry="now()-interval '2 days'" if n==8 else "now()+interval '2 days'"
        sql(f"""begin;
            insert into public.play_accounts(owner) values ('{uid(n)}');
            insert into public.play_bindings values ('{fp}','{uid(n)}','license-test','fixture','monthly','active',
                {expiry},now(),false);
            insert into public.play_delivery(fingerprint) values ('{fp}');
            commit;""")
    ensure(rights(2)["plan"]=="free" and rights(6)["remaining"]==0 and rights(7)["plan"]=="pro"
           and rights(8)["plan"]=="free")
    ensure(sql("select enabled from public.play_plans where environment='production';")=="f")
    print("PASS 02 free, 06 no pages, 07 simulated active, 08 simulated expired, production plan disabled")
    me,other=token(2),token(11)
    auth("user",dict(data=dict(language="en",display_name="Example",plan="pro")),method="PUT",token=me)
    for table,field,key,expected in [("profiles","display_name","id","Example"),("account_settings","language","user_id","en")]:
        url=ORIGIN+"/rest/v1/"+table
        request(url,expected=(401,403))
        for own,foreign,n in [(me,other,2),(other,me,11)]:
            exposed=request(url,token=own)
            ensure(len(exposed)==1 and exposed[0][key]==uid(n))
            if n==2:
                ensure(exposed[0][field]==expected)
            target=url+"?"+key+"=eq."+uid(n)
            ensure(request(target,token=foreign)==[])
            ensure(request(target,{field:"de"},method="PATCH",token=foreign)==[])
            request(url,{key:uid(n),field:"en"},token=foreign,expected=(403,))
            ensure(len(request(target,{field:"de"},method="PATCH",token=own))==1)
            request(target,method="DELETE",token=own,expected=(403,))
            request(target,{"updated_at":"1990-01-01"},method="PATCH",token=own,expected=(403,))
    auth("user",dict(data=dict(display_name="X"*75,language="invalid")),method="PUT",token=other)
    ensure(len(request(ORIGIN+"/rest/v1/profiles",token=other)[0]["display_name"])==60)
    ensure(request(ORIGIN+"/rest/v1/account_settings",token=other)[0]["language"]=="system")
    for table in ("play_bindings","play_plans","ai_usage","ai_runs"):
        request(ORIGIN+"/rest/v1/"+table,token=me,expected=(401,403))
    request(ORIGIN+"/rest/v1/rpc/play_entitlement",{"p_owner":uid(2),"p_environment":"license-test"},token=me,expected=(403,))
    ensure(rights(2)["plan"]=="free")
    print("PASS two-way RLS owner writes, cross read/write denied, metadata sync, privilege isolation")
    cloud=EDGE+"/functions/v1/ai-solve"
    data=dict(action="homework",language="de",pages=[dict(number=1,text="2 + 3")])
    request(cloud,data,expected=(401,))
    request(cloud,data,token=token(6),expected=(429,))
    victim=session(10)
    active=victim["access_token"]
    solved=request(cloud,data,token=active)
    run=str(UUID(solved["cloudRunId"]))
    ensure(solved["exercises"][0]["finalResult"]=="Simulierte Antwort")
    report=dict(action="report",runId=run,category="other")
    request(cloud,report,token=other,expected=(403,))
    ensure(request(cloud,report,token=active)["reported"])
    print("PASS local ai-solve denied guest and spent account, simulated response, report owner checked")
    delete=EDGE+"/functions/v1/delete-account"
    request(delete,{},expected=(401,))
    # Exercise SQL in the same authenticated role with synthetic claim timestamps.
    # No JWT is manufactured and these session-local settings end at rollback.
    for method,age,expected in [("password",600,"f"),("password",-100,"f"),("recovery",0,"f"),
                                ("oauth",0,"t"),("password",0,"t"),("token_refresh",0,"f")]:
        result=sql(f"""begin;
            set local request.jwt.claims to '{{}}';
            do $$begin
              perform set_config('request.jwt.claims',jsonb_build_object(
                'sub','{uid(10)}','session_id',(select id from auth.sessions where user_id='{uid(10)}' limit 1),
                'iat',extract(epoch from now()),'amr',jsonb_build_array(jsonb_build_object(
                'method','{method}','timestamp',extract(epoch from now())-({age}))))::text,true);
            end $$;
            set local role authenticated;
            select public.handwriting_delete_identity() is not null;
            rollback;""")
        ensure(result==expected,"AMR age or method mismatch")
    print("PASS six SQL deletion guard cases, stale and future AMR denied even with current iat")
    ensure(request(delete,{"id":uid(11)},token=active)=={"deleted":True})
    login(*accounts[10][:2],denied=True)
    auth("token?grant_type=refresh_token",dict(refresh_token=victim["refresh_token"]),expected=fail)
    request(cloud,data,token=active,expected=(401,403))
    remain=sql(f"""select sum(total) from (
        select count(*) total from auth.users where id='{uid(10)}'
        union all select count(*) from auth.sessions where user_id='{uid(10)}'
        union all select count(*) from public.profiles where id='{uid(10)}'
        union all select count(*) from public.account_settings where user_id='{uid(10)}'
        union all select count(*) from public.ai_runs where owner='{uid(10)}'
        union all select count(*) from public.ai_reports where run_id='{run}'
        union all select count(*) from public.ai_usage where owner='{uid(10)}'
        union all select count(*) from public.play_accounts where owner='{uid(10)}'
        union all select count(*) from public.play_bindings where owner='{uid(10)}'
        ) cascade_rows;""")
    ensure(remain=="0" and session(11)["user"]["id"]==uid(11))
    print("PASS ACCOUNT_10 delete with fresh password, wrong body id ignored, nine cascade checks, login and refresh denied, ACCOUNT_11 unaffected")
    print("PASS suite complete. No outbound provider or SMTP calls.")

if __name__=="__main__":
    main()
