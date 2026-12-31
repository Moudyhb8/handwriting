"""Inspect local links and render the actual pages without sending any traffic."""
from pathlib import Path
import re
from playwright.sync_api import sync_playwright
from build_site import SITE, FILES, HERE, render

EDGE = Path("C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe")
entries = []
for lang, items in FILES.items():
    landing = HERE.parents[1] / "marketing/site" / ("index.html" if lang=="de" else "en.html")
    for key, file in items.items():
        dest = SITE / lang / (key+".html")
        assert f"../../release/privacy/site/{lang}/{key}.html" in landing.read_text("utf8")
        html = dest.read_text("utf8")
        assert html == render(lang,key,file)
        for link in re.findall(r'href="([^"]+)"',html):
            if link.startswith(("https://","#")):
                continue
            assert (dest.parent / link).resolve().is_relative_to(SITE)
            assert (dest.parent / link).is_file()
        entries.append(dest)

with sync_playwright() as pw:
    browser = pw.chromium.launch(executable_path=EDGE if EDGE.is_file() else None,headless=True,
        args=["--disable-background-networking","--disable-sync","--disable-component-update"])
    try:
        for width,scheme in ((320,"light"),(900,"dark")):
            ctx = browser.new_context(offline=True,service_workers="block",color_scheme=scheme,
                                      viewport={"width":width,"height":800})
            errors = []
            def restrict(route):
                if route.request.url.startswith(SITE.as_uri()+"/"):
                    return route.continue_()
                errors.append("unexpected request")
                route.abort()
            ctx.route("**/*",restrict)
            page = ctx.new_page()
            page.on("pageerror",lambda e: errors.append(type(e).__name__))
            page.on("console",lambda msg: errors.append("console error") if msg.type=="error" else None)
            for path in entries:
                page.goto(path.as_uri())
                assert page.locator("html").get_attribute("lang") == path.parent.name
                assert page.locator("h1").count()==1
                assert page.locator("nav a").count()==5
                assert page.locator("form,input,textarea,script,iframe").count()==0
                assert page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")
                assert page.evaluate("document.styleSheets.length===1 && getComputedStyle(document.body).maxWidth !== 'none'")
                assert not errors,errors
            page.goto((SITE/"de/deletion.html").as_uri())
            page.locator("header a").click()
            assert "Delete my HANDWRITING account" in page.locator("main").inner_text()
            page.locator("nav a").first.click()
            assert "Support and provider" in page.locator("nav").inner_text()
            assert not errors
            ctx.close()
            print(width,scheme,"10 pages, contact, language and local links OK")
    finally:
        browser.close()
