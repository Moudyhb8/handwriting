"""Verify the Android system splash on the synthetic, offline release user."""
from pathlib import Path
import hashlib
import io
import json
import re
import sys
import time

import numpy as np
from PIL import Image

if __name__!="__main__" or sys.flags.optimize or sys.argv[1:]!=["--synthetic"]:
    raise SystemExit("Use --synthetic after the offline release grid.")
qa=Path(__file__).resolve().parents[2]/"test-results/continuation"
grid=json.loads((qa/"release-grid.json").read_text("utf8"))
assert len(grid["records"])==28 and grid["before"]==grid["after"]
import audit as a
a.guard()
assert a.user=="10" and re.search(r"\bversionCode=8\b",a.sh("dumpsys","package",a.pkg))
before = grid["after"]
def settings():
    return dict(
        size=a.sh("wm","size"), density=a.sh("wm","density"),
        font=a.sh("settings","--user",a.user,"get","system","font_scale"),
        dark=a.sh("cmd","uimode","night").split()[-1],
        locale=a.sh("cmd","locale","get-app-locales",a.pkg,"--user",a.user).split("[")[-1].rstrip("]")
    )
assert before==settings()
target=qa/"splash"
target.mkdir(exist_ok=True)
def observe(mode):
    a.guard()
    a.sh("cmd","uimode","night",mode)
    time.sleep(.8)
    assert a.sh("cmd","uimode","night").split()[-1]==mode
    for wait in (.17,.27,.09,.38,.04,.5):
        a.guard()
        a.sh("am","force-stop","--user",a.user,a.pkg)
        time.sleep(.55)
        a.sh("am","start","--user",a.user,"-n",a.pkg+"/com.handscript.app.MainActivity")
        time.sleep(wait)
        data=a.adb("exec-out","screencap","-p")
        with Image.open(io.BytesIO(data)) as im:
            assert im.size==(1080,2400)
            rgb=np.asarray(im)[:,:,:3]
            # Accept a solid canvas and a centered blue icon. Discard all other frames.
            surface=rgb[320,140]
            flat=np.mean(np.all(rgb[120:2240]==surface,axis=-1))
            blue=np.all(rgb[890:1510,230:850]==(78,85,218),axis=-1)
            y,x=np.where(blue)
            print("night",mode,"delay",wait,"uniform",round(flat,3),"icon",len(x),flush=True)
            if flat<.80 or len(x)<5000 or abs(float(np.mean(x))-310)>60 or abs(float(np.mean(y))-310)>95:
                continue
            assert (np.average(surface)<128)==(mode=="yes")
        time.sleep(1.0)
        assert any(a.label(n) in ("Getippte PDF wählen","Choose typed PDF") and n.get("package")==a.pkg for n in a.nodes())
        a.guard()
        output="dark.png" if mode=="yes" else "light.png"
        (target/output).write_bytes(data)
        return dict(image=output,sha256=hashlib.sha256(data).hexdigest(),night=mode,
                    bluePixels=len(x),background=surface.tolist(),pdfActionAfterStart=True)
    raise RuntimeError("No centered system splash observed")
try:
    records=[observe(mode) for mode in ("no","yes")]
finally:
    a.guard()
    a.sh("cmd","uimode","night",before["dark"])
    a.launch()
    assert settings()==before
    print("restored",before,flush=True)
(target/"checks.json").write_text(json.dumps(records,indent=2)+"\n","utf8")

assert "Override" not in before["size"] and "Override" not in before["density"]
assert before["locale"] in ("de","en")
try:
    a.guard()
    a.sh("cmd","uimode","night","no")
    a.sh("wm","size","720x1280")
    a.sh("wm","density","360")
    a.sh("settings","--user",a.user,"put","system","font_scale","1.4")
    for tag in ("DE","EN"):
        a.launch(tag.lower())
        assert a.option("Getippte PDF wählen|Choose typed PDF") is not None
        a.sh("input","swipe","410","1000","410","279","490")
        time.sleep(1.0)
        a.shot(tag+"-74-small140-scroll","Lokal rechnen|Solve offline")
        assert a.option("Hausaufgaben mit Luna lösen|Solve with Luna") is not None
finally:
    a.guard()
    a.sh("wm","size","reset")
    a.sh("wm","density","reset")
    a.sh("cmd","uimode","night",before["dark"])
    a.sh("settings","--user",a.user,"put","system","font_scale",before["font"])
    a.launch(before["locale"])
    assert settings()==before
    print("restored after scroll",before,flush=True)
