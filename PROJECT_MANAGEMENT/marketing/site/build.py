"""Generate the German and English static pages from the same layout."""
from html import escape
from pathlib import Path
import argparse

BASE = Path(__file__).resolve().parent
ORIGINAL = "../../../release/cloud-preview/Beispiele/Eingaben/A-Wasser.pdf"
OUTPUT = "../../../release/writing-13/Wasserkreislauf.pdf"
SCREEN = "../../screenshots/FULL_APP_AUDIT/"
ICONS = {
    "phone": '<rect x="5" y="2" width="14" height="20" rx="3"/><path d="M11 18.5h2"/>',
    "pen": '<path d="m15 5 4 4M4 20l4.6-1L21 6.6A2.8 2.8 0 0 0 17 2.7L4.6 15.1 3.5 20zM12 21h9"/>',
    "file": '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8zM14 2v6h6M8 12h8m-8 4h6"/>',
    "shield": '<path d="M12 2c2 2 6 3.5 9 4v5c0 5-3 9-9 11-6-2-9-6-9-11V6c3-.5 7-2 9-4Z"/><path d="m8 12 3 3 5-6"/>',
    "wifi": '<path d="M2 8a16 16 0 0 1 20 0M5 12a11 11 0 0 1 14 0M8.5 16a5.5 5.5 0 0 1 7 0M12 20h.01"/>',
    "user": '<circle cx="10" cy="7" r="4"/><path d="M2 21v-2a5 5 0 0 1 5-5h6a5 5 0 0 1 5 5v2m-1-11 2 2 4-5"/>',
    "menu": '<path d="M3 5h18M3 12h18M3 19h18"/>',
    "x": '<path d="M5 5l14 14m0-14L5 19"/>',
    "globe": '<circle cx="12" cy="12" r="10"/><ellipse cx="12" cy="12" rx="4" ry="10"/><path d="M2 12h20"/>',
    "type": '<path d="M5 8V5h14v3M12 5v15m-4 0h8"/>',
    "hand": '<path d="M3 17C12 10 16 0 10 4 7 6 4 15 4 20c4-7 9-12 7-7-3 8 1 4 4 1-1 6 3-2 7-1"/>',
    "save": '<path d="M5 3h12l4 4v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2ZM8 3v6h8V3M7 21v-8h10v8"/>',
    "compare": '<path d="m8 8-4 4 4 4m8-8 4 4-4 4"/>',
}


def icon(name):
    return (f'<svg class="icon" aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" '
            f'stroke-width="1.85" stroke-linecap="round" stroke-linejoin="round">{ICONS[name]}</svg>')


def build(lang):
    def t(de, en):
        return de if lang == "de" else en

    title = t("Deine PDF in deiner Handschrift", "Your PDF in your handwriting")
    docs = [
        ("support", "Hilfe und Anbieter", "Support and provider"),
        ("privacy", "Datenschutz", "Privacy"),
        ("terms", "Nutzungsbedingungen", "Terms of use"),
        ("deletion", "Konto löschen", "Delete account"),
        ("data-safety", "Datensicherheit", "Data safety")
    ]
    doc_links = "".join(
        f'<a href="../../release/privacy/site/{lang}/{slug}.html">{t(name,title_en)}</a>'
        for slug,name,title_en in docs)
    items = [
        ("hand", "Schrift einrichten", "Set up your handwriting",
         "Melde dich in der App an. Fülle die Vorlage aus oder importiere eigene Notizen. Prüfe die erkannten Buchstaben.",
         "Sign in to the app. Fill in the template or import your notes. Check the letters the app recognised."),
        ("file", "PDF auswählen", "Choose a PDF",
         "Öffne eine PDF mit auswählbarem Text. Handwriting setzt die Wörter aus deinen Buchstaben zusammen.",
         "Open a PDF with selectable text. Handwriting puts the words together using your letters."),
        ("save", "Ergebnis speichern", "Save your work",
         "Wähle Tintenfarbe und Papier. Prüfe die Vorschau und speichere das Ergebnis als neue PDF.",
         "Pick your ink colour and paper. Review the result and save it as a new PDF.")
    ]
    steps = "".join(f'<li><span>{icon(symbol)}</span><h3>{t(a,b)}</h3><p>{t(c,d)}</p></li>'
                    for symbol,a,b,c,d in items)
    screens = [
        ("10-start","Startseite","Home"),
        ("21-example","Schriftvergleich","Handwriting sample"),
        ("40-preview","PDF-Vorschau","PDF preview"),
        ("20-library","Dokumente","Documents"),
        ("30-solver","Aufgaben","Exercises")
    ]
    gallery = ""
    for file, de, en in screens:
        src = SCREEN + lang.upper() + "-" + file + ".png"
        label = t(de, en)
        gallery += f'<figure><a href="{src}"><img width="1080" height="2400" loading="lazy" src="{src}" alt="{label}"></a><figcaption>{label}</figcaption></figure>'
    faq = [
        ("Wo bekomme ich die App?", "Where can I get the app?",
         "Handwriting gibt es bisher als lokale Testversion für Android ab Version 8. Ein öffentlicher Store-Download steht noch aus. Die Version für iPhone und iPad ist in Arbeit.",
         "Handwriting is currently a local test build for Android 8 and later. A public store download is still pending. The iPhone and iPad version is in development."),
        ("Brauche ich ein Konto oder ein Abo?", "Do I need an account or a subscription?",
         "Ab Version 15 brauchst du für alle App-Funktionen ein bestätigtes Konto, auch für die PDF-Erstellung. Bestätige deine E-Mail-Adresse und melde dich an. Beim Start prüft die App deine Anmeldung über das Internet. Die Testversion erfordert kein Abo.",
         "From version 15, every app feature requires a confirmed account, including PDF creation. Confirm your email address and sign in. The app checks your session online at startup. The test build requires no subscription."),
        ("Wie genau trifft die App meine Schrift?", "How close is it to my handwriting?",
         "Die App verwendet die Buchstaben aus deiner Schriftprobe. Fehlende Formen kann sie teilweise annähern. Ergänze die Probe, wenn ein Buchstabe anders aussieht als gewohnt. Verwende keine Unterschriften.",
         "The app uses letters from your sample. It can approximate some missing shapes. Add another sample if a letter looks off. Please leave signatures out."),
        ("Kann ich auch Fotos verwenden?", "Can I use photos too?",
         "Für die Textumwandlung brauchst du eine PDF mit markierbarem Text. Im Aufgabenmodus kannst du bis zu sechs Fotos oder Screenshots auswählen. Prüfe die erkannten Angaben und Rechenwege.",
         "Text conversion requires a PDF with selectable text. For exercises, you can select up to six photos or screenshots. Check the recognised text and the calculations."),
        ("Welche Daten gehen an die Cloud?", "What goes to the cloud?",
         "Supabase prüft deine Anmeldung. Die App speichert Dokumente und Schriftprofile auf deinem Gerät. Wenn du Luna nutzt, können nach deiner Freigabe Aufgabentexte, Seitenbilder oder Schriftausschnitte über Supabase an OpenAI gehen.",
         "Supabase checks your sign-in. The app stores documents and handwriting profiles on your device. If you use Luna, it can send exercise text, page images or handwriting samples to OpenAI through Supabase with your approval."),
        ("Was passiert beim Löschen des Kontos?", "What happens when I delete my account?",
         "Nach der Kontolöschung brauchst du für den Zugang zur App wieder ein bestätigtes Konto. Dokumente und Schriftprofile bleiben auf dem Gerät. Sichere wichtige Dateien und entferne bei Bedarf lokale Daten vor der Kontolöschung. Exportierte Kopien verwaltest du getrennt.",
         "After deleting your account, you need a confirmed account to use the app again. Documents and handwriting profiles stay on the device. Back up important files and remove any unwanted local data before deleting the account. Manage exported copies separately.")
    ]
    questions = "".join(f'<details><summary>{t(a,b)}</summary><p>{t(c,d)}</p></details>' for a,b,c,d in faq)
    return f"""<!doctype html>
<html lang="{lang}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<link rel="icon" href="icon.svg">
<meta name="robots" content="noindex,nofollow">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'self'; img-src 'self'; font-src 'self'; script-src 'self'; base-uri 'none'; form-action 'none'">
<meta name="description" content="{escape(title)}. {t('Teste die Beispielschrift und vergleiche echte PDFs aus der Android-App.', 'Try the sample handwriting and compare real PDFs from the Android app.')}">
<link rel="alternate" hreflang="{t('en','de')}" href="{t('en.html','index.html')}">
<link rel="stylesheet" href="style.css">
<script src="site.js" defer></script>
<title>Handwriting · {title}</title>
</head>
<body>
<a class="skip" href="#main">{t("Zum Inhalt","Skip to content")}</a>
<header class="wrap">
  <a class="brand" href="#main"><img src="icon.svg" width="42" height="42" alt="">Handwriting</a>
  <nav id="nav" aria-label="{t('Hauptmenü','Main menu')}">
    <a href="#how">{t('So funktioniert’s','How it works')}</a>
    <a href="#sample">{t('Beispiel','Example')}</a>
    <a class="mobile-app" href="#app">{t('App ansehen','View app')}</a>
    <a href="#faq">FAQ</a>
  </nav>
  <div class="tools">
    <div class="langs">{icon('globe')}<a lang="de" href="index.html"{t(' aria-current="page"','')}>DE</a><span></span><a lang="en" href="en.html"{t('',' aria-current="page"')}>EN</a></div>
    <a class="button app-link" href="#app">{icon('phone')}{t('App ansehen','View app')}</a>
    <button class="menu" aria-label="{t('Menü','Menu')}" aria-controls="nav" aria-expanded="false">{icon('menu')}{icon('x')}</button>
  </div>
</header>
<main id="main">
  <section class="hero wrap">
    <div class="intro">
      <h1>{t('Deine PDF.','Your PDF.')}<br><em>{t('Deine Schrift.','Your writing.')}
        <svg aria-hidden="true" viewBox="0 0 440 34"><path fill="currentColor" d="M4 24C75 7 283-2 415 13q13 2 17 7c-65-6-133-8-167-6C179 14 95 20 9 30q-10 0-5-6Z"/><path d="M86 29C200 15 331 13 439 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round"/></svg>
      </em></h1>
      <p class="lead">{t('Verwandle getippte PDFs in deine eigene Handschrift. Dafür nutzt die Android-App die Buchstaben aus deiner Schriftprobe.', 'Turn typed PDFs into your own handwriting. The Android app uses the letters from your writing sample to recreate the text.')}</p>
      <div class="actions">
        <button class="button primary js-only" id="try">{icon('pen')}{t('Webdemo öffnen','Try the web demo')}</button>
        <a class="button outline" href="#sample">{icon('file')}{t('Beispiel ansehen','See example')}</a>
      </div>
      <ul class="benefits">
        <li>{icon('user')}{t('Anmeldung erforderlich','Sign-in required')}</li>
        <li>{icon('wifi')}{t('Online beim Start','Online at startup')}</li>
        <li>{icon('shield')}{t('PDFs lokal','PDFs on device')}</li>
      </ul>
    </div>
    <div class="scene">
      <div class="desk">
        <div class="paper">
          <img class="clip" src="clip.svg" alt="">
          <div class="note">
            <strong>{t("Der Wasserkreislauf","The water cycle")}</strong>
            <p>{t("Die Sonne erwärmt das Wasser.<br>Es verdunstet und steigt auf.<br>Oben bilden sich Wolken.", "The sun warms the water.<br>It evaporates and rises.<br>Clouds form in the sky.")}</p>
            <img class="drawing" src="cycle.svg" alt="{t('Skizze mit Sonne, Wolken und Regen über den Bergen', 'Sketch of sun, clouds and rain over the mountains')}">
          </div>
        </div>
        <img class="pen" src="pen.svg" alt="">
        <svg class="spark" viewBox="0 0 60 60" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="4.3" stroke-linecap="round">
          <path d="M8 28Q10 19 9 6m14 29Q35 19 42 13M34 49q11-5 21-4"/>
        </svg>
        <svg class="loop" viewBox="0 0 135 106" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
          <path d="M6 4C-8 51 24 78 54 62c24-13 12-37-4-25-24 19 14 62 77 48m-15-12 18 11-14 16"/>
        </svg>
      </div>
      <div class="switch js-only" role="group" aria-label="{t('Beispieldarstellung','Sample style')}">
        <button aria-pressed="false" data-style="typed">{icon('type')}{t('Getippt','Typed')}</button>
        <button aria-pressed="true" data-style="ink">{icon('hand')}{t('Handschrift','Handwritten')}</button>
      </div>
    </div>
  </section>
  <section class="how" id="how">
    <div class="wrap">
      <h2>{t("So funktioniert’s","How it works")}</h2>
      <ol>{steps}</ol>
    </div>
  </section>
  <section class="sample wrap" id="sample">
    <div>
      <h2>{t("Vom Text zur Handschrift","From type to handwriting")}</h2>
      <p>{t("Dieses Arbeitsblatt zum Wasserkreislauf stammt aus der Android-App. Die App hat den Text mit einem Testprofil neu geschrieben und die Anordnung beibehalten.", "This German worksheet on the water cycle comes from the Android app. It uses a sample handwriting profile and keeps the original layout.")}</p>
      <p class="js-only">{t("Verschiebe die Trennlinie, um die erste Seite zu vergleichen.", "Drag the divider to compare the first page.")}</p>
      <div class="actions">
        <a class="button outline" href="{ORIGINAL}">{icon('file')}{t("Original-PDF","Original PDF")}</a>
        <a class="button primary" href="{OUTPUT}">{icon('hand')}{t("Ergebnis-PDF","Output PDF")}</a>
      </div>
      <small>{t("Früheres Beispiel · Android 1.0.2 (13) · Zwei Seiten", "Earlier example · Android 1.0.2 (13) · Two pages")}</small>
    </div>
    <div class="comparison">
      <img width="960" height="1220" loading="lazy" src="original.png" alt="{t('Getippte Version des Arbeitsblatts', 'Typed version of the worksheet')}">
      <img width="960" height="1220" loading="lazy" src="output.png" alt="{t('Arbeitsblatt in digital erzeugter Handschrift', 'Worksheet in digitally generated handwriting')}">
      <span class="divider js-only">{icon('compare')}</span>
      <input class="js-only" type="range" min="0" max="100" value="50" aria-label="{t('Anteil des getippten Originals','Portion of typed original')}">
    </div>
  </section>
  <section id="app" class="gallery">
    <div class="wrap">
      <h2>{t('Ein Blick in die App','Inside the app')}</h2>
      <p>{t('Die lokale Testversion läuft ab Android 8. Für iPhone und iPad ist Handwriting in Arbeit.', 'The local test build runs on Android 8 and later. Handwriting for iPhone and iPad is in development.')}</p>
      <div class="screens">{gallery}</div>
      <small>{t('Die Aufnahmen zeigen die frühere Android-Vorschau 1.0.0 (8) mit Beispieldaten. Ab Version 15 ist die Anmeldung mit einem bestätigten Konto erforderlich.', 'These screenshots show the earlier Android preview 1.0.0 (8) with sample data. From version 15 you must sign in with a confirmed account.')}</small>
    </div>
  </section>
  <section class="wrap questions" id="faq">
    <div><h2>{t('Häufige Fragen','Common questions')}</h2>
    <p>{t('Mehr dazu in der','See the')} <a href="../../release/privacy/site/{lang}/support.html">{t('Hilfe','help guide')}</a>.</p></div>
    <div>{questions}</div>
  </section>
</main>
<footer><div class="wrap">
  <h2>{t('Hilfe und Datenschutz','Support and privacy')}</h2>
  <div class="links">{doc_links}</div>
  <small>{t('Lokale Vorschau · Alle Rechtstexte sind Entwürfe. Der öffentliche Supportkontakt steht noch aus.', 'Local preview · All legal documents are drafts. A public support contact is still pending.')}</small>
</div></footer>
<dialog id="demo" aria-labelledby="demo-heading">
  <button class="close" aria-label="{t('Schließen','Close')}">{icon('x')}</button>
  <h2 id="demo-heading">{t('Schreib etwas','Write something')}</h2>
  <p>{t('Diese separate Webdemo zeigt deinen Text in einer Beispielschrift und speichert ihn als PNG. Für eigene Handschrift und PDF-Erstellung meldest du dich in der App an.', 'This separate web demo displays your text in sample handwriting and saves it as a PNG. Sign in to the app to use your own handwriting and create PDFs.')}</p>
  <label for="draft">{t('Dein Text','Your text')}</label>
  <textarea id="draft" maxlength="160" rows="2" autofocus autocomplete="off" spellcheck="false">{t('Jede gute Idee beginnt auf einem leeren Blatt.', 'Every good idea starts with a blank page.')}</textarea>
  <div class="options">
    <fieldset><legend>{t('Tinte','Ink')}</legend>
      <label><input type="radio" name="ink" value="#193c98" checked><span>{t('Blau','Blue')}</span></label>
      <label><input type="radio" name="ink" value="#212632"><span>{t('Schwarz','Black')}</span></label>
      <label><input type="radio" name="ink" value="#a12748"><span>{t('Rot','Red')}</span></label>
    </fieldset>
    <label>{t('Papier','Paper')}
      <select id="sheet">
        <option value="lined">{t("Liniert","Lined")}</option>
        <option value="grid">{t("Kariert","Grid")}</option>
        <option value="plain">{t("Blanko","Plain")}</option>
      </select>
    </label>
  </div>
  <canvas width="1120" height="440" role="img" aria-label="{t('Dein Text in der Beispielschrift Caveat','Your text in the sample font Caveat')}"></canvas>
  <div class="actions">
    <button class="button primary" id="save">{icon('save')}{t("Bild speichern","Save image")}</button>
    <button id="reset">{t("Zurücksetzen","Reset")}</button>
  </div>
</dialog>
<dialog id="viewer" aria-labelledby="caption">
  <button class="close" aria-label="{t('Schließen','Close')}">{icon('x')}</button>
  <h2 id="caption"></h2>
  <div class="zoom"></div>
</dialog>
</body></html>
"""


if __name__ == "__main__":
    cli = argparse.ArgumentParser()
    cli.add_argument("--check", action="store_true")
    args = cli.parse_args()
    for lang, name in (("de","index.html"), ("en","en.html")):
        dest = BASE / name
        html = build(lang)
        if args.check:
            assert html == dest.read_text("utf8"), name
        else:
            dest.write_text(html, "utf8")
