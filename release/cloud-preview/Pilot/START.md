# HANDWRITING · Pilot vorbereiten / Pilot preparation

**Interne Vorschau. Keine Freigabe für Verteilung, Einladungen oder echte Datenerhebung.** Kein RC1 freigegeben, kein RC2-Pilot durchgeführt. Dieses Paket enthält weder Zugangsdaten noch eine freigegebene Installationsdatei. Es gibt keine Befugnis für Käufe, kostenpflichtige Modellanfragen oder sonstige Online-Tests.

**Internal preview only. Distribution, invitations and real data collection have not been approved.** No approved RC1 or completed RC2 pilot. This folder contains no credentials or approved installer. Purchases, paid model calls and other online tests require separate approval.

[Deutsch](DE.md) · [English](EN.md) · [Formular / Form](formular.html) · [Testleitung / Facilitator](PILOT.md) · [Technik / Checks](PRUEFUNG.md)

## Vor einer echten Sitzung

1. Die Testleitung braucht eine geprüfte und gesondert freigegebene APK. Android-Versionscode und Prüfsumme abgleichen, ausschließliche Verwendung auf einem isolierten Testgerät sicherstellen. Keine privaten Bestandsdaten löschen.
2. Betreiber, Rückfragenkontakt, Alter und Teilnahmevoraussetzungen, Zweck, Empfänger, Speicherort, Zugriffsrechte, Löschdatum und Rückzug verbindlich klären. Hinweise zur Datenverarbeitung und erforderliche Zustimmung getrennt vom Feedback dokumentieren. Rücknahme über den Zufallscode ermöglichen.
3. Vor Freigabe ausschließlich synthetische Eingaben verwenden. Für einen späteren Pilot nur eigene, freiwillig bereitgestellte Handschrift ohne Namen oder Unterschrift lokal importieren. Keine persönlichen Dateien, Screenshots oder Kontaktdaten sammeln.
4. Schritt 6 bleibt aus. Ein möglicher späterer Cloud-Test braucht gesonderte Zustimmung, ein freigegebenes Konto und Backend, eine Kostenfreigabe und Information über den Versand via Supabase an OpenAI einschließlich Speicherung und Löschung. Ein Klick im Formular erteilt keine Freigabe und startet keine Übertragung.

[Textblatt DE](DE-Text.pdf) · [Neutrale Aufgaben DE](DE-Aufgaben.pdf) · [Leere CSV](feedback.csv)

## Before a real session

1. The facilitator must obtain a separately approved APK, confirm the Android version code and checksum and provide an isolated device. Preserve existing personal files.
2. Confirm the operator, support contact, age and participation conditions, purpose, recipients, storage location, access rights, deletion date and withdrawal procedure. Explain data handling and document any required consent separately from feedback. Allow withdrawal using the random code.
3. Use synthetic input only until approval. In a future voluntary session, import the participant’s own handwriting locally without names or signatures. Collect no personal documents, screenshots or account details.
4. Keep step 6 off. Any later cloud test requires separate consent, approved infrastructure, a test account, a spending limit and disclosure of transfers via Supabase to OpenAI, including retention and deletion. The form grants no approval and initiates no transfer.

[Typed sheet EN](EN-Text.pdf) · [Neutral worksheet EN](EN-Aufgaben.pdf) · [Blank CSV](feedback.csv)

## CSV und Auswertung / CSV and evaluation

Die HTML-Datei läuft lokal mit JavaScript. Pro Person und Build höchstens eine endgültige Zeile verwenden. Nur die identische Kopfzeile einmal in die gemeinsame CSV übernehmen. Freiwilligenantworten ausschließlich in einem geschützten Verzeichnis außerhalb des Projekts verwalten. Kein Export in einen synchronisierten Ordner. Fehlende Werte bleiben leer. Keine kleinen Gruppen veröffentlichen. Nach Abschluss ausschließlich Testdaten und -kopien entfernen. Die Testleitung prüft die getrennte Löschung heruntergeladener und online gespeicherter Daten.

Open the HTML file locally with JavaScript enabled. Use at most one final record per participant and build. Keep the matching header once when combining files. Store any approved future responses in a protected folder outside the project with sync disabled. Leave missing answers blank. Do not publish small groups. At the end, remove only test data and copies. Check downloads and any online data separately. Resetting the form clears the visible entries only.

[Lokale Auswertung / Local evaluation](evaluate.py) · [Automatische Prüfungen / Tests](test_evaluate.py) · [Browserprüfung / Browser checks](check_form.py)
