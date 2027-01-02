"""Requires the Auth02 read-only AVD, test APK pair, airplane mode and loopback TLS."""
import os
import hashlib
import sys
import ssl
import threading
import http.server
from pathlib import Path
from ink_vault import ROOT, temporary_stack, lab, ensure, deleter
from contextlib import nullcontext, contextmanager
import bridge

sys.path.insert(0,str(ROOT/"PROJECT_MANAGEMENT/verification/accounts"))
import device

output = ROOT / "PROJECT_MANAGEMENT/test-results" / ("Design18/journey" if "--design18" in sys.argv else "Flow17")
output.mkdir(exist_ok=True,parents=True)
device.dest = output
ensure(os.environ.get("ANDROID_SERIAL") == "emulator-5592")
device.guard()
ensure("tcp:56343" not in device.adb("reverse","--list"))
tls = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
tls.load_cert_chain(bridge.CERT, bridge.KEY)
@contextmanager
def tablet_size():
    import time
    device.guard()
    for setting in ("density","size"):
        ensure("Override" not in device.adb("shell","wm",setting))
    try:
        device.adb("shell","wm","density","240")
        device.adb("shell","wm","size","1600x1200")
        time.sleep(2)
        ensure("1600x1200" in device.adb("shell","wm","size"))
        device.record("Tablet viewport 1600x1200 at 240 dpi")
        yield
    finally:
        device.guard()
        for setting in ("size","density"):
            device.adb("shell","wm",setting,"reset")
            ensure("Override" not in device.adb("shell","wm",setting))

class FlowBridge(bridge.Bridge):
    def serve(self):
        if self.path!="/functions/v1/account-file" or not self.server.files:
            return super().serve()
        import http.client
        conn=http.client.HTTPConnection("127.0.0.1",56331,timeout=70)
        try:
            n=int(self.headers.get("Content-Length",0))
            if n<0 or n>16777216: return self.send_data(413)
            wanted=("Authorization","Content-Type","x-document-id","x-file-id","x-content-sha256")
            headers={k:self.headers[k] for k in wanted if k in self.headers}
            conn.request(self.command,self.path,self.rfile.read(n) if n else None,headers)
            res=conn.getresponse()
            raw=res.read(16777217)
            ensure(len(raw)<=16777216)
            print(self.command,"account-file",res.status,flush=True)
            self.send_response(res.status)
            for k in ("Content-Type","x-content-sha256"):
                if res.getheader(k): self.send_header(k,res.getheader(k))
            self.send_header("Connection","close")
            self.send_header("Content-Length",str(len(raw)))
            self.send_header("Cache-Control","no-store")
            self.end_headers()
            self.wfile.write(raw)
        finally:
            conn.close()

    do_GET = serve

    def do_POST(self):
        if self.path=="/fixture/race" and "--conflict" in sys.argv:
            from flow17 import call, uid
            second=self.server.second
            row,=[r for r in call(second)["items"] if r["kind"]=="document"]
            ensure(row["revision"]==5)
            data=call(second,"get",id=row["id"])["content"]
            data.pop("files",None)
            data.pop("pdfDigest",None)
            data["margin"]=24
            reply=call(second,"put",id=row["id"],baseRevision=5,operation=uid(),kind="document",
                       content=data,title="Test 03 Remote")
            ensure(reply["revision"]==6)
            self.send_data(200,b"{}")
            return
        if self.path!="/fixture/new":
            return self.serve()
        import secrets
        # A fresh value for a brand new disposable login. Never return an existing password.
        password=secrets.token_urlsafe(27)
        self.server.new_fixture=password
        self.send_data(200,password.encode("ascii"))


def swift_return(server):
    from ink_vault import client, ROUTES
    ROUTES["flow"]="/rest/v1/rpc/hw_flow"
    from lab_accounts import login
    import re
    sys.path.insert(0,str(ROOT/"PROJECT_MANAGEMENT/verification/accounts/swift"))
    import ink16
    email=lab.sql("select email from auth.users order by created_at desc limit 1")
    ensure(re.fullmatch(r"auth02-[a-f0-9-]{12}@example[.]com",email))
    session=login(email,server.new_fixture)
    server.new_fixture=None
    ensure(session["user"]["email"]==email)
    if "--conflict" in sys.argv: server.second=session
    ink16.run(client(session),flow=True,android=True,template=templates)
    device.run("PreviewJourneyTest#reopenSwiftRevision")
    print("PASS Android reopened Swift revision 4 with the same profile and structured exercises",flush=True)


from flow_storage import local_storage
interactive = "--manual" in sys.argv or "--demo" in sys.argv
files = "--files" in sys.argv or interactive
if files and not interactive: ensure("--swift" in sys.argv and "--dialog" in sys.argv)
templates = "--template" in sys.argv
if templates:
    ensure(not interactive and "--dialog" in sys.argv)
    files=True
tablet = "--tablet" in sys.argv
dialog = "--dialog" in sys.argv or interactive
if dialog:
    ensure(bool(os.environ.get("HW_DENO")))
with temporary_stack(), (local_storage() if files else nullcontext()), (tablet_size() if tablet else nullcontext()), (deleter(start_only=True,school="--manual" not in sys.argv) if dialog else nullcontext()), http.server.ThreadingHTTPServer(("127.0.0.1",56343),FlowBridge) as server:
    server.public = lab.settings()["PUBLISHABLE_KEY"]
    server.files = files
    if files:
        lab.sql("select hw_flow.install_storage()")
    server.tests = True
    server.socket = tls.wrap_socket(server.socket,server_side=True)
    thread = threading.Thread(target=server.serve_forever,daemon=True)
    thread.start()
    device.adb("reverse","tcp:56343","tcp:56343")
    ports=[]
    try:
        if interactive:
            bundle=ROOT/"release/flow-17"
            for name,pkg in [("HANDWRITING-17.apk",device.pkg),("Test-17.apk",device.pkg+".test")]:
                apk=bundle/name
                expected=hashlib.sha256(apk.read_bytes()).hexdigest()+"  "+name
                ensure(expected in (bundle/"SHA256SUMS.txt").read_text("utf8").splitlines())
                device.install(apk,pkg)
            for port in ("tcp:56321","tcp:56324"):
                ensure(port not in device.adb("reverse","--list"))
                device.adb("reverse",port,port)
                ports.append(port)
        else:
            device.install(device.built/"debug/app-debug.apk",device.pkg)
            device.install(device.built/"androidTest/debug/app-debug-androidTest.apk",device.pkg+".test")
        if "--full" in sys.argv: device.run("CustomerUiTest")
        if "--pdf" in sys.argv:
            device.run("FlowRevisionTest")
            for name in ("Vorher","Dreisatz"):
                data = device.adb("exec-out","run-as",device.pkg,"cat","cache/flow-"+name+".pdf",bytes_out=True)
                ensure(data.startswith(b"%PDF-") and len(data)>1000)
                (output / (name+".pdf")).write_bytes(data)
        for lang in (("de",) if interactive else ("de","en")):
            device.guard()
            ensure("Success" in device.adb("shell","pm","clear",device.pkg))
            device.adb("shell","cmd","locale","set-app-locales",device.pkg,"--locales",lang)
            device.record("Language "+lang)
            import time
            time.sleep(2)
            if interactive:
                if "--demo" in sys.argv:
                    device.run("PreviewJourneyTest#fullTemplate")
                    device.run("PreviewJourneyTest#adjustment")
                device.adb("shell","am","start","-n",device.pkg+"/com.handscript.app.MainActivity")
                print("Auth02 ready. Mailpit on the emulator at http://127.0.0.1:56324",flush=True)
                if "--check-start" in sys.argv:
                    time.sleep(3)
                    ensure(device.pkg in device.adb("shell","dumpsys","activity","top"))
                    print("PASS signed local APK pair, sample sign-in and interactive entry point" if "--demo" in sys.argv
                          else "PASS signed local APK pair and manual launch",flush=True)
                else:
                    input("Press Enter here to close and discard the temporary test lab. ")
                break
            device.run("PreviewJourneyTest#fullTemplate" if templates else "PreviewJourneyTest#productFlow")
            form = "tablet" if tablet else "phone"
            for name in (("intro","home","setup","paused","blank","filled") if templates else ("intro","home","setup","paused")):
                data = device.adb("exec-out","run-as",device.pkg,"cat","cache/flow-"+name+".png",bytes_out=True)
                ensure(data.startswith(b"\x89PNG") and len(data)>1000)
                (output / (form+"-"+lang+"-"+name+".png")).write_bytes(data)
            if dialog:
                before = int(lab.sql("select count(*) from public.ai_runs"))
                if templates:
                    count_before=int(lab.sql("select count(*) from public.ai_runs"))
                    device.run("PreviewJourneyTest#templateConversion")
                    ensure(int(lab.sql("select count(*) from public.ai_runs"))==count_before)
                    data=device.adb("exec-out","run-as",device.pkg,"cat","cache/template-convert.pdf",bytes_out=True)
                    ensure(data.startswith(b"%PDF-") and len(data)>1024)
                    (output/(form+"-"+lang+"-convert.pdf")).write_bytes(data)
                    print("PASS same typed worksheet converted without solving, profile change or model request",flush=True)
                try:
                    device.run("PreviewJourneyTest#adjustment")
                except SystemExit:
                    count = lab.sql("select jsonb_array_length(content->'structure'->'exercises') from hw_flow.versions where rev=1 and content ? 'structure' order by saved_at desc limit 1")
                    if count.isdigit():
                        print("Diagnostic: number of synthetic exercises saved",int(count),flush=True)
                        labels = lab.sql("select string_agg(case when q->>'exerciseId' ~ '^[0-9]{0,3}[a-z]?$' then q->>'exerciseId' else '?' end,',') from (select content from hw_flow.versions where rev=1 and content ? 'structure' order by saved_at desc limit 1) v,jsonb_array_elements(v.content->'structure'->'exercises') q")
                        print("Synthetic labels", labels[:24], flush=True)
                    raise
                if templates and "--swift" not in sys.argv:
                    device.run("PreviewJourneyTest#templateExport")
                    data=device.adb("exec-out","run-as",device.pkg,"cat","cache/template-export.pdf",bytes_out=True)
                    ensure(data.startswith(b"%PDF-") and len(data)>1024)
                    (output/(form+"-"+lang+"-template.pdf")).write_bytes(data)
                    print("PASS blank rejected, synthetic template saved and used for private PDF round trip",flush=True)
                if "--swift" in sys.argv:
                    swift_return(server)
                    if files:
                        device.run("PreviewJourneyTest#accountFile")
                        device.run("PreviewJourneyTest#reopenFile")
                        print("PASS Android private PDF upload, repeat, restart and byte-for-byte download",flush=True)
                if "--conflict" in sys.argv:
                    from flow17 import call
                    device.run("PreviewJourneyTest#conflictWhileEditing")
                    data=device.adb("exec-out","run-as",device.pkg,"cat","cache/flow-compare.png",bytes_out=True)
                    ensure(data.startswith(b"\x89PNG"))
                    (output / (form+"-"+lang+"-compare.png")).write_bytes(data)
                    device.run("PreviewJourneyTest#recoverConflict")
                    device.run("PreviewJourneyTest#reopenConflictCopy")
                    documents=[r for r in call(server.second)["items"] if r["kind"]=="document"]
                    ensure(len(documents)==2 and not any(r["deleted"] for r in documents))
                    states={r["revision"]:call(server.second,"get",id=r["id"])["content"] for r in documents}
                    ensure(states[6]["margin"]==24 and states[1]["margin"]==19)
                    ensure(states[6]["structure"]["exercises"]==states[1]["structure"]["exercises"])
                    server.second=None
                    print("PASS remote revision 6 unchanged and separate copy at 1 after two restarts",flush=True)
                if templates:
                    if "--swift" in sys.argv:
                        data=device.adb("exec-out","run-as",device.pkg,"cat","cache/template-export.pdf",bytes_out=True)
                        ensure(data.startswith(b"%PDF-") and len(data)>1024)
                        (output/(form+"-"+lang+"-template.pdf")).write_bytes(data)
                        print("PASS blank rejected, synthetic template saved and used for private PDF round trip",flush=True)
                after = int(lab.sql("select count(*) from public.ai_runs"))
                ensure(after==before+3)
                print("PASS three simulated requests (worksheet double tap, question, revision), none for preview, save, undo or sync", flush=True)
    finally:
        device.adb("shell","am","force-stop",device.pkg)
        device.adb("reverse","--remove","tcp:56343")
        for port in ports: device.adb("reverse","--remove",port)
        server.shutdown()
        thread.join(timeout=5)
