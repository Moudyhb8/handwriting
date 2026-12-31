"""Build localized Supabase Auth mail and inert, offline previews. Python 3.10+."""
from pathlib import Path
from html import escape
import argparse

BASE = Path(__file__).resolve().parent
URL = "{{ .ConfirmationURL }}"
DE = '{{ if and .Data (eq (printf "%v" .Data.language) "de") }}'
KINDS = {
    # title, instructions, action (only if an Auth URL exists), safety note
    "confirmation": [
        ("Bestätige deine E-Mail-Adresse",
         "Öffne den Link auf dem Android-Gerät, auf dem du dein HANDWRITING-Konto erstellt hast. Danach kannst du in der App weitermachen.",
         "Adresse bestätigen", "Du hast dich nicht registriert? Ignoriere diese Nachricht und öffne den Link nicht."),
        ("Confirm your email address",
         "Open the link on the Android device where you signed up for HANDWRITING. You can then pick up where you left off in the app.",
         "Confirm address", "Didn’t sign up? Ignore this message and leave the link unopened.")],
    "recovery": [
        ("Passwort zurücksetzen",
         "Öffne den Link auf dem Android-Gerät, auf dem du das Zurücksetzen angefordert hast. Wähle anschließend ein neues Passwort in der App.",
         "Neues Passwort wählen", "Du hast das nicht angefordert? Ignoriere diese Nachricht. Dein Passwort bleibt unverändert."),
        ("Reset your password",
         "Open the link on the Android device where you requested the reset. Then choose a new password in the app.",
         "Choose a new password", "Didn’t request this? Ignore this message. Your password will stay the same.")],
    "email_change": [
        ("Änderung der Adresse bestätigen",
         "Öffne den Link auf dem Gerät, auf dem du die Änderung begonnen hast. Bestätige auch den Link im anderen Postfach, falls du ihn noch nicht geöffnet hast.",
         "Änderung bestätigen", "Du möchtest deine Adresse behalten? Öffne den Link nicht. Falls du die Änderung nicht angefordert hast, sichere dein Konto sofort über die App."),
        ("Confirm your email change",
         "Open the link on the device where you started the change. Confirm the link in your other inbox too if you haven’t already.",
         "Confirm change", "Want to keep your address? Leave this link unopened. If you didn’t request the change, secure your account in the app right away.")],
    "password_changed": [
        ("Dein Passwort wurde geändert", "Für dein HANDWRITING-Konto gilt jetzt ein neues Passwort. Wenn du es geändert hast, ist alles erledigt.",
         "", "Warst du das nicht? Öffne HANDWRITING selbst und setze das Passwort sofort über „Passwort vergessen“ zurück."),
        ("Your password has changed", "Your HANDWRITING account now uses a new password. If you made this change, you’re all set.",
         "", "Wasn’t you? Open HANDWRITING directly and reset your password immediately using “Forgot password”.")],
    "email_changed": [
        ("Deine Adresse wurde geändert", "Die E-Mail-Adresse für dein HANDWRITING-Konto wurde geändert. Melde dich künftig mit der neuen Adresse an.",
         "", "Warst du das nicht? Sichere dein Postfach und kontaktiere sofort den Support über die App."),
        ("Your email address has changed", "The email for your HANDWRITING account has changed. Use the new address next time you sign in.",
         "", "Wasn’t you? Secure your inbox and contact support through the app immediately.")],
    "welcome": [
        ("Willkommen bei HANDWRITING", "Dein Konto ist bereit. Öffne HANDWRITING auf deinem Gerät. Du kannst dein Schriftprofil anlegen und ein Dokument auswählen.",
         "", "Lokale Dokumente und Schriftproben bleiben auf dem Gerät. Bewahre deine Anmeldedaten für dich."),
        ("Welcome to HANDWRITING", "Your account is ready. Open HANDWRITING on your device to create a handwriting profile and select a document.",
         "", "Local documents and handwriting samples stay on your device. Keep your sign-in details private.")],
    "deleted": [
        ("Dein Konto wurde gelöscht", "Dein HANDWRITING-Konto und die zugeordneten Datenbankeinträge wurden gelöscht. Dateien auf deinem Gerät und exportierte Kopien bleiben erhalten.",
         "", "Prüfe laufende Abos direkt in Google Play. Bei einer unerwarteten Löschung kontaktiere bitte den Support."),
        ("Your account has been deleted", "Your HANDWRITING account and its associated database records have been deleted. Files on your device and exported copies remain.",
         "", "Check active subscriptions directly in Google Play. For an unexpected deletion, please contact support.")],
}
LANG = ('de', 'en')


def render(event, lang):
    title, body, label, note = map(escape, KINDS[event][LANG.index(lang)])
    subject = "HANDWRITING · " + title
    plain = "\n\n".join(x for x in (title, body, f"{label}\n{URL}" if label else "", note) if x)
    button = (f'<p style="margin:26px 0"><a style="display:inline-block;background:#444aca;border-radius:12px;padding:14px 20px;'
              f'color:#fff;font-size:16px;line-height:22px;font-weight:bold;text-decoration:none" href="{URL}">{label}</a></p>') if label else ''
    html = f"""<!doctype html>
<html lang="{lang}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>{title}</title></head>
<body style="margin:0;background:#f3f4fd;color:#191939;font:16px/1.6 Arial,sans-serif">
<table role="presentation" width="100%" border="0" cellpadding="0" cellspacing="0"><tr><td align="center" style="padding:24px 12px">
<table role="presentation" width="100%" border="0" cellpadding="0" cellspacing="0" style="background:#fff;max-width:520px;border:1px solid #dcdcec;border-radius:18px">
<tr><td style="padding:28px 24px;text-align:left;overflow-wrap:anywhere">
<p style="margin:0 0 30px;color:#444aca;font:bold 13px/1.5 Arial,sans-serif;letter-spacing:2px">HANDWRITING</p>
<h1 style="margin:0 0 16px;font:normal 30px/1.18 Georgia,serif;color:#191939">{title}</h1>
<p style="margin:0 0 20px;font:16px/1.55 Arial,sans-serif;color:#414362">{body}</p>
{button}
<p style="border-top:1px solid #dcdcec;margin:0;padding:18px 0 0;color:#515371;font:14px/1.55 Arial,sans-serif">{note}</p>
</td></tr></table></td></tr></table></body></html>"""
    return {'html': html, 'subject.txt': subject, 'plain.txt': plain}


def write(path, data, check):
    path = BASE / path
    if check:
        if path.read_text('utf8') != data + '\n':
            raise SystemExit(f'Stale template {path.name}')
    else:
        path.parent.mkdir(exist_ok=True)
        path.write_text(data + '\n', 'utf8', newline='\n')


def generate(check):
    for event in KINDS:
        variants = [render(event, lang) for lang in LANG]
        for lang, files in zip(LANG, variants):
            action = int(event in {'confirmation', 'recovery', 'email_change'})
            assert files['html'].count(URL) == files['html'].count('href=') == files['plain.txt'].count(URL) == action
            assert not any(w in files['html'] for w in ('src=', 'http:', 'https:', '.Token', '.Data', '<script'))
            assert '\n' not in files['subject.txt'] and '\r' not in files['subject.txt']
            for ext, text in files.items():
                write(f"{lang}/{event}.{ext}", text, check)
        if event not in ('welcome', 'deleted'):
            for ext in ('html', 'subject.txt'):
                write(f"auto/{event}.{ext}", DE + variants[0][ext] + "{{ else }}" + variants[1][ext] + "{{ end }}", check)
    print("OK 14 localized HTML templates, 14 plain versions, 14 subjects and 5 adaptive template/subject pairs")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    generate(parser.parse_args().check)
