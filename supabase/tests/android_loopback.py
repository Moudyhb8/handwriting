"""Disposable HTTPS bridge to the isolated local stack. No request or response logs."""
import http.server
import ssl
import sys
import threading
from local_stack import *

LAB = Path(os.environ["HW_SUPABASE_LAB"])/"mobile"


def prepare():
    settings()
    for folder in ("raw","xml"):
        (LAB/"res"/folder).mkdir(parents=True,exist_ok=True)
    (LAB/"AndroidManifest.xml").write_text(
        '<manifest xmlns:android="http://schemas.android.com/apk/res/android">'
        '<application android:networkSecurityConfig="@xml/local_acceptance"/></manifest>')
    (LAB/"res/xml/local_acceptance.xml").write_text(
        '<network-security-config><domain-config cleartextTrafficPermitted="false"><domain>localhost</domain>'
        '<trust-anchors><certificates src="@raw/loopback"/></trust-anchors></domain-config></network-security-config>')
    subprocess.run([os.environ.get("OPENSSL","openssl"),"req","-x509","-newkey","rsa:2048","-nodes",
                    "-keyout",str(LAB/"temporary.key"),"-out",str(LAB/"res/raw/loopback.pem"),
                    "-days","1","-subj","/CN=localhost","-addext","subjectAltName=DNS:localhost"],
                   check=True,stderr=subprocess.DEVNULL)


class Bridge(http.server.BaseHTTPRequestHandler):
    def log_message(self, *_):
        pass

    def send_data(self, status, data):
        self.send_response(status)
        self.send_header("Connection","close")
        self.send_header("Content-Type","application/json")
        self.send_header("Content-Length",str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def serve(self):
        try:
            if self.path == "/finish" and self.command=="POST":
                self.send_data(200,b"{}")
                threading.Thread(target=self.server.shutdown).start()
                return
            if self.path.startswith("/mail/") and self.command=="POST":
                kind = self.path.split("/")[-1]
                assert kind in ("signup","recovery")
                email = self.rfile.read(int(self.headers["Content-Length"])).decode()
                assert re.fullmatch(r"[a-f0-9-]+@example.com",email)
                link = link_for(email,kind)
                dest = request(link,expected=(302,303))
                assert dest.startswith(CALLBACK)
                self.send_data(200,dest.encode())
                return
            assert self.path.startswith("/auth/v1/") or self.path=="/functions/v1/delete-account"
            endpoint = self.server.edge if self.path.startswith("/functions") else ORIGIN
            port = urlsplit(endpoint).port
            headers = {"Content-Type":"application/json","apikey":self.server.public}
            if "Authorization" in self.headers:
                headers["Authorization"] = self.headers["Authorization"]
            conn = http.client.HTTPConnection("127.0.0.1",port,timeout=12)
            try:
                conn.request(self.command,self.path,self.rfile.read(int(self.headers.get("Content-Length",0))),headers)
                reply = conn.getresponse()
                content = reply.read()
                label = urlsplit(self.path).path.rsplit("/",1)[-1]
                if label in ("signup","token","user","logout","delete-account","recover"):
                    print(label, reply.status,flush=True)
                self.send_data(reply.status,content)
            finally:
                conn.close()
        except Exception:
            self.send_data(502,b"{}")

    do_GET = do_POST = do_PUT = serve


def run():
    config = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    config.load_cert_chain(LAB/"res/raw/loopback.pem",LAB/"temporary.key")
    with local_edge() as edge, http.server.ThreadingHTTPServer(("127.0.0.1",55443),Bridge) as server:
        server.public = settings()["PUBLISHABLE_KEY"]
        server.edge = edge
        server.socket = config.wrap_socket(server.socket,server_side=True)
        print("Local TLS bridge ready",flush=True)
        server.serve_forever()


if __name__=="__main__":
    if sys.argv[1:]==["prepare"]:
        prepare()
    elif sys.argv[1:]==["serve"]:
        run()
    elif sys.argv[1:] in (["stop"],["restart"]):
        conn = http.client.HTTPSConnection("localhost",55443,
            context=ssl.create_default_context(cafile=str(LAB/"res/raw/loopback.pem")))
        conn.request("POST","/finish")
        assert conn.getresponse().status == 200
        conn.close()
        if sys.argv[1]=="restart":
            time.sleep(1)
            run()
        else:
            (LAB/"temporary.key").unlink()
