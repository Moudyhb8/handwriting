"""Loopback Supabase and Mailpit for the Auth preview. No configurable remote targets."""
import json
import os
from pathlib import Path
import secrets
import shutil
import subprocess
import sys
import time
import http.client

HERE = Path(__file__).absolute().parent
ROOT = HERE.parents[2]
LAB = Path(os.environ.get("HW_AUTH02_LAB", str(Path(os.environ["TEMP"]) / "hw-auth02-lab")))
sys.path.insert(0,str(LAB / "libs"))
PROJECT = "hw-auth02-lab"
NET = "hw-auth02-loopback"
PRIVATE = "hw-auth02-private"
ORIGIN = "http://127.0.0.1:56321"
MAIL = "http://127.0.0.1:56324"
EDGE = "http://127.0.0.1:56331"
CALLBACK = "com.handscript.app.authpreview.auth://callback/"
PREFIX = "hw-auth02-"
LABEL = "auth02="+PROJECT
IMAGES = {"db":"postgres:17.11.0.006","mail":"mailpit:v1.31.3","gateway":"kong:2.8.1",
          "auth":"gotrue:v2.197.0","authchecks":"gotrue:v2.197.0","rest":"postgrest:v16.5"}

def ensure(ok, why="verification failed"):
    if not ok:
        raise RuntimeError(why)

def docker(*cmd, stdin=None, extra_env=None):
    # No remote daemon or configured CLI project. Never expose Docker logs, raw queries or credentials.
    ensure(not os.getenv("DOCKER_HOST"), "Use local Docker Desktop")
    if cmd[0]!="context":
        ensure(docker("context","show").strip() in {"desktop-linux","default"},"Local Docker context required")
    result = subprocess.run(["docker",*cmd], capture_output=True, input=stdin,
                            env={**os.environ,**(extra_env or {})})
    if result.returncode:
        raise RuntimeError(f"Local Docker {cmd[0]} exited {result.returncode}")
    return result.stdout.decode("utf8",errors="replace")

def own(name):
    ensure(name in IMAGES)
    inspect = json.loads(docker("inspect",PREFIX+name))[0]
    ensure(inspect["Config"]["Labels"].get("auth02")==PROJECT
           and inspect["Config"]["Image"]=="public.ecr.aws/supabase/"+IMAGES[name],"Not own service")
    return inspect

def sql(statement):
    own("db")
    return docker("exec","-i",PREFIX+"db","psql","-X","-U","supabase_admin","-d","postgres","-Atq","-v","ON_ERROR_STOP=1",
                  stdin=statement.encode("utf-8")).strip()

def env_db():
    return dict(v.split("=",1) for v in own("db")["Config"]["Env"] if "=" in v)

def settings():
    import jwt
    for name,port in (("gateway","56321"),("mail","56324")):
        bindings = own(name)["NetworkSettings"]["Ports"]
        ensure([e for entries in bindings.values() for e in entries or []]==[{"HostIp":"127.0.0.1","HostPort":port}],
               "Incorrect port binding")
    secret = env_db()["JWT_SECRET"]
    def key(role):
        return jwt.encode({"iss":"auth02","role":role,"iat":int(time.time()),"exp":int(time.time())+86400},
                          secret,algorithm="HS256")
    public=key("anon")
    return dict(API_URL=ORIGIN,MAILPIT_URL=MAIL,ANON_KEY=public,PUBLISHABLE_KEY=public,SERVICE_ROLE_KEY=key("service_role"))

def launch(name,env=None,args=(),ports=(),command=()):
    env=env or {}
    options=[item for key in env for item in ("--env",key)]
    docker("run","--detach","--pull=never","--log-driver","none","--network",PRIVATE,"--network-alias",name,
           "--name",PREFIX+name,"--label",LABEL,*options,*args,*ports,
           "public.ecr.aws/supabase/"+IMAGES[name],*command,extra_env=env)
    if ports:
        docker("network","connect","--alias",name,NET,PREFIX+name)

def start():
    import jwt  # Check the only non-stdlib requirement before creating containers.
    ensure(not docker("ps","-aq","--filter","label="+LABEL).strip(),"Lab already exists")
    for network in (PRIVATE,NET):
        if network not in docker("network","ls","--format","{{.Name}}").splitlines():
            docker("network","create","--label",LABEL,*(("--internal",) if network==PRIVATE else ()),network)
        net = json.loads(docker("network","inspect",network))[0]
        ensure(net["Labels"].get("auth02")==PROJECT and not net.get("Containers")
               and net["Internal"]==(network==PRIVATE),"Wrong Docker network")
    launch("db",dict(POSTGRES_PASSWORD=secrets.token_hex(24),JWT_SECRET=secrets.token_hex(48),
                     JWT_EXP="3600",POSTGRES_DB="postgres"))
    launch("mail",ports=("-p","127.0.0.1:56324:8025"))
    for _ in range(90):
        if own("db")["State"]["Health"]["Status"]=="healthy":
            break
        time.sleep(1)
    else:
        raise RuntimeError("Database health timeout")
    initialize()

def notification_config(auth):
    for name in ("password_changed","email_changed"):
        kind = name.upper()+"_NOTIFICATION"
        auth["GOTRUE_MAILER_NOTIFICATIONS_"+name.upper()+"_ENABLED"]="true"
        auth["GOTRUE_MAILER_TEMPLATES_"+kind]="http://gateway:8080/mail/"+name+".html"
        source=HERE.parent/"email-templates/auto"/(name+".subject.txt")
        auth["GOTRUE_MAILER_SUBJECTS_"+kind]=source.read_text(encoding="utf-8-sig").strip()

def initialize():
    cfg=env_db()
    secret=cfg["JWT_SECRET"]
    pw=cfg["POSTGRES_PASSWORD"]
    ensure(pw.isalnum())
    sql(f"alter role supabase_auth_admin password '{pw}'; alter role authenticator password '{pw}';")
    for file in sorted((ROOT/"supabase/migrations").glob("*.sql")):
        print("Applying",file.name,flush=True)
        sql("begin;\n"+file.read_text(encoding="utf-8-sig")+"\ncommit;")
    launch("rest",dict(PGRST_DB_URI=f"postgres://authenticator:{pw}@db:5432/postgres",
                       PGRST_DB_SCHEMAS="public",PGRST_DB_ANON_ROLE="anon",PGRST_JWT_SECRET=secret,
                       PGRST_DB_MAX_ROWS="500",PGRST_DB_EXTRA_SEARCH_PATH="public,extensions"))
    redirects = [f"com.handscript.app.{variant}.auth://callback/{path}"
                 for variant in ("debug","authpreview") for path in ("confirm","reset","email")]
    auth=dict(GOTRUE_API_HOST="0.0.0.0",GOTRUE_API_PORT="9999",API_EXTERNAL_URL=ORIGIN,
              GOTRUE_SITE_URL=ORIGIN,GOTRUE_URI_ALLOW_LIST=",".join(redirects),
              GOTRUE_DB_DRIVER="postgres",GOTRUE_DB_DATABASE_URL=f"postgres://supabase_auth_admin:{pw}@db:5432/postgres?sslmode=disable",
              GOTRUE_JWT_ADMIN_ROLES="service_role",GOTRUE_JWT_AUD="authenticated",GOTRUE_JWT_DEFAULT_GROUP_NAME="authenticated",
              GOTRUE_JWT_EXP="3600",GOTRUE_JWT_SECRET=secret,GOTRUE_SECURITY_REFRESH_TOKEN_ROTATION_ENABLED="true",
              GOTRUE_EXTERNAL_EMAIL_ENABLED="true",GOTRUE_EXTERNAL_ANONYMOUS_USERS_ENABLED="false",
              GOTRUE_MAILER_AUTOCONFIRM="false",GOTRUE_MAILER_SECURE_EMAIL_CHANGE_ENABLED="true",
              GOTRUE_PASSWORD_MIN_LENGTH="8",GOTRUE_SMTP_HOST="mail",GOTRUE_SMTP_PORT="1025",
              GOTRUE_SMTP_ADMIN_EMAIL="auth@example.com",GOTRUE_SMTP_SENDER_NAME="HANDWRITING",
              GOTRUE_SMTP_MAX_FREQUENCY="2s",GOTRUE_RATE_LIMIT_EMAIL_SENT="180",
              GOTRUE_RATE_LIMIT_TOKEN_VERIFICATIONS="300",GOTRUE_RATE_LIMIT_TOKEN_REFRESH="300")
    templates = HERE.parent / "email-templates/auto"
    for name in ("confirmation","recovery","email_change"):
        auth["GOTRUE_MAILER_URLPATHS_"+name.upper()]="/auth/v1/verify"
        auth["GOTRUE_MAILER_TEMPLATES_"+name.upper()]="http://gateway:8080/mail/"+name+".html"
        auth["GOTRUE_MAILER_SUBJECTS_"+name.upper()]=(templates / (name+".subject.txt")).read_text(encoding="utf-8-sig").strip()
    # Optional notices are proven separately in lab_faults.py without restarting this stack.
    launch("auth",auth)
    sql("update public.play_plans set enabled=true where environment='license-test';")
    LAB.mkdir(parents=True,exist_ok=True)
    (LAB/"gateway.conf").write_text("""pid /tmp/nginx.pid;
error_log /dev/null emerg;
events { worker_connections 128; }
http {
 access_log off;
 client_body_temp_path /tmp/body;
 proxy_temp_path /tmp/proxy;
 fastcgi_temp_path /tmp/fcgi;
 uwsgi_temp_path /tmp/uwsgi;
 scgi_temp_path /tmp/scgi;
 server {
   listen 8080;
   location /auth/v1/ { proxy_pass http://auth:9999/; proxy_set_header Host 127.0.0.1:56321; }
   location /rest/v1/ { proxy_pass http://rest:3000/; }
   location /mail/ { alias /templates/; }
   location / { return 404; }
 }
}
""",encoding="utf-8")
    args=("--entrypoint","nginx","--health-cmd","wget -qO /dev/null http://127.0.0.1:8080/auth/v1/health","-v",str(LAB/"gateway.conf")+":/tmp/gateway.conf:ro",
          "-v",str(templates)+":/templates:ro")
    launch("gateway",args=args,ports=("-p","127.0.0.1:56321:8080"),command=("-c","/tmp/gateway.conf","-g","daemon off;"))
    wait_ready()

def wait_ready():
    for _ in range(45):
        try:
            test = http.client.HTTPConnection("127.0.0.1",56321,timeout=2)
            test.request("GET","/auth/v1/health")
            if test.getresponse().status==200:
                settings()
                print("Local Auth, PostgreSQL and Mailpit ready on loopback.")
                return
        except OSError:
            pass
        time.sleep(1)
    raise RuntimeError("Auth health timeout")

def resume():
    for name in ("db","mail","auth","rest","gateway"):
        if not own(name)["State"]["Running"]:
            docker("start",PREFIX+name)
        if name=="db":
            for _ in range(90):
                if own("db")["State"]["Health"]["Status"]=="healthy":
                    break
                time.sleep(1)
            else:
                raise RuntimeError("Database health timeout")
    wait_ready()

def stop():
    for name in ("gateway","auth","rest","mail","db"):
        if docker("ps","-aq","--filter","name=^/"+PREFIX+name+"$").strip():
            own(name)
            docker("stop",PREFIX+name)
    print("Own services stopped, data retained.")

def edge():
    key=settings()["SERVICE_ROLE_KEY"]
    deno=os.environ.get("HW_DENO") or shutil.which("deno")
    ensure(deno,"Set HW_DENO to a local Deno executable.")
    env = {k:v for k,v in os.environ.items() if not k.startswith(("SUPABASE_", "GOTRUE_", "POSTGRES_", "OPENAI_"))}
    env.update(SUPABASE_SERVICE_ROLE_KEY=key)
    return subprocess.run([deno,"run","--no-prompt","--cached-only","--no-lock",
            "--allow-net=127.0.0.1:56321,127.0.0.1:56331","--allow-env=SUPABASE_SERVICE_ROLE_KEY",
            str(ROOT / "supabase/tests/lab_edge.ts")],env=env).returncode

if __name__ == "__main__":
    actions={"start":start,"resume":resume,"check":wait_ready,"stop":stop,"edge":edge}
    ensure(len(sys.argv)==2 and sys.argv[1] in actions,"Choose start/resume/check/edge/stop")
    sys.exit(actions[sys.argv[1]]())
