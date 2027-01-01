# HANDWRITING 17 für das lokale Prüflabor

Diese Fassung funktioniert mit dem eingerichteten Windows-Labor auf diesem Rechner. Die APK ist an den lokalen Testdienst gebunden. Auf einem eigenständigen Handy ohne diesen Dienst bleibt der Kontozugang gesperrt. Es gibt keine Freigabe für persönliche Daten oder eine Veröffentlichung.

Die [Galerie mit Beispiel-PDFs und App-Ansichten](../../PROJECT_MANAGEMENT/test-results/Flow17/index.html) funktioniert ohne Emulator. Die Beispiele enthalten ausschließlich synthetische Testdaten.

## In wenigen Schritten ausprobieren

1. Docker Desktop starten. Den Emulatorplatz 5592 frei lassen. In PowerShell im Ordner C:\handwriting den gewünschten Modus starten.

```powershell
.\release\flow-17\Start-Labor.ps1 -Modus Demo
```

2. Der Helfer startet die schreibgeschützte Kopie des vorhandenen Auth02-Emulators ohne Snapshot. Er kontrolliert Flugmodus, Zielpaket und Prüfsummen und baut das lokale Backend mit zwölf Migrationen, Mailpit und privatem Dateispeicher auf. Bei der Demo zunächst die automatischen Testschritte abwarten. Die Bedienung ist nach der Meldung **Auth02 ready** frei.
3. **Meine Dokumente → Lösungen → Lösung anpassen → b)**. Eine Frage eingeben, den Versand bestätigen und **Frage senden** wählen. Über **Weiter anpassen → Lösung ändern** den Dreisatz anfordern. **Übernehmen** schreibt eine neue Fassung. **Rückgängig** stellt den vorigen Inhalt als weitere Fassung wieder her. Bereits exportierte Kopien bleiben unabhängig.
4. Über **PDF speichern** die Systemauswahl öffnen. Der Export erfordert ausreichende Zeichenabdeckung. Die Demo importiert zuerst eine leere und dann eine künstlich ausgefüllte Vorlage. Sie bestätigt die zweite Vorlage über die Prüfoberfläche. Mit dem so angelegten Profil wurden eine [Lösung](../../PROJECT_MANAGEMENT/test-results/Flow17/phone-de-template.pdf) und die [reine Umwandlung des Blatts](../../PROJECT_MANAGEMENT/test-results/Flow17/phone-de-convert.pdf) exportiert. Die Qualität einer persönlichen Schrift ist damit nicht bewertet. Die separat gerenderten [ersten](../../PROJECT_MANAGEMENT/test-results/Flow17/Vorher.pdf) und [geänderten](../../PROJECT_MANAGEMENT/test-results/Flow17/Dreisatz.pdf) Seiten zeigen die vollständige Musterschrift. Der Demonstrationsanbieter kennt nur feste Antworten für den Schulweg. Er löst keine beliebigen Aufgaben.
5. Die Eingabetaste im PowerShell-Fenster beendet das temporäre Labor. Die Testkonten, Datenbank und Objektdateien werden verworfen. Ein neuer Start beginnt leer. Keine persönlichen Dateien, Passwörter oder realen Adressen verwenden.

## Wenn zwei Geräte etwas ändern

Für Dokumente auf neuem Papier gibt es bei einer abgelehnten Änderung **Vergleichen** und **Als Kopie behalten**. Bei **Später** bleibt der offene Entwurf im geschützten Ordner des Kontos auf dem Gerät. Die App fragt nach einem Neustart wieder nach. Im [geprüften Beispiel](../../PROJECT_MANAGEMENT/test-results/Flow17/phone-de-compare.png) enthält die Kopie 19 mm Rand und die andere Fassung 24 mm. Die Demo erzeugt den Konflikt nicht automatisch. Dafür gibt es den [Test mit einer zweiten Sitzung](../../PROJECT_MANAGEMENT/verification/accounts/FLOW17.md).

## Ohne vorbereiteten Einstieg

```powershell
.\release\flow-17\Start-Labor.ps1 -Modus Manuell
```

Mit einer erfundenen Adresse unter example.com registrieren. Die Bestätigung im Browser des Emulators unter [Mailpit](http://127.0.0.1:56324) öffnen. Nur der Browser desselben Emulators hat den passenden Rücksprung zur gestarteten App. Den jüngsten Link antippen. Im manuellen Modus gibt der lokale Anbieter eine generische Testantwort aus. Die freie Schrifterkennung liefert absichtlich keine verlässlich zugeordneten Zeichen. **Demo** ist der Weg für den geführten Test von b). Eine echte Anmeldung mit Apple oder Google ist nicht eingerichtet.

## Pakete und Sicherheit

- [HANDWRITING-17.apk](HANDWRITING-17.apk) ist die Debug-App mit der isolierten Paketkennung com.handscript.app.authpreview. Die 17 bezeichnet den Arbeitsstand. Die Laborkonfiguration hält versionCode 10 und versionName 1.0.0-debug bei.
- [Test-17.apk](Test-17.apk) ist das zugehörige Instrumentierungspaket. Es wird nur für die lokale Abnahme gebraucht.
- [SHA256SUMS.txt](SHA256SUMS.txt) enthält die Prüfsummen. [Start-Labor.ps1](Start-Labor.ps1) prüft sie vor der Installation. Der Schalter `-Modus Pruefen` prüft die lokalen Voraussetzungen ohne Installation.
- Benötigt werden die bestehende Auth02-AVD, Android SDK 36, Python mit der isolierten PyJWT-Bibliothek, die lokal vorhandenen Container und der vorhandene Deno-Cache. Der temporäre TLS-Schlüssel verbleibt im lokalen Laborverzeichnis. Nach Ablauf des lokalen Zertifikats müssen die Laborzertifikate und Test-APKs gemeinsam neu erstellt werden. Die App akzeptiert keinen alternativen Produktivserver.
- Die Android-Laborversion ist mit einem Debug-Schlüssel signiert. Das normale Android-Release-Bundle ist unsigniert und nicht für den Store bestimmt.

Für eine automatische Startprüfung mit anschließendem Abbau beider Laborumgebungen gibt es den Modus `Starttest`. Dafür muss der Emulatorplatz ebenfalls frei sein.

## Auf dem Mac

[HANDWRITING-Apple-17.zip](HANDWRITING-Apple-17.zip) auf den Mac übertragen und entpacken. In Xcode **ios/Handwriting.xcodeproj** öffnen. Das Ziel **Handwriting** und einen Simulator ab iOS 17 auswählen. **⌘U** führt die Tests aus. Alternativ im Ordner ios den Befehl `bash Scripts/test-apple.sh` verwenden. Das Projekt braucht für die Anmeldung eine separat genehmigte Testumgebung mit den in [ios/README.md](../../ios/README.md) genannten Build-Einstellungen. Ohne Konfiguration bleibt der Zugang gesperrt. Das Paket enthält Quellcode, keine installierbare IPA. Keine Geheimnisse hinterlegen oder in den Chat kopieren.

Mit demselben bestätigten Konto sollen Schrift und Dokumentliste nach der Onlineprüfung erscheinen. Für unterstützte Dokumente auf neuem Papier gibt es in den Details den Abruf der gespeicherten PDF. Der Swift-Kern wurde mit den Android-Daten getestet. Für Xcode, iPhone, iPad, Dateien-App und Signierung fehlt die Abnahme.

[Ergebnisse und Grenzen](../../PROJECT_MANAGEMENT/reports/PRODUCT_FLOW_ABNAHME.md)
