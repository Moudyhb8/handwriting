"""Exercise both local HTML galleries in a real browser without Internet."""
from pathlib import Path
import csv,sys
from playwright.sync_api import sync_playwright
pm=Path(__file__).resolve().parents[2]
qa=pm/'test-results/continuation'
report=[]
def require(value):
    if not value:raise ValueError('Gallery mismatch')
with (qa/'screens.csv').open(encoding='utf-8-sig') as file: rows=list(csv.DictReader(file))
with sync_playwright() as pw:
    browser=pw.chromium.launch(channel='msedge',headless=True)
    for folder in [pm/'screenshots/FULL_APP_AUDIT',pm.parent/'release/cloud-preview/Galerie']:
        for width in [320,1280]:
            page=browser.new_page(viewport={'width':width,'height':865},offline=True)
            errors=[]
            page.on('pageerror',lambda e: errors.append(str(e)))
            page.goto((folder/'index.html').as_uri())
            require(page.locator('article').count()==len(rows))
            require(page.evaluate("document.documentElement.scrollWidth <= window.innerWidth"))
            if '--initial' not in sys.argv:
                for link in page.locator('.links a').all(): require((folder/link.get_attribute('href')).is_file())
            for lang in ('EN','DE'):
                page.select_option('select',lang)
                require(page.locator('article').count()==sum(x['lang']==lang for x in rows))
            page.get_by_role('button',name='Vergleich').click()
            require(page.locator('article').count()==4)
            page.locator('article a').first.click()
            page.wait_for_function('document.querySelector("dialog img").naturalWidth>0')
            require(page.locator('dialog').is_visible())
            require(page.evaluate('document.querySelector("dialog").scrollWidth<=document.querySelector("dialog").clientWidth+1'))
            old=page.locator('dialog img').get_attribute('src')
            page.keyboard.press('ArrowRight')
            require(page.locator('dialog img').get_attribute('src')!=old)
            page.keyboard.press('Escape')
            require(not page.locator('dialog').is_visible() and not errors)
            page.select_option('select','')
            page.get_by_role('button',name='Aufgaben').click()
            require(page.locator('article').count()==sum(x['category']=='Aufgaben' for x in rows))
            report.append(f'{folder.name} · width {width}, {len(rows)} entries, DE/EN, comparison, lightbox, keyboard and tasks OK')
            page.close()
    browser.close()
if '--initial' not in sys.argv:report.append('All links and both local galleries verified in Edge offline.')
print(*report,sep='\n')
(qa/'gallery-check.txt').write_text('\n'.join(report)+'\n','utf8')
