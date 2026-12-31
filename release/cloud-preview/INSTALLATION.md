# Handwriting auf einem Testgerät installieren

**Interne Vorschau 1.0.0 (8) vom 30.12.2026** · [Testbericht](TESTBERICHT.md) · [Galerie](Galerie/index.html) · [Änderungen](VERSION.md) · [Grenzen](EINSCHRAENKUNGEN.md)

## Vorbereiten

1. Verwende ein separates Android-Testgerät ab Android 8 oder einen frischen Emulator. Die Paketkennung lautet `com.handscript.app`. Ist sie schon installiert, wähle für den Versuch ein anderes Gerät. Die Testsignatur kann von früheren Fassungen abweichen. Lösche keine bestehende Installation und keine App-Daten.
2. Schalte den Flugmodus ein und WLAN aus. Diese Vorschau enthält eine Verbindung zum tatsächlichen Backend. Bitte ausschließlich die lokalen Funktionen mit den mitgelieferten Beispielen verwenden. Kein Konto, Kauf oder Versand erforderlich.
3. Vergleiche den SHA-256-Wert von [HANDWRITING-Preview.apk](HANDWRITING-Preview.apk) mit [SHA256SUMS.txt](SHA256SUMS.txt). In PowerShell im entpackten Verzeichnis genügt `Get-FileHash .\HANDWRITING-Preview.apk`. Kopiere die APK und den Ordner [Eingaben](Beispiele/Eingaben/) auf das Testgerät.
4. Öffne die APK in der Dateien-App. Erlaube bei Bedarf einmalig die Installation durch diese App, bestätige die Installation und entziehe die Berechtigung danach wieder. Alternativ auf einem einzigen angeschlossenen, leeren Testgerät mit eingerichtetem ADB `adb install HANDWRITING-Preview.apk` verwenden. Das AAB dient der technischen Prüfung.

## In wenigen Minuten zum ersten Blatt

- Starte als Gast. Die Taste zur PDF-Erstellung führt zuerst zur Einrichtung. Wähle die Vorlage und importiere die ausgefüllte Testvorlage **B-Start.pdf**. Bestätige das eine Zeichen. Ergänze die Probe mit **C-Ergaenzen.pdf**. Prüfe alle sieben neuen Zeichen und bestätige. Diese Testschrift enthält absichtlich nur acht Buchstaben.
- Wähle **A-Wasser.pdf** als getippte PDF. Prüfe beide Seiten. Öffne „Stil ändern“, wähle bei Bedarf eine andere Farbe und speichere über „PDF speichern“. Eine Vergleichsdatei liegt [hier](Beispiele/Wasserkreislauf.pdf).
- Unter „Lokal rechnen“ die Datei **F-Rechnen.pdf** wählen. Prüfe 37 und 96 in der [Lösung](Beispiele/hausaufgaben_loesung.pdf). Kontrolliere bei Bildimporten auch die erkannten Rechenzeichen.
- Öffne ein gespeichertes Blatt erneut über die Dokumentübersicht. Android-Dateidialoge können eine andere Sprache als die App verwenden.

Die [Pilotunterlagen](Pilot/PILOT.md) sind für die spätere Testleitung vorgesehen. Verteile die Vorschau erst nach Freigabe und Klärung der Einwilligung.
