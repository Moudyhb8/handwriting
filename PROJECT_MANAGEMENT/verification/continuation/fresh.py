"""UIAutomator checks, only synthetic users on the offline HWPreview08 AVD."""
import os,subprocess,re,time,json,sys,hashlib
import xml.etree.ElementTree as ET
from pathlib import Path
pm=Path(__file__).resolve().parents[2]
root=pm.parent
out=pm/'screenshots/FULL_APP_AUDIT'
out.mkdir(parents=True,exist_ok=True)
qa=pm/'test-results/continuation'
pkg='com.handscript.app'
exe=os.environ['LOCALAPPDATA']+'/Android/Sdk/platform-tools/adb.exe'
def adb(*a):return subprocess.check_output([exe,'-s','emulator-5582',*a],timeout=55)
def sh(*a):return adb('shell',*a).decode('utf8',errors='replace').strip()
def guard():
 assert not sys.flags.optimize and adb('emu','avd','name').decode().splitlines()[0]=='HWPreview08'
 assert sh('settings','get','global','airplane_mode_on')=='1'
 assert sh('am','get-current-user')==user and user=='0'

assert adb('emu','avd','name').decode().splitlines()[0]=='HWPreview08'
assert sh('getprop','sys.boot_completed')=='1'
user=sh('am','get-current-user')
sh('cmd','connectivity','airplane-mode','enable')
guard()
def locate():
 return sh('dumpsys','window','windows').split('mCurrentFocus=')[-1].splitlines()[0][:130]
def label(e):return e.get('text') or e.get('content-desc') or ''
def bounds(e):return [int(x) for x in re.findall(r'\d+',e.get('bounds'))]
def nodes():
 global current
 for i in range(4):
  try:
   path='/data/local/tmp/hw-rm-ui.xml'
   status=sh('uiautomator','dump',path)
   if 'dumped to' not in status:continue
   current=list(ET.fromstring(adb('shell','cat',path)).iter('node'))
   return current
  except (ET.ParseError,subprocess.CalledProcessError):
   time.sleep(.6)
 raise RuntimeError('No valid UI tree')
current=[]
def show():print([label(e)[:58] for e in nodes() if label(e) and '@' not in label(e)][:32],flush=True)
def tap(x,y,delay=.65):
 global current
 sh('input','tap',str(x),str(y));current=[];time.sleep(delay)
def key(k):
 global current
 sh('input','keyevent',str(k));current=[];time.sleep(.65)
def swipe(rev=False):
 global current
 sh('input','swipe','420','620' if rev else '1680','420','1670' if rev else '650','460')
 current=[];time.sleep(.75)
def option(values):
 labels=values.split('|')
 return next((e for e in (current or nodes()) if label(e) in labels),None)
def hit(values,scroll=False):
 e=option(values)
 if e is None and scroll:
  swipe();e=option(values)
 if e is None:show();raise ValueError(values)
 a,b,c,d=bounds(e)
 tap((a+c)//2,(b+d)//2)
def launch(language=None):
 global current
 guard()
 sh('am','force-stop','--user',user,pkg)
 if language:sh('cmd','locale','set-app-locales',pkg,'--user',user,'--locales',language)
 sh('am','start','-W','--user',user,'-n',pkg+'/com.handscript.app.MainActivity')
 time.sleep(1.0);current=[]
def shot(name,expect=None,system=False):
 guard()
 for attempt in range(3):
  es=nodes()
  if not expect or option(expect) is not None:break
  time.sleep(1)
 else:show();raise ValueError(name+' '+str(expect))
 assert system or any(e.get('package')==pkg for e in es)
 assert not any('@' in label(e) and re.search(r'\w+@\w+\.',label(e)) for e in es)
 data=adb('exec-out','screencap','-p')
 assert data.startswith(b'\x89PNG')
 (out/(name+'.png')).write_bytes(data)
 clickable=[bounds(e) for e in es if e.get('clickable')=='true' and e.get('enabled')=='true' and e.get('package')==pkg]
 record=dict(user=user,targets=clickable,checksum=hashlib.sha256(data).hexdigest(),
   size=sh('wm','size').split()[-1],density=int(sh('wm','density').split()[-1]),
   font=sh('settings','--user',user,'get','system','font_scale'),dark=sh('cmd','uimode','night').split()[-1])
 (qa/(name+'.json')).write_text(json.dumps(record)+'\n','utf8')
 print(name,flush=True)
def account(tag):
 launch(tag.lower())
 shot(tag+'-10-start','Mein Profil|My profile')
 hit('Mein Profil|My profile');shot(tag+'-11-profile','Online-Konto|Online account')
 hit('Datenschutz|Privacy policy',True);shot(tag+'-12-privacy','Schließen|Close')
 hit('Schließen|Close');hit('Online-Konto|Online account')
 shot(tag+'-13-account','Konto erstellen|Create account')
 hit('Konto erstellen|Create account');shot(tag+'-14-register','Zur Anmeldung|Back to sign in')
 hit('Zur Anmeldung|Back to sign in');hit('Passwort vergessen?|Forgot password?')
 shot(tag+'-15-reset','Zur Anmeldung|Back to sign in')
 hit('Zur Anmeldung|Back to sign in');key(4);key(4)
 launch()
 hit('Meine Dokumente|My documents')
 shot(tag+'-20-library','Beispiel ansehen|View example')
 hit('Beispiel ansehen|View example');shot(tag+'-21-example','Vorher und nachher|Before and after')
 key(4);key(4)
 hit('Lokal rechnen|Solve offline',True);shot(tag+'-30-solver','PDF wählen|Choose PDF')
 key(4)
def document(tag):
 launch(tag.lower())
 hit('Meine Dokumente|My documents')
 hit('Der Wasserkreislauf')
 shot(tag+'-40-preview','PDF speichern|Save PDF')
 hit('Stil ändern|Change style')
 shot(tag+'-41-style','Fertig|Done')
 swipe();shot(tag+'-42-options','Fertig|Done')
 key(4)
 shot(tag+'-43-document','PDF speichern|Save PDF')
