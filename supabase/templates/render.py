"""Render DE, EN and bilingual Supabase Auth templates without access to Auth or SMTP."""
import argparse
from html import escape
from pathlib import Path

HERE = Path(__file__).parent
# Tuple order: subject, body, optional action, footer. No user metadata in HTML.
MESSAGES = {
    "confirmation": [
        ("Bestätige deine E-Mail-Adresse",
         "Öffne den Link auf dem Gerät, auf dem du dein HANDWRITING-Konto erstellt hast.",
         "Adresse bestätigen", "Du hast dich nicht registriert? Ignoriere diese Nachricht."),
        ("Confirm your email address",
         "Open the link on the device where you signed up for HANDWRITING.",
         "Confirm address", "If you did not sign up, ignore this message.")
    ],
    "welcome": [
        ("Dein Konto ist bereit",
         "Deine E-Mail-Adresse ist bestätigt. Öffne HANDWRITING und richte deine Handschrift ein.",
         "", "Für HANDWRITING brauchst du Internet. Mit demselben Konto findest du deine Schrift und gespeicherten Lösungen auf deinen anderen Geräten."),
        ("Your account is ready",
         "Your email address is confirmed. Open HANDWRITING to set up your handwriting.",
         "", "HANDWRITING requires an internet connection. Sign in with the same account on your other devices to find your handwriting and saved solutions.")
    ],
    "recovery": [
        ("Passwort zurücksetzen",
         "Öffne den Link auf dem Gerät, auf dem du ein neues Passwort angefordert hast. Wähle anschließend ein neues Passwort in HANDWRITING.",
         "Neues Passwort wählen", "Du hast das nicht angefordert? Ignoriere diese Nachricht. Dein Passwort bleibt unverändert."),
        ("Reset your password",
         "Open the link on the device where you requested a reset. Choose a new password in HANDWRITING.",
         "Choose a new password", "If you did not request a reset, ignore this message. Your password stays the same.")
    ],
    "password_changed": [
        ("Dein Passwort wurde geändert",
         "Das Passwort für dein HANDWRITING-Konto wurde geändert. Wenn du das selbst warst, ist nichts weiter nötig.",
         "", "Warst du das nicht? Öffne HANDWRITING und setze dein Passwort sofort über „Passwort vergessen“ zurück."),
        ("Your password has changed",
         "The password for your HANDWRITING account has changed. If that was you, no further action is needed.",
         "", "Was this unexpected? Open HANDWRITING and reset your password immediately using “Forgot password”.")
    ]
}

def render(event, languages):
    sections, titles, actions = [], [], []
    for lang in languages:
        title, body, action, footer = MESSAGES[event][int(lang == "en")]
        sections.append(f'<section lang="{lang}"><h1 style="font-size:22px">{escape(title)}</h1>'
                        f'<p>{escape(body)}</p><p>{escape(footer)}</p></section>')
        titles.append(title)
        if action:
            actions.append(escape(action))
    link = ('<p><a style="display:inline-block;padding:14px 18px;background:#144ca0;color:#fff;'
            'border-radius:10px;text-decoration:none" href="{{ .ConfirmationURL }}">'
            + ' / '.join(actions) + '</a></p>') if actions else ''
    html = (f'<!doctype html>\n<html lang="{languages[0]}"><head><meta charset="UTF-8">'
            '<meta name="viewport" content="width=device-width,initial-scale=1"></head>\n'
            '<body style="margin:0;padding:24px;color:#192637;background:#fff">'
            '<main style="max-width:520px;margin:auto;font:16px/1.5 Arial,sans-serif">'
            '<b>HANDWRITING</b>\n' + '\n'.join(sections) + '\n' + link + '</main></body></html>\n')
    return "HANDWRITING · " + " / ".join(titles), html

def alternatives(event, languages):
    lines = ["HANDWRITING"]
    actions = []
    for lang in languages:
        title, body, action, footer = MESSAGES[event][int(lang == "en")]
        lines.extend(["", title, "", body, footer])
        if action:
            actions.append(action)
    if actions:
        lines.extend(["", " / ".join(actions), "{{ .ConfirmationURL }}"])
    return "\n".join(lines)+"\n"


def locales(preferred):
    # Unknown or absent language gets one bilingual email with one action.
    primary = (preferred or "").lower().replace("_", "-").split("-")[0]
    return [primary] if primary in {"de", "en"} else ["de","en"]


def main(check):
    assert locales("de-AT")==["de"] and locales("en_US")==["en"]
    assert locales(None)==locales("ar")==["de","en"]
    for langs in (["de"],["en"],["de","en"]):
        directory = HERE / "-".join(langs)
        if not check:
            directory.mkdir(exist_ok=True)
        for event in MESSAGES:
            subject, html = render(event, langs)
            has_link = event in ("confirmation","recovery")
            assert html.count("{{ .ConfirmationURL }}") == int(has_link)
            assert html.count("href=") == int(has_link)
            assert all(key not in html for key in ["src=", "https:", "<script", ".Token", ".Data", ".Email"])
            assert all(f'lang="{lang}"' in html for lang in langs)
            assert "\n" not in subject and "\r" not in subject
            plain = alternatives(event, langs)
            for version in (plain,html):
                assert version.count("{{ .ConfirmationURL }}")==int(has_link)
                assert version.count("{{")==int(has_link) and version.count("}}")==int(has_link)
                assert not any(term in version for term in ("Android", "kein Konto", "without an account"))
                if event=="welcome":
                    assert "internet" in version.lower()
            for suffix, data in [("html",html),("subject.txt",subject+"\n"),("body.txt",plain)]:
                path = directory / f"{event}.{suffix}"
                if check:
                    assert path.read_text("utf8") == data, path
                else:
                    path.write_text(data,"utf8")
    print("OK 12 Auth templates in HTML and text, single action per version, language fallback, no external assets")

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    main(parser.parse_args().check)
