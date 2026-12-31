"""Generate the two static, offline pages using approved repository-relative assets only."""
from html import escape
from pathlib import Path
import argparse

BASE = Path(__file__).resolve().parent
SAMPLE = "../../comparisons/v5/Aufgaben-Fotos"
SCREEN = "../../screenshots/FULL_APP_AUDIT/"

def build(lang):
    def t(de, en):
        return de if lang == "de" else en

    title = t("Deine PDF in deiner Handschrift", "Your PDF in your handwriting")
    home_image = lang.upper()+"-10-start"
    home_alt = t("Android-Startseite mit Schriftvorschau und PDF-Auswahl", "Android home screen with profile preview and PDF selection")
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
        ("Schrift einrichten", "Set up your handwriting",
         "Fülle die Vorlage auf Papier oder in deiner Notiz-App aus. Importiere sie wieder als PDF und prüfe die erkannten Zeichen.",
         "Fill in the template on paper or in your notes app. Import it as a PDF and check the letters the app recognised."),
        ("PDF auswählen", "Choose a PDF",
         "Öffne eine getippte PDF mit auswählbarem Text. Dein gespeichertes Schriftprofil kannst du für weitere Dokumente verwenden.",
         "Open a typed PDF with selectable text. Reuse your saved handwriting profile on the next document."),
        ("Blatt speichern", "Save your sheet",
         "Prüfe die Vorschau. Wähle Papier und Tintenfarbe, bevor du das fertige PDF speicherst oder teilst.",
         "Check the preview. Choose your paper and ink colour before saving or sharing the finished PDF.")
    ]
    cards = "".join(f'<li><span>0{i}</span><h3>{t(a,b)}</h3><p>{t(c,d)}</p></li>'
                    for i,(a,b,c,d) in enumerate(items,1))
    screens = [
        ("21-example","Beispiel im Vergleich","Before and after"),
        ("40-preview","PDF-Vorschau","PDF preview"),
        ("20-library","Gespeicherte Dokumente","Saved documents"),
        ("30-solver","Aufgabenblatt auswählen","Select a worksheet")
    ]
    gallery = ""
    for file, de, en in screens:
        src = SCREEN + lang.upper() + "-" + file + ".png"
        label = t(de, en)
        gallery += f'<figure><a href="{src}"><img width="1080" height="2400" loading="lazy" src="{src}" alt="{label} · {lang.upper()}"></a><figcaption>{label} <small>{lang.upper()}</small></figcaption></figure>'
    faq = [
        ("Brauche ich ein Konto?", "Do I need an account?",
         "Du kannst dein Schriftprofil lokal einrichten, getippte PDFs umwandeln und unterstützte einfache Aufgaben ohne Online-Konto rechnen.",
         "You can set up your handwriting locally, convert typed PDFs and solve supported basic exercises without an online account."),
        ("Kann ich eigene Notizen verwenden?", "Can I use notes I already have?",
         "Ja. Importiere eine gut lesbare Seite als PDF und prüfe die Zuordnungen. Ergänze fehlende Zeichen mit einer weiteren Probe. Angenäherte Formen können von deiner Schrift abweichen.",
         "Yes. Import a clear page as a PDF and check the suggested labels. Add another sample for missing letters. Approximate shapes may differ from your handwriting."),
        ("Was mache ich mit einem Foto?", "What can I do with a photo?",
         "Im Aufgabenmodus kannst du bis zu sechs Fotos oder Screenshots auswählen. Prüfe Ausschnitt und Reihenfolge der Seiten. Kontrolliere besonders Vorzeichen und Einheiten.",
         "In worksheet mode you can select up to six photos or screenshots. Check the crop and page order. Pay extra attention to signs and units."),
        ("Welche Daten gehen an die Cloud?", "What goes to the cloud?",
         "Die PDF-Umwandlung mit deinem Profil läuft lokal. Für Luna brauchst du ein bestätigtes Konto. Erst nach deiner Freigabe gehen Aufgabentext, ausgewählte Seitenbilder oder Schriftausschnitte über Supabase an OpenAI. Die Online-Funktionen dieser Vorschau sind noch in Prüfung. Prüfe KI-Antworten und melde Fehler direkt in der App.",
         "PDF conversion with your profile runs locally. Luna requires a confirmed account. Only after your approval does the app send exercise text, selected page images or handwriting samples to OpenAI through Supabase. Online features in this preview are still being tested. Check AI answers and report issues in the app."),
        ("Gibt es ein Abo?", "Is there a subscription?",
         "In dieser Vorschau kannst du kein Abo abschließen. Für die lokalen Funktionen brauchst du weder ein Konto noch ein Abo.",
         "Subscriptions are unavailable in this preview. Local features work without an account or a subscription."),
        ("Was passiert beim Löschen des Kontos?", "What happens when I delete my account?",
         "Lokal gespeicherte Dokumente und Schriftprofile bleiben auf deinem Gerät. Entferne sie bei Bedarf getrennt. Auch bereits exportierte Kopien verwaltest du selbst.",
         "Your local documents and handwriting profiles stay on your device. Remove them separately if needed. You also manage copies you have already exported.")
    ]
    questions = "".join(f'<details><summary>{t(a,b)}</summary><p>{t(c,d)}</p></details>' for a,b,c,d in faq)
    return f"""<!doctype html>
<html lang="{lang}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<link rel="icon" href="icon.svg">
<meta name="robots" content="noindex,nofollow">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'self'; img-src 'self'; base-uri 'none'; form-action 'none'">
<meta name="description" content="{escape(title)}">
<link rel="alternate" hreflang="{t('en','de')}" href="{t('en.html','index.html')}">
<link rel="stylesheet" href="style.css">
<title>HANDWRITING · {title}</title>
</head>
<body>
<a class="skip" href="#main">{t("Zum Inhalt","Skip to content")}</a>
<header class="wrap">
  <a class="brand" href="#main"><span class="mark" aria-hidden="true"><img src="icon.svg" width="39" height="39" alt=""></span>Handwriting</a>
  <nav aria-label="{t('Navigation','Navigation')}">
    <a href="#how">{t('So geht’s','How it works')}</a>
    <a href="#app">{t('Einblicke','Screens')}</a>
    <a href="#faq">{t('Fragen','FAQ')}</a>
  </nav>
  <div class="langs"><a lang="de" href="index.html" {t('aria-current="page"','')}>DE</a><a lang="en" href="en.html" {t('','aria-current="page"')}>EN</a></div>
</header>
<main id="main">
  <section class="hero wrap">
    <div>
      <p class="eyebrow"><i></i>{t('Vorschau für Android','Android preview')} · 1.0.0 (8)</p>
      <h1>{t('Deine PDF.','Your PDF.')}<br><em>{t('Deine Schrift.','Your writing.')}</em></h1>
      <p class="lead">{t('Verwandle eine getippte PDF in ein Lernblatt mit deiner Handschrift. Direkt auf deinem Gerät, auch ohne Konto.', 'Turn a typed PDF into a study sheet in your handwriting. Right on your device, even without an account.')}</p>
      <div class="links"><a class="button" href="#sample">{t('Beispiel ansehen','See an example')} <span aria-hidden="true">↓</span></a>
      <a class="textlink" href="#how">{t('So geht’s','How it works')}</a></div>
    </div>
    <div class="stage">
      <div class="phone"><img src="{SCREEN}{home_image}.png" width="1080" height="2400" alt="{home_alt}"></div>
      <a class="note" href="{SCREEN}{lang.upper()}-21-example.png"><img src="{SCREEN}{lang.upper()}-21-example.png" width="1080" height="2400" alt="{t('Getippte Zeilen und Beispielschrift vergleichen','Compare the typed lines and sample handwriting')}"></a>
    </div>
  </section>
  <section class="steps wrap" id="how">
    <h2>{t('Vom Muster zum Lernblatt','From sample to study sheet')}</h2>
    <ol>{cards}</ol>
  </section>
  <section class="sample" id="sample">
    <div class="wrap split">
      <div>
        <p class="eyebrow">{t('Beispiel · Lokales Rechnen','Example · Offline maths')}</p>
        <h2>{t('Zwei Aufgaben.<br>Ein Lösungsblatt.','Two exercises.<br>One solution sheet.')}</h2>
        <p>{t('Die Android-App hat zwei einfache Aufgaben aus Testbildern gelesen und mit einem synthetischen Schriftprofil ausgegeben. Vergleiche die Rechnungen mit der gespeicherten Seite.', 'The Android app read two basic exercises from test images and used a synthetic handwriting profile to create this German sample. Compare the calculations with the saved page.')}</p>
        <div class="sums"><span>25 + 12 = 37</span><span>48 − 17 = 31</span></div>
        <a class="button" href="{SAMPLE}.pdf">{t('Original-PDF öffnen','Open the original PDF')} <span aria-hidden="true">↗</span></a>
      </div>
      <figure><a href="{SAMPLE}.png"><img src="{SAMPLE}.png" alt="{t('Deutsches Lösungsblatt mit den Ergebnissen 37 und 31','German solution sheet showing answers 37 and 31')}" width="595" height="842"></a>
      <figcaption>{t('Ausgabe der Android-App · Ausschnitt · DE','Android output · Detail · DE')}</figcaption></figure>
    </div>
  </section>
  <section id="app" class="gallery wrap">
    <h2>{t('Ein Blick in die App','Inside the app')}</h2>
    <p>{t('Vom Übungsblatt fürs Studium bis zu den Notizen für eine Fortbildung. Tippe auf eine Aufnahme, um sie in voller Größe zu öffnen.', 'From a study sheet for class to notes for a training course. Select any screenshot to view it at full size.')}</p>
    <div class="screens">{gallery}</div>
  </section>
  <section class="wrap questions" id="faq">
    <div><h2>{t('Häufige Fragen','Common questions')}</h2>
    <p>{t('Weitere Hinweise findest du in der','Read more in the')} <a class="textlink" href="../../release/privacy/site/{lang}/support.html">{t('Hilfe','help guide')}</a>.</p></div>
    <div>{questions}</div>
  </section>
</main>
<footer><div class="wrap">
  <h2>{t('Hilfe und Datenschutz','Support and privacy')}</h2>
  <p>{t('Lokale Vorschau. Die folgenden Dokumente sind Entwürfe. Der öffentliche Supportkontakt steht noch aus.', 'Local preview. These documents are drafts. A public support contact is still pending.')}</p>
  <div class="links">{doc_links}</div>
</div></footer>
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
