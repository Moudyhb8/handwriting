"""Reproduce the UI checks on the isolated Handwriting01 AVD with sample data only."""
import io
import os
import re
import sys
import time
import subprocess
from pathlib import Path
from PIL import Image

pm = Path(__file__).resolve().parents[1]
if __name__ != '__main__' or sys.flags.optimize or sys.argv[1:] not in (['--synthetic'], ['--synthetic', '--store']):
    raise SystemExit('Only for preloaded, synthetic guest 10. Run with --synthetic [--store].')
store = '--store' in sys.argv
import xml.etree.ElementTree as ET
exe=os.environ['LOCALAPPDATA']+'/Android/Sdk/platform-tools/adb.exe'
def adb(*a):return subprocess.check_output([exe,'-s','emulator-5578',*a])
def shell(*a):return adb('shell',*a).decode('utf8',errors='replace').strip()
def nodes():
 shell('uiautomator','dump','/data/local/tmp/hw-rm-ui.xml')
 return list(ET.fromstring(adb('shell','cat','/data/local/tmp/hw-rm-ui.xml')).iter('node'))
def label(e):return e.get('text') or e.get('content-desc') or ''
def hit(txt):
 for el in nodes():
  if label(el)==txt:
   a,b,c,d=map(int,re.findall(r'\d+',el.get('bounds')));shell('input','tap',str((a+c)//2),str((b+d)//2));time.sleep(.7);return
 raise ValueError(txt)

assert adb('emu','avd','name').decode().splitlines()[0]=='Handwriting01'
assert shell('am','get-current-user')=='10' and shell('settings','get','global','airplane_mode_on')=='1'
pkg='com.handscript.app.debug'
def swipe(): shell('input','swipe','500','1500','500','480','420');time.sleep(.45)
def back(): shell('input','keyevent','4');time.sleep(.6)
assert 'Override' not in shell('wm','size') and 'Override' not in shell('wm','density')
assert shell('cmd','locale','get-app-locales',pkg,'--user','10').endswith('[de]')
assert shell('settings','--user','10','get','system','font_scale')=='1.0'
assert shell('cmd','uimode','night').endswith('custom_bedtime')
base=pm/('marketing/screens' if store else 'test-results/device-grid')
base.mkdir(exist_ok=True)
def locale(tag):
 shell('cmd','locale','set-app-locales',pkg,'--user','10','--locales',tag)
 time.sleep(.8)
 assert shell('cmd','locale','get-app-locales',pkg,'--user','10').endswith('['+tag+']')
def mode(value):shell("cmd","uimode","night",value)
def scale(value):shell('settings','--user','10','put','system','font_scale',str(value))
def resize(size,dpi):shell('wm','size',size);shell('wm','density',str(dpi))
def snapshot(name,needle):
 tag='de' if 'DE' in name else 'en'
 for attempt in range(3):
  es=nodes()
  if any(needle==label(e) for e in es):break
  time.sleep(1)
 assert any(needle==label(e) for e in es),name
 assert any(e.get('package')==pkg for e in es)
 data=adb('exec-out','screencap','-p')
 img=Image.open(io.BytesIO(data))
 (base/(name+'.png')).write_bytes(data)
 print(name,img.size,flush=True)
 return img.size
def home():
 out=shell('am','start','-W','--user','10','-n',pkg+'/com.handscript.app.MainActivity')
 time.sleep(1.5)
 return out
info=[]
try:
 for i,(tag,size,dpi,font,night) in enumerate([
  ('de','1080x2400',420,1.0,'no'),('en','1080x2400',420,1.0,'no'),
  ('en','1080x2400',420,1.0,'yes'),('de','1080x2400',420,1.0,'yes'),
  ('de','720x1280',360,1.4,'no'),('en','720x1280',360,1.4,'yes'),
  ('de','1920x1080',320,1.0,'no'),('en','1920x1080',320,1.0,'no'),
  ('en','1600x2560',320,1.0,'no'),('de','1600x2560',320,1.0,'no')],1):
  if store:
   if i not in (1,2,9,10): continue
   if i in (1,2): size='1080x1920'
  assert shell('am','get-current-user')=='10'
  locale(tag);resize(size,dpi);scale(font);mode(night)
  time.sleep(.9)
  out=home()
  name=f'{i:02}-{tag.upper()}-{size}-{dpi}-{font}-{night}'
  needle='Meine Dokumente' if tag=='de' else 'My documents'
  a=snapshot(name,needle)
  assert str(a[0])+'x'+str(a[1])==size
  assert shell('cmd','uimode','night').endswith(night)
  primary='Getippte PDF wählen' if tag=='de' else 'Choose typed PDF'
  assert any(primary==label(e) for e in nodes()),name+' primary offscreen'
  info.append(name+' folder + primary visible')
  if i in (1,2,9,10):
   hit(needle);snapshot(name+'-library','Rechenblatt')
   hit('Beispiel ansehen' if tag=='de' else 'View example');snapshot(name+'-sample','Vorher und nachher' if tag=='de' else 'Before and after')
   back();back()
  if i in (1,2):
   local='Lokal rechnen' if tag=='de' else 'Solve offline'
   if not any(local==label(e) for e in nodes()): swipe()
   hit(local);snapshot(name+'-source','Foto aufnehmen' if tag=='de' else 'Take photo');back()
finally:
 resize('reset','reset');scale(1.0);mode('custom_bedtime');locale('de')
 print(shell('wm','size'),shell('wm','density'),shell('cmd','uimode','night'),shell('settings','--user','10','get','system','font_scale'),flush=True)
 (base/'checks.txt').write_text('\n'.join(info)+'\n','utf8')
assert len(info)==(4 if store else 10)
