"""Local-only Storage check, private Docker network with an ephemeral filesystem."""
from contextlib import contextmanager
import http.client
import json
from pathlib import Path
import secrets
import time
import traceback
from ink_vault import temporary_stack, lab, docker, sql, ensure
from lab_accounts import pkce, login
from ink_vault import ROUTES, rpc, deleter
from flow17 import uid, call
import hashlib
import os


def storage(method, path, token=None, data=None, expected=(200,)):
    conn = http.client.HTTPConnection("127.0.0.1",56321,timeout=10)
    try:
        headers = {"Content-Type":"application/pdf" if isinstance(data,bytes) else "application/json"}
        if token:
            headers["Authorization"]="Bearer "+token
        conn.request(method, "/storage/v1/"+path,
                     data if data is None or isinstance(data,bytes) else json.dumps(data).encode(),headers)
        response=conn.getresponse()
        raw=response.read(34_000_000)
        if response.status not in expected:
            print("Unexpected storage response",method,response.status,flush=True)
            raise RuntimeError()
        return response.status,raw
    finally:
        conn.close()


@contextmanager
def local_storage():
    lab.IMAGES["storage"]="storage-api:v1.84.19"
    cfg=lab.env_db()
    settings=lab.settings()
    pw=cfg["POSTGRES_PASSWORD"]
    ensure(pw.isalnum())
    sql(f"alter role supabase_storage_admin password '{pw}';")
    env=dict(ANON_KEY=settings["ANON_KEY"],SERVICE_KEY=settings["SERVICE_ROLE_KEY"],
             POSTGREST_URL="http://rest:3000",PGRST_JWT_SECRET=cfg["JWT_SECRET"],AUTH_JWT_SECRET=cfg["JWT_SECRET"],
             DATABASE_URL=f"postgres://supabase_storage_admin:{pw}@db:5432/postgres",
             FILE_SIZE_LIMIT="33554432",STORAGE_BACKEND="file",FILE_STORAGE_BACKEND_PATH="/var/lib/storage",
             TENANT_ID="local",REGION="local",GLOBAL_S3_BUCKET="local",ENABLE_IMAGE_TRANSFORMATION="false")
    try:
        lab.launch("storage",env)
        ensure(lab.own("storage")["State"]["Running"])
        gateway=lab.LAB/"gateway.conf"
        text=gateway.read_text("utf-8").replace("location /auth/v1/", "location /storage/v1/ { proxy_pass http://storage:5000/; }\n   location /auth/v1/")
        gateway.write_text(text,"utf-8")
        cid=lab.own("gateway")["Id"]
        docker("cp",str(gateway),cid+":/tmp/gateway.conf")
        docker("exec",cid,"nginx","-s","reload","-c","/tmp/gateway.conf")
        for _ in range(35):
            state=lab.own("storage")["State"]
            ensure(state["Running"])
            status,_=storage("GET","status",expected=(200,404,502,503))
            if status==200: break
            time.sleep(.5)
        ensure(status==200)
        print("PASS local storage-api ready",flush=True)
        yield settings
    finally:
        if docker("ps","-aq","--filter","label="+lab.LABEL,"--filter","name=^/"+lab.PREFIX+"storage$").strip():
            docker("rm","--force","--volumes",lab.own("storage")["Id"])


def exercise(settings,remove):
    ensure(sql("select to_regclass('storage.objects') is not null")=="t")
    sql("select hw_flow.install_storage()")
    ensure(sql("select not public from storage.buckets where id='hw-private-v1'")=="t")
    print("PASS private storage schema installed",flush=True)
    mail=uid()+"@example.com"
    pw=secrets.token_urlsafe(27)
    phone=pkce(mail,pw,"de")
    tablet=login(mail,pw)
    alt_email=uid()+"@example.com"
    alt_password=secrets.token_urlsafe(27)
    other=pkce(alt_email,alt_password,"en")
    document=uid()
    file=uid()
    data=(Path(__file__).resolve().parents[2]/"PROJECT_MANAGEMENT/test-results/Flow17/Dreisatz.pdf").read_bytes()
    digest=hashlib.sha256(data).hexdigest()
    admin=dict(access_token=settings["SERVICE_ROLE_KEY"])

    def transfer(user,method="GET",status=200,fid=file,doc=document,content=None,job=False,sha=digest):
        headers={"x-file-id":fid,"x-document-id":doc}
        if user: headers["Authorization"]="Bearer "+user["access_token"]
        if job: headers["x-file-job"]="collect"
        if content: headers.update({"Content-Type":"application/pdf","x-content-sha256":sha})
        conn=http.client.HTTPConnection("127.0.0.1",56331,timeout=30)
        try:
            conn.request(method,"/functions/v1/account-file",content,headers)
            res=conn.getresponse()
            raw=res.read()
            if res.status!=status:
                print("Unexpected file status",method,res.status,"expected",status,flush=True)
                raise RuntimeError()
            ensure("no-store" in res.getheader("Cache-Control",""))
            if status==200 and method=="GET": ensure(raw==data and res.getheader("x-content-sha256")==digest)
            elif status==200: return json.loads(raw)
        finally:
            conn.close()

    ROUTES["file_admin"]="/rest/v1/rpc/hw_file_admin"
    rpc(phone,"file_admin",403,p_action="collect",p_input={})
    transfer(None,status=401)
    transfer(phone,"POST",403,job=True)
    transfer(phone,"POST",422,content=data.replace(b"%PDF-",b"%NOT-"))
    payload=dict(operation=uid(),kind="document",title="Test",id=document,baseRevision=0,content=dict(files=[file],format="note/1",pdfDigest=digest))
    call(phone,"put",409,**payload)
    ensure(not call(phone)["items"])
    transfer(phone,"POST",422,content=data[:10]+bytes([data[10]^1])+data[11:])
    transfer(phone,"POST",content=data)
    transfer(phone,"POST",content=data)
    transfer(phone,"POST",409,content=data,sha="a"*64)
    transfer(tablet,status=404)
    transfer(other,status=404)
    call(other,"put",409,**payload)
    call(phone,"put",409,**dict(payload,id=uid()))
    obj=sql("select object_key from hw_flow.files where checked")
    ensure(len(obj)==36)
    path="object/hw-private-v1/"+obj
    for session in (other,phone):
        storage("GET",path,session["access_token"],expected=(400,401,403,404))
        storage("POST","object/hw-private-v1/"+uid(),session["access_token"],data,expected=(400,401,403,404))
    storage("GET","object/public/hw-private-v1/"+obj,expected=(400,401,403,404))
    print("PASS corrupt PDF, checksum, unpublished reference, other owner/document, direct storage and admin operations rejected",flush=True)
    call(phone,"put",**payload)
    transfer(tablet)
    ensure(not transfer(phone,"DELETE")["discarded"])
    transfer(other,status=404)
    transfer(tablet,status=404,doc=uid())
    ensure(sql("select count(*) from storage.objects")=="1")
    print("PASS immutable upload/retry, atomic publish, original bytes and SHA-256 on second login",flush=True)
    cancelled,expired=uid(),uid()
    for fid in (cancelled,expired): transfer(phone,"POST",fid=fid,content=data)
    ensure(transfer(phone,"DELETE",fid=cancelled)["discarded"])
    sql("update hw_flow.files set expires=now()-interval '1 minute' where not published")
    call(phone,"put",409,**dict(payload,operation=uid(),baseRevision=1,content=dict(files=[expired])))
    transfer(tablet)
    ensure(transfer(admin,"POST",job=True)["removed"]==2)
    ensure(sql("select count(*) from storage.objects")=="1")
    import sys
    revision=1
    if "--swift" in sys.argv:
        from ink_vault import ROOT,client
        sys.path.insert(0,str(ROOT/"PROJECT_MANAGEMENT/verification/accounts/swift"))
        import ink16
        def binary(method,fields,body):
            doc,fid,sha=fields
            ensure(doc==document and len(sha)==64 and len(fid)==36)
            headers={"Authorization":"Bearer "+tablet["access_token"],"x-document-id":doc,
                     "x-file-id":fid,"x-content-sha256":sha,"Content-Type":"application/pdf"}
            conn=http.client.HTTPConnection("127.0.0.1",56331,timeout=30)
            try:
                conn.request(method,"/functions/v1/account-file",body or None,headers)
                res=conn.getresponse()
                return res.status,res.read(16*1024*1024)
            finally: conn.close()
        ink16.run(client(tablet),flow=True,binary=binary)
        revision=2
        updated=call(phone,"get",id=document)
        ensure(updated["revision"]==2 and updated["content"]["pdfDigest"]!=digest)
        transfer(phone)
    call(phone,"delete",operation=uid(),id=document,baseRevision=revision)
    transfer(tablet,status=404)
    ensure(transfer(admin,"POST",job=True)["removed"]==revision)
    ensure(transfer(admin,"POST",job=True)["removed"]==0)
    print("PASS abort, expiry, old revision kept, document purge and worker retry",flush=True)
    transfer(other,"POST",content=data)
    from lab_accounts import request
    for user in (other,phone):
        ensure(request(lab.EDGE+"/functions/v1/delete-account",{},token=user["access_token"],expected=(403,))==403)
    print("PASS deletion requires recent reauthentication",flush=True)
    remove(login(alt_email,alt_password))
    ensure(transfer(admin,"POST",job=True)["removed"]==1)
    remove(login(mail,pw))
    for table in ("hw_flow.files","hw_flow.removals","storage.objects","auth.users"):
        ensure(sql("select count(*) from "+table)=="0")
    print("PASS cancel, expired transfer, account cascade, document deletion, idempotent cleanup through Storage API",flush=True)


if __name__=="__main__":
    try:
        ensure(bool(os.environ.get("HW_DENO")))
        with temporary_stack(),local_storage() as settings,deleter(local_settings=settings) as remove:
            exercise(settings,remove)
    except Exception as error:
        locations=[(Path(f.filename).name,f.lineno) for f in traceback.extract_tb(error.__traceback__)]
        raise SystemExit(f"FAIL {type(error).__name__} at {locations}") from None
