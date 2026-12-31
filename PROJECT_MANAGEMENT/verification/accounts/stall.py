"""Stop a synthetic Auth02 request during TLS setup. Never read or log packets."""
import os,socket,time,subprocess
from device import guard,adb,record,pkg,check,run,sdk
from reports import counts

def marker(name):
    return 'cache/stall-'+name

def signal(name):
    adb('shell','run-as',pkg,'touch',marker(name))

def wait_for(p,name):
    end=time.monotonic()+80
    while time.monotonic()<end:
        if p.poll() is not None:raise RuntimeError('Test stopped before '+name)
        if 'stall-'+name in adb('shell','run-as',pkg,'ls','cache').splitlines():return
        time.sleep(.25)
    raise RuntimeError('Timed out before '+name)

def run_case():
    guard()
    check('tcp:56343 tcp:56343' in adb('reverse','--list'))
    before=counts()
    check('Success' in adb('shell','pm','clear',pkg))
    adb('shell','run-as',pkg,'mkdir','-p','cache')
    adb('shell','cmd','locale','set-app-locales',pkg,'--locales','de')
    record('Starting synthetic stalled connection test')
    with socket.socket() as listener:
        listener.bind(('127.0.0.1',0))
        listener.listen(1)
        listener.settimeout(18)
        with subprocess.Popen([sdk/'platform-tools/adb.exe','-s','emulator-5592','shell','am','instrument','-w',
             '-e','labNetwork','stall','-e','class','com.handscript.app.PreviewJourneyTest#stalledHandshakeAndRetry',
             pkg+'.test/androidx.test.runner.AndroidJUnitRunner'],stdout=subprocess.PIPE,stderr=subprocess.DEVNULL) as p:
            try:
                wait_for(p,'ready')
                adb('reverse','tcp:56343','tcp:'+str(listener.getsockname()[1]))
                signal('active')
                connection,_=listener.accept()
                with connection:
                    start=time.monotonic()
                    signal('connected')
                    wait_for(p,'cancelled')
                    check(counts()==before)
                    record('Stall duration %.2fs including UI cancellation, no extra run or report'%(time.monotonic()-start))
            finally:
                adb('reverse','tcp:56343','tcp:56343')
                signal('restored')
                out=p.communicate(timeout=90)[0].decode(errors='replace')
                if 'OK (1 test)' not in out:
                    record('Stall test failed')
                    for line in out.splitlines():
                        if 'at com.handscript.app.' in line and '.kt:' in line:print(line[:145])
            check('OK (1 test)' in out)
    delta=tuple(a-b for a,b in zip(counts(),before))
    check(delta==(1,0,0))
    record('PreviewJourneyTest#stalledHandshakeAndRetry OK (1 test) One simulated run after explicit retry')
    run('PreviewJourneyTest#removeReportFixture')
    check(counts()==before)
    record('Stall test fixture removed')
if __name__=='__main__':run_case()
