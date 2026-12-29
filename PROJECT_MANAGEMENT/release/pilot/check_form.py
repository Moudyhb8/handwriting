"""Offline pilot UI exercise. Only synthetic selections in a clean browser context."""
import csv
import io
from pathlib import Path
import re
import sys
import tempfile
from playwright.sync_api import sync_playwright
from evaluate import FIELDS, RATINGS, STEPS, summarize

HERE = Path(__file__).resolve().parent
URL = (HERE / "formular.html").as_uri()
EDGE = Path("C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe")


def check_width(page):
    assert page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")
    assert page.evaluate("Array.from(document.querySelectorAll('button:not([hidden]),select,input[type=radio]')).every(e=>e.getBoundingClientRect().height >= 43)")


def downloaded(page):
    with page.expect_download(timeout=6000) as pending:
        page.locator("#next").click()
    download = pending.value
    try:
        assert download.suggested_filename == "HANDWRITING-Pilot.csv"
        text = download.path().read_text(encoding="utf-8-sig")
        parsed = list(csv.DictReader(io.StringIO(text)))
        assert len(parsed)==1 and tuple(parsed[0])==FIELDS
        assert summarize(io.StringIO(text))["participants"]==1
        return parsed[0]
    finally:
        download.delete()


def exercise(browser,language,width,scheme,online):
    context = browser.new_context(offline=True,service_workers="block",accept_downloads=True,
        color_scheme=scheme,locale=language,viewport={"width":width,"height":850})
    unexpected = []
    errors = []

    def offline(route):
        if route.request.url == URL:
            return route.continue_()
        unexpected.append(route.request.resource_type)
        route.abort()

    try:
        context.route("**/*",offline)
        page=context.new_page()
        page.set_default_timeout(5000)
        page.on("pageerror",lambda e: errors.append(type(e).__name__))
        page.goto(URL)
        page.locator("#code").wait_for()
        assert page.locator("html").get_attribute("lang")==language
        assert page.locator('textarea,input[type="text"],input[type="file"],input[type="email"]').count()==0
        check_width(page)
        code = page.locator("#code").inner_text()
        assert re.fullmatch("[a-f0-9]{12}",code)
        assert page.locator("#cloud_opt_in").input_value()=="no"
        page.locator("#version_code").fill("-1")
        page.locator("#next").click()
        assert page.locator("#error").inner_text()
        page.locator("#version_code").fill("999")
        page.locator("#language").select_option(language)
        page.locator("#next").click()
        assert page.locator("#consent").evaluate("e=>document.activeElement===e")
        page.locator("#consent").check()
        if online:
            page.locator("#cloud_opt_in").select_option("yes")
        page.locator("#next").click()
        check_width(page)
        assert page.locator("#content select").count()==10
        assert page.locator("#solve").is_disabled() == (not online)
        for key in STEPS:
            if key=="solve" and not online:
                assert page.locator("#solve").input_value()=="skip"
                continue
            if key!="review":
                page.locator("#"+key).select_option({"sample":"help","setup":"fail"}.get(key,"ok"))
        page.locator("#next").click()
        check_width(page)
        assert page.locator("fieldset").count()==10
        assert page.locator('input[name="solution_quality"]').count()==(10 if online else 0)
        for index,key in enumerate(RATINGS):
            if key!="solution_quality" or online:
                page.locator(f'input[name="{key}"][value="{index+1}"]').check()
        page.locator('[data-clear="speed"]').click()
        page.locator("#toggle").click()
        assert page.locator("html").get_attribute("lang")!=language
        assert page.locator('input[name="clarity"]:checked').input_value()=="1"
        assert not page.locator('input[name="speed"]:checked').count()
        page.locator("#next").click()
        check_width(page)
        page.locator("#preview_s").fill("1.1234")
        page.locator("#next").click()
        assert page.locator("#error").inner_text()
        page.locator("#preview_s").fill("0.125")
        page.locator("#first_pdf_s").fill("45")
        row=downloaded(page)
        assert row["code"]==code and row["language"]==language and row["version_code"]=="999"
        assert row["review"]=="" and row["setup"]=="fail" and row["sample"]=="help"
        assert row["recognition"]=="5" and row["willingness_to_pay"]=="10" and row["speed"]==""
        assert row["solution_quality"]==("8" if online else "")
        assert row["preview_s"]=="0.125" and row["first_pdf_s"]=="45"
        # Withdraw the separate online choice and clear previously entered dependent answers.
        for _ in range(3):
            page.locator("#back").click()
        page.locator("#cloud_opt_in").select_option("no")
        page.locator("#next").click()
        page.locator("#sample").select_option("skip")
        page.locator("#save").select_option("fail")
        page.locator("#next").click()
        assert not page.locator('input[name="recognition"]').count()
        page.locator("#next").click()
        assert not page.locator("#first_pdf_s").count()
        row=downloaded(page)
        assert row["cloud_opt_in"]=="no" and row["solve"]=="skip"
        assert row["first_pdf_s"]==row["recognition"]==row["solution_quality"]==""
        page.once("dialog",lambda d:d.accept())
        page.locator("#reset").click()
        assert page.locator("#code").inner_text()!=code
        assert page.locator("#version_code").input_value()==""
        assert not page.locator("#consent").is_checked()
        assert page.evaluate("sessionStorage.length===0 && localStorage.length===0")
        assert not errors and not unexpected
    finally:
        context.close()


if __name__=="__main__":
    if not __debug__:
        sys.exit("Run this test without -O.")
    with tempfile.TemporaryDirectory() as isolated, sync_playwright() as pw:
        browser=pw.chromium.launch(executable_path=EDGE if EDGE.is_file() else None,
            headless=True,downloads_path=isolated,
            args=["--disable-background-networking","--disable-sync","--disable-component-update"])
        try:
            for language in ["de","en"]:
                for width,scheme,online in [(320,"light",False),(768,"dark",True),(1440,"light",True)]:
                    exercise(browser,language,width,scheme,online)
                    print(language,width,scheme,"OK")
        finally:
            browser.close()
    print("6 browser sessions, 12 synthetic CSV downloads validated. No participant data.")
