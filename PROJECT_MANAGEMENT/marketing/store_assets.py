"""Render the two local Google Play draft graphics and check the listing copy."""
from pathlib import Path
from base64 import b64decode
from xml.etree import ElementTree as ET
from PIL import Image
from playwright.sync_api import sync_playwright

base=Path(__file__).resolve().parent
edge=Path("C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe")

style="""
*{box-sizing:border-box}
body{margin:0;background:#f5f6ff;font:600 24px "Segoe UI",sans-serif;color:#131d45}
main{width:1024px;height:500px;position:relative;overflow:hidden;
background:linear-gradient(112deg,#eef2ff,#dce5ff 54%,#b5bcff)}
main:before{content:"";position:absolute;inset:0 0 0 50%;
background:radial-gradient(circle at center, #394a990f 1.5px, transparent 2px);background-size:16px 16px}
article{position:absolute;left:92px;top:118px}
header{display:flex;align-items:center;gap:12px;letter-spacing:-.6px}
header img{width:48px;height:48px;border-radius:13px}
h1{font-size:62px;letter-spacing:-3px;line-height:1.04;margin:30px 0 0 0}
em{display:block;color:#4246d9;font-style:normal}
.sample{position:absolute;overflow:hidden;width:284px;height:391px;top:54px;right:112px;
box-shadow:0 24px 44px #16254a30,0 4px 8px #16254a10;border-radius:26px}
.sample img{display:block;width:367.2px;position:absolute;left:-41.6px;top:-201.4px}
html[lang=en] .sample{height:373px;top:63px}
html[lang=en] .sample img{top:-210.4px}
"""
with sync_playwright() as pw:
    browser=pw.chromium.launch(executable_path=edge,headless=True,
        args=["--disable-background-networking","--disable-sync","--disable-component-update"])
    context=browser.new_context(offline=True,service_workers="block",viewport={"width":1024,"height":500})
    context.route("**/*",lambda route:route.continue_() if route.request.url.startswith("file:") else route.abort())
    page=context.new_page()
    # Render the two Android VectorDrawable layers directly on a square canvas.
    # Play applies its own corner mask. The source paths and original background are unchanged.
    drawables=base.parents[1]/"android/app/src/main/res/drawable"
    ns="{http://schemas.android.com/apk/res/android}"
    def paths(layer):
        source=ET.parse(drawables/f"ic_launcher_{layer}.xml").getroot()
        assert source.get(ns+"viewportWidth")==source.get(ns+"viewportHeight")=="108"
        return [{k.replace(ns,""):v for k,v in p.attrib.items()} for p in source.findall("path")]
    data=page.evaluate("""layers => {
        const c=document.createElement('canvas')
        c.width=512
        c.height=512
        const g=c.getContext('2d')
        g.scale(512/108,512/108)
        for(const item of layers){
            const p=new Path2D(item.pathData)
            if(item.fillColor){ g.fillStyle=item.fillColor;g.fill(p) }
            if(item.strokeColor){
                g.strokeStyle=item.strokeColor
                g.lineWidth=Number(item.strokeWidth)
                g.lineCap=item.strokeLineCap
                g.lineJoin=item.strokeLineJoin
                g.stroke(p)
            }
        }
        return c.toDataURL('image/png').split(',')[1]
    }""",paths("background")+paths("foreground"))
    icon=base/"play-icon.png"
    icon.write_bytes(b64decode(data))
    with Image.open(icon) as image:
        assert image.mode=="RGBA" and image.size==(512,512) and image.getextrema()[-1]==(255,255)
        assert icon.stat().st_size<=1024*1024
        print("Android vectors, square 512 x 512 RGBA Play icon OK")
    for lang,a,b in [("de","Deine PDF.","Deine Schrift."),("en","Your PDF.","Your writing.")]:
        directory=base/("play-"+lang)
        def read(name):
            return (directory/(name+".txt")).read_text("utf8").strip()
        for name,limit in (("title",30),("short",80),("full",4000),("notes",500)):
            assert 0<len(read(name))<=limit
        assert len(read("full")+"\n\n"+read("cloud"))<=4000
        (directory/"preview-15.txt").write_text(read("full")+"\n\n"+read("cloud")+"\n","utf8")
        assert "\n" not in read("short")
        html=directory/"feature.html"
        html.write_text(f"""<!doctype html><html lang="{lang}"><meta charset="utf-8">
<title>Handwriting</title><style>{style}</style>
<main><article><header><img src="../site/icon.svg" alt="">Handwriting</header>
<h1>{a}<em>{b}</em></h1></article>
<div class="sample"><img alt="{'Beispielschrift' if lang=='de' else 'Sample handwriting'}" src="../../screenshots/FULL_APP_AUDIT/{lang.upper()}-21-example.png"></div>
</main></html>""","utf8")
        page.goto(html.as_uri())
        assert page.evaluate("Array.from(document.images).every(i=>i.naturalWidth>0)")
        assert page.locator("article").bounding_box()["width"]<490
        output=directory/"feature.png"
        page.screenshot(path=output)
        with Image.open(output) as image:
            assert image.mode=="RGB" and image.size==(1024,500)
        print(lang,"copy and 1024 x 500 feature graphic OK")
    # Keep every device pixel. Play requires 24-bit PNGs without the unused opaque alpha channel.
    # Use browser capture at native resolution. Validate all three channels against the originals.
    directory=base/"screens-v8"
    directory.mkdir(exist_ok=True)
    screens=("21-example","40-preview","10-start","20-library","30-solver")
    page.set_viewport_size({"width":1080,"height":2400})
    for language in ("DE","EN"):
        for order,screen in enumerate(screens,1):
            source=base.parent/"screenshots/FULL_APP_AUDIT"/f"{language}-{screen}.png"
            target=directory/f"{language}-{order:02}-{screen.split('-')[1]}.png"
            page.goto(source.as_uri())
            view=page.locator("img")
            view.evaluate("i=>{i.style.cssText='display:block;width:1080px;height:2400px;margin:0';document.body.style.margin=0}")
            view.screenshot(path=target)
            with Image.open(target) as copy,Image.open(source) as raw:
                assert raw.mode=="RGBA" and raw.getextrema()[-1]==(255,255)
                assert copy.mode=="RGB" and copy.size==raw.size==(1080,2400)
                assert max(copy.size)<=2.3*min(copy.size)
                assert all(copy.getchannel(c).tobytes()==raw.getchannel(c).tobytes() for c in "RGB")
        print(language, "five 24-bit phone screens at 1080 x 2400, identical RGB values")
    browser.close()
