"""Run the opt-in Android test against an installed debug build on a disposable, offline AVD."""
import base64
import os
from pathlib import Path
import re
import subprocess
import sys

here = Path(__file__).parent
serial, = sys.argv[1:]
if not re.fullmatch("emulator-[0-9]+", serial):
    raise SystemExit("Bitte die Seriennummer eines Test-Emulators angeben.")
adb = Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk/platform-tools/adb.exe"
package = "com.handscript.app.debug"

def device(*args, data=None):
    return subprocess.check_output([adb, "-s", serial, *args], input=data)

if device("shell", "settings get global airplane_mode_on").strip() != b"1":
    raise SystemExit("Für diesen Test den Flugmodus im Emulator aktivieren.")
device("shell", "run-as", package, "mkdir", "-p", "cache/exports")
fixtures = {name: here/name for name in ("aufgaben.pdf", "scan.pdf", "referenz.json")}
fixtures["personal-profile.json"] = here.parent / "KI5/Notizen.json"
for name, path in fixtures.items():
    raw = path.read_bytes()
    target = "cache/exports/" + name
    device("shell", "-T", f"run-as {package} sh -c 'base64 -d > {target}'", data=base64.b64encode(raw))
    if device("exec-out", "run-as", package, "cat", target) != raw:
        raise RuntimeError(name)
result = device("shell", "am instrument -w -e class com.handscript.app.HomeworkTest "
                f"-e worksheet yes {package}.test/androidx.test.runner.AndroidJUnitRunner").decode()
print(result)
if "OK (2 tests)" not in result:
    raise SystemExit(1)
