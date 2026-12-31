"""Verify own Mailpit templates without opening any link or writing raw mail."""
import http.client
from html import escape, unescape
import json
from pathlib import Path
import re
import sys
from urllib.parse import parse_qs, urlsplit

import lab

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/'email-templates'))
from render import KINDS, LANG, URL, render

ACTIONS = {'confirmation':'confirm', 'recovery':'reset', 'email_change':'email'}
NOTICES = {'email_changed': 'address-changed', 'password_changed': 'password-changed'}
EXPECTED = {(event, lang) for event in ('confirmation', 'recovery') for lang in LANG}


def read(path):
    client=http.client.HTTPConnection('127.0.0.1',56324,timeout=5)
    try:
        client.request('GET', '/api/v1/'+path)
        resp=client.getresponse()
        lab.ensure(resp.status==200)
        return json.loads(resp.read(2*1024*1024))
    finally:
        client.close()


def inbox():
    binds=lab.own("mail")["NetworkSettings"]["Ports"]["8025/tcp"]
    lab.ensure(binds==[dict(HostIp="127.0.0.1",HostPort="56324")])
    subjects={render(event,lang)['subject.txt']:(event,lang) for event in ACTIONS | NOTICES for lang in LANG}
    verified={}
    for row in read('messages?limit=500')['messages']:
        key=subjects.get(row['Subject'])
        if not key or key in verified:
            continue
        event, lang = key
        lab.ensure(re.fullmatch(r"[a-zA-Z0-9_-]+",row["ID"]))
        doc=read("message/"+row["ID"])
        html=doc["HTML"].replace("\r","").strip()
        links=re.findall(r'href="([^"]+)"',html)
        if event in ACTIONS:
            lab.ensure(len(links)==1)
            link=urlsplit(unescape(links[0]))
            params=parse_qs(link.query)
            lab.ensure(link.scheme=='http' and link.netloc=='127.0.0.1:56321' and link.path=='/auth/v1/verify')
            lab.ensure(params.get("token") and params.get("type")==[{'confirmation':'signup'}.get(event,event)])
            # Only canonical HTML with an inert fragment replacing the URL can reach Edge.
            cleaned=html.replace(links[0],URL)
        else:
            lab.ensure(not links)
            cleaned=html
        lab.ensure(cleaned==render(event,lang)["html"])
        lab.ensure(all(item in doc['Text'] for item in KINDS[event][LANG.index(lang)]))
        verified[key]=cleaned.replace(URL,'#preview')
    return verified


def capture(verified):
    from playwright.sync_api import sync_playwright
    with sync_playwright() as pw:
        browser=pw.chromium.launch(channel='msedge',headless=True)
        page=browser.new_page(offline=True,viewport={'width':390,'height':500})
        for (event,lang),body in sorted(verified.items()):
            # No recipient, Message-ID, time, real sender or real link in the image.
            note="Lokaler Posteingang" if lang=='de' else "Local inbox"
            if event in ACTIONS:
                note += " · Link entfernt" if lang=='de' else " · Link removed"
            header=(f'<header style="padding:18px 22px 0;font:14px/1.5 system-ui;color:#515371">'
                    f'Mailpit · {note}<br><b style="color:#191939">{escape(render(event,lang)["subject.txt"])}</b></header>')
            page.set_content(body.replace('<table role=',header+'<table role=',1))
            lab.ensure(page.locator("a").count()==int(event in ACTIONS))
            if event in ACTIONS:
                lab.ensure(page.locator("a").get_attribute("href")=='#preview')
            lab.ensure(page.evaluate('document.documentElement.scrollWidth <= innerWidth'))
            page.screenshot(full_page=True,path=ROOT/f'screenshots/mail-{(ACTIONS|NOTICES)[event]}-{lang}.png')
        browser.close()


if __name__=="__main__":
    try:
        found=inbox()
        for event,lang in sorted(found):
            print(event,lang,"OK subject, HTML, plaintext,", "single local verify URL" if event in ACTIONS else "no link")
        if '--all' in sys.argv and len(found)!=2*len(ACTIONS|NOTICES):
            raise SystemExit('One or more DE/EN action messages or notifications missing. No image changed.')
        if not EXPECTED.issubset(found):
            raise SystemExit('Missing one or more local confirmation/recovery messages. No image changed.')
        if '--capture' in sys.argv:
            capture(found)
            print("Sanitized offline screenshots:",len(found))
    except Exception:
        raise SystemExit('Check local stack and delivered templates. Raw messages suppressed.') from None
