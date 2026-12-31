"""Capture the settled screen on the isolated empty test install, not the splash window."""
import io,time
from PIL import Image,ImageStat
from device import guard,adb,check,record,pkg,pm
from touch import nodes,shell

guard()
for lang in ('de','en'):
    check('Success' in shell('pm','clear',pkg))
    shell('cmd','locale','set-app-locales',pkg,'--locales',lang)
    shell('am','start','-W','-n',pkg+'/com.handscript.app.MainActivity')
    label='Ohne Anmeldung starten' if lang=='de' else 'Start without signing in'
    for _ in range(6):
        time.sleep(1)
        if not any(n.get('text')==label for n in nodes()):continue
        raw=adb('exec-out','screencap','-p',bytes_out=True)
        im=Image.open(io.BytesIO(raw)).convert('L')
        if ImageStat.Stat(im).stddev[0]>25:
            (pm/'screenshots/ACCOUNTS'/('auth02-welcome-'+lang+'.png')).write_bytes(raw)
            record('Settled welcome screenshot '+lang)
            break
    else: raise RuntimeError('No settled welcome screen')
