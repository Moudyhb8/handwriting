# Produkt-Audit · HANDWRITING

**Gerät und Daten.** Handwriting01, isolierter Zweitnutzer, Android-Debugvariante mit Auth, OCR und Luna. Die beiden Gastläufe verwenden synthetische PDF-Dateien. Die neue Serie dokumentiert eine unter Android gespeicherte Ergänzungsvorlage und ihre Verarbeitung im Flugmodus. [Screenshot-Galerie](../screenshots/index.html)

| Perspektive | Beobachtung | Umsetzung oder offene Prüfung |
|---|---|---|
| Erste Nutzung | Einstieg ohne Konto, danach Auswahl zwischen Vorlage und eigenen Notizen. Externes Ausfüllen wird vor dem Speichern erklärt. | Neue Aufnahme als Gast, Vorlagen Allgemein/Mathematik und Schrifteinrichtung in der Galerie. Echter Erstnutzertest offen. |
| Wiederkehrende Nutzung | Nach einem brauchbaren Buchstaben bietet die App „Schriftprobe ergänzen“ an. Vor der Änderung musste der Nutzer erneut die vollständige Vorlage ausfüllen. | Home.kt und CompactSheet.kt geben die wichtigsten 24 Lücken aus. Bestehende Zeichen bleiben erhalten. [Vorlage](../screenshots/24-Missing-letters-EN.png) · [Datenprüfung](../test-results/profile-merge.txt) |
| Wiederkehrende Nutzung | Eine vom Android-Drucksystem erzeugte getippte PDF wurde trotz lesbarem Text abgewiesen. | Die Quelle enthält auf beiden Seiten eine Schnittmaske mit den vollständigen Seitenmaßen. Der Parser behandelte sie wie eine echte Beschneidung. Nach der Korrektur wurden beide Seiten mit demselben Eingangsdokument umgewandelt und gespeichert. [Ausgabe](../test-results/Android-Druck-Ausgabe.pdf) · [Vorschau](../screenshots/27-Android-Print-EN.png) [Ursprünglicher Hinweis](../screenshots/18-PDF-Hinweis-DE.png) |
| Anmeldung | Zurück aus Registrierung oder Wiederherstellung verließ den gesamten Kontodialog. | Account.kt führt wieder zur Anmeldung. Zurück-Schaltfläche und Android-Zurück wurden geöffnet und geprüft. [Registrierung](../screenshots/08-Register-EN.png) |
| Zahlender Kunde | Auf dem geprüften Gastpfad fehlt ein nutzbarer Ablauf für Kauf, Wiederherstellung und Abonnementverwaltung. | Store-Testprodukte und serverseitige Berechtigung vor Verkauf abnehmen. Preise und abgeschlossene Käufe lassen sich aus diesen Bildern nicht ableiten. |

## Geprüfte Wege

- Begrüßung → Gast → Handschrift einrichten → Vorlage → Allgemein/Mathematik. Eigenes Profil und Datenschutzdialog geöffnet. Sprache von Englisch auf Deutsch umgestellt.
- Hell und dunkel, Hochformat, Tablet im Querformat sowie kleines Display mit 140 % Schrift. Auf dem kleinen Display liegen die weiteren Hauptaktionen unterhalb des ersten Bildschirms. TalkBack und Fokusreihenfolge sind offen.
- Synthetische vollständig ausgefüllte Vorlage → Erkennung → Vorschau eines zweiseitigen Biologieblatts → Stil ändern → zweite Seite → Android-Teilen-Menü. Der Audit öffnete die Auswahlliste zum Teilen.
- Ein „a“ aus einer externen Vorlage importiert und gespeichert. Aus der App eine einseitige Ergänzungsvorlage gespeichert, sieben der angebotenen Zeichen außerhalb der App eingetragen und wieder importiert. Die bestätigte Revision enthält acht echte Zeichen. Die alte Form ist vollständig erhalten.
- Mit der ergänzten Schrift das zweiseitige Biologieblatt über die Android-Dateiauswahl umgewandelt und gespeichert. Die Vorschau meldete 358 von 653 gesetzten Zeichen aus echten Proben. Beide Ausgabeseiten wurden mit PyMuPDF gerendert und betrachtet. Überschrift, zwei Textspalten auf Seite 1 und drei Beispielspalten auf Seite 2 sind sichtbar. [Export aus der App](../test-results/Profil-Ergaenzung-Ausgabe.pdf)

## Reichweite des Audits

Die Prüfbilder belegen die genannten Gastpfade. Weitere Arbeit umfasst reale Freihandnotizen und Kamerascans, Abbruch und Wiederanlauf, TalkBack, Prozessende, echte E-Mail-Zustellung, eingeloggte KI-Meldungen, Kontolöschung unter Testbedingungen und Billing. Die Qualität der persönlichen Handschrift muss mit freiwilligen Nutzern bewertet werden. [Testmatrix](../08_TEST_MATRIX.md) · [Externe Voraussetzungen](../10_EXTERNAL_REQUIREMENTS.md)

## Nachprüfung der Gastpfade für eigene Notizen

Die Galerie dokumentiert die Schritte ab Bild 28. Das Testprofil wurde um ein [Gleichheitszeichen](../test-results/math-profile.md) und später um [zwei korrigierte Wortformen](../test-results/ocr-review.md) ergänzt. Die App hat ein [Blatt mit drei vollständigen Zeilen](../test-results/Wortformen-Ausgabe.pdf) exportiert. Diese Prüfung nutzt synthetisch gesetzte Schrift. Sie belegt die Wiederverwendung des Profils. Eine Beurteilung der persönlichen Schriftähnlichkeit bleibt dem Pilot vorbehalten.

Auf demselben Emulator wurden außerdem die Hinweise zur [Profilabdeckung](../test-results/coverage.md), die [Schärfeprüfung](../test-results/sharpness.md), [Schatten](../test-results/scan-contrast.md), [gedrehte Karos](../test-results/deskew.md) und [Farbkontrast](../test-results/color.md) geprüft.

[Kontrollen für Perspektive](../test-results/perspective.md) sowie [kleine Schrift, beschädigte Ausschnitte und Einzelzeichen](../test-results/quality.md) ergänzen den Gastlauf.
