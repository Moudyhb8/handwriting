# Android-Vorschau 1.0.0 (8) · Testbericht

30. Dezember 2026 · [Installieren](INSTALLATION.md) · [118 Aufnahmen](Galerie/index.html) · [Schrittweise Bewertung](Pruefung/ux.csv) · [Änderungen](VERSION.md) · [Grenzen](EINSCHRAENKUNGEN.md) · [Pilot vorbereiten](Pilot/START.md)

**Die interne APK lässt sich installieren. Die Play-Freigabe steht aus.** Alle Versuche erfolgten lokal mit getrennten Testdaten. Die Beispielformulare bilden ein absichtlich kleines synthetisches Profil. Die persönliche Handschrift des Projektinhabers ist im Beispielordner nicht enthalten.

## Paket und Geräte

| Artefakt | Byte | SHA-256 |
|---|---:|---|
| [APK mit Testsignatur](HANDWRITING-Preview.apk) | 51.302.038 | `7f82cf514b7dbf5f9751b6f5b34a7cb18aaf661d1c307335a5db58706ff1a4fa` |
| [Unsigniertes AAB](HANDWRITING-Preview.aab) | 30.805.022 | `6e63f95621837443f2c10ef6377adecb5d448eea60be2d1d8ecdc5da7b2fe1fa` |

Die [Paketprüfung](Pruefung/cloud-preview.txt) umfasst bundletool, APK-Signatur, Abgleich von DEX, nativem Inhalt und R8-Zuordnung, Ziel-API 36 und statische 16-KiB-Ausrichtung. Der lokale Entwicklerordner enthält die separate R8-Zuordnung. Das ZIP enthält eine eigene [Prüfsummenliste](SHA256SUMS.txt) für seinen Inhalt. Beide APK-Installationen wurden auf API 37 mit 4-KiB-Speicherseiten geprüft.

- [HWPreview08](Pruefung/fresh.txt) war bei der Installation leer. Der Erststart im Flugmodus, die Schrifteinrichtung und das Speichern gelangen. Auch nach dem Neustart des Emulators standen das Profil und die zuletzt bearbeiteten Dokumente bereit.
- [Handwriting01](Pruefung/updated.txt) erhielt im isolierten Testprofil Updates von Version 7 zur ersten und dann zur endgültigen Version 8. Das Profil und der Wasserkreislauf blieben abrufbar. Die Testsignatur blieb gleich. Kein persönliches Gerät wurde verändert.

## Mit der finalen Vorschau erzeugte Dateien

1. [Originalformat](Beispiele/Wasserkreislauf.pdf) · Eine geteilte PDF wartete auf die Einrichtung. Nach dem Ergänzen von einem auf acht Buchstaben öffnete sich die Vorschau. Die zwei Seiten behalten Hoch- und Querformat. Bei fehlendem Leserecht erschien eine erneute Auswahl.
2. [Englische Bedienung](Beispiele/Wasser-EN.pdf) · Nach dem Wechsel auf kariertes Papier blockierte eine Platzwarnung den Export. Neues Papier und blaue Tinte ergaben eine Seite in der ursprünglichen deutschen Sprache. Die Spalten wurden dabei zu einer Textfolge.
3. [Rechenblatt](Beispiele/hausaufgaben_loesung.pdf) · 23 + 14 = 37 und 12 × 8 = 96 wurden offline gelöst. Derselbe Recheninhalt ergab per Bildimport beide richtigen Antworten. Die drei exportierten PDFs wurden mit PyMuPDF gerendert und angesehen.
4. Eine fehlende virtuelle Kamera ließ die Android-Kamera abstürzen. Nach dem Neustart mit einem virtuellen Sensor funktionierten Aufnahme, Bestätigung und Rückkehr. Beim praktisch leeren Bild warnte die App vor schwachen Konturen und ließ die Aufgabe offen.

## Weitere Prüfungen am Quellstand

- [280 Debug-JVM-Tests](Pruefung/debug-tests.txt) und [271 Release-JVM-Tests](Pruefung/release-tests.txt) bestanden. Die [Android-Instrumentierung](Pruefung/android-final.txt) bestand alle 50 Fälle nach drei Zeitüberschreitungen unter Last. Die Instrumentierung nutzt das Testpaket. Die Bedienproben oben liefen in der optimierten APK.
- Die Android-Prüfung mit 100 PDF-Dateien bestand. Lokale Backend-Tests prüften unter anderem Eingabegrenzen, Abrechnung und simulierte Antworten. Kein neuer Modellaufruf. Kein Kauf und keine Serveränderung.
- [Lint](Pruefung/v10-lint.tsv) meldete null Fehler und 52 verbleibende Warnungen, zuvor 59. Die drei Hinweise aus einer Bibliothek betreffen Klassen, die in dieser R8-Ausgabe entfernt wurden. Zwei Warnungen betreffen eine Speicherplatz-Vorprüfung.
- [Acht Paketkontrollen](Pruefung/check_apk-privacy.txt) und die [begrenzte Mustersuche](Pruefung/audit-privacy.txt) bestanden. Das Manifest enthält Internet, Netzwerkstatus und eine interne Empfängerberechtigung. Der erwartete Supabase-Ursprung ist konfiguriert. Das ist keine Abnahme der produktiven Verarbeitung.
- Die [Galerie](Galerie/index.html) umfasst 90 Bilder der finalen APK, 26 der Fassung davor mit demselben Versionscode und zwei Vergleiche aus Version 7. Die [Browserprüfung](Pruefung/gallery-check.txt) umfasst beide Galerien. Die [Messwerte](Pruefung/screens.csv) sind Momentaufnahmen. Kleine sichtbare Ränder können beim Scrollen entstehen. Die TalkBack-Prüfung erfasst sichtbaren Fokus, keine Sprachausgabe.

Die produktiven Serverfunktionen stehen noch auf Version 1. Die fünf ausstehenden Migrationen wurden nicht angewendet. Eine Freigabe erfordert unter anderem Betriebs-, Datenschutz-, Play- und Hardwareabnahme.
