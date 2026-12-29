"""Render the two local Google Play draft graphics and check the listing copy."""
from pathlib import Path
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
em{display:block;color:#304bdd;font-style:normal}
.phone{position:absolute;width:262px;top:-30px;right:134px;transform:rotate(8deg);
box-shadow:0 30px 70px #16254a44;border-radius:32px;border:6px solid #22273e}
"""
with sync_playwright() as pw:
    browser=pw.chromium.launch(executable_path=edge,headless=True,
        args=["--disable-background-networking","--disable-sync","--disable-component-update"])
    context=browser.new_context(offline=True,service_workers="block",viewport={"width":1024,"height":500})
    context.route("**/*",lambda route:route.continue_() if route.request.url.startswith("file:") else route.abort())
    page=context.new_page()
    for lang,screen,a,b in [("de","01-DE","Deine PDF.","Deine Schrift."),("en","02-EN","Your PDF.","Your writing.")]:
        directory=base/("play-"+lang)
        def read(name):
            return (directory/(name+".txt")).read_text("utf8").strip()
        for name,limit in (("title",30),("short",80),("full",4000),("notes",500)):
            assert 0<len(read(name))<=limit
        assert len(read("full")+"\n\n"+read("cloud"))<=4000
        assert "\n" not in read("short")
        html=directory/"feature.html"
        html.write_text(f"""<!doctype html><html lang="{lang}"><meta charset="utf-8">
<title>Handwriting</title><style>{style}</style>
<main><article><header><img src="../site/icon.svg" alt="">Handwriting</header>
<h1>{a}<em>{b}</em></h1></article>
<img class="phone" alt="Handwriting" src="../../test-results/device-grid/{screen}-1080x2400-420-1.0-no.png">
</main></html>""","utf8")
        page.goto(html.as_uri())
        assert page.evaluate("Array.from(document.images).every(i=>i.naturalWidth>0)")
        assert page.locator("article").bounding_box()["width"]<490
        output=directory/"feature.png"
        page.screenshot(path=output)
        with Image.open(output) as image:
            assert image.mode=="RGB" and image.size==(1024,500)
        print(lang,"copy and 1024 x 500 feature graphic OK")
    browser.close()
