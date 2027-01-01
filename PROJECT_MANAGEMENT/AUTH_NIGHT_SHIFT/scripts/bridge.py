"""Only localhost and the lab. /mail/ exists solely in an explicit instrumentation session."""
import sys, os, ssl, threading, time, html, http.client, http.server, re, json, subprocess, shutil
from pathlib import Path
from urllib.parse import urlsplit, parse_qs

import lab

HOME = Path(os.environ["AUTH02_HOME"]).resolve()
MOBILE = HOME / "mobile"
CERT = MOBILE / "res/raw/loopback.pem"
KEY = MOBILE / "temporary.key"


def prepare():
    if CERT.exists() or KEY.exists():
        raise SystemExit("Key or certificate already exists. Choose a new private build directory.")
    CERT.parent.mkdir(parents=True,exist_ok=True)
    (MOBILE / "res/xml").mkdir(parents=True,exist_ok=True)
    (MOBILE / "res/xml/auth02.xml").write_text(
        '<network-security-config><domain-config cleartextTrafficPermitted="false"><domain>localhost</domain>'
        '<trust-anchors><certificates src="@raw/loopback"/></trust-anchors></domain-config></network-security-config>')
    exe=shutil.which("openssl") or r"C:\Program Files\Git\usr\bin\openssl.exe"
    subprocess.run([exe,"req","-x509","-newkey","rsa:2048","-nodes","-keyout",str(KEY),"-out",str(CERT),
                    "-days","30","-subj","/CN=localhost","-addext","subjectAltName=DNS:localhost"],
                   check=True,stderr=subprocess.DEVNULL)


def fetch(port, path, method="GET", body=None, headers=None):
    if port not in (56321,56324,56331): raise ValueError()
    conn=http.client.HTTPConnection("127.0.0.1",port,timeout=12)
    try:
        conn.request(method,path,body,headers or {})
        response=conn.getresponse()
        return response.status,response.read(),response.getheader("Location")
    finally: conn.close()


def mail(email, kind):
    if kind not in ("signup","recovery","email_change") or not re.fullmatch(r"auth02-[a-z0-9-]+@example.com",email):
        raise ValueError()
    for _ in range(35):
        messages=json.loads(fetch(56324,"/api/v1/messages?limit=200")[1])["messages"]
        for item in messages:
            if email not in [to["Address"] for to in item["To"]]: continue
            content=json.loads(fetch(56324,"/api/v1/message/"+item["ID"])[1])
            for href in re.findall(r'href="([^"]+)"',content["HTML"]):
                dest=urlsplit(html.unescape(href))
                if parse_qs(dest.query).get("type") != [kind]: continue
                if dest.path!="/auth/v1/verify" or dest.netloc!="127.0.0.1:56321": raise ValueError()
                status,_,location=fetch(56321,dest.path+"?"+dest.query)
                if status not in (302,303) or not location.startswith(lab.CALLBACK): raise ValueError()
                return location.encode()
        time.sleep(.2)
    raise RuntimeError()


class Bridge(http.server.BaseHTTPRequestHandler):
    def log_message(self,*_): pass

    def send_data(self,status,data=b"{}"):
        self.send_response(status)
        self.send_header("Connection","close")
        self.send_header("Content-Type","application/json")
        self.send_header("Cache-Control","no-store")
        self.send_header("Content-Length",str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def serve(self):
        try:
            n=int(self.headers.get("Content-Length",0))
            if n<0 or n>4500000: return self.send_data(413)
            data=self.rfile.read(n)
            path=urlsplit(self.path).path
            if self.path=="/finish" and self.command=="POST":
                self.send_data(200)
                threading.Thread(target=self.server.shutdown).start()
                return
            if self.server.tests and path.startswith("/mail/") and self.command=="POST":
                return self.send_data(200,mail(data.decode(),path.split("/")[-1]))
            if path in ("/functions/v1/delete-account","/functions/v1/ai-solve"): port=56331
            elif self.server.tests and path=="/rest/v1/rpc/hw_flow" and self.command=="POST": port=56321
            elif re.fullmatch(r"/auth/v1/(signup|token|user|logout|recover|resend)",path): port=56321
            else: return self.send_data(404)
            headers={"Content-Type":"application/json","apikey":self.server.public}
            for h in ("Authorization","Idempotency-Key"):
                if h in self.headers: headers[h]=self.headers[h]
            status,content,_=fetch(port,self.path,self.command,data,headers)
            print(self.command,path,status,round(time.monotonic(),1),flush=True)
            self.send_data(status,content)
        except Exception as exc:
            print("Local request failed",type(exc).__name__,flush=True)
            self.send_data(502)

    do_GET=do_POST=do_PUT=serve


def run(tests):
    tls=ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    tls.load_cert_chain(CERT,KEY)
    with http.server.ThreadingHTTPServer(("127.0.0.1",56343),Bridge) as server:
        server.public=lab.settings()["PUBLISHABLE_KEY"]
        server.tests=tests
        server.socket=tls.wrap_socket(server.socket,server_side=True)
        print("TLS bridge ready",flush=True)
        server.serve_forever()


if __name__=="__main__":
    if sys.argv[1:]==["prepare"]: prepare()
    elif sys.argv[1:] in (["serve"],["test"]): run(sys.argv[1]=="test")
    elif sys.argv[1:]==["stop"]:
        conn=http.client.HTTPSConnection("localhost",56343,context=ssl.create_default_context(cafile=str(CERT)))
        conn.request("POST","/finish")
        conn.getresponse().read()
        conn.close()
    else: raise SystemExit("prepare | serve | test | stop")
