"""Warm reopening of synthetic Rechenblatt on the isolated Handwriting01 test guest."""
from pathlib import Path
import io
import os
import re
import subprocess
import sys
import time
import numpy as np
from PIL import Image

pm = Path(__file__).resolve().parents[1]
if __name__ != '__main__' or sys.flags.optimize or sys.argv[1:] != ['--synthetic']:
    raise SystemExit('Run only with the synthetic data set on the isolated AVD using --synthetic.')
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

assert shell('wm','size').endswith('1080x2400') and shell('wm','density').endswith('420')
pid=shell('pidof',pkg)
assert pid.isdigit()
hz=int(shell('getconf','CLK_TCK'))
def ticks():
    info=shell('run-as',pkg,'--user','10','cat','/proc/'+pid+'/stat').split(') ')[1].split()
    return int(info[11])+int(info[12])
def pixels(source):
    with Image.open(source) as image:
        return np.asarray(image.convert('RGB'),dtype=np.int16)[735:1180,70:530]
def bounds(el):
    return [int(n) for n in re.findall(r'\d+',el.get('bounds'))]
def targets(es):
    sizes=[]
    for el in es:
        if el.get('package')!=pkg or el.get('clickable')!='true':continue
        x,y,u,v=bounds(el)
        sizes.append(round(min(u-x,v-y)*160/420,1))
    return sizes
ref=pixels(pm/'screenshots/92-Neustart-Kariert-DE.png')
assert ref.min()<70
log=['trial,preview_upper_bound_ms,main_process_cpu_ms,samples,mean_abs_rgb_difference']
for trial in range(1,4):
    es=nodes()
    assert any(label(el)=='Meine Dokumente' for el in es)
    home=targets(es)
    row=next(el for el in es if label(el)=='Rechenblatt')
    a,b,c,d=bounds(row)
    before=ticks()
    start=time.monotonic()
    shell('input','tap',str((a+c)//2),str((b+d)//2))
    for sample in range(1,16):
        data=adb('exec-out','screencap','-p')
        diff=np.abs(pixels(io.BytesIO(data))-ref).mean()
        if diff<.5:break
    elapsed=round(1000*(time.monotonic()-start))
    cpu=round(1000*(ticks()-before)/hz)
    assert diff<.5, (trial,diff)
    es=nodes()
    assert any(label(el)=='PDF speichern' for el in es)
    preview=targets(es)
    line=f'{trial},{elapsed},{cpu},{sample},{diff:.3f}'
    print(line,flush=True)
    log.append(line)
    back()
print('visible actionable min sides dp',home,preview)
(pm/'test-results/preview-cpu.csv').write_text('\n'.join(log)+'\n','utf8')
(pm/'test-results/targets.txt').write_text(f'Overview dp: {home}\nPreview dp: {preview}\n','utf8')
