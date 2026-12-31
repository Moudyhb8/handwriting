"""Local-only browser check. No HTTP, external services or publication."""
from pathlib import Path
from playwright.sync_api import sync_playwright
from urllib.parse import unquote, urlsplit

base = Path(__file__).resolve().parent
pm = base.parents[1]
edge = Path("C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe")

def local_path(url):
    parsed = urlsplit(url)
    assert parsed.scheme == "file" and not parsed.netloc, url
    path = Path(unquote(parsed.path).lstrip("/")).resolve()
    assert path.is_relative_to(pm) and path.is_file(), path
    return path

with sync_playwright() as pw:
    browser = pw.chromium.launch(executable_path=edge,headless=True,
        args=["--disable-background-networking","--disable-sync","--disable-component-update"])
    context = browser.new_context(offline=True,service_workers="block")
    remote = []
    def block(route):
        if route.request.url.startswith("file:"):
            return route.continue_()
        remote.append(route.request.resource_type)
        route.abort()
    context.route("**/*",block)
    page = context.new_page()
    errors = []
    page.on("pageerror",lambda e: errors.append(str(e)))
    for index,name in enumerate(["index.html","en.html"]):
        lang = ["de","en"][index]
        url = (base/name).as_uri()
        page.goto(url)
        assert page.locator("html").get_attribute("lang") == lang
        assert page.locator("h1").count()==1
        assert page.locator("details").count()==6
        assert "1.0.0 (8)" in page.locator(".eyebrow").first.inner_text()
        for anchor in page.locator("a").all():
            target=anchor.get_attribute("href")
            if target.startswith("#"):
                assert page.locator(target).count()==1
            else:
                local_path(anchor.evaluate("a=>a.href"))
        assert page.locator('a[href$=".pdf"]').count()==1
        assert page.locator("footer a").count()==5
        for link in page.locator("footer a").all():
            assert f"/privacy/site/{lang}/" in link.get_attribute("href")
            target_page=context.new_page()
            target_page.goto(link.evaluate("a=>a.href"))
            assert target_page.locator("html").get_attribute("lang")==lang
            assert target_page.locator("h1").count()==1
            target_page.close()
        for w,h in [(320,640),(390,844),(768,1024),(1024,768),(1440,940)]:
            page.set_viewport_size({"width":w,"height":h})
            for scheme in ("light","dark"):
                page.emulate_media(color_scheme=scheme)
                page.evaluate("window.scrollTo(0,0)")
                page.wait_for_function("document.querySelector('.phone img').naturalWidth>0")
                assert page.evaluate("document.documentElement.scrollWidth <= innerWidth"), (lang,w)
                assert page.evaluate("Array.from(document.querySelectorAll('h1,h2,h3,summary,p')).every(e=>e.scrollWidth<=e.clientWidth+1)"), (lang,w)
                if (w,scheme) in [(390,"light"),(1440,"light"),(768,"dark")]:
                    page.screenshot(path=base/f"{lang}-{w}.png")
                page.locator('a[href="#sample"]').click()
                assert page.url.endswith("#sample")
                page.locator(".gallery").scroll_into_view_if_needed()
                page.wait_for_function("Array.from(document.images).every(i=>i.complete && i.naturalWidth>0)")
                if w == 1440 and scheme == "light":
                    page.locator(".gallery").screenshot(path=base/f"screens-{lang}.png")
                    page.locator("#sample").screenshot(path=base/f"sample-{lang}.png")
                page.locator('nav a[href="#faq"]').click()
                assert page.url.endswith("#faq")
                for q in page.locator("summary").all():
                    q.focus()
                    q.press("Enter")
                    assert q.evaluate("q=>q.parentNode.open")
                    q.press("Enter")
                assert not page.locator("details[open]").count()
        page.locator(".langs a:not([aria-current])").click()
        assert page.locator("html").get_attribute("lang") != lang
        print(lang,"OK, five viewport sizes, light/dark, six FAQ, five local help/legal pages and language switch")
    assert not errors,errors
    assert not remote,remote
    browser.close()
    print("OK, no external requests")
