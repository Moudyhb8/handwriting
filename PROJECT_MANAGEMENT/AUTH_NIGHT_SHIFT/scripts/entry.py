"""Capture unobstructed entry screens and validate rotation via the Android UI tree."""
import time, re
from xml.etree import ElementTree
from device import adb,device,PKG,HERE,record

def screen(text):
    for _ in range(10):
        xml=adb("exec-out","uiautomator","dump","/dev/tty")
        if "<hierarchy " not in xml: continue
        tree=ElementTree.fromstring(xml[xml.index("<hierarchy "):xml.index("</hierarchy>")+12])
        for node in tree.iter('node'):
            if node.attrib.get('text')==text and node.attrib.get('package')==PKG:
                return [int(x) for x in re.findall(r"\d+", node.attrib['bounds'])]
    raise RuntimeError("Missing "+text)

def tap(label):
    l,t,r,b=screen(label)
    adb("shell","input","tap",str((l+r)//2),str((t+b)//2))
    time.sleep(.8)

def capture(name,lang):
    time.sleep(.8)
    image=adb("exec-out","screencap","-p",raw=True)
    if len(image)<30000 or not image.startswith(b"\x89PNG"):raise RuntimeError("Blank screen")
    (HERE/"screenshots"/f"auth02-{name}-{lang}.png").write_bytes(image)

device()
for lang,account,create,guest in [("de","Online-Konto","Konto erstellen","Ohne Anmeldung starten"),
                                   ("en","Online account","Create account","Start without signing in")]:
    adb("shell","am","force-stop",PKG)
    adb("shell","cmd","locale","set-app-locales",PKG,"--locales",lang)
    adb("shell","am","start","-W","-n",PKG+"/com.handscript.app.MainActivity")
    screen(guest)
    capture("welcome",lang)
    tap(account)
    tap(create)
    screen(create)
    capture("register",lang)
    original=adb("shell","settings","get","system","accelerometer_rotation")
    rotation=adb("shell","settings","get","system","user_rotation")
    try:
        adb("shell","settings","put","system","accelerometer_rotation","0")
        adb("shell","settings","put","system","user_rotation","1")
        time.sleep(2)
        screen(create)
        adb("shell","settings","put","system","user_rotation","0")
        time.sleep(2)
        screen(create)
    finally:
        for key,value in (("accelerometer_rotation",original),("user_rotation",rotation)):
            if value=="null":adb("shell","settings","delete","system",key)
            else:adb("shell","settings","put","system",key,value)
    record("Entry "+lang+" rotation and capture OK")
