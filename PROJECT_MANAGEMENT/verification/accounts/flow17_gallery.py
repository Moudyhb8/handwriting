"""Check the local acceptance page in an isolated offline browser with no user profile."""
from pathlib import Path
import argparse
from playwright.sync_api import sync_playwright

root = Path(__file__).resolve().parents[3]
folder = root / "PROJECT_MANAGEMENT/test-results/Flow17"


def check(phone):
    with sync_playwright() as pw:
        edge=Path("C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe")
        browser=pw.chromium.launch(executable_path=str(edge) if edge.exists() else None,headless=True,
            args=["--disable-background-networking","--disable-sync","--no-first-run"])
        try:
            ctx=browser.new_context(offline=True,service_workers="block")
            page=ctx.new_page()
            errors=[]
            page.on("pageerror",lambda e: errors.append(type(e).__name__))
            page.on("request",lambda req: errors.append("network") if not req.url.startswith("file:") else None)
            page.goto((folder/"index.html").as_uri())
            page.evaluate("document.querySelectorAll('img').forEach(img=>img.loading='eager')")
            for width in (360,1280):
                page.set_viewport_size(dict(width=width,height=920))
                views=0
                for device in (["phone"] if phone else ["phone","tablet"]):
                    page.locator('[data-device="'+device+'"]').click()
                    for lang in ("de","en"):
                        page.select_option("#lang",lang)
                        for button in page.locator("#steps button").all():
                            button.click()
                            assert button.get_attribute("aria-pressed")=="true"
                            shot=page.locator("#shot").get_attribute("src")
                            assert shot.startswith(device+"-"+lang+"-") and (folder/shot).is_file()
                            page.evaluate("async () => { await Promise.all([...document.images].map(img=>img.decode())) }")
                            assert page.evaluate("[...document.images].every(img=>img.complete && img.naturalWidth>0)")
                            assert page.evaluate("document.documentElement.scrollWidth <= innerWidth")
                            for target in page.locator("a").evaluate_all("links=>links.map(a=>a.getAttribute('href'))"):
                                dest=(folder/target).resolve()
                                assert dest.is_relative_to(root) and dest.is_file()
                            views+=1
                print("PASS",width,"px,",views,"selections, local links and images, no horizontal overflow")
            assert not errors
            print("PASS no external requests and no page errors")
        finally:
            browser.close()


if __name__=="__main__":
    parser=argparse.ArgumentParser()
    parser.add_argument("--phone",action="store_true")
    check(parser.parse_args().phone)
