"""Only dedicated Auth02 emulator. Do not retain instrumentation output containing UI trees."""
from pathlib import Path
import subprocess,os,sys,re,time,datetime
import lab
HERE=Path(__file__).absolute().parent.parent
SDK=Path(os.environ["LOCALAPPDATA"])/"Android/Sdk"
PKG="com.handscript.app.authpreview"
HOME=Path(os.environ["AUTH02_HOME"])
RUNNER=PKG+".test/androidx.test.runner.AndroidJUnitRunner"

def adb(*args, raw=False):
    data=subprocess.run([SDK/"platform-tools/adb.exe","-s","emulator-5592",*args],capture_output=True,timeout=350)
    if data.returncode: raise RuntimeError("ADB operation failed: "+str(args[0]))
    return data.stdout if raw else data.stdout.decode(errors="replace").strip()

def record(text):
    print(text, flush=True)
    with (HERE/"test-results"/"device.txt").open("a",encoding="utf-8") as f:
        f.write(datetime.datetime.now().astimezone().isoformat(timespec="seconds")+" "+text+"\n")

def device():
    if adb("emu","avd","name").splitlines()[0]!="Auth02": raise RuntimeError("Wrong AVD")
    if adb("shell","getprop","sys.boot_completed")!="1": raise RuntimeError("Not ready")
    adb("reverse","tcp:56343","tcp:56343")

def capture():
    names=adb("shell","run-as",PKG,"ls","cache").splitlines()
    for name in names:
        if not re.fullmatch(r"auth02-[a-z-]+-(de|en)\.png",name): continue
        data=adb("exec-out","run-as",PKG,"cat","cache/"+name,raw=True)
        if not data.startswith(b"\x89PNG"): raise RuntimeError("No PNG")
        (HERE/"screenshots"/name).write_bytes(data)

def run(test):
    adb("shell","am","force-stop",PKG)
    t=time.monotonic()
    report=adb("shell","am","instrument","-w","-e","class","com.handscript.app."+test,RUNNER)
    passed=re.search(r"OK \(\d+ tests?\)",report)
    duration=round(time.monotonic()-t,1)
    if not passed:
        record(test+" FAILED "+str(duration)+"s")
        # Never emit raw Compose trees, request details, or logcat.
        for line in report.splitlines():
            if re.match(r"^\s*at com\.handscript\.app\..*\.kt:\d+\)",line): print(line[:200])
            elif re.match(r"^[a-zA-Z.]+(Exception|Error):",line): print(line.split(":")[0])
            elif line.startswith("java.lang.AssertionError: Failed"): print(line[:64].split("'")[0])
        raise SystemExit(1)
    record(test+" "+passed.group(0)+" "+str(duration)+"s")

def install(kind):
    apk={"old":"prev/app/build/outputs/apk/debug/app-debug.apk",
         "new":"android/app/build/outputs/apk/debug/app-debug.apk",
         "test":"android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"}[kind]
    if "Success" not in adb("install","-r","-t",str(HOME/apk)): raise RuntimeError("Install failed")
    version=re.search(r"versionCode=(\d+)",adb("shell","dumpsys","package",PKG))
    record("install -r "+kind+" version "+(version[1] if version else "?"))

if __name__=="__main__":
    device()
    for step in sys.argv[1:]:
        if step in ("new","test","old"): install(step)
        elif step=="capture": capture()
        elif step in ("de","en"):
            adb("shell","am","force-stop",PKG)
            adb("shell","cmd","locale","set-app-locales",PKG,"--locales",step)
            record("App locale "+step)
        elif step=="fresh":
            if "Success" not in adb("shell","pm","clear",PKG): raise RuntimeError("Could not clear dedicated preview")
            record("Cleared Auth02 preview only")
        elif step=="offline": adb("reverse","--remove","tcp:56343")
        elif step=="online": device()
        else: run(step)
