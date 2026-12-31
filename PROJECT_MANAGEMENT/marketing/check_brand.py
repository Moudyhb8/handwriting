"""Cross-check launcher, marketing art, type, local sample screens and brand colours."""
from pathlib import Path
from xml.etree import ElementTree as ET
import re
from PIL import Image

base = Path(__file__).resolve().parent
main = base.parents[1] / "android/app/src/main"
res = main / "res"
a = "{http://schemas.android.com/apk/res/android}"
svg = "{http://www.w3.org/2000/svg}"
app = ET.parse(main / "AndroidManifest.xml").find("application")
assert app.get(a+"icon") == "@mipmap/ic_launcher"
assert app.get(a+"theme") == "@style/Theme.HandScript"
for values in ("values","values-de"):
    name=ET.parse(res/values/"strings.xml").find("string[@name='app_name']")
    assert name.text=="HANDWRITING"
for variant in ("ic_launcher.xml","ic_launcher_round.xml"):
    root=ET.parse(res/"mipmap-anydpi"/variant).getroot()
    assert root.tag=="adaptive-icon"
    for layer in ("foreground","background","monochrome"):
        drawable="background" if layer=="background" else "foreground"
        assert root.find(layer).get(a+"drawable")==f"@drawable/ic_launcher_{drawable}"
for values in ("values","values-night"):
    theme=ET.parse(res/values/"themes.xml").find("style[@name='Theme.HandScript']")
    assert theme is not None
    assert all("windowSplashScreenAnimatedIcon" not in v.get("name","") for v in theme)
foreground = ET.parse(res/"drawable/ic_launcher_foreground.xml").findall("path")
background = ET.parse(res/"drawable/ic_launcher_background.xml").find("path")
web = ET.parse(base/"site/icon.svg").getroot()
assert background.get(a+"fillColor")==web.find(svg+"rect").get("fill")=="#4E55DA"
assert [p.get(a+"pathData") for p in foreground]==[p.get("d") for p in web.findall(svg+"path")]
assert foreground[0].get(a+"strokeWidth")==web.find(svg+"path").get("stroke-width")
with Image.open(base/"play-icon.png") as icon:
    assert icon.mode=="RGBA" and icon.size==(512,512) and icon.getextrema()[-1]==(255,255)
    assert icon.getpixel((0,0))==(78,85,218,255)
    assert (base/"play-icon.png").stat().st_size<=1024*1024
print("OK app name, adaptive icons, exact web vector paths, default system splash resources and square Play icon")
design=(main/"java/com/handscript/app/presentation/studio/Design.kt").read_text("utf8")
assert "0xff445ff4" in design and "0xff4246d9" in design and "fontWeight=FontWeight.Bold" in design
print("In-app logo:", "separate Gesture symbol" if "Icons.Outlined.Gesture" in design else "recheck design")
style=(base/"site/style.css").read_text("utf8")
assert 'Georgia,' in style and "system-ui,sans-serif" in style
def intensity(colour):
    components=[int(colour[i:i+2],16)/255 for i in (0,2,4)]
    red,green,blue=[v/12.92 if v<=.04045 else ((v+.055)/1.055)**2.4 for v in components]
    return .2126*red+.7152*green+.0722*blue

def ratio(a,b):
    hi,lo=sorted([intensity(a),intensity(b)],reverse=True)
    return (hi+.05)/(lo+.05)

palettes=re.findall(r":root\s*\{([^}]+)\}",style)
assert len(palettes)==2
for theme,tokens in zip(("light","dark"),palettes):
    colors=dict(re.findall(r"--(\w+):#([0-9a-f]{6})",tokens))
    ratios=[ratio(colors[text],colors[bg]) for text in ("ink","soft","action") for bg in ("paper","mist")]
    assert min(ratios)>=4.5
    print(theme,"six text/background pairs, minimum contrast",round(min(ratios),2))
for locale in ("DE","EN"):
    for n,name in enumerate(("21-example","40-preview","10-start","20-library","30-solver"),1):
        orig=base.parent/"screenshots/FULL_APP_AUDIT"/f"{locale}-{name}.png"
        target=base/"screens-v8"/f"{locale}-{n:02}-{name.split('-')[1]}.png"
        with Image.open(orig) as ref,Image.open(target) as copy:
            assert copy.size==ref.size==(1080,2400)
            assert copy.mode=="RGB" and ref.getextrema()[-1]==(255,255)
            assert 320<=min(copy.size)<=max(copy.size)<=3840 and max(copy.size)<=2.3*min(copy.size)
            assert all(ref.getchannel(c).tobytes()==copy.getchannel(c).tobytes() for c in "RGB")
    print(locale,"five exact RGB matches, standard Play dimensions, taller than 9:16 recommendation")
