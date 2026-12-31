"""Offline checks for public draft and synthetic activation. Does not launch a mail client."""
from urllib.parse import urlsplit, parse_qs
from playwright.sync_api import sync_playwright
from build import output, ROOT, PAGES, valid, build

output(True)
private = {"contact":"mailbox@example.invalid", "privacy_de":"https://example.invalid/de",
           "privacy_en":"https://example.invalid/en", "retention_de":"Angaben zur Aufbewahrung im isolierten Browser-Test.",
           "retention_en":"Information about retention in the offline test."}
assert not valid(private)
for values in [{'contact':'x@example.invalid?cc=recipient'}, {'privacy_en':'javascript:alert(1)'}, {'retention_de':''}]:
    assert not valid(private | values)
with sync_playwright() as pw:
    browser=pw.chromium.launch(channel='msedge',headless=True)
    page=browser.new_page(offline=True)
    requests=[]
    page.on('request',lambda r: requests.append(r.resource_type) if not r.url.startswith('file:') else None)
    for width in (320,390,768,1280):
        page.set_viewport_size(dict(width=width,height=820))
        for lang,name in PAGES.items():
            page.goto((ROOT/"site"/name).as_uri())
            assert page.locator("html").get_attribute("lang")==lang
            assert page.locator("h1").count()==1 and 'HANDWRITING' in page.title()
            assert not page.locator('a[href^="mailto:"], form, script').count()
            assert page.locator('aside').count()==1
            assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
            with page.expect_navigation():
                page.locator("header a").click()
            assert page.locator("html").get_attribute("lang")!=lang
            # Deliberately render an invalid example only in memory to test the link safely.
            page.set_content(build(lang,private))
            assert not page.locator('aside, form, script').count()
            assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
            link=urlsplit(page.locator("a.action").get_attribute('href'))
            assert link.scheme=="mailto" and link.path==private['contact']
            params=parse_qs(link.query)
            assert set(params)=={'subject','body'}
            assert params['subject']==[page.locator('blockquote strong').text_content()]
            assert params['body']==[page.locator('blockquote p').text_content()]
    assert not requests
    browser.close()
print('OK Edge DE/EN x 4 widths, draft + synthetic mailto in memory, language links, 0 external requests')
