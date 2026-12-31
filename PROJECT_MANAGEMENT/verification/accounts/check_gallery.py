"""Read the actual local gallery. Never send requests outside file://."""
from pathlib import Path
from playwright.sync_api import sync_playwright
from device import pm,check,dest

folder=pm/'screenshots/ACCOUNTS'
driver=Path('C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe')
results=[]
with sync_playwright() as runtime:
    browser=runtime.chromium.launch(executable_path=str(driver),headless=True)
    for width in (320,1220):
        page=browser.new_page(viewport={'width':width,'height':920},offline=True)
        page.route('**/*',lambda route:route.continue_() if route.request.url.startswith('file:') else route.abort())
        page.goto((folder/'index.html').as_uri())
        sizes=page.eval_on_selector_all('img','''async images => Promise.all(images.map(async img=>{
            img.loading="eager"
            await img.decode()
            return [img.naturalWidth,img.naturalHeight,img.getBoundingClientRect().width]
        }))''')
        check(len(sizes)==44 and all(w>0 and h>w and visible>88 for w,h,visible in sizes))
        check(page.evaluate('document.documentElement.scrollWidth <= innerWidth'))
        check(page.locator('a').count()==44)
        page.locator('a').first.click()
        check(page.url==(folder/'auth02-welcome-de.png').as_uri())
        results.append('Gallery '+str(width)+'px, decoded 44 original screenshots, no horizontal overflow, original opens OK')
        page.close()
    browser.close()
(dest/'gallery-check.txt').write_text('\n'.join(results)+'\n','utf8')
print('\n'.join(results))
