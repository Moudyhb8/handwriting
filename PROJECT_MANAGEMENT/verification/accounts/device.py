"""Restricted to the isolated local Auth02 AVD. Never emit raw trees or credentials."""
from pathlib import Path
import os,sys,subprocess,re,time,hashlib
pm=Path(__file__).resolve().parents[2]
root=pm.parent
dest=pm/'test-results/accounts'
sdk=Path(os.environ['LOCALAPPDATA'])/'Android/Sdk'
pkg='com.handscript.app.authpreview'
built=root/'android/app/build/accounts/outputs/apk'
def check(condition):
    if not condition: raise RuntimeError('Test target or step not as expected')
def adb(*args,bytes_out=False):
    p=subprocess.run([sdk/'platform-tools/adb.exe','-s','emulator-5592',*args],capture_output=True,timeout=420)
    check(p.returncode==0)
    return p.stdout if bytes_out else p.stdout.decode('utf8',errors='replace').strip()
def guard():
    check(adb('emu','avd','name').splitlines()[0]=='Auth02')
    check(adb('shell','getprop','sys.boot_completed')=='1')
    check(adb('shell','am','get-current-user')=='0')
    check(adb('shell','settings','get','global','airplane_mode_on')=='1')
    check(not adb('shell','ip','route'))
def record(msg):
    print(msg,flush=True)
    with (dest/'device.txt').open('a',encoding='utf8') as f:f.write(time.strftime('%Y-%m-%d %H:%M:%S ')+msg+'\n')
def install(apk,package):
    info=subprocess.check_output([sdk/'build-tools/36.0.0/aapt.exe','dump','badging',apk],stderr=subprocess.DEVNULL).decode(errors='ignore')
    check("package: name='"+package+"'" in info)
    check('Success' in adb('install','-r','-t',str(apk)))
    digest=hashlib.sha256(apk.read_bytes()).hexdigest()
    path=adb('shell','pm','path',package).splitlines()[0].removeprefix('package:')
    check(digest==adb('shell','sha256sum',path).split()[0])
    record(package+' SHA256 '+digest+' installed')
def run(test):
    check(re.fullmatch(r'[A-Za-z0-9_]+(#[A-Za-z0-9_]+)?',test))
    adb('shell','am','force-stop',pkg)
    start=time.monotonic()
    output=adb('shell','am','instrument','-w','-e','class','com.handscript.app.'+test,pkg+'.test/androidx.test.runner.AndroidJUnitRunner')
    passed=re.search(r'OK \((\d+) tests?\)',output)
    record(test+' '+(passed[0] if passed else 'FAILED')+' '+str(round(time.monotonic()-start,1))+'s')
    if not passed:
        for line in output.splitlines():
            if test=="Design18Test" and line.startswith(("java.lang.AssertionError:", "java.lang.IllegalStateException:")):
                # This class only exercises hardcoded demo strings on the disposable AVD.
                print(line[:180])
            if test=="PreviewJourneyTest#productFlow":
                summary = re.search(r"Expected exactly [0-9]+ node|but [0-9]+ were found|Failed to perform|ComposeTimeoutException|[A-Za-z]+Test[.]kt:[0-9]+|Condition still not satisfied|No compose hierarchies|Waited for idle",line)
                if summary: print(summary[0])
            if re.match(r'^\s*at com\.handscript\.app\..*\.kt:\d+\)',line):print(line[:175])
            elif re.match(r'^[a-zA-Z.]+(Exception|Error):',line):print(line.split(':')[0])
        sys.exit(1)
def shots():
    folder=pm/'screenshots/ACCOUNTS'
    folder.mkdir(exist_ok=True,parents=True)
    for name in adb('shell','run-as',pkg,'ls','cache').splitlines():
        if not re.fullmatch('auth02-[a-z-]+-(de|en)[.]png',name):continue
        data=adb('exec-out','run-as',pkg,'cat','cache/'+name,bytes_out=True)
        check(data.startswith(b'\x89PNG'))
        (folder/name).write_bytes(data)
if __name__=='__main__':
    for step in sys.argv[1:]:
        guard()
        if step=='install':
            install(built/'debug/app-debug.apk',pkg)
            install(built/'androidTest/debug/app-debug-androidTest.apk',pkg+'.test')
        elif step=='capture':shots()
        elif step=='empty':
            check('Success' in adb('shell','pm','clear',pkg))
            record('Empty test app on Auth02')
        elif step in ['de','en']:
            adb('shell','am','force-stop',pkg)
            adb('shell','cmd','locale','set-app-locales',pkg,'--locales',step);record('Language '+step)
        elif step=='offline':adb('reverse','--remove','tcp:56343')
        elif step=='connect':adb('reverse','tcp:56343','tcp:56343')
        else:
            # PreviewRestartTest advances the app clock, not the local mail server.
            # GoTrue in this lab enforces a real two-second gap between deliveries.
            if step=='PreviewRestartTest#resend':time.sleep(3)
            run(step)
