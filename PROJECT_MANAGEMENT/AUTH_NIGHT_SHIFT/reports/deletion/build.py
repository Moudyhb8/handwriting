"""Build the DE and EN account-deletion pages. Purely local, no mail or upload."""
import argparse
from html import escape
import json
from pathlib import Path
import re
from urllib.parse import quote, urlsplit

ROOT = Path(__file__).resolve().parent
PAGES = {'de': 'index.html', 'en': 'en.html'}
CSS = """
*{box-sizing:border-box}body{margin:auto;max-width:780px;padding:24px clamp(16px,5vw,44px) 64px;background:#fcfcff;color:#191939;font:17px/1.6 system-ui,sans-serif;overflow-wrap:anywhere}
header{display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:8px}header b{font-size:14px;letter-spacing:2px;color:#444aca}
h1{font:normal clamp(2.2rem,7vw,3.8rem)/1.07 Georgia,serif;letter-spacing:-.02em}h2{font-size:1.28rem;line-height:1.25;margin:1.8rem 0 .4rem}
p{margin:.75rem 0;color:#414362}a{color:#353ab5;text-underline-offset:.2em}a:focus-visible{outline:3px solid #ef7b32;outline-offset:4px}
aside,section{background:#eef0fc;border-radius:20px;padding:clamp(16px,4vw,28px)}section h2{margin-top:0}
aside{margin:1rem 0;background:#fff0d4;color:#6b3910;border:1px solid #f5ce92}
blockquote{border-left:3px solid #aeb1ef;margin:18px 0;padding-left:16px}
.action{display:inline-block;background:#444aca;color:#fff;text-decoration:none;padding:12px 18px;font-weight:600;border-radius:12px}
footer{border-top:1px solid #dcdcec;margin-top:2rem;padding-top:1rem}
"""


def valid(config):
    if set(config) != {'contact', 'privacy_de', 'privacy_en', 'retention_de', 'retention_en'}:
        return False
    if not all(isinstance(s, str) and s.strip()==s and s for s in config.values()):
        return False
    email = config['contact']
    if (len(email)>254 or '..' in email or
        not re.fullmatch(r"[a-zA-Z0-9_+-]+(?:\.[a-zA-Z0-9_+-]+)*@[a-zA-Z0-9.-]+\.[A-Za-z]{2,63}", email)):
        return False
    for lang in PAGES:
        url=config['privacy_'+lang]
        parsed=urlsplit(url)
        if (parsed.scheme!='https' or not parsed.hostname or parsed.username or parsed.password or
            parsed.query or parsed.fragment or re.search(r'\s|[\\<>"]',url)):
            return False
        for host in (parsed.hostname,email.split('@')[1].lower()):
            if (not re.fullmatch(r'(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z]{2,63}', host) or
                host.endswith(('.invalid','.test','.example','.localhost')) or
                re.search(r'(^|\.)example\.(org|com|net)$',host)):
                return False
        if len(config['retention_'+lang]) < 40:
            return False
    return True


def build(lang, config=None):
    def tr(de,en):
        return de if lang=='de' else en
    alt=tr("en","de")
    title=tr("Konto und Daten löschen", "Delete your account and data")
    subject=tr("HANDWRITING-Konto löschen", "Delete my HANDWRITING account")
    request=tr("Bitte löscht mein HANDWRITING-Konto zu dieser E-Mail-Adresse und alle zugehörigen Daten. Bitte bestätigt den Eingang, erklärt die Identitätsprüfung und informiert mich nach Abschluss über gelöschte Daten und verbleibende Fristen.",
               "Please delete the HANDWRITING account linked to this email address and its associated data. Please acknowledge receipt, explain how to verify my identity and confirm which data has been deleted and how long any remaining data will be kept.")
    if config is None:
        contact=''
        draft='<aside>'+tr('Lokaler Entwurf · Der Kontakt für Löschanfragen ist noch nicht freigeschaltet. Diese Seite sendet keine Anfrage.','Local draft · The deletion contact is not active yet. This page sends no request.')+'</aside>'
        retention=tr('Bearbeitungszeit, Gründe und Fristen für verbleibende Daten, Anbieterprotokolle, Supportvorgänge und Sicherungen müssen vor Veröffentlichung ergänzt werden.',
                     'Processing times and the reasons and periods for retaining any remaining data, provider logs, support cases and backups must be added before publication.')
        footer=''
    else:
        address=escape(config['contact'])
        url=f"mailto:{quote(config['contact'],safe='@.+-_')}?subject={quote(subject,safe='')}&amp;body={quote(request,safe='')}"
        contact=f'<a class="action" href="{url}">'+tr('E-Mail vorbereiten','Prepare email')+'</a><p>'+tr('Oder schreibe direkt an ', 'Or write directly to ')+f'<b>{address}</b>.</p>'
        draft=''
        retention=escape(config['retention_'+lang])
        footer='<footer><a href="'+escape(config['privacy_'+lang])+'">'+tr('Datenschutz','Privacy policy')+'</a></footer>'
    return f"""<!doctype html>
<html lang="{lang}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="referrer" content="no-referrer"><meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; base-uri 'none'; form-action 'none'">
<title>HANDWRITING · {title}</title><style>{CSS}</style></head>
<body><header><b>HANDWRITING</b><a lang="{alt}" hreflang="{alt}" href="{PAGES[alt]}">{tr('English','Deutsch')}</a></header>
<main><h1>{title}</h1>{draft}
<section><h2>{tr('Ohne installierte App','Without the app')}</h2>
<p>{tr('Du brauchst HANDWRITING dafür nicht erneut zu installieren. Sende die Anfrage möglichst von deiner Konto-Adresse. Du entscheidest in deiner E-Mail-App, ob du die Nachricht abschickst.', 'You can request deletion without reinstalling HANDWRITING. If possible, use the email linked to your account. You decide whether to send the request in your email app.')}</p>
{contact}
<blockquote><strong>{subject}</strong><p>{request}</p></blockquote>
<p>{tr('Der Support prüft vor der Löschung, ob das Konto dir gehört. Wenn du keinen Zugriff mehr auf das Postfach hast, bitte um einen anderen Prüfweg. Schicke keine Passwörter, Anmeldelinks, Dokumente, Ausweise oder Schriftproben.', 'Support verifies that the account is yours before deletion. If you have lost access to your inbox, ask for another way to verify ownership. Never send passwords, sign-in links, documents, ID photos or handwriting samples.')}</p></section>
<h2>{tr('Direkt in der App', 'In the app')}</h2>
<p>{tr('Melde dich an und öffne „Mein Profil“ → „Online-Konto“ → „Kontoeinstellungen“ → „Konto löschen“. Setze das Häkchen zur Bestätigung. Gib bei einem Passwortkonto das aktuelle Passwort ein und wähle „Endgültig löschen“. Bei einem Google-Konto bestätigst du die Löschung über die erneute Google-Anmeldung, sofern verfügbar. Abmeldung und Deinstallation allein löschen dein Konto nicht.', 'Sign in and go to My profile → Online account → Account settings → Delete account. Tick the confirmation box. For a password account, enter your current password and select Delete permanently. For a Google account, confirm deletion by signing in with Google again where available. Signing out or uninstalling the app alone does not delete the account.')}</p>
<h2>{tr('Was gelöscht wird', 'What gets deleted')}</h2>
<p>{tr('Die Löschung entfernt dein HANDWRITING-Online-Konto mit Anmeldeadresse, Online-Profil, Online-Einstellungen, Nutzungszählern, zugeordneten KI-Vorgängen und Meldungen. Du kannst dich mit diesem Konto nicht mehr anmelden.', 'Deletion removes your online HANDWRITING account, sign-in address, online profile and preferences, usage counters, associated AI requests and reports. You will no longer be able to sign in to this account.')}</p>
<h2>{tr('Was bleibt', 'What stays')}</h2>
<p>{tr('Deine Dokumente und Schriftprofile auf dem Gerät bleiben erhalten. Sichere gewünschte Dateien und lösche lokale Daten auf jedem Gerät selbst. Originale, Exporte und Kopien bei anderen Personen bleiben getrennt. Tageskosten ohne Kontokennung dienen weiter der Budgetkontrolle.', 'Documents and handwriting profiles on your device stay there. Back up files you want to keep and delete local data on each device yourself. Originals, exports and copies shared with others are separate. Daily cost totals without an account ID remain for budget control.')}</p>
<p>{retention}</p>
<h2>{tr('Abos und Zahlungen', 'Subscriptions and billing')}</h2>
<p>{tr('Die Löschung dieses Kontos kündigt kein Abo bei Google Play. Prüfe und kündige aktive Abos separat unter', 'Deleting this account does not cancel Google Play subscriptions. Review and cancel any active subscription separately in')} <a href="https://play.google.com/store/account/subscriptions">Google Play</a>. {tr('Bei Fragen hilft der Support über denselben Kontakt.', 'For help, use the same support contact.')}</p>
</main>{footer}</body></html>
"""


def output(check=False, config=None):
    folder=ROOT/('site' if config is None else 'staging')
    for lang, name in PAGES.items():
        html=build(lang, config)
        if check:
            if (folder/name).read_text('utf8') != html:
                raise SystemExit('Page does not match the input')
        else:
            folder.mkdir(exist_ok=True)
            (folder/name).write_text(html, 'utf8', newline='\n')
    print("OK local deletion pages DE/EN · "+folder.name)


if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('--check',action='store_true')
    parser.add_argument('--approved-config',type=Path,help='Operator-approved public metadata for local staging only')
    args=parser.parse_args()
    settings=None
    if args.approved_config:
        settings=json.loads(args.approved_config.read_text('utf8'))
        if not valid(settings):
            raise SystemExit('Check approved public contact, both HTTPS policies, and retention text. No build.')
    output(args.check, settings)
