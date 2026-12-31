"""Hit-test actual account screens on the synthetic, offline Auth02 emulator."""
from device import guard,adb,pkg,check,record,dest
import time, csv, re
from xml.etree import ElementTree as ET

def shell(*args):return adb('shell',*map(str,args))
def nodes():
    for _ in range(3):
        data=adb('exec-out','uiautomator','dump','/dev/tty')
        if '<hierarchy' in data:
            root=ET.fromstring(data[data.index('<hierarchy'):data.index('</hierarchy>')+12])
            return [n for n in root.iter('node') if n.get('package')==pkg]
        time.sleep(.65)
    raise RuntimeError('No Android accessibility window')

def boxes(ns):
    for n in ns:
        if n.get('clickable')!='true' or n.get('enabled')!='true':continue
        labels=[e.get('text') or e.get('content-desc') for e in n.iter('node')]
        label=next((x for x in labels if x),n.get('class'))
        box=tuple(int(x) for x in re.findall(r'\d+',n.get('bounds')))
        check(len(box)==4)
        yield label,box

def read_screen(name,lang,dpi,goal=None):
    for attempt in range(3):
        entries=list(boxes(nodes()))
        match=None
        for label,(left,top,right,bottom) in entries:
            check('@' not in label and len(label)<220)
            if right<=left or bottom<=top:continue
            writer.writerow([dpi,lang,name,attempt,label,round((right-left)*160/dpi,2),round((bottom-top)*160/dpi,2),top,bottom])
            if label==goal and (bottom-top)*160/dpi>=48:
                match=(left,top,right,bottom)
        if goal is None:
            check(len(entries)>0)
            return
        if match:
            a,b,c,d=match
            # One density-independent pixel inside the lower border.
            shell('input','tap',(a+c)//2,d-round(dpi/160)-1)
            time.sleep(.8)
            return
        shell('input','swipe',465,1600,465,690,400)
        time.sleep(.6)
    raise RuntimeError('Cannot find '+str(goal)+' at '+str(dpi))

def check_screens(lang,dpi):
    guard()
    shell('am','force-stop',pkg)
    shell('cmd','locale','set-app-locales',pkg,'--locales',lang)
    shell('am','start','-W','-n',pkg+'/com.handscript.app.MainActivity')
    time.sleep(2)
    if dpi==420:
        sample='View example'
        a,b,c,d=next(box for text,box in boxes(nodes()) if text==sample)
        check((d-b)*160/dpi>=48)
        shell('input','tap',(a+c)//2,d-1)
        time.sleep(1)
        check(any(n.get('text')=='Before and after' for n in nodes()))
        record('Example at 420dpi OK after tap in last visible pixel row')
        shell('input','keyevent',4)
        time.sleep(.8)
    read_screen('welcome',lang,dpi,'Online-Konto' if lang=='de' else 'Online account')
    if dpi==420:
        read_screen('confirm-scroll',lang,dpi,'Missing confirmation link?')
        check(any(n.get('text')=='Request confirmation link' for n in nodes()))
        record('Missing confirmation action after scrolling at 420dpi OK')
        read_screen('confirmation',lang,dpi,'Back to sign in')
    read_screen('login',lang,dpi,'Passwort vergessen?' if lang=='de' else 'Forgot password?')
    read_screen('forgot',lang,dpi)
    expected='Link anfordern' if lang=='de' else 'Send link'
    check(any(n.get('text')==expected for n in nodes()))
    record('Lower edge taps on welcome and forgot password OK '+lang+' '+str(dpi)+'dpi')
if __name__=='__main__':
    guard()
    check(shell('wm','density')=='Physical density: 320')
    check(shell('wm','size')=='Physical size: 900x1920')
    with (dest/'account-touch.csv').open('w',newline='',encoding='utf8') as out:
        writer=csv.writer(out)
        writer.writerow(['density','language','screen','scroll','label','width_dp','height_dp','top','bottom'])
        try:
            for dpi,lang in [(320,'de'),(420,'en')]:
                check('Success' in shell('pm','clear',pkg))
                shell('wm','density',dpi)
                time.sleep(2)
                check(shell('wm','density').split()[-1]==str(dpi))
                check_screens(lang,dpi)
        finally:
            shell('am','force-stop',pkg)
            shell('wm','density','reset')
            check(shell('wm','density')=='Physical density: 320')
