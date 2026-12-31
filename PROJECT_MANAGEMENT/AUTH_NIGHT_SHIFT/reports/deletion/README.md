# Externer Weg zur Kontolöschung

[Deutsch](site/index.html) · [English](site/en.html) · [Browserprüfung](../../test-results/mail-browser.txt)

**Entwurf, kein öffentlicher Löschweg.** Die Seiten sind ohne App, Konto und JavaScript aufrufbar. In der Vorschau gibt es keinen Versand. Nach Ergänzung der freigegebenen öffentlichen Daten bieten die Seiten die sichtbare Supportadresse, einen vorformulierten E-Mail-Entwurf und den Text zum Abschreiben. Erst der Nutzer sendet ihn. Das ist eine Anfrage. Die E-Mail allein autorisiert noch keine Löschung.

## Voraussetzungen für Google Play

Bei Konten, die sich in der App erstellen lassen, verlangt [Google Play](https://support.google.com/googleplay/android-developer/answer/13327111?hl=de) einen leicht auffindbaren Weg in der App und eine funktionierende Webressource, über die auch nach Deinstallation die Löschung von Konto und Daten beantragt werden kann. Eine Kontaktadresse ist eine zulässige Variante. Den App- oder Entwicklernamen gemäß Store nennen. Weitere Schritte, Löschumfang, Gründe und Fristen für verbleibende Daten klar erklären. [Nutzerdatenrichtlinie](https://support.google.com/googleplay/android-developer/answer/10144311?hl=de) und Datenschutzhinweise mit dem tatsächlichen Betrieb abgleichen. Eine bloße Deaktivierung erfüllt die Kontolöschung nicht.

## Vorbereiten und prüfen

1. Einen überwachten Kontakt für Löschanfragen, zuständige Personen und einen Ersatzweg bei verlorenem Postfach benennen. Anbieterfristen für Supportfälle, Backups, Versand, Logs und ggf. Zahlungen sowie Bearbeitungsdauer festlegen und prüfen lassen. Den App-Pfad und die tatsächlich entfernten Daten mit dem endgültigen Build und den aktiven Migrationen abgleichen.
2. Eine lokale JSON-Datei **nur mit den freigegebenen öffentlichen Angaben** bereitstellen. `contact` ist die erreichbare E-Mail-Adresse, `privacy_de` und `privacy_en` sind die endgültigen HTTPS-Links, `retention_de` und `retention_en` sind ganze Absätze zu Ablauf, Gründen und Fristen. Kein Geheimnis und kein Nutzerkonto gehören hinein.
3. Im Verzeichnis dieser Datei `python -B build.py --approved-config PFAD_ZUR_DATEI` ausführen. Das schreibt nur `staging/index.html` und `staging/en.html`. Stehen Platzhalter oder falsche Fristen darin, den Text korrigieren und neu bauen. Die technische Plausibilitätsprüfung ersetzt keine inhaltliche Freigabe. Mit `--check` auf Übereinstimmung prüfen. Die Dateien in `site` sind nur die lokale inaktive Vorschau.
4. Vor Freigabe an eigenen Testpostfächern mit ausdrücklicher Versanderlaubnis den vollständigen Prozess erproben, einschließlich falschem Absender und Abbruch. Erst nach Freigabe die beiden geprüften Staging-Seiten zusammen auf dem freigegebenen HTTPS-Host veröffentlichen. Ohne eingeloggten Browser, ohne App, mit Tastatur und in beiden Sprachen prüfen. Den endgültigen HTTPS-Link in [Play Console](https://play.google.com/console/) → App → Richtlinien und Programme → App-Inhalte → Datensicherheit → Datenlöschung eintragen. Angaben und Store-Namen vor Abgabe erneut abgleichen.

## Betreuung des Postfachs

- Eingang mit neutraler Auskunft bestätigen. Auch bei unbekannter Adresse keine Kontoexistenz preisgeben. Nur Vorgangsnummer, notwendige Bearbeitungsdaten und Status nach der bestätigten Frist aufbewahren. Keine Dokumente, Passwörter, OAuth- oder Bestätigungslinks anfordern.
- Den Besitz des betroffenen Kontos über einen separaten verifizierten Kanal prüfen. Eine frei eintragbare Absenderadresse allein ist kein Nachweis. Ohne Zugang zum Postfach die vereinbarte manuelle Prüfung anbieten. Bei ungeklärtem Besitz keine Kontodaten offenlegen und nichts löschen.
- Auswirkungen erklären und die ausdrückliche Löschentscheidung bestätigen lassen. Etwaige Play-Abos und die [Kündigung über Play](https://play.google.com/store/account/subscriptions) getrennt behandeln. Lokale Schriftprofile, Dokumente, Exporte und Kopien bei Dritten sind nicht Teil der Serverlöschung.
- Nur autorisierte Bearbeitende dürfen den verifizierten Kontobezug im abgesicherten Backend prüfen, Sitzungen widerrufen, den vorgesehenen Löschablauf ausführen und Kaskaden sowie weitere Auftragsverarbeiter prüfen. Fehler zur Nachverfolgung geben. Den Abschluss und ggf. verbleibende Daten samt Zweck und Fristen erst nach erfolgreicher Prüfung bestätigen.

## Lokale Prüfung

`python -B build.py` erzeugt die inaktive Fassung. `python -B check.py` prüft beide Sprachseiten in Edge mit Playwright offline bei 320, 390, 768 und 1280 Pixeln. Eine nicht zustellbare synthetische Adresse wird ausschließlich im Arbeitsspeicher für den Aufbau des Mail-Links verwendet. Das Skript startet keinen Mailclient. Öffentliche Erreichbarkeit, tatsächliche Zustellung und die Durchführung des manuellen Supportprozesses sind offen.
