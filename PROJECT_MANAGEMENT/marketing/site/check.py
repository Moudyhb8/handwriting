"""Exercise the local site or its exact ZIP offline with an isolated browser profile."""
import argparse
import re
from pathlib import Path
from tempfile import TemporaryDirectory
from urllib.parse import urlsplit
from urllib.request import url2pathname
from zipfile import ZipFile

from playwright.sync_api import sync_playwright

from build import BASE, build
from package_site import ROOT, package

EDGE = Path("C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe")
SIZES = [(320, 640), (390, 844), (768, 1024), (900, 760), (1024, 768), (1440, 900)]


def local_path(url, root):
    parsed = urlsplit(url)
    assert parsed.scheme == "file" and not parsed.netloc, url
    path = Path(url2pathname(parsed.path)).resolve()
    assert path.is_relative_to(root) and path.is_file(), path
    return path


def check_links(page, lang, root):
    assert page.locator("html").get_attribute("lang") == lang
    assert page.locator("h1").count() == 1
    assert page.locator("details").count() == 6
    assert "1.0.0 (8)" in page.locator(".gallery small").inner_text()
    assert "1.0.2 (13)" in page.locator(".sample small").inner_text()
    de = lang == "de"
    benefits = page.locator(".benefits").inner_text()
    assert ("Anmeldung erforderlich" if de else "Sign-in required") in benefits
    assert ("Online beim Start" if de else "Online at startup") in benefits
    assert "PNG" in page.locator("#demo p").text_content()
    assert page.locator('#demo a[href$=".pdf"]').count() == 0
    account = page.locator("details").nth(1).text_content()
    assert "version 15" in account.lower()
    assert ("bestätigtes Konto" if de else "confirmed account") in account
    for anchor in page.locator("a").all():
        href = anchor.get_attribute("href")
        if href.startswith("#"):
            assert page.locator(href).count() == 1
        else:
            local_path(anchor.evaluate("a=>a.href"), root)
    pdfs = page.locator('a[href$=".pdf"]').all()
    assert len(pdfs) == 2
    for link in pdfs:
        with local_path(link.evaluate("a=>a.href"), root).open("rb") as pdf:
            assert pdf.read(5) == b"%PDF-"
    assert page.locator("footer a").count() == 5
    target = page.context.new_page()
    for link in page.locator("footer a").all():
        target.goto(link.evaluate("a=>a.href"))
        assert target.locator("html").get_attribute("lang") == lang
        assert target.locator("h1").count() == 1
        copy = target.locator("main").inner_text().lower()
        assert "version 15" in copy
        assert not re.search(r"\b(ohne (online-)?konto|konto optional|without an (online )?account|optional account)\b",
                             copy), link.get_attribute("href")
    target.close()


def check_demo(page):
    page.locator("#try").click()
    assert page.locator("#demo").is_visible()
    assert page.locator("#demo").evaluate("d=>d.scrollWidth <= d.clientWidth")
    draft = page.locator("#draft")
    original = draft.input_value()
    draft.fill("")
    assert page.locator("#save").is_disabled()
    draft.fill("Test 42: Grüße aus Köln!\n" + "W" * 100)
    canvas = page.locator("canvas")
    assert canvas.evaluate("c=>c.height") > 440
    draft.fill("Test 42: Grüße aus Köln!")
    blue = canvas.evaluate("c=>c.toDataURL()")
    page.locator("input[name=ink]").last.check()
    red = canvas.evaluate("c=>c.toDataURL()")
    assert blue != red
    page.select_option("#sheet", "grid")
    grid = canvas.evaluate("c=>c.toDataURL()")
    page.select_option("#sheet", "plain")
    assert len({grid, red, canvas.evaluate("c=>c.toDataURL()")}) == 3
    with page.expect_download() as downloading:
        page.locator("#save").click()
    download = downloading.value
    assert download.suggested_filename == "Handwriting.png"
    assert download.path().read_bytes().startswith(b"\x89PNG\r\n\x1a\n")
    page.locator("#reset").click()
    assert draft.input_value() == original and page.locator("#sheet").input_value() == "lined"
    assert page.locator("input[name=ink]").first.is_checked()
    page.keyboard.press("Escape")
    assert page.locator("#try").evaluate("e=>e===document.activeElement")


def exercise(page, lang, width, scheme, shots):
    page.evaluate("window.scrollTo(0,0)")
    page.evaluate("document.fonts.ready")
    assert page.evaluate("document.fonts.check('500 60px Caveat')")
    assert page.evaluate("document.documentElement.scrollWidth <= innerWidth"), (lang, width)
    assert page.evaluate("""() => [...document.querySelectorAll('h1,h2,h3,summary,p,.button')]
        .every(e => e.scrollWidth <= e.clientWidth+1)"""), (lang, width)
    if shots and (width, scheme) in [(390, "light"), (1440, "light"), (768, "dark")]:
        page.mouse.move(0, 0)
        page.screenshot(path=shots / f"{lang}-{width}.png")
    for mode in ("typed", "ink"):
        control = page.locator(f'[data-style={mode}]')
        control.click()
        assert control.get_attribute("aria-pressed") == "true"
        assert page.locator(".scene.typed").count() == int(mode == "typed")
    if scheme == "light" and width in (320, 390, 1440):
        check_demo(page)
    page.locator('.intro a[href="#sample"]').click()
    assert page.url.endswith("#sample")
    slider = page.locator(".comparison input")
    for key, split in (("End", "100%"), ("Home", "0%"), ("ArrowRight", "1%")):
        slider.press(key)
        assert page.locator(".comparison").evaluate("c=>c.style.getPropertyValue('--split')") == split
    slider.fill("50")
    page.locator(".gallery").scroll_into_view_if_needed()
    page.wait_for_function("Array.from(document.images).every(i=>i.complete && i.naturalWidth>0)")
    assert page.locator(".screens img").count() == 5
    page.locator(".screens a").first.click()
    assert page.locator("#viewer img").is_visible()
    page.locator("#viewer .close").click()
    page.evaluate("window.scrollTo(0,0)")
    if page.locator(".menu").is_visible():
        page.locator(".menu").click()
        assert page.locator("nav").is_visible()
    page.locator('nav a[href="#faq"]').click()
    assert page.url.endswith("#faq")
    assert page.locator(".menu").get_attribute("aria-expanded") == "false"
    for question in page.locator("summary").all():
        question.press("Enter")
        assert question.evaluate("q=>q.parentNode.open")
        question.press("Enter")
    assert not page.locator("details[open]").count()


def check_touch(browser, base, block_remote, errors):
    mobile = browser.new_context(offline=True, service_workers="block", has_touch=True, is_mobile=True,
                                 viewport={"width": 390, "height": 844}, reduced_motion="reduce")
    mobile.route("**/*", block_remote)
    page = mobile.new_page()
    page.set_default_timeout(5000)
    page.on("pageerror", lambda e: errors.append(str(e)))
    page.goto((base / "index.html").as_uri())
    page.locator(".menu").tap()
    page.locator(".mobile-app").tap()
    assert page.url.endswith("#app")
    page.locator(".screens a").first.tap()
    assert page.locator("#viewer img").is_visible()
    page.locator("#viewer .close").tap()
    page.locator("[data-style=typed]").tap()
    assert page.locator(".scene.typed").count() == 1
    page.locator("#try").tap()
    page.locator("#draft").fill("Test 42")
    page.locator("#demo .close").tap()
    page.locator('.intro a[href="#sample"]').tap()
    slider = page.locator(".comparison input")
    slider.tap(position={"x": 40, "y": 120})
    assert int(slider.input_value()) < 25
    mobile.close()
    print("DE mobile touch emulation OK")


def check_site(base, root, shots):
    with sync_playwright() as pw:
        browser = pw.chromium.launch(executable_path=EDGE if EDGE.is_file() else None, headless=True,
            args=["--disable-background-networking", "--disable-sync", "--disable-component-update"])
        context = browser.new_context(offline=True, service_workers="block", reduced_motion="reduce")
        errors = []

        def block_remote(route):
            if route.request.url.startswith("file:"):
                local_path(route.request.url, root)
                return route.continue_()
            errors.append("Unexpected remote request")
            route.abort()

        context.route("**/*", block_remote)
        context.on("console", lambda m: errors.append(m.text) if m.type == "error" else None)
        page = context.new_page()
        page.set_default_timeout(5000)
        page.on("pageerror", lambda e: errors.append(str(e)))
        for lang, name in (("de", "index.html"), ("en", "en.html")):
            assert (BASE / name).read_text("utf8") == build(lang)
            page.goto((base / name).as_uri())
            check_links(page, lang, root)
            for width, height in SIZES:
                page.set_viewport_size({"width":width, "height":height})
                for scheme in ("light", "dark"):
                    page.emulate_media(color_scheme=scheme)
                    exercise(page, lang, width, scheme, shots)
                    assert not errors, errors
            page.locator(".langs a:not([aria-current])").click()
            assert page.locator("html").get_attribute("lang") != lang
            print(lang, "OK, six sizes, light/dark, demo and PNG export, comparison, gallery, FAQ, help and language")
        check_touch(browser, base, block_remote, errors)
        assert not errors, errors
        browser.close()
        print("OK, no external requests or browser errors")


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("--archive", type=Path, help="Verify and test an exported ZIP in isolation")
    cli.add_argument("--screenshots", type=Path, help="Optional directory for new preview images")
    args = cli.parse_args()
    if args.screenshots:
        args.screenshots.mkdir(parents=True, exist_ok=True)
    if args.archive:
        with TemporaryDirectory() as temp:
            expected = Path(temp) / "expected.zip"
            package(expected)
            site = Path(temp) / "site"
            with ZipFile(expected) as reference, ZipFile(args.archive) as archive:
                assert reference.namelist() == archive.namelist()
                for name in reference.namelist():
                    assert reference.read(name) == archive.read(name), name
                archive.extractall(site)
            check_site(site, site, args.screenshots)
    else:
        check_site(BASE, ROOT, args.screenshots)
