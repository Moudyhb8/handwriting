"""Copy only verified, opaque Android captures as native 24-bit RGB PNGs for Play."""
from pathlib import Path
import hashlib
import json
from PIL import Image
from playwright.sync_api import sync_playwright

base = Path(__file__).resolve().parent
qa = base.parent / "test-results/continuation"
raw = base.parent / "screenshots/FULL_APP_AUDIT"
edge = Path("C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe")
groups = (
    ("tablet-v8", (1600, 2560), 320, ("64-tablet-example", "65-tablet-preview", "62-tablet", "63-tablet-library")),
    ("phone916-v8", (1080, 1920), 420, ("72-phone916-example", "73-phone916-preview", "70-phone916", "71-phone916-library"))
)
records = json.loads((qa/"release-grid.json").read_text("utf8"))
assert records["before"] == records["after"]
evidence = {v["name"]:v for v in records["records"]}
assert len(evidence)==28
assert all(v["primaryVisible"] and v["profileVisible"] for v in evidence.values() if "primaryVisible" in v)
for key,entry in evidence.items():
    record=json.loads((qa/(key+".json")).read_text("utf8"))
    assert record["user"]=="10" and entry["sha256"]==record["checksum"]
    assert entry["sha256"]==hashlib.sha256((raw/(key+".png")).read_bytes()).hexdigest()
    assert record["dark"]==("yes" if "dark" in key else "no")
    assert record["font"]==("1.4" if "140" in key else "1.0")
print("Checked all 28 emulator captures and restored settings")
with sync_playwright() as pw:
    browser=pw.chromium.launch(executable_path=edge,headless=True,
        args=["--disable-background-networking","--disable-sync","--disable-component-update"])
    context=browser.new_context(offline=True,service_workers="block")
    context.route("**/*",lambda route:route.continue_() if route.request.url.startswith("file:") else route.abort())
    page=context.new_page()
    for folder, dimensions, density, sources in groups:
        dest=base/folder
        dest.mkdir(exist_ok=True)
        page.set_viewport_size(dict(width=dimensions[0],height=dimensions[1]))
        assert 320<=min(dimensions)<=max(dimensions)<=min(3840,2.3*min(dimensions))
        for language in ("DE","EN"):
            for n,(name,source) in enumerate(zip(("example","preview","start","library"),sources),1):
                key=language+"-"+source
                assert json.loads((qa/(key+".json")).read_text("utf8"))["density"]==density
                original=raw/(key+".png")
                result=dest/f"{language}-{n:02}-{name}.png"
                page.goto(original.as_uri())
                img=page.locator("img")
                img.evaluate("""(i,[w,h])=>{
                    i.style.cssText='display:block;width:'+w+'px;height:'+h+'px;margin:0'
                    document.body.style.margin=0
                }""", dimensions)
                img.screenshot(path=result)
                with Image.open(result) as copy,Image.open(original) as ref:
                    assert ref.mode=="RGBA" and ref.getextrema()[-1]==(255,255)
                    assert copy.size==ref.size==dimensions and copy.mode=="RGB"
                    assert all(copy.getchannel(c).tobytes()==ref.getchannel(c).tobytes() for c in "RGB")
            print(folder,language,"4 RGB matches",dimensions)
    browser.close()
