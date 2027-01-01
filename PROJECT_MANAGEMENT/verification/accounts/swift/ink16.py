"""Linux transport for the isolated ink_vault.py integration test. No production config."""
import base64
import io
import json
from pathlib import Path
import re
import subprocess
import tarfile

HERE = Path(__file__).resolve().parent
PROJECT = HERE.parents[3]
SOURCE = PROJECT / "ios" / "Handwriting"


def run(call, *, flow=False, android=False, binary=None, template=False):
    code = io.BytesIO()
    with tarfile.open(fileobj=code, mode="w") as archive:
        for path in [HERE / ("FlowRoundtrip.swift" if flow else "InkRoundtrip.swift"), *sorted((SOURCE / "Core").glob("*.swift")),
                     SOURCE / "Profiles" / "ProfileData.swift"]:
            archive.add(path, arcname=path.name)
        if binary:
            import hashlib
            sums=[]
            for name in ("Dreisatz.pdf","Vorher.pdf"):
                path=PROJECT/"PROJECT_MANAGEMENT/test-results/Flow17"/name
                archive.add(path,arcname=name)
                sums.append(hashlib.sha256(path.read_bytes()).hexdigest())
            payload="\n".join(sums).encode("ascii")
            info=tarfile.TarInfo("hashes")
            info.size=len(payload)
            archive.addfile(info,io.BytesIO(payload))
    cid = subprocess.check_output(["docker", "create", "-i", "--network", "none", "--log-driver", "none",
                                  "--pull", "never", "-w", "/test", "swift:6.0.3-noble", "bash", "-ec",
                                  ("swiftc -swift-version 5 " + ("-D TEMPLATE_TRANSFER " if template else "") + ("-D ANDROID_TRANSFER " if android else "-D PDF_TRANSFER " if binary else "") +
                                   "*.swift -o checks && exec ./checks")], text=True).strip()
    if not re.fullmatch("[a-f0-9]{64}", cid):
        raise RuntimeError("Unexpected container ID")
    try:
        subprocess.run(["docker", "cp", "-", cid + ":/test"], input=code.getvalue(), check=True)
        proc = subprocess.Popen(["docker", "start", "-ai", cid], stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                stderr=subprocess.DEVNULL)
        try:
            seen = []
            for _ in range(16):
                line = proc.stdout.readline()
                if line.strip() == b"PASS":
                    break
                if not line:
                    if flow: print("Swift checks completed before interruption:",len(seen),flush=True)
                    raise RuntimeError("Swift library scenario stopped after " + str(len(seen)) + " operations")
                if flow and line.startswith(b"FAIL "):
                    if re.fullmatch(rb"FAIL [A-Za-z]+\s*",line):
                        print("Swift",len(seen),line.decode().strip(),flush=True)
                    raise RuntimeError("Swift contract failed")
                method, path, encoded, *fields = json.loads(line)
                if binary and path=="/functions/v1/account-file" and method in ("GET","POST"):
                    status,body=binary(method,fields,base64.b64decode(encoded,validate=True))
                elif (method, path) != ("GET", "/auth/v1/user") and not (
                        method == "POST" and (path == "/rest/v1/rpc/hw_flow" if flow else re.fullmatch(r"/rest/v1/rpc/hw_ink_(?:list|save|get|delete)", path))):
                    raise RuntimeError("Unexpected operation")
                else:
                    status, body = call(method, path, base64.b64decode(encoded, validate=True))
                if status != 200:
                    raise RuntimeError("Unexpected " + path + " status " + str(status))
                seen.append(path.rsplit("/", 1)[1])
                proc.stdin.write(str(status).encode("ascii") + b" " + base64.b64encode(body) + b"\n")
                proc.stdin.flush()
            else:
                raise RuntimeError("Too many operations")
            if binary:
                if proc.wait(timeout=30)!=0 or seen!=["user"]*2+["hw_flow"]*2+["account-file","hw_flow","account-file","hw_flow","hw_flow","account-file"]:
                    raise RuntimeError("Incomplete Swift binary round trip")
                print("PASS portable Swift client downloaded Android PDF, published a new revision and fetched exact bytes")
                return
            if android:
                if proc.wait(timeout=30) != 0 or seen != ["user"]*2+["hw_flow"]*4:
                    raise RuntimeError("Incomplete Android to Swift transfer")
                print("PASS Swift read Android ink and solution and saved an edited revision",flush=True)
                return
            if flow:
                if proc.wait(timeout=30) != 0 or seen != ["user"]*2+["hw_flow"]*3+["user"]*2+["hw_flow"]*5:
                    raise RuntimeError("Incomplete Swift flow round trip")
                print("PASS Swift clients, shared profile, note, second-device edit and reload via PostgREST")
                return
            if proc.wait(timeout=30) != 0 or seen != [
                    "user", "user", "hw_ink_list", "hw_ink_save", "user", "user",
                    "hw_ink_list", "hw_ink_get", "hw_ink_delete", "hw_ink_list"]:
                raise RuntimeError("Incomplete Swift round trip")
            print("PASS Swift clients in two sessions, real PostgREST save, list, restore, delete, local copy retained.")
        finally:
            if proc.poll() is None:
                proc.terminate()
    finally:
        subprocess.run(["docker", "rm", "-f", cid], check=True, stdout=subprocess.DEVNULL)
