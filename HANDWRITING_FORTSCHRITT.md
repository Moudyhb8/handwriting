# HANDWRITING · Fortschritt

## 01.01.2027 · Kontobetrieb 17

[Auftrag](PROJECT_MANAGEMENT/PRODUCT_FLOW.md) · [Abnahme](PROJECT_MANAGEMENT/reports/PRODUCT_FLOW_ABNAHME.md). Historische Pakete bleiben erhalten.

## 31.12.2026 · Schriften im Konto auf iPhone und iPad

[Apple 16](PROJECT_MANAGEMENT/reports/V07_APPLE_16.md) · [Quellpaket](release/ios-16/HANDWRITING-iOS-16.zip) · [Review-Anleitung](ios/APP_REVIEW.md). Konten trennen lokale Bibliotheken und ermöglichen die ausdrücklich bestätigte Übernahme von Schriftprofilen auf andere Apple-Geräte. Erprobt mit zwei getrennten Swift-Sitzungen und lokalem Supabase. 47 Swift-Tests und zwölf Paketprüfungen bestanden. Keine produktive Bereitstellung. Geräteabnahme und Entscheidung von Apple stehen aus.

## 31.12.2026 · Anmeldung für die gesamte App ab 15

[Prüfbericht](PROJECT_MANAGEMENT/reports/V07_KONTOPFLICHT_15.md) · [Android testen](release/accounts-15/INSTALLATION.md) · [iPhone und iPad](release/ios-15/HANDWRITING-iOS-Konten-15.zip) · [Website](HANDWRITING-Website-15.zip). Ein bestätigtes Konto öffnet das Studio und alle PDF-Funktionen. Nach einer Abmeldung bleiben auch alte Exportdialoge gesperrt. Android mit lokalem Supabase, 581 JVM-Tests, 58 Instrumentierungstests, 37 portable Swift-Tests und Swift-Kontolauf mit Mailpit bestanden. Keine produktive Auslieferung. Apple-Gerätetest und Store-Bewertung offen.

## 31.12.2026 · Supabase-Konten 14

[Bericht und Übergabe](PROJECT_MANAGEMENT/reports/V07_SUPABASE_14.md) · [Android-Kontenvorschau](release/accounts-14/INSTALLATION.md) · [Apple-Quellpaket](release/ios-14/HANDWRITING-iOS-Konten-14.zip). Echte lokale Registrierung, Bestätigung, Kontoverwaltung und Löschung geprüft. Die 19 bereits vorhandenen Laboridentitäten blieben bestehen. Eigene Dienste beendet. Xcode und externe Abnahme stehen aus.

## 31. Dezember 2026 · GitHub für iOS lokal vorbereitet

[V06-064](PROJECT_MANAGEMENT/reports/IOS_GITHUB_13.md) · [Quellpaket](release/ios-github-13/Handwriting-GitHub.zip) · [Windows-Anleitung](release/ios-github-13/ANLEITUNG.md)

Der manuell startbare Workflow und zehn lokale Prüfungen bestanden den Test aus dem entpackten ZIP. Kein Upload und kein GitHub-Lauf. Die Apple-Prüfung bleibt offen.

## 31. Dezember 2026 · Website

[V11-058](PROJECT_MANAGEMENT/marketing/site/README.md) · [Website öffnen](PROJECT_MANAGEMENT/marketing/site/index.html) · [Offline-Paket](HANDWRITING-Website.zip)

Die deutsche und englische Website zeigt eine interaktive Beispielschrift und vergleicht die Original-PDF mit der Android-Ausgabe 13. Arbeitskopie und entpacktes Archiv bestanden jeweils 24 Layoutprüfungen und einen zusätzlichen Touch-Test im Browser. Keine Veröffentlichung und keine API-Aufrufe.

## 31. Dezember 2026 · Apple-Version

[V06-063](PROJECT_MANAGEMENT/reports/IOS_13.md) · [Xcode-Projekt](release/ios-13/HANDWRITING-iOS-13.zip) · [Anleitung](ios/README.md) · [Schriftvergleich](PROJECT_MANAGEMENT/test-results/Apple_13/Geometrie-1.png)

21 Swift-Tests bestanden. Alle 653 Zeichen der beiden Vergleichsseiten wurden im Geometrietest platziert. Apple-Build, Simulatoren und Gerät stehen aus.

## 31. Dezember 2026 · Feinere Schrift

[V04-203](PROJECT_MANAGEMENT/reports/V04_STIFT_13.md) · [Vergleich](release/writing-13/Vergleich.pdf) · [Wasserkreislauf](release/writing-13/Wasserkreislauf.pdf) · [Installation](release/writing-13/INSTALLATION.md)

Die Stiftstärke der Probe ist um rund 43 Prozent reduziert. Alle 653 Zeichen behalten ihre Position und Größe. 567 JVM-Tests und 36 statische Datenschutzprüfungen bestanden. 97 Android-Tests bestanden, 14 übersprungen. Update auf 1.0.2 und Beispielansicht auf dem Galaxy A51 bestätigt.

## 31. Dezember 2026 · Zeilen und Wortabstände

[V04-202](PROJECT_MANAGEMENT/reports/V04_SCHRIFTBILD_12.md) · [Vergleich](release/writing-12/Vergleich.pdf) · [Wasserkreislauf](release/writing-12/Wasserkreislauf.pdf) · [Installation](release/writing-12/INSTALLATION.md)

Ergänzte Buchstaben und Umlaute richten sich an der gemeinsamen Schreiblinie aus. Die sichtbaren Striche bestimmen die Abstände. 563 JVM-Tests und 36 statische Datenschutzprüfungen bestanden. 97 Android-Tests bestanden, 14 übersprungen. Update auf 1.0.1 und Beispielansicht auf dem Galaxy A51 bestätigt.

## 31. Dezember 2026 · Von der Schriftprobe zur PDF

[Installation mit Beispielen](release/ui-11/INSTALLATION.md) · [Rundgang](PROJECT_MANAGEMENT/screenshots/UI_11/index.html) · [Kundenansicht und Quellen](PROJECT_MANAGEMENT/reports/V06_KUNDENANSICHT.md) · [Prüfung](PROJECT_MANAGEMENT/test-results/UI_11/Pruefung.txt)

V06-062 lokal geprüft. Die Startseite zeigt den nächsten Schritt je nach Schriftprofil. Einstieg, Vorlage, Aufgaben, Vorschau, Konto und Bibliothek sind vereinfacht. Der erneute Export nach dem Update der separaten Test-App war bytegleich. Profil und beide Dokumente blieben erhalten. 555 JVM-Tests und 36 statische Datenschutzprüfungen erfolgreich. Android im Emulator mit 96 bestandenen und 14 übersprungenen Tests. Alle 13 Wiederholungen mit 200 Prozent Schrift bestanden. Keine externe Freigabe und kein Verbrauch.

## 30. Dezember 2026 · Konten 10 und lokale Folgetests

[Ergebnisse](PROJECT_MANAGEMENT/ERGEBNISSE.md) · [Galerie](PROJECT_MANAGEMENT/screenshots/ACCOUNTS/index.html) · [Installation](release/accounts-10/INSTALLATION.md) · [Technische Abnahme](PROJECT_MANAGEMENT/reports/V07_KONTEN.md)

Im Hauptprojekt wurde die Anmeldung per E-Mail bis zur Kontolöschung mit echten lokalen Auth-Diensten und dem Testpostfach geprüft. Bestätigungslink nach Verlust anfordern, Kontoprüfung nach Abbruch wiederaufnehmen und andere Sitzungen abmelden sind integriert. Die Änderungen an der Bildmarke, am Beispiel und am unteren Kontolink wurden bei 320 und 420 dpi geprüft. Die produktive Umgebung ist unverändert. [Sieben ausstehende Migrationen und zwei Funktionen auf Version 1](PROJECT_MANAGEMENT/reports/V07_DEPLOYMENT.md). Für den externen Versand fehlt ein freigegebener Mailanbieter.

Nach den Kontowegen folgten [zusätzliche lokale Fachaufgaben](PROJECT_MANAGEMENT/reports/V05_FACHBLAETTER.md), korrigierte Nummern für kurze Antworten und Tests für knappen Speicher und Netzabbruch. [Schriftvorschläge](PROJECT_MANAGEMENT/reports/V04_KONTROLLSEITEN.md) treffen häufiger in der Auswahlliste, die manuelle Kontrolle bleibt erforderlich. Für Android liefen die Tests ausschließlich auf Auth02 mit synthetischen Konten, die Schriftauswertung nutzte gesondert vorhandene lokale Ausschnitte. Die letzte Serie umfasste [78 erfolgreiche Android-Ausführungen](PROJECT_MANAGEMENT/test-results/accounts/verified.txt) einschließlich [100 synthetischer PDFs](PROJECT_MANAGEMENT/test-results/accounts/corpus.json). Bei [Play-Benachrichtigungen](PROJECT_MANAGEMENT/reports/V08_RTDN.md) schützt die noch nicht produktive Bereinigung laufende Prüfungen. Keine neuen Modellkosten und keine Veröffentlichung. Weitere Schritte stehen in der [Übergabe](PROJECT_MANAGEMENT/14_SESSION_HANDOVER.md).

## 30. Dezember 2026 · Preview 8 und Prüfung der 274 offenen Testkarten

[Ergebnisse](PROJECT_MANAGEMENT/ERGEBNISSE.md) · [Abschlussbericht](PROJECT_MANAGEMENT/reports/CONTINUATION_02.md) · [Installierbare Vorschau](release/cloud-preview/INSTALLATION.md) · [Galerie](PROJECT_MANAGEMENT/screenshots/FULL_APP_AUDIT/index.html) · [Betreiberentscheidungen](PROJECT_MANAGEMENT/MOUDY_TODO.md)

Auf dem Branch ai_mode stieg der Stand von 370 auf 462 verifizierte Aufgaben von 671. 182 Karten bleiben in Prüfung, 14 sind blockiert und 13 erfordern Betreiberangaben. Die Aufgabe RC01-001 ist weiterhin blockiert. Die Einzelbelege stehen in der [Prüftabelle](PROJECT_MANAGEMENT/test-results/continuation/aufgaben.csv).

Die [persönliche Lösung](PROJECT_MANAGEMENT/comparisons/continuation/v35/compact.pdf) nutzt die frühere Antwort, Revision 2 und denselben Seed. 18 statt 23 Zeilen im Android-Neusatz. [Schriftformen und unabhängige Kontrollseite](PROJECT_MANAGEMENT/reports/V04_FORTSETZUNG.md) zeigen Fortschritte bei der Auswahl und weiterhin eine geringe automatische Zuordnung. Gemeinsame Wortteile, Kantenverlauf, Varianten, kleine e und geschätzte Z wurden bearbeitet. Der lokale Solver erhielt eng begrenzte Fachfälle in DE und EN. Server, Zahlungslogik, private Dateien, Freigaben und Store-Unterlagen wurden getrennt geprüft.

Die optimierte Vorschau 1.0.0 (8) wurde auf HWPreview08 frisch installiert und auf Handwriting01 im Testnutzer aktualisiert. Der Code 8 gilt nur im getrennten Build. 280 und 271 JVM-Fälle, 50 Android-Tests nach Wiederholung, 100 PDF-Dateien, Lint ohne Fehler mit 52 Warnungen. Drei neue Android-Exporte und 118 Aufnahmen. Testsignatur der APK und unsigniertes AAB. Kein neuer Modellaufruf, keine Freigabe und kein Deployment.

Nächster Einstieg über die [Übergabe](PROJECT_MANAGEMENT/14_SESSION_HANDOVER.md) und `python -B PROJECT_MANAGEMENT/verification/continuation/package_preview.py --verify`.

## 29. Dezember 2026 · V3, persönliche Schrift und Updateprobe

[Ergebnisse](PROJECT_MANAGEMENT/ERGEBNISSE.md) · [Aktuelle Lösung](Ergebnis_V3/Hausaufgaben_Loesung_V3_Neusatz.pdf) · [V2/V3-Vergleich](Ergebnis_V3/Vergleich_V2_V3_Neusatz.pdf) · [Kosten](Ergebnis_V3/Kostenanalyse.md)

Ein autorisierter Modellaufruf über eine separate Funktion auf dem bestätigten Supabase-Projekt. Die Funktion wurde anschließend entfernt. Der zweite Android-Export verwendet die gespeicherte Antwort und dasselbe persönliche Profil. Die Grundformel steht jetzt vor dem Einsetzen. Persönliche Rechenblätter in [Deutsch](PROJECT_MANAGEMENT/comparisons/personal/personal-de-answers.pdf) und [Englisch](PROJECT_MANAGEMENT/comparisons/personal/personal-en-answers.pdf) mit dem lokalen Solver exportiert.

Der [lokale Formenvergleich](PROJECT_MANAGEMENT/test-results/recognition.md) lieferte 23 richtige eindeutige Vorschläge bei 86 zugeschnittenen Formen, zuvor 11. 37 weitere Ausschnitte erhielten eine Auswahl. Die Bestätigung bleibt erforderlich, insbesondere wenn die gesuchte Form im Profil fehlt. Acht Fehlvorschläge in dieser Gegenprobe.

[Abnahme](PROJECT_MANAGEMENT/reports/V10_QUALITAET.md) mit 262 Debug- und 255 Release-JVM-Tests, 42 Android-Tests, 100 PDF-Fällen und 183 lokalen Deno-Tests sowie zwei separaten Tests der temporären Funktion. Release-Lint ergab 0 Fehler und 59 Warnungen. [Updateprobe](PROJECT_MANAGEMENT/reports/RC01_UPDATE.md) auf Handwriting01 Nutzer 10 von 6 auf 7 erfolgreich, PDFs bytegleich. TalkBack-Fokus und Öffnen des Systemdialogs geprüft. Sprachausgabe offen.

[Play-Kaufprüfung](PROJECT_MANAGEMENT/reports/V08_PUBLISHER.md), [Signaturprüfung](PROJECT_MANAGEMENT/reports/RC01_SIGNIERUNG.md) und [Pilotformular](PROJECT_MANAGEMENT/reports/RC02_FORMULAR.md) lokal vorbereitet. Produktion unverändert, kein Play-Upload, kein realer Kauf und noch keine freiwillige Pilotgruppe. Die [Release-Checkliste](PROJECT_MANAGEMENT/09_RELEASE_CHECKLIST.md) enthält die offenen Freigaben.

## 29. Dezember 2026 · Systemneustart und optimierter Android-Prüfbau

[Ergebnisse und PDFs](PROJECT_MANAGEMENT/ERGEBNISSE.md) · [Testbericht](PROJECT_MANAGEMENT/reports/V10_QUALITAET.md) · [Paketprüfung und Prüfsummen](PROJECT_MANAGEMENT/reports/RC01_PROBELAUF.md)

Die lokale Hausaufgabenlösung lässt sich jetzt je Aufgabe als neue Kopie korrigieren. Auf dem Testgerät ergab die geänderte Rechnung 48 − 16 den Wert 32. Das ursprüngliche Blatt behielt 48 − 17 und 31. Nach einem absichtlichen App-Absturz blieb der geprüfte Bereich der gespeicherten Kopie pixelgleich. Der Bildimport prüft vor jeder Seite und beim PDF-Aufbau den freien Platz und zeigt einen konkreten Hinweis. Im Backend wurde eine lokale Verarbeitung für Play-Kaufmeldungen ergänzt. Keine Live-Zustellung oder Freischaltung.

Je 254 JVM-Tests im Debug- und Release-Build, 39 Android-Tests, 100 digitale PDFs mit identischen Eingabeprüfsummen, zwei strukturierte DE/EN-Blätter und 175 Deno-Tests bestanden. Release-Lint ergab 0 Fehler und 59 Warnungen. Die beiden EST-Klassen hinter drei Hinweisen sind laut R8 im optimierten Paket entfernt. Debug-APK unter `android/app/build/outputs/apk/debug/app-debug.apk` mit SHA-256 `1c9247ae6a91a79286e48a4fffe3bb7966f2b9615fb52ee87eed2ca3f7ae7c21`.

Das lokale unsignierte Bundle `android/app/build/cloud-preflight/outputs/bundle/release/app-release.aab` mit SHA-256 `3665085a176ea51e3148e2ab4fb1c9b588b21f28b6cbb63835a5e243b0eba452` lief mit OCR, Auth und Cloud-Konfiguration durch R8 und bundletool validate. Aus diesem Bundle wurde die testweise signierte `android/app/build/cloud-preflight/universal-test.apk` erzeugt. Auf Handwriting01 API 37 im isolierten Nutzer 10 wurden im Flugmodus beide Sprachfassungen der Demo gespeichert und mit PyMuPDF geöffnet. Auf HWOfflineBoot blieb nach einem vollständigen Android-Neustart der lokale Anzeigename erhalten. Die APK ist kein Play-Update. Für einen freigegebenen RC fehlen u. a. Versionscode, Serverabgleich, reale KI-, Kauf- und Pilotabnahme und Signierung. Keine produktive Änderung und keine neuen Modellkosten.

## 29. Dezember 2026 · Abnahme und Store-Vorbereitung

In [V10](PROJECT_MANAGEMENT/reports/V10_QUALITAET.md) bestehen nach der Korrektur von Punkt-vor-Strich dieselben 100 Offline-Blätter. Nach der Stiftkorrektur wurde mit 50 deutschen und 50 englischen Eingaben erneut auf Android geprüft. 249 JVM-Tests je Buildtyp und [168 Backend-Tests](PROJECT_MANAGEMENT/test-results/deno-v11.txt) bestanden lokal. Release-Lint hat 0 Fehler und 60 Warnungen. Die Startseite zeigt auf großen Geräten das Profil neben den Aktionen. Zehn Konfigurationen und ein separates Erststartpaket wurden geprüft.

Die [neuen DE/EN-Lösungen](PROJECT_MANAGEMENT/reports/V05_EINGABE.md) belegen lineare 2×2-Systeme, Mittelwert und Median im lokalen Solver. Im [Stiftvergleich](PROJECT_MANAGEMENT/comparisons/v5/Stiftvergleich.pdf) erhielten geschätzte Variablen und Zahlen eine gemeinsame Strichstärke. Diese beiden Aufgabenblätter verwenden ein synthetisches Profil. Am [separaten V4-Vergleich](PROJECT_MANAGEMENT/reports/V04_VERGLEICH.md) mit 86 manuell zugeordneten Ausschnitten wurden die Buchstabenhöhen geprüft.

[Sprachanweisungen](PROJECT_MANAGEMENT/reports/V03_SPRACHE.md) lokal gemessen und zusätzliche Tests für Floskeln und Aufgabenoperatoren eingeführt. [V7](PROJECT_MANAGEMENT/reports/V07_BACKEND.md) enthält Auftragskennungen und sechs Android-Auth-Fälle. Für [V8](PROJECT_MANAGEMENT/reports/V08_MONETARISIERUNG.md) liegen eine lokale Play-Prüfung mit atomarer Kaufzuordnung und getrennte Wirtschaftlichkeitsrechnungen vor. Keine produktive Migration oder Produktaktivierung.

[Marketing und Play-Unterlagen](PROJECT_MANAGEMENT/reports/V11_STORE.md), [Pilot](PROJECT_MANAGEMENT/release/pilot/PILOT.md) und [Vorprüfung](PROJECT_MANAGEMENT/release/preflight/README.md) für das künftige Paket sind vorbereitet. Echte Nutzer, isolierte Live-Abnahme, Betreiber- und Play-Angaben sowie Signierung bleiben offen. Kein Cloud-RC, Upload, produktiver Versand oder neuer KI-Aufruf.

## 29. Dezember 2026 · V6 bis V10 · Dokumente, Backend und Abnahme

[Dokumente](PROJECT_MANAGEMENT/reports/V06_STUDIO.md) lassen sich suchen, sortieren, umbenennen und mit eigener Ebene kopieren. Ein lokales Beispiel ist ohne Konto und Profil verfügbar. In [V7](PROJECT_MANAGEMENT/reports/V07_BACKEND.md) sind die Auth-Prüfungen, Mailvorlagen, Deno- und SQL-Nachweise dokumentiert. Die [V8-Szenarien](PROJECT_MANAGEMENT/reports/V08_MONETARISIERUNG.md) sind Tarifhypothesen. Keine Käufe oder Preise freigeschaltet. Für [V9](PROJECT_MANAGEMENT/reports/V09_DATENSCHUTZ.md) liegen deutsche und englische Entwürfe sowie 24 bestandene Strukturprüfungen vor. Für V10 wurden 100 synthetische Eingabe-PDFs auf Android verarbeitet. Beim Erstlauf blieben 20 gemischte Aufgaben offen.

## 29. Dezember 2026 · V5 · Aufgaben aus Bildern

Der Android-Photo-Picker und die externe Kamera liefern bis zu sechs Seiten. In der Vorschau sind Reihenfolge, Drehung, Ausschnitt und Schattenkorrektur einstellbar. Der Emulator hat zwei sortierte PNGs lokal eingelesen. In der [gespeicherten Lösung](PROJECT_MANAGEMENT/comparisons/v5/Aufgaben-Fotos.pdf) wurden 25 + 12 = 37 und 48 − 17 = 31 in PyMuPDF bestätigt. Beim Testprofil sind Zeichen angenähert. Der Luna-Dialog bietet drei Antwortmodi. Das geänderte Backend ist lokal geprüft und noch nicht ausgerollt. 225 JVM-, 22 Android- und 18 Deno-Tests erfolgreich, ohne Cloud-Aufruf.

## 29. Dezember 2026 · V4.3 bis V4.5 · Vergleich und Referenzen

[Vergleich mit vier echten n-Formen](PROJECT_MANAGEMENT/comparisons/Vergleich-V4.pdf) und [Messbericht](PROJECT_MANAGEMENT/reports/V04_VERGLEICH.md). Der Renderer filtert offene Nullen bei besseren Alternativen und setzt Wurzeln und Tabellenergebnisse vollständig. Die persönliche Wiedererkennung bleibt zu prüfen. Der [lokale Katalog](PROJECT_MANAGEMENT/research/CATALOG.md) erfasst 100 Referenzseiten. Keine ist kommerziell freigegeben.

## 29. Dezember 2026 · V4.3 · Stiftpfade

Im Renderer verschwand ein abgesetzter Punkt aus vier Pixeln beim Ausdünnen. Die Korrektur erhält isolierte Punkte auch bei Umlauten. Vier JVM-Tests und ein Android-Vergleich der Vorschau mit der gerenderten PDF prüfen die Korrektur. Der Import portabler Strichprofile akzeptiert einzelne Punkte neben einem Stamm. Eine weitere Android-Prüfung bestätigt die einheitliche Zielstärke mehrerer Formvarianten und die unveränderte Speicherung des Ausgangsprofils. [Prüfbericht](PROJECT_MANAGEMENT/test-results/skeleton.md) · [Übergabe](PROJECT_MANAGEMENT/14_SESSION_HANDOVER.md)

## 29. Dezember 2026 · V4 · Import eigener Notizen

Auf dem isolierten Gastprofil von Handwriting01 (Android API 37, Nutzer 10) wurden externe, synthetische PDF-Proben verarbeitet. Die Gleichheitszeichen-Erkennung zählte zuvor die zweite belegte Zeile zum Abstand. Jetzt bleiben beide Striche zusammen. Das bestätigte Zeichen war nach einem Neustart in Revision 3 vorhanden. Neue Formen mit identischen Stiftpfaden und geänderten Zeitstempeln verbrauchen keinen weiteren Variantenplatz. Die Profilansicht und die Ergänzungsvorlage priorisieren fehlende Buchstaben und Mathezeichen nach denselben Kriterien.

Der lokale Import schätzt Papierhelligkeit und Tintenstärke in kleinen Bereichen. Er korrigiert starke Schatten, filtert Lineaturen und erhält dunkle Stiftpunkte auf helleren Linien. Leicht gedrehte Karoseiten und ein trapezförmiges Blatt auf dunkler Fläche ergaben jeweils zwei Textzeilen. Die Perspektivkorrektur benötigt alle vier Kanten. Die äußersten vier Pixel der entzerrten Arbeitskopie bleiben frei. Die Original-PDF bleibt erhalten. [Vergleich der Karos](PROJECT_MANAGEMENT/test-results/deskew.md) · [Perspektive](PROJECT_MANAGEMENT/test-results/perspective.md) · [Schatten](PROJECT_MANAGEMENT/test-results/scan-contrast.md)

OCR und Zuschnitt nutzen dasselbe Seitenbild. Die App verlangt die Bestätigung unveränderter Vorschläge. „Meine Sehrift“ wurde in der deutschen App zu „Meine Schrift“ korrigiert. Revision 4 enthielt zwei Wortbilder neben den neun früheren Einzelproben. Die Vorschau meldete 36 von 36 Zeichen aus Proben. Der [gespeicherte Android-Export](PROJECT_MANAGEMENT/test-results/Wortformen-Ausgabe.pdf) wurde in PyMuPDF geöffnet und auf drei vollständige Zeilen geprüft. Die lokale OCR verwechselt bisweilen L und C. [Ablauf](PROJECT_MANAGEMENT/test-results/ocr-review.md) · [Galerie](PROJECT_MANAGEMENT/screenshots/index.html)

Die Nachweise stammen aus dem Debug-Build mit aktivierter Cloud-Oberfläche und lokaler Verarbeitung. Der [Build](PROJECT_MANAGEMENT/test-results/gradle-continuation.txt), [223 JVM-Tests](PROJECT_MANAGEMENT/test-results/jvm.txt) und [18 ausgewählte Android-Tests](PROJECT_MANAGEMENT/test-results/android-continuation.txt) waren erfolgreich. Die [Qualitätsprüfung](PROJECT_MANAGEMENT/test-results/quality.md) meldete eine zu kleine Zeile und einen Schnitt durch das E. Die [Wiederaufnahme](PROJECT_MANAGEMENT/test-results/sync.txt) bestand drei Tests im isolierten Git-Verzeichnis. Keine kostenpflichtigen Aufrufe, Bereitstellungen oder Änderungen am Produktivkonto. Der Pilot mit echter Handschrift, der isolierte V3-Vergleich und die Release-Abnahme bleiben offen.

Im Einzelzeichentest waren nach der Korrektur alle drei i mit versetzten Punkten sowie drei o sichtbar. Der Formvergleich berücksichtigt gespeicherte Verbindungen. Bei widersprüchlichen Beschriftungen erfolgt kein Vorschlag. Die V4-PDF mit „mit“ verwendete die bestätigte Verbindung „it“ als Einheit. Ein seitlich gezeichnetes Haus neben zwei Zeilen erscheint separat und bleibt von der automatischen Probenauswahl ausgeschlossen. [Vergleiche und Grenzen](PROJECT_MANAGEMENT/test-results/quality.md)

Ein separater lokaler Android-Test auf 86 manuell beschrifteten Ausschnitten der vorhandenen zweitseitigen Notizprobe ergab vor der Anpassung 4 und nachher 11 richtige Vorschläge. Der letzte Durchgang enthielt 0 falsche Vorschläge und 75 Enthaltungen. Identische Masken waren beim jeweiligen Vergleich ausgeschlossen. Die Daten wurden auch zur Abstimmung verwendet. Der Lauf ist kein unabhängiger Pilot. Die drei temporären Cachedateien wurden entfernt. [Messverfahren und Grenzen](PROJECT_MANAGEMENT/test-results/recognition.md)

## V3 · Antwortgenerierung und Kosten

Bestandsaufnahme: Modelltext, Formeln und Resultat kommen von Luna. Die Android-App ergänzt Kennungen, Einheiten, Formelzeilen und KI-Hinweis. Das alte Schema verlangt selbst bei Faktenantworten einen Schritt. Referenz sind der bytegeprüfte V2-Export und die Nutzungswerte aus Test 01.

V3-Implementierung: statischer DE/EN-Prompt, fachbezogene konstante Ergänzungen und lokale Prüfung. Kurze Fakten und reine Formelschritte erhalten eine kompatible Darstellung. Code und mathematische Vorzeichen bleiben von der sprachlichen Prüfung getrennt.

V3-Abnahme lokal: Debug-Build erfolgreich, 203 JVM-Tests, 16 isolierte Edge-Tests und drei Android-Prüfungen bestanden. Das Testkonto kann die autorisierte Aufgaben-PDF öffnen und das gespeicherte Profil laden. Für die frische V3-Antwort muss die geprüfte Fassung serverseitig verfügbar sein. [Testbericht](Ergebnis_V3/Testbericht_V3.md) · [Kostenanalyse](Ergebnis_V3/Kostenanalyse.md)

## Schriftvergleich Test 02 · Android-Abnahme

Der Hausaufgabenentwurf aus Test 01 wurde auf Handwriting01 mit derselben Schriftprofilrevision, demselben Seed und der gespeicherten Luna-Antwort erneut über die Android-App exportiert. Der Renderer zeichnet individuell verformte Mittellinien, richtet den Text nach Tabellen am Papier aus und hält Zahlen und Einheiten zusammen. 200 JVM-Tests und zwei gezielte Android-Tests bestanden. Die Streuung der sechs gemessenen Zeichenmediane der Strichbreite sank von 0,202 auf 0,041 pt. Weitere API-Kosten: 0 USD.

[Android-PDF](Ergebnis_V2/Loesung_Handschrift_V2.pdf) · [Visueller Vergleich](Ergebnis_V2/Vergleich_V1_V2.pdf) · [Messverfahren, Nachweise und Grenzen](Ergebnis_V2/Testbericht.md)

# HANDWRITING · Supabase-Backend · 26.12.2026

[Produktionsstatus](SUPABASE_PRODUCTION_STATUS.md)

- Phase 9. SUPABASE_PRODUCTION_STATUS.md enthält Remote-Nachweise, Kostenrechnung, SMTP-Schritte, Änderungsumfang und offene Abnahme.
- Phase 8. Store-Beschreibungen, Data Safety und Datenschutzhinweise DE/EN, Play-Zahlungen und Release-Checkliste auf den bereitgestellten Stand aktualisiert.
- Phase 7. Android-Aufrufpfade, lokale PDF-Grenze, Auth-Callbacks, DE/EN-Freigabe, Profil- und PDF-Renderer statisch nachvollzogen. Laufzeitabnahme offen.
- Phase 4. Beide Funktionen im bestätigten Projekt deployt. functions list zeigt ACTIVE, Version 1 und verify_jwt=true für beide.
- Phase 6. Atomare Reservierung, UTC-Tages- und Monatsbudget, Duplikat- und Parallelitätsgrenzen, Tokenverbrauch und Abschalter migriert.
- Phase 2. Beide genehmigten Migrationen angewendet. migration list zeigt identische lokale und entfernte Versionen. Anschließender Dry Run meldet migrations=[].
- Phase 3. OPENAI_API_KEY als Secret-Name vorhanden. Modell-ID gpt-6-luna und Preisangaben anhand der offiziellen Modellseite bestätigt. Kontozugriff auf das Modell ungeprüft.
- Phase 5. Auth-Konfiguration ausgelesen. E-Mail-Registrierung und Bestätigung aktiv. Beide Release-Redirects über die Management API gesetzt und zurückgelesen.
- Phase 1. Projektverknüpfung bestätigt. Remote nur rls_auto_enable im öffentlichen Katalog, keine kollidierenden Objekte. Beide erwarteten Migrationen ausstehend. Keine Edge Functions vorhanden.
# HANDWRITING · GPT-6 Luna und Play-Vorbereitung · 26.12.2026

**Implementiert, noch nicht getestet.** Geplanter Cloud-Stand 1.0.0 (6) für `com.handscript.app`. [Release-Checkliste](release/play-1.0.0-6/RELEASE.md) · [Play-Unterlagen DE/EN](release/play-1.0.0-6/play/README.md) · [Supabase-Vertrag](supabase/README.md). Code 5 bleibt der bisher dokumentierte Offline-Build. Für 6 gibt es kein AAB.

**Secret nicht gesetzt.** `supabase/.temp/project-ref` fehlt. Aus den vorhandenen Projekt- und Gradle-Einstellungen ergibt sich keine eindeutige Supabase-Instanz. Kein verfügbarer autorisierter CLI- oder Connector-Schreibzugriff. Den im Chat offengelegten Schlüssel vor einer Inbetriebnahme widerrufen und ersetzen. Nur das Ersatz-Secret `OPENAI_API_KEY` im bestätigten Projekt hinterlegen. Kein Schlüssel im App-Code oder Repository abgelegt.

## Änderungen

- `android/app/build.gradle.kts` und `android/app/src/network/AndroidManifest.xml` bereiten die spätere Variante `-PHW_LUNA=true` mit Auth, OCR und Netzwerk vor. Der Standardschalter für Luna ist aus. Unter `android/app/src/main/java/com/handscript/app` betreffen die Änderungen folgende Bereiche.
- `presentation/studio/Home.kt`, `Studio.kt`, `StudioModel.kt`, `LunaFlow.kt` und `LunaUI.kt` trennen lokale Abläufe von der optionalen Online-Lernhilfe. Vor jedem Modellaufruf gibt es eine Freigabe mit Seitentext, wählbaren Bildern oder einzelnen Ausschnitten. Die Vorgänge lassen sich abbrechen. Nach Versand kann bereits erfolgte Verarbeitung fortbestehen. Kein automatischer Versand ungelöster lokaler Aufgaben.
- `document/sample/WorksheetReader.kt` und `LunaInput.kt` verwenden lokale Textextraktion, OCR, Seitenrendering und Notizausschnitte. `ai/remote/RemoteAiSolver.kt` bindet die Sitzung und den abbrechbaren HTTP-Aufruf ein. `ai/local/HybridWorksheetSolver.kt` prüft zuordenbare lokale Ergebnisse, kennzeichnet Abweichungen und ergänzt lokal erkennbare fehlende Aufgaben als offen. Fehlende oder falsch erkannte Nummerierungen sind weiterhin möglich. `ai/model/SolutionDocument.kt`, `ai/local/SolutionSheet.kt`, `handwriting/render/Paper.kt` und `presentation/studio/Editor.kt` führen die Lösungen über das bestehende Profil, den Formelsatz, die Vorschau und den Export. Kurze Tabellenzellen verwenden das Raster, lange Felder einen lesbaren Text mit Spaltenbezug.
- `presentation/studio/NoteReview.kt` und `Profiles.kt` sowie `handwriting/model/HandwritingProfile.kt` verwenden bestätigte lokale Masken, Varianten und optional einzeln erkennbare Buchstaben. Die KI liefert Zuordnungen. Zusammenhängende Wörter werden nicht künstlich in Einzelzeichen zerlegt. Ein reines Wortprofil kann eine weitere Probe benötigen. Separates Profil oder Ergänzung, Korrektur, Vorschau, Kennzeichnung von Schätzungen und Speichern als Revision. Meldeweg für Lösung und Zuordnung einschließlich gespeicherter Vorgangs-ID. `Account.kt`, `Welcome.kt` und `android/app/src/main/assets/luna-de.txt` sowie `luna-en.txt` unterscheiden lokale und optionale Cloud-Verarbeitung.
- `supabase/functions/ai-solve/index.ts`, `handler.ts`, `schema.ts`, `supabase/migrations/20261226010000_luna.sql` und `supabase/README.md` enthalten serverseitige Nutzerprüfung, Kontingent, getrennte strukturierte Antworten, Inhaltsgrenzen und kontogebundene Meldungen ohne Dokumentinhalte. `release/play-1.0.0-6/` enthält Store- und Datenschutzentwürfe, Data Safety, offene Zielgruppenentscheidung, Screenshot-Plan und Checklisten.

## Ausstehend

Projekt, neuer Schlüssel, Betreiberangaben, Anbieterfristen, Moderation und Löschwege klären. Erst nach Freigabe Supabase konfigurieren, Migration und Funktionen bereitstellen, Modellzugang und Fehlerzustände prüfen. Bestehender Supabase-Testentwurf passt noch zum alten Vertrag. Danach Android-Abnahme beider Sprachen, Datenflüsse, Pilot mit echter Handschrift, Lösungs-PDF im zweiten Viewer, Update und Offline-Regression, AAB, Signierung und Play Console. In diesem Auftrag keine Tests, Builds, Emulatoren, OpenAI-Anfragen, Uploads, Deployments oder Veröffentlichungen.

# HANDWRITING · Google Play 1.0.0 (5) · 24.12.2026

[Release und Signierbefehl](release/play-1.0.0-5/RELEASE.md) · [AAB lokal](release/play-1.0.0-5/HANDWRITING-1.0.0-5-unsigned.aab) · [Test-APK](release/play-1.0.0-5/HANDWRITING-1.0.0-5-test.apk) · [Prüfbericht](release/play-1.0.0-5/TESTS.md) · [Store-Unterlagen](release/play-1.0.0-5/play/README.md) · [Prüfsummen](release/play-1.0.0-5/SHA256SUMS.txt)

**Upload blockiert.** Das neue AAB unter `C:\handwriting\release\play-1.0.0-5\HANDWRITING-1.0.0-5-unsigned.aab` ist unsigniert. SHA-256 `d1b0e6708523315205729c09676140f105de84b299870694ccacd9c2fdd5fbb6`. Kein sicher konfigurierter Upload-Schlüssel und keine Vergleichsdaten zum vorgesehenen Play-Zertifikat verfügbar. Das Signierskript prüft den Eingabehash und den erwarteten Zertifikatsfingerabdruck. Kein Signieren mit einem Ersatzschlüssel, kein Upload. Für `com.handscript.app` folgt 5 lokal auf 4. Belegung der Nummer und Paketzuordnung in der Play Console sind offen.

**Sprachen.** Deutsch und Englisch stehen im selben Bundle. Beim ersten Start gilt die Android-App-Sprache, sonst die erste Gerätesprache. Andere Sprachen führen zu Englisch. Unter „Mein Profil“ lässt sich die Sprache wechseln. Profile und Dokumente bleiben erhalten. Importierte PDF-Inhalte bleiben in der Originalsprache. Neue Lösungsblätter folgen der erkannten Blatt-Sprache. Bei unklarer Sprache gilt die App-Sprache. 341 Übersetzungspaare geprüft, drei absichtlich gleich: Original, Layout und PDF.

**Abnahme.** 190 Unit-Tests jeweils unter Debug und Release. AndroidJUnitRunner 36 gemeldet ohne Fehler, HomeworkTest, PersonalExportTest und ScanTest zusätzlich aktiviert. Release-Lint 0 Fehler und 42 Warnungen. bundletool 1.18.3 validiert. Testsignierte Universal-APK direkt aus dem AAB. SHA-256 stimmt mit der installierten Datei überein. Medium_Phone API 37 mit 4-KB-Seiten im Flugmodus. Erststart auf de-DE, en-US, fr-FR sowie mit gesetzter App-Sprache geprüft. Sprachwechsel von Englisch auf Deutsch und zurück behielt „A day in the park“, „Lösungen“ und „Solutions“. Getippte PDFs, Vorlagen, Hausaufgaben und der Fehlerdialog „Getippte PDF benötigt“ liefen in beiden Sprachen. Das AAB blieb unverändert, weil im Release keine fehlenden oder gemischten Texte gefunden wurden.

**Veröffentlichung.** Je sechs Telefonaufnahmen, Texte, Versionshinweise und Datenschutzentwürfe auf Deutsch und Englisch. Betreiber und Anschrift, Support-E-Mail, Datenschutzkontakt, öffentliche Datenschutz-URL sowie der endgültige SDK- und Data-Safety-Abgleich im Play-Konto fehlen. Der Pilot mit echter Handschrift steht aus.

# HANDWRITING · Google Play 1.0.0 (4) · 24.12.2026

[Release und Signierbefehl](release/play-1.0.0-4/RELEASE.md) · [AAB lokal](release/play-1.0.0-4/HANDWRITING-1.0.0-4-unsigned.aab) · [Test-APK](release/play-1.0.0-4/HANDWRITING-1.0.0-4-test.apk) · [Prüfbericht](release/play-1.0.0-4/TESTS.md) · [Store-Unterlagen](release/play-1.0.0-4/play/README.md) · [Prüfsummen](release/play-1.0.0-4/SHA256SUMS.txt)

**Upload blockiert.** Das neue AAB unter `C:\handwriting\release\play-1.0.0-4\HANDWRITING-1.0.0-4-unsigned.aab` ist unsigniert. SHA-256 `2439d9eef83725b45ec2e8ba9516ea953bff7414880d3275d35e355ad0beaeb9`. Kein sicher konfigurierter Upload-Schlüssel und keine Vergleichsdaten zum vorgesehenen Play-Zertifikat verfügbar. Das Signierskript prüft den Eingabehash und den erwarteten Zertifikatsfingerabdruck. Syntax und Ablehnung des Testzertifikats geprüft. Kein Signieren mit einem Ersatzschlüssel, kein Upload. Für `com.handscript.app` folgt 4 lokal auf RC2 mit 3. Belegung der Nummer und Paketzuordnung in der Play Console sind offen.

**Umfang.** Arbeitsbaum `ai_mode` auf `11d1bea` einschließlich lokaler Änderungen. Release mit R8, OCR und ohne Online-Konto. Keine Internetberechtigung. Der lokale Aufgabenmodus bleibt für ausgewählte nummerierte Rechenübungen enthalten. Der Hinweis auf der Startseite nennt den Umfang vor der PDF-Wahl. Kein allgemeiner KI-Löser. Beim ersten Scantest übersah ML Kit eine isolierte 1 in der Tabellenkopfzeile. `ScanTable` gleicht die Spaltenzahl mit dem Raster ab und liest die betreffenden Zellen bei Bedarf nochmals lokal. Ungeklärte Abweichungen bleiben offen. Nach der Korrektur neu gebaut, Android-Regression und Exporte wiederholt.

**Abnahme.** 184 Unit-Tests jeweils unter Debug und Release, AndroidJUnitRunner 36 gemeldet ohne Fehler, alle drei bedingten Tests zusätzlich mit Eingaben aktiviert. Release-Lint 0 Fehler und 40 Warnungen. bundletool 1.18.3 validiert, zusammengeführtes Manifest und Bundle-Manifest geprüft, 16-KB-Ausrichtung statisch geprüft. Testsignierte Universal-APK direkt aus dem neuen AAB. SHA-256 stimmt mit der installierten Datei überein. Medium_Phone API 37 mit 4-KB-Seiten im Flugmodus. Kein physisches Gerät verfügbar. Update von RC2 erhielt „Meine Schrift“ und „Der Mond“. Neuinstallation, Vorlage, JSON-Import, Vorschau, Papier, Tintenfarbe, PDF-Speicherung und Teilen-Dialog geprüft. Kein Versand.

[Tabellen-PDF](release/play-1.0.0-4/pdf/Park-Ausgabe.pdf) mit 154 Zeichen und zwölf Zellen, [neues Blatt](release/play-1.0.0-4/pdf/Uebung-Ausgabe.pdf) mit fünf richtigen Ergebnissen, [Scan](release/play-1.0.0-4/pdf/Scan-Ausgabe.pdf) mit vier richtigen Ergebnissen und offenem 1b sowie [zweiseitiger Grenztest](release/play-1.0.0-4/screens/Grenzen.png) mit zwei korrekt benannten offenen Aufgaben. Vier Exporte im Google-PDF-Viewer und in PyMuPDF geprüft. [Messwerte](release/play-1.0.0-4/reports/pdf.txt)

**Veröffentlichung.** Je fünf neue Telefonaufnahmen, Texte, Versionshinweise und Datenschutzentwürfe auf Deutsch und Englisch. Betreiber und Anschrift, Support-E-Mail, Datenschutzkontakt, öffentliche Datenschutz-URL sowie der endgültige SDK- und Data-Safety-Abgleich im Play-Konto fehlen. Der Pilot mit echter Handschrift steht aus.

# HANDWRITING · Hausaufgaben lösen · 24.12.2026

[Aufgabenblatt](test_files/Hausaufgaben/aufgaben.pdf) · [Scan](test_files/Hausaufgaben/scan.pdf) · [Lösungs-PDF](test_files/Hausaufgaben/hausaufgaben_loesung_test.pdf) · [Android-Vorschau](test_files/Hausaufgaben/Vorschau.png) · [Zweiter Viewer](test_files/Hausaufgaben/PDF-Viewer.png) · [Ergebnisse](test_files/Hausaufgaben/loesung.json)

## Umfang und Grenzen

**Hausaufgaben lösen** hat eine eigene PDF-Auswahl. **Getippte PDF wählen** und das Öffnen per Android-Teilen führen weiter in die normale Umwandlung. Der neue Weg verwendet PdfInput, die isolierte Positionsauslese, die bestehende Schrifteinrichtung, lokale Dokumente, den Editor mit Stiloptionen sowie PaperPainter für Vorschau, Speichern und Teilen. Fehlt ein Profil mit Buchstaben, liegt die strukturierte Lösung in der privaten Wartedatei. Nach dem Einrichten setzt die App mit diesem Blatt fort. Der bestehende Ablauf räumt die Wartedatei nach einem Tag auf.

Mit `-PHW_OCR=true` liest ML Kit Latin das gerenderte Seitenbild auf dem Gerät. Die App vergleicht nummerierte Aufgaben mit der Textebene, prüft unter anderem Vorzeichen, Brüche, Potenzen und Einheiten und lässt abweichende Aufgaben offen. Reine Scans erhalten einen Prüfhinweis. Die Variante ohne OCR verarbeitet auswählbaren Text. Tabellen werden für den unterstützten Fall einer linearen Wertetabelle mit einer x-Zeile abgebildet. Bei unlesbaren Seiten, nicht erkannten Nummern oder komplexen Spalten kann die Zuordnung unvollständig sein. Ein fehlender Preis, eine erforderliche Abbildung oder eine unbekannte Aufgabe lassen die übrigen Ergebnisse unberührt.

**Lokaler Prototyp.** LocalWorksheetSolver implementiert AiSolver und erzeugt SolutionDocument mit Seitenbezug, Aufgabenkennung, erkannten Angaben, Schritten, Ergebnissen, Prüfart und Unsicherheit. In WordProblems lernt ein kleiner multinomialer Naive-Bayes-Klassifikator auf dem Gerät aus fest eingebauten deutsch- und englischsprachigen Beispielfragen. Er unterscheidet Gesamtpreis, Stückpreis, Tempo, Strecke und sonstige Fragen. Zahlen und Einheiten werden separat geprüft. Der Mathematikteil rechnet deterministisch mit begrenzten ganzzahligen Ausdrücken und Brüchen. Er prüft durch Einsetzen, Gegenoperationen, Kreuzmultiplikation und MathVerifier. Der Klassifikator kann sich irren. Eine rechnerische Probe bestätigt keine korrekte Texterkennung.

Ein allgemeines generatives Modell mit Android-Laufzeit und Gewichten fehlt. Der vorhandene Mock und der entfernte Dienst werden für diesen Modus nicht verwendet. Weder PDF noch Aufgaben gehen an einen KI-Dienst. Aus dem Dokument werden keine Dateizugriffe, Befehle oder Versandaktionen abgeleitet. Unbekannte Aufgaben erhalten keine Musterlösung. Die unabhängige Referenz liegt ausschließlich im Testverzeichnis.

**Darstellung.** Die Ausgabe setzt ein neues Blatt mit Schriftlogik 4. Echte Profilvarianten haben Vorrang. Ergänzte mathematische Striche und Ziffern bleiben als Schätzungen markiert und gehen nie als gelernte Zeichen in das Profil ein. Der vorhandene Formelsatz behandelt Brüche, Wurzeln, Potenzen und Gleichungen. Die schließenden Klammern des Formel-Prüfmusters werden für Android ICU maskiert. Der Wurzelstrich steht über der Zahl. Nicht sicher gesetzte Ausdrücke bleiben wortgetreu mit Hinweis in der Vorschau. Lange Wertetabellen brechen spaltenweise mit wiederholtem x und y um.

## Abnahme auf Android

Am 24.12.2026 auf dem temporären AVD Medium_Phone, API 37, Flugmodus, WLAN aus. Kein physisches Gerät. Das Manifest des Offline-Debug-Builds verwendet dieselben Entfernungen wie das Offline-Release. `aapt dump permissions` und das installierte Paket zeigen keine Internetberechtigung. Der optionale Kontobuild bleibt separat.

- [Startseite](test_files/Hausaufgaben/Startseite.png) ohne Konto und ohne Profil geöffnet. **Hausaufgaben lösen** und **Aufgaben.pdf** im Android-Dateidialog gewählt. Während der [Einrichtung](test_files/Hausaufgaben/Einrichtung.png) die App zwangsweise beendet und neu geöffnet. Das Blatt wartete weiter. [Notizen.json](test_files/KI5/Notizen.json) als Profil „Notizen 18.075“, Revision 1 importiert. Die Vorschau öffnete sich ohne erneute Auswahl. Stil auf blaue Tinte geändert, über **PDF speichern** die gesamte Seite als `test_files/Hausaufgaben/hausaufgaben_loesung_test.pdf` gespeichert. Seed `-6500662256833346243`, A4 liniert, 18 pt. Die Vorschau zählt 131 von 191 Zeichen aus Proben. Die übrigen Formen sind Annäherungen, unter anderem bei fehlenden Ziffern und Operatoren.
- 119.467 Byte, SHA-256 `96479b88bdb5f8ad14251ebba8aec390bb5107a16882ede0e7f021dc8afdd2a8`. Im Google-PDF-Viewer auf dem AVD geöffnet und zusätzlich mit PyMuPDF gerendert. Die 23 horizontalen Tintenbereiche in Vorschau und Viewer stimmen nach Umrechnung auf 595 × 842 pt bis auf rund 1 pt überein. Alle Tabellenzellen, Brüche, Wurzel und Hochzahl sichtbar. Abbrechen, Wiederholen ohne erneute Dateiauswahl und Öffnen des Teilen-Dialogs separat geprüft. Kein Versand.
- Das eigene Blatt und die unabhängige [Referenz](test_files/Hausaufgaben/referenz.json) stammen aus [testblatt.py](test_files/Hausaufgaben/testblatt.py). Alle fünf Ergebnisse der App stimmen in Reihenfolge und Inhalt überein. 1a ergibt x = 5, 1b ergibt 3/4, Aufgabe 2 ergibt 15 Euro, Aufgabe 3 ergibt 17. Für x = 1, 2, 3, 5 sind die y-Werte 3, 5, 7, 11. Die Testdaten befinden sich außerhalb der App. Die ausgelieferte PDF entstand aus den auf Android berechneten Werten.
- Im reinen [Bildscan](test_files/Hausaufgaben/scan.pdf) ist die 5 beim Preis verdeckt. [Vorschau](test_files/Hausaufgaben/Scan-Vorschau.png) und [strukturierte Ausgabe](test_files/Hausaufgaben/scan-ergebnis.json) nennen Aufgabe 2 auf Seite 1 mit fehlendem Einzelpreis. Die vier übrigen Ergebnisse stimmen mit der Referenz überein.
- Unter `android` die Gradle-Aufgaben `:app:testDebugUnitTest :app:assembleDebug --offline` sowie mit `-PHW_OCR=true` zusätzlich `:app:assembleDebugAndroidTest` und `:app:lintDebug` ausgeführt. Beide Varianten erfolgreich, 183 JVM-Tests, Lint mit 0 Fehlern und 36 Warnungen. Der Android-Runner meldet 35 Tests und 0 Fehler. Die opt-in-Läufe mit privatem Profil wurden zusätzlich aktiviert. HomeworkTest 2/2 einschließlich Android-ICU-Regression und Vergleich zweier unabhängiger Layouts. PersonalExportTest 1/1 mit `KI5/Zweite-Eingabe.pdf`, Profil „Notizen“, Originalformat, Vorschau, Tabelle, Speicherung und erneutem Rendern.
- Erneute Prüfung nach Installation der beiden OCR-Debug-APKs auf einem frischen Test-AVD im Flugmodus mit `python test_files/Hausaufgaben/pruefen.py emulator-5560` aus dem Projektstamm. Das Skript ist unter Windows geprüft, setzt die passende AVD-Seriennummer voraus und verwendet nur das private Testverzeichnis der Debug-App. Der getrennte UI-Lauf über den Android-Dateidialog hat die hier verlinkte PDF erzeugt.

# HANDWRITING · Größere Handschrift auf den Linien · 23.12.2026

[Android-Export](test_files/test_5_ki_kariert_gross.pdf) · [Ansicht](test_files/KI5/Kariert-gross.png) · [Positionen](test_files/KI5/Kariert-gross.tsv)

Auf kariertem und liniertem Papier nutzt der aktuelle Neusatz im Originalformat standardmäßig „Größer auf den Linien schreiben“. Bei 12 pt wird die Schrift um 42 % vergrößert, bei großen Überschriften weniger. Die Grundlinie folgt dem gleichen Raster wie das Papier. Unterlängen bleiben erhalten. Die Bewegung in der Höhe entfällt. Der Schalter im Stilmenü stellt auf Wunsch die ursprünglichen Größen und Positionen wieder her.

Debug-Build, 176 JVM-Tests und PersonalExportTest im Emulator API 37 erfolgreich. Dieselbe Profilvorlage Notizen.json, Revision 1, Seed 35. Alle 480 sichtbaren Zeichen gegen die Eingabe geprüft. Alle 14 Grundlinien liegen innerhalb von 0,001 pt auf dem 5-mm-Raster. Die zweite Textzeile beginnt auf der Linie bei 208,346 pt. Tabellenrahmen und Uhrzeiten blieben erhalten.

# HANDWRITING · Papier im Originalformat · 23.12.2026

[Karierte Ausgabe 5](test_files/test_5_ki_kariert.pdf) · [Android-Vorschau](test_files/KI5/Kariert-Android.png) · [Papierauswahl](test_files/KI5/Papierauswahl.png)

Unter „Stil ändern“ lässt sich im Originalformat das Papier pro Dokument auswählen. Original, liniert, kariert und gepunktet sind unabhängig vom Neuumbruch gespeichert. Bestehende Dokumente behalten standardmäßig den Originalhintergrund. Das Muster liegt unter den ursprünglichen Grafiken und der Handschrift. Deckende PDF-Flächen können es verdecken.

Debug-Build, 175 JVM-Tests und PersonalExportTest mit den Argumenten personal=yes, trace=yes, squared=yes erfolgreich. Auf Medium Phone API 37 alle vier Optionen durchgeschaltet und die gespeicherte Auswahl nach Neustart geprüft. Ausgabe mit Notizen.json, Revision 1, Seed 35. In MuPDF 42 senkrechte und 59 waagerechte Linien mit 5 mm Abstand gemessen. Alle 789 bisherigen Zeichen- und Grafikpfade unverändert.

# HANDWRITING · Importiertes Schriftprofil und Android-Neusatz · 22.12.2026

[Ausgabe 5](test_files/test_5_ki_ausgabe.pdf) · [Vorher und nachher](test_files/KI5/Vergleich.pdf) · [Scan und Zeichen](test_files/KI5/Formen.png) · [Importprofil](test_files/KI5/Notizen.json) · [Schalter](test_files/KI5/Schalter.pdf) · [Zweiter Export](test_files/KI5/Zweite-Ausgabe.pdf) · [Prüfbericht](test_files/KI5/Bericht.md)

**Quelle und Umfang.** `HANDWRITING_Testtext.pdf` war nicht auffindbar. Wie bei Ausgabe 3 diente die unveränderte `test_files/test_1_suppose.pdf` als Quelle. SHA-256 `949d5578eb64a8750401227200a0d0178f6c4f514dd012a7c5079940cbf5415e`. Das Profil wurde in Codex aus `test_1_schrift.pdf` und den geprüften Stiftmitten aus KI4 erstellt. Keine externe API, kein Hochladen. Die automatische KI-Profilerstellung aus freien Notizen auf dem Gerät bleibt offen. Der Scan belegt weder Stiftfolge noch Druck. Die Zuordnung zum Nutzer und die subjektive Ähnlichkeit sind nicht bestätigt.

**App.** Unter „Handschrift einrichten“ öffnet „Schriftprofil importieren“ den Android-Dateidialog. `TraceProfile` prüft die begrenzten Vektordaten und legt eine neue lokale ID an. Der vorhandene Profilspeicher verwaltet Revision und Auswahl. Sichtbare Unterschiede von Deckkraft und Breite in V3 entstanden durch uneinheitliche Scanmasken und den Wechsel zur ergänzten Form des W. Vektoren nutzen nun durchgehend deckende Tinte mit einer variablen Kontur. Bei Masken ändert Inkflow lokal die Kanten. Die Vorschau unterscheidet Proben, Annäherungen und freizugebenden Systemersatz.

**Layout.** Neue Importe verwenden Render-Version 4. `GridReader` erkennt vollständige, nicht gedrehte Tabellenraster mit auswählbarem Text. `PageLayers` entfernt nur sicher zugeordnete Linien aus der Hintergrundkopie. `TextLayout` speichert die Grenzen und liest weiter Version 1. `Typeset` ordnet Zeichen in Zeilen und Zellen an, reduziert zunächst die Wortabstände und kann Zellinhalt umbrechen sowie Zeilenhöhe ergänzen. Unlösbare Überläufe sperren den Export. `PaperPainter` zeichnet für Vorschau und PDF dieselben Konturen und Rahmen. Bilder und unsichere Bereiche bleiben erhalten, reine Bildseiten werden nicht automatisch neu beschriftet.

**Abnahme.** Medium Phone, API 37, Flugmodus, Profil `b46542ab-9730-438a-83df-c62e47dfa165`, Revision 1, Seed 35. Profil über den Systemdialog eingelesen, vor dem ersten und zweiten Export Prozess beendet und wieder geladen. Die importierte JSON ist nicht Teil der APK. Im Nachttext 442 von 480 Zeichen aus nachgezeichneten Proben, 38 ergänzt, kein Systemersatz. 19:30, 20:00 und 20:15 stimmen in den drei Zellen, die 9 ist geschätzt. Im zweiten Dokument 136 von 147 aus Proben, 11 ergänzt. Alle 20 Zellen beider Dokumente verglichen. Acht beziehungsweise neun neue Vektorlinien und keine sichtbaren alten Rahmen. PDF in MuPDF und im Android-Viewer der Docs-App kontrolliert. Beim erneuten Speichern über die Oberfläche identische Rasterung bei dreifacher Auflösung.

**Tests.** Offline-Build mit `:app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest`. 174 JVM-Tests erfolgreich, darunter 32 Kombinationen der Schriftoptionen, Profilgrenzen, Neuöffnung und Umbruch mit Zeilenwachstum. Die Prüfung deckte eine trotz Pause aktive Zufallsauswahl sowie beim JSON-Rundlauf wechselnde Zeitstempel auf. Beide Ursachen behoben. AndroidJUnitRunner meldete `OK (32 tests)`, darunter der im Standardlauf bedingte PersonalExportTest. Diesen mit privaten Eingaben für beide Exporte gesondert ausgeführt. Im Stilmenü Neigung, Bewegung und automatische Wiederaufnahme geprüft. Das verbundene Galaxy A51 blieb unverändert.

# HANDWRITING · Persönliche Schriftformen · 21.12.2026

[Version 3 als PDF](test_files/test_3_ausgabe.pdf) · [Vergleich mit identischen Ausschnitten](test_files/V3/Vergleich.pdf) · [Vorschau](test_files/V3/Vorschau.png) · [Android-PDF-Viewer](test_files/V3/Android-Viewer.png) · [Neuer Absatz](test_files/V3/Absatz.pdf)

**Separater Test mit echten Notizausschnitten.** `HANDWRITING_Testtext.pdf`, `test_1_ausgabe.pdf` und das ursprüngliche Profil mit seiner Revision fehlen. Verwendet wurde dieselbe unveränderte [test_1_suppose.pdf](test_files/test_1_suppose.pdf) wie im zweiten Versuch. Die beiden Seiten [test_1_schrift.pdf](test_files/test_1_schrift.pdf) enthalten mathematische Notizen. Weder die Identität des Schreibers mit der Person aus dem ersten Versuch noch die Ähnlichkeit zu Ausgabe 1 lassen sich belegen. Es gibt keinen durchgehend handgeschriebenen deutschen Vergleichsabsatz. Aus dem Scan sind Konturen und Abstände sichtbar. Druck, Bewegungsfolge, Schreibtempo und Abheben des Stifts wurden nicht gemessen.

### Warum Ausgabe 2 gleichförmig aussah

Die [Prüfung der 480 sichtbaren Masken](test_files/V3/V2-Formen.tsv) gleicht deren Alpha-Prüfsummen mit dem Zeichenprotokoll, dem gespeicherten Sky-Profil und der Herkunft der Testvorlage ab. Im damaligen Test erzeugte `writeDemoSheet` die Schriftprobe mit der eingebetteten Schrift Caveat. Die App importierte die Vorlagenfelder regulär als `SAMPLE`. Diese Kennzeichnung gibt den Importweg an und beweist keine menschliche Herkunft. Von 55 verwendeten Zeichen hatten 54 genau eine sichtbare Form. Nur beim kleinen s waren drei Masken im Einsatz. Das gilt auch für die 29 Titelzeichen und die 15 Stellen der Uhrzeiten, die vollständig aus der Testvorlage stammten. Keine Systemersatzschrift, keine Annäherungen, keine gescannten Notizbuchstaben. Die feste x-Höhe, die starke Angleichung an eine mittlere Strichbreite und die eng begrenzte Variation verstärkten den Eindruck.

### Gemeinsamer App-Pfad

- `StudioModel.prepareInput` verwendet für neue PDF-Importe Render-Version 3. Gespeicherte Dokumente behalten ihre Render-Version. Bestätigte Einzelbuchstaben aus sauber getrennten Notizwörtern können ihre Wortposition und benachbarten Buchstaben speichern. Die neuen Felder sind optional.
- `WordForms` bevorzugt passende Nachbarn und Wortpositionen. `SequenceMatcher` prüft ganze Wortformen und belegte Verbindungen gegen den verfügbaren Platz. Zu breite Varianten scheiden einzeln aus. Fehlt eine passende Verbindung, bleiben die Einzelzeichen getrennt. Es werden keine Verbindungslinien erfunden.
- `OpticalInk` berücksichtigt die Maße vergleichbarer Notizausschnitte. Sie beeinflussen das Verhältnis der Kleinbuchstaben zu den Oberlängen. Eine Korrektur der Strichstärke greift in Version 3 nur bei extremen Abweichungen. `LetterDrafts` kann vorhandene Umlautpunkte oder einen klar getrennten persönlichen i-Punkt für einen Umlaut verwenden. Die Ableitung bleibt gekennzeichnet.
- `NaturalWriting` erzeugt langsame, zusammenhängende Änderungen innerhalb der Zeile und des Worts. `LineFit` berücksichtigt die Konturen auf acht Höhen, Satzzeichen und den verfügbaren Wortbereich. Fehlende Ziffern belegen ihren Platz innerhalb der Zahl. Vorschau und Export verwenden dasselbe Layout über `PaperPainter`. Bei geringer Abdeckung zeigt die Vorschau zusätzlich den Anteil aus Proben. Systemersatz erfordert eine Freigabe.
- Weder die Schreiblogik noch der PDF-Export kennen konkrete Wörter oder Uhrzeiten dieser Testdatei. Verarbeitung und Messung liefen lokal.

### Testprofil und Herkunft der Ausgabe

Die [86 Zuordnungen](test_files/V3/Proben.tsv) beschreiben manuell geprüfte Ausschnitte der Notizseiten mit Seitenzahl, Rechteck bei vierfacher PDF-Auflösung, Zeichenfolge, Quellwort und Index. Der Instrumentierungstest liest diese Bereiche aus der gerenderten Eingabe und ruft `NoteLine.crop`, `sample`, `learn` und `saveProfile` auf. Die Zuordnung ist eine Testvorbereitung außerhalb der normalen Notiz-Auswahloberfläche. Es wurden keine Ausschnitte in die Ausgabe montiert. Der anschließende Export lief über das Android-Teilen eines PDF-Inhalts-URI, die reguläre Vorschau, die explizite Freigabe der Ersatzschrift, „PDF speichern“ und den Android-Dateidialog. Geprüft auf Medium Phone, API 37, Flugmodus, Profil `b59f6e68-d1c9-497f-a197-6d43458d0c14`, Revision 1, Seed 35, Natürlichkeit 0,8, Originalformat 100 %.

| Bereich | Notizproben | Annäherungen | Systemersatz |
| --- | ---: | ---: | ---: |
| Titel | 27 | 2 | 0 |
| Überschriften | 45 | 4 | 0 |
| Fließtext | 264 | 15 | 4 |
| Tabelle ohne Uhrzeiten | 92 | 12 | 0 |
| Uhrzeiten | 14 | 0 | 1 |
| **Gesamt** | **442** | **33** | **5** |

Die Zählung umfasst 480 Zeichen ohne Leerraum. 427 Notizmasken bilden 442 Zeichen ab, darunter 15 zweibuchstabige Formen aus den Notizen (10 × in, 2 × on, 2 × ll und 1 × it). Für 14 Zeichen wurden jeweils mehrere echte Varianten sichtbar, darunter fünf e- und vier s-Formen. Für ch, sch, ei und st war kein sicher trennbarer Ausschnitt bestätigt. Vier Umlaute entstanden aus persönlichen Formen, 29 Buchstaben sind angepasste Caveat-Annäherungen. Für die Ziffer 9, beide Anführungszeichen und zwei Fragezeichen wurde die Systemschrift freigegeben. Die Tabelle enthält exakt **19:30, 20:00 und 20:15**. Die 9 in 19:30 fehlt in der Notizprobe. Ein weiterer bestätigter Ausschnitt mit der 9 würde den Wechsel im Zeitfeld vermeiden.

### Abnahme

- [Vergleich](test_files/V3/Vergleich.pdf), Seite 1, stellt die archivierte Ausgabe 2 der neuen Version 3 gegenüber. Auf Seite 2 verwendet der [Kontrolllauf mit Renderer 2](test_files/V3/Kontrolle-V2.pdf) dasselbe Notizprofil wie Version 3. Der deutlichste Unterschied gegenüber Ausgabe 2 stammt von der echten Probe. Im Kontrolllauf sind die Änderungen dezenter, etwa im Verlauf der Grundlinie, in den Kleinbuchstabenproportionen und beim Abstand zwischen 1 und 9. Der Text ist lesbar. Ein genereller Lesbarkeitsgewinn gegenüber der sauberen synthetischen Vorlage ist nicht belegt. Bei Vergrößerung bleiben raue Scankanten und einzelne dünne Striche sichtbar.
- Seite 3 zeigt [neue Eingabe](test_files/V3/Neuer-Absatz.pdf), [Ausgabe](test_files/V3/Absatz.pdf) und einen echten Notizausschnitt. Keine der deutschen Wortformen wurde als ganzes Wort vorgegeben. 97 von 109 sichtbaren Zeichen stammen aus Notizen, 12 aus Annäherungen, kein Systemersatz.
- [Zeichenprotokoll](test_files/V3/Export.tsv) und `python verification/personal_export.py` mit PyMuPDF prüfen für die drei Läufe die sichtbaren Masken über den SHA-256-Wert des Alphakanals, Größe, Platzierung und die Codes der Ersatzzeichen. Alle 460 Masken der Hauptausgabe passen zum Vorschauprotokoll. Kein ausgelassenes Zeichen, keine gemeldeten Überläufe oder Kollisionen. Alle acht Tabellenzellen, sieben Vektorelemente und das Seitenformat stimmen mit der Eingabe überein. Sichtprüfung zusätzlich im Google-PDF-Viewer. Ausgabe `test_files/test_3_ausgabe.pdf`, 404.121 Bytes, SHA-256 `b0980bfab568decb6db67421e88dba13ab1395aa7278745c04174761d5f0a030`.
- Eine Wiederholung auf dem neu gestarteten Emulator mit erneut eingelesenen Notizausschnitten und Seed 35 ergab identische Formen und Koordinaten. Mit dreifacher Skalierung in MuPDF waren die beiden gerenderten Ausgaben pixelgleich.
- Debug-App, Android-Test-APK, 171 lokale Tests und 32 reguläre Android-Tests bestanden. Zusätzlich `PersonalExportTest.sharePreviewSave` für den geteilten Haupttext, den Kontrolllauf und den neuen Absatz. Lint meldet 0 Fehler und 36 Warnungen. Das angeschlossene Telefon und die RC2-Artefakte blieben unverändert.

---

# HANDWRITING · Schriftbild im Originalformat · 21.12.2026

[Android-Export](test_files/test_2_ausgabe.pdf) · [Vergleich bei gleichem Zoom](test_files/Vergleich/Vergleich.html) · [Kontrolllauf](test_files/Vergleich/Kontrolle.pdf) · [Vorschau](test_files/Vergleich/Vorschau.png) · [Export im Android-Viewer](test_files/Vergleich/Export-Viewer.png)

**Separater Test mit Ersatzprofil.** `HANDWRITING_Testtext.pdf`, `test_1_ausgabe.pdf` und das damals verwendete Profil samt Seed und Revision waren nicht verfügbar. Die vorhandene [test_1_suppose.pdf](test_files/test_1_suppose.pdf) enthält den geforderten Titel, Text und die drei Zeiten. Sie ging unverändert an Android, SHA-256 `949d5578eb64a8750401227200a0d0178f6c4f514dd012a7c5079940cbf5415e`. Eine Identität mit der angeforderten Datei ist nicht belegt. `test_1_schrift.pdf` enthält zwei Seiten mathematische Notizen. Auf dem Galaxy A51 reichte das vorhandene Einzelzeichen für diesen Text nicht aus. Die Installation auf dem Telefon und das archivierte RC2-Paket blieben unverändert.

### Ursachen und Änderungen

- Beim Vorlagenimport konnte die Breitenbegrenzung eine breite Probe auch in der Höhe verkleinern. Bei Notizen ersetzte eine zweite Größenberechnung die Einzelzeichenmaße. Die bisherige Anpassung an die gedruckten Einzelbreiten und eine zusätzliche vertikale Variation verstärkten den Unterschied. `Ink.glyph` und `NoteLine.sample` teilen sich jetzt die Einzelzeichenmaße. Die häufigen Kleinbuchstaben haben eine x-Höhe von 74 % der PDF-Versalhöhe. Unterlängen reichen unter die Grundlinie. Bei getrennten Punkten misst die App auch den Buchstabenkörper.
- Für das Originalformat ab Render-Version 2 normalisiert `preparePaper` eine Kopie der Masken und Vektorproben. `OpticalInk` entfernt transparente Ränder, schätzt die Strichbreite aus Fläche und Umfang in Ausgabegröße und korrigiert nur Ausreißer an den Kanten. Bei starken Abweichungen bevorzugt die App passende Varianten. Kleine Ausschnitte aus Notizen erhalten ein feineres Kantenraster. Die gespeicherten Proben bleiben erhalten. Angenäherte Zeichen verwenden dieselben Maße. Bei erlaubter Ersatzschrift skaliert `PaperPainter` die sichtbaren Schriftgrenzen für lateinische Buchstaben, Ziffern und gängige Satzzeichen.
- `PositionReader` berücksichtigt neben Leerzeichen auch Positionslücken ab 0,18 em auf derselben Grundlinie. `SequenceMatcher` und `LineFit` trennen Wörter und Spalten an den Ankern. Die horizontale Anpassung ist auf 80 bis 110 % begrenzt und unabhängig von der persönlichen Variation. Die Höhe bleibt pro Textgröße konstant. Platzmangel wird seitenbezogen angezeigt und blockiert die Ausgabe. Die ursprüngliche PDF-Ebene bewahrt die Linien. Die App erkennt keine beliebigen Tabellen semantisch, hier trennen die ursprünglichen Zellpositionen die Inhalte.
- Alle 15 Stellen der drei Zeitangaben kommen aus PDF-Textankern. Im ersten Versuch mit der alten Demo-Vorlage gehörten auch die druckschriftartigen Ziffern zum Profil. Der Testgenerator hatte sie mit Androids Standardschrift vorgegeben. Die aktualisierte Testvorlage nutzt auch für Ziffern und Doppelpunkt Caveat. Die App fügt keine Zeiten ein. Bei fehlenden Zeichen nennt die Vorschau Ziffern und Doppelpunkt vorrangig und bietet Ergänzen oder die Freigabe der Ersatzschrift an. Einzelne Ziffern und der Doppelpunkt können jetzt auch aus Notizen übernommen werden.

### Vergleich und Nachweise

Die bisherige App auf Basis von `1586761` und der neue Stand nutzten im Kontrollvergleich dieselbe [Sky-Profil-Datei](test_files/Vergleich/Sky-Testprofil.json) mit SHA-256 `113a531a587c37a8c1612245efb7b052cbed7684dc35c46f479b0d276def1aff`. Das synthetisch ausgefüllte Vorlagen-PDF wurde über `PdfInput.samples` eingelesen. Profil `sky-test`, Revision 1, Seed 35, Natürlichkeit 0,8, Render-Version 2, Originalformat 100 %. Gerät war der Android-Emulator Medium Phone, API 37, im Flugmodus. Die Kontroll-PDF wurde dafür neu exportiert. Beide Dateien wurden bei gleicher Seitenbreite im Google-PDF-Viewer auf Android und mit MuPDF geprüft. Der separate Vorversuch mit dem älteren Demo-Profil hatte im bisherigen Code bei 100 % fünf Platzmeldungen, im neuen Code keine.

| Messung im Ersatzprofil | Kontrolllauf | Neue Ausgabe |
| --- | ---: | ---: |
| Buchstabenabstände im Titel | 1,25–5,95 pt | 1,66–2,44 pt |
| Wortabstände im Titel | 8,43–11,07 pt | 8,04–8,83 pt |
| Größter Buchstabenabstand bei 12 pt | 3,04 pt | 1,24 pt |
| Kleinster Wortabstand bei 12 pt | 3,62 pt | 3,34 pt |
| x-Höhe bei 12 pt | 6,14–6,43 pt | 6,38 pt |
| Relative Streuung der geschätzten Strichbreite bei 12 pt | 14,34 % | 7,26 % |

Die Messung verwendet die Alphamasken der Buchstaben und das Verhältnis der Standardabweichung zum Mittelwert. Sie misst keinen Stiftdruck. Titel, Überschriften und Absatz behalten ihre 25/15/12-pt-Hierarchie. Die Prüfung gleicht alle 480 sichtbaren Zeichen samt Groß- und Kleinschreibung mit den Importankern und dem Zeichenprotokoll ab. 480 Bildmasken, keine verbliebene Drucktextebene, alle sieben Vektorelemente unverändert. Kein Überschneiden der Zeilen oder der Zellränder. **19:30, 20:00 und 20:15** bestehen vollständig aus Profilproben. Beim gezielten Entfernen von `9` und `:` meldet die App genau diese beiden Lücken an vier Stellen.

Vorschau und Export verwenden dieselben Platzierungen in `PaperPainter.draw`. Der Wiederholungsexport nach dem Neuladen ist gerendert pixelgleich. Zwischen Canvas-Vorschau und Android-PDF-Rasterung gibt es kleine Unterschiede an den Kanten. Bei 1785 × 2523 Pixeln hat jeder dunkle Pixel (Grauwert unter 140) ein Gegenstück innerhalb von drei Pixeln in beiden Achsen. Die Bildschirmbilder sind im [Vergleich](test_files/Vergleich/Vergleich.html) umschaltbar.

### Zusatztest mit den Notizen und Regressionstests

Im [separaten Mischprofil-Test](test_files/Vergleich/Notizprobe.pdf) wurden über `Notebook.read`, die Ausschnittsauswahl und `NoteLine.sample` neun manuell zugeordnete Formen aus `test_1_schrift.pdf` übernommen. Die Zeichen `n u r s m 0 1 2 :` kommen an 126 Stellen aus den Notizen. Für die übrigen Zeichen, darunter 3, 5 und 9, blieb die Testvorlage aktiv. Profil `sky-with-notes`, Revision 2, Seed 35. Die kleinen Scanausschnitte zeigen bei starker Vergrößerung weiterhin Unterschiede in Kontur und Strichstärke. Die Streuung in diesem Mischprofil beträgt 15,02 %. Es ist keine Rekonstruktion einer vollständigen persönlichen Handschrift.

- `NightSkyTest` prüft den Höhenverlust einer 120 × 30 Pixel breiten Probe, Maskenränder, offene Innenräume, Ausreißervarianten, kleine Notizmasken und PDF-Wörter ohne Leerzeichencode. Mit der lokalen Testdatei prüft er zusätzlich alle Zeiten, fehlende Zeichen, Einzelmaße, das Neuladen und die erneute Ausgabe. Der Standardlauf ohne lokale Eingabe wurde ebenfalls geprüft.
- `assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` mit `-PHW_OCR=true -PHW_AUTH=false --offline` erfolgreich. 168 lokale und 32 instrumentierte Tests bestanden. Lint meldet 0 Fehler und 36 Warnungen. `git diff --check` sauber. Die Vergleichsseite wurde in Edge mit beiden Ansichten und dem Zoomregler geprüft.
- Zum Wiederholen im Debug-Testpaket die Eingabe in `cache/exports/night-source.pdf` und das gespeicherte Testprofil in `cache/exports/night-profile.json` im App-Cache von `com.handscript.app.debug` bereitstellen. `NightSkyTest.originalFormat` mit Seed 35 und Skalierung 1 liest beide Dateien und schreibt `night-result.pdf` und `night.tsv`. Für den optionalen Zusatzlauf `night-notes.pdf` und [night-cuts.tsv](test_files/Vergleich/night-cuts.tsv) danebenlegen und `-e notes yes` setzen. Der PDF-Export erfolgt im Test über die Android-App-Klassen. Der Systemdialog zum Speichern ist nicht Teil dieses Tests.
- [Prüfskript](verification/night_sky.py) mit PyMuPDF im Projektstamm ausführen. Die gespeicherten Zeichenprotokolle ordnen den Bildmasken die ursprünglichen Zeichen zu. Die PDF selbst enthält hier keine durchsuchbare Textebene. Die exportierte Datei hat 112.430 Bytes, SHA-256 `87bfd1bf96bb0eed782cca0d6961963401e401add4b1328637bfd5e699f1ad24`. Beim letzten Wiederholungslauf änderte sich nur die PDF-Dateikennung.

```powershell
python verification/night_sky.py test_files/test_1_suppose.pdf test_files/Vergleich/Kontrolle.pdf test_files/Vergleich/Kontrolle.tsv --control
python verification/night_sky.py test_files/test_1_suppose.pdf test_files/test_2_ausgabe.pdf test_files/Vergleich/Export.tsv
python verification/night_sky.py test_files/test_1_suppose.pdf test_files/Vergleich/Notizprobe.pdf test_files/Vergleich/Notizprobe.tsv
```

---

# HANDWRITING · Android RC2 · 20.12.2026

**Lokal abgenommen, Upload ausstehend.** [Release und Signierung](release/rc2/RELEASE.md) · [Prüfprotokoll](release/rc2/TESTS.md) · [Google Play](release/rc2/play/README.md) · [Pilotplan](PILOT.md) · [Testpaket](release/rc2/HANDWRITING-RC2-Pilot.zip)

- Basis `android_moudy` auf `ac03d3fdddbbce9e57441bc3856df2ba2b5c47ec` mit dem lokalen Marketingstand. RC1 unverändert archiviert. Versionscode auf 3 erhöht, Version 1.0.0, Offline-OCR aktiv, Online-Konto aus. Bei gleichzeitig fehlenden und angenäherten Zeichen bleiben Titel und erste Zeilen der PDF auf 320 dp bei 130 % sichtbar. „Namen entfernen“ erscheint nur noch mit gespeichertem Namen.
- Maßgeblich ist [HANDWRITING-1.0.0-3-unsigned.aab](release/rc2/HANDWRITING-1.0.0-3-unsigned.aab) mit 30.390.760 Bytes und SHA-256 `02bfddb8c98711d1c20770023a41946707248ab0d8b4adfa6535e93a8cf8d392`. bundletool validiert, abgeleitete Test-APK lokal v2/v3 signiert. Nur diese APK war mit Testschlüssel signiert. Das AAB bleibt unsigniert.
- Je 168 JVM-Tests in Debug und Release, 29 Android-Tests je auf API-37-AVD und Galaxy A51 in getrennter Debug-Installation bestanden. Der erste A51-Lauf mit ruhendem Bildschirm hatte vier UI-Fehler. Temporäre A51-Pakete nach erfolgreichem Abschluss entfernt. Je 0 Lint-Fehler und 49 unveränderte Warnungen. PDF-Prüfungen erfolgreich.
- Mit der Release-APK im Flugmodus auf dem Emulator Update von RC1 und Neuinstallation geprüft. Vorlage, Notizen mit OCR-Korrektur, Profil mit sieben Buchstaben, gültige Freigabe über Android Files, fehlendes Leserecht mit erneuter Auswahl, wartende PDF nach Prozessende, Original und neues Papier sowie beide Ausgaben im zweiten Viewer geprüft. DE/EN-Store-Unterlagen abgeglichen. Der Nutzertest mit eigener Handschrift steht aus.
- **Nächster Schritt** Der Kontoinhaber gleicht Paket, höchsten Versionscode und vorgesehenes Upload-Zertifikat in Play ab. Anschließend den zugeordneten Upload-Schlüssel außerhalb des Repository bereitstellen und nach Release-Anleitung signieren. Die vorliegenden Unterlagen benötigen außerdem Anbieter, Support und die bestätigte öffentliche Datenschutz-URL. Parallel den lokalen Pilot mit Einwilligung durchführen. Kein Push, Deployment oder Upload.

---

# HANDWRITING · Android RC 1 · 20.12.2026

## Verifizierter Abschluss · 20.12.2026

**Lokal geprüft. Upload blockiert.** [RC-Protokoll mit Signierbefehl](release/rc1/RELEASE.md) · [Testmatrix und PDF-Belege](release/rc1/TESTS.md) · [Play-Unterlagen](release/rc1/play/Console.md) · [Rundgang](Bilder_APP/index.html#rc1) · [Pilot](PILOT.md)

- Maßgeblich ist [HANDWRITING-1.0.0-2-unsigned.aab](release/rc1/HANDWRITING-1.0.0-2-unsigned.aab), 30.388.279 Byte, SHA-256 `0b643a5830792ef359591daf4da3e61e26d9dfce5000bf2a568f17a3e40cc40c`. Das AAB bleibt gemäß .gitignore lokal. Paket com.handscript.app, Code 2, Version 1.0.0, min 26, Ziel 36, R8, lokales gebündeltes OCR-Modell ohne aktiviertes Online-Konto. Keine Kamera-, Netzwerk- oder Billing-Berechtigung im Bundle. Kein produktiver Signierschlüssel verfügbar. Kein Push, Upload, Deployment oder Play-Release.
- Die Änderungen betreffen Gradle, Manifeste, Sicherungsregeln, die Debug-Quellensätze, AppModule und MainActivity, Studio, StudioModel, Welcome, Editor, NoteReview, Coverage, PageLayers, Datenschutzhinweise und Tests. Bereits eingelesene PDFs bleiben während der Einrichtung privat über einen Neustart erhalten. Mathefunktionen und unveränderte Seiten werden bei der Profilprüfung berücksichtigt. Der Neusatz warnt auch bei Bildern und Vektorlinien auf konvertierten Seiten. Schalter haben eine gemeinsame Beschriftung mit Zustand.
- Ab android `./gradlew.bat testReleaseUnitTest testDebugUnitTest assembleDebug assembleDebugAndroidTest lintRelease lintDebug bundleRelease --offline -PHW_OCR=true -PHW_AUTH=false --continue --max-workers=3`. 168/168 JVM je Variante und je 0 Lint-Fehler, 49 Warnungen. AndroidJUnitRunner 29/29 am API-37-Emulator (82,968 s) und 29/29 auf dem SM-A515F, Android 12 (198,619 s). Temporäre A51-Testpakete nach Sicherung der Ergebnisse entfernt. Bestehende persönliche Debug-App nicht ersetzt. Auf dem A51 mit der bildreichen 24-Seiten-Datei 29,060 s bis zur ersten gerenderten Bitmap einschließlich Import und 3,526 s für den privaten Export.
- bundletool 1.18.3 validierte das letzte AAB. APK mit lokalem Testschlüssel, apksigner v2/v3 und zipalign -P 16 geprüft. Code 1 mit Profil und Dokument aktualisiert. Danach Neuinstallation im Flugmodus. Notizvorschläge, Vorlagenimport, Vorschau, Speicherung auf Original und neuem Papier, Datenschutz- und Zugriffsgrenzen siehe Geräteprotokoll. TalkBack-Fokus bei 150 % und 360 dp Breite geprüft, keine Audioabnahme. Die letzte Version wurde für alle zehn Store-Aufnahmen neu gestartet bzw. frisch eingerichtet.
- Ab Repository mit PyMuPDF `python verification/check_rc.py`, `python verification/check.py --device-log release/rc1/reports/android-avd.txt` und `git diff --check` erfolgreich. Im Rundgang 66 unterschiedliche Aufnahmen und 17 PDF-Links. Die Berichte, R8-Zuordnung und synthetischen Ausgaben liegen unter release/rc1. Neu hinzugekommen sind verification/a51.gradle, rc_fixture.py, rc_store.py, play_graphics.ps1 und check_rc.py.
- **Nächster Schritt** Mit Einwilligung den Pilot mit echter Handschrift und Goodnotes beginnen. Parallel Paket, Code, Upload-Zertifikat und Kontovorgaben prüfen, Upload-Schlüssel außerhalb des Repository bereitstellen, Betreiber, Anschrift, Support und Datenschutz-URL ergänzen. SDK-Angaben für Data Safety bestätigen. Danach gemäß Release-Protokoll signieren und verifizieren. Für diese Offline-Version ist kein produktiver Supabase-Zugang erforderlich.

## Verlauf des RC-Auftrags

- Letzter Test am finalen AAB. Reines Mathematikprofil speicherte (5+3)=8 mit sieben Masken. Anschließendes Textblatt verlangte Buchstaben. Nach Home, Prozessende und Neustart dasselbe Profil mit Demo.pdf ergänzt. „Der Mond“ öffnete ohne erneute PDF-Auswahl. Release-Unterlagen und Store-Bilder geprüft. 29/29 A51 und 29/29 AVD inklusive TalkBack-Schalter. Die ältere Zwischenbilanz weiter unten ist damit abgeschlossen. Prüfsummen aller Übergabedateien unter release/rc1/SHA256SUMS.txt. Als Nächstes folgen der Pilot und die externen Freigaben wie oben beschrieben.

- TalkBack-Korrektur in NoteReview.kt. ToggleAccessibilityTest prüft einen einzigen beschrifteten Schalter und den Zustandswechsel. Neuer maßgeblicher Build 0b643a58… mit 30.388.279 Byte ersetzt 579bd2d0… im Übergabeordner. Je 168 JVM-Tests erfolgreich, 29/29 AVD. bundletool validiert, Update mit Erstinstallation 01:30:43 und Aktualisierung 01:33:06. Vorgängerdokument mit Profil geöffnet, TalkBack-Fokus nach der Korrektur aufgenommen. Als Nächstes A51 abschließen und Store-Fotos mit dem letzten Bundle prüfen.

- Mit RC-Vorstand 579bd2d0… im Flugmodus den geteilten Inhalt über Drehung, Home und am force-stop behalten. Originalvorlage über Dateidialog gesichert, extern synthetisch ein a eingetragen, 1 von 8 erkannt, mit Demo.pdf erweitert und ohne erneute Auswahl gespeichert. Ohne Leserecht Fehler und erfolgreiche Neuauswahl bei erhaltenem Profil. Zwei rasch geteilte Dokumente erschienen in der Historie. A51 erneut 28/28, Testpakete entfernt. 10 Store-Aufnahmen und vier gespeicherte PDFs mit check_rc.py geprüft. Kleines Display, 150 % und TalkBack geprüft. Beim Kontrollkästchen existiert zusätzlich zur Zeile ein zweites unbeschriftetes Ziel im Android-Baum. Nächster Schritt ist ein gemeinsames beschriftetes Steuerelement und ein letzter Neubau.

- RC-Build erfolgreich. 168/168 JVM je Debug und Release, Emulator 28/28, Lint je 0 Fehler und 49 Warnungen. bundletool 1.18.3 validierte release/rc1/HANDWRITING-1.0.0-2-unsigned.aab (30.385.572 Byte, SHA-256 579bd2d0b1e4c1d68d2dcca07d8f96a2cfa2815e4467a65ab6a796487f3630e5). Das R8-Mapping ist bytegleich mit den AAB-Metadaten. Test-APK mit lokaler Signatur v2/v3 und zipalign -P 16 geprüft. Update Code 1 auf 2 unter Beibehaltung der Erstinstallation 01:18:49 und Öffnen von „Meine Notizen“ mit „Meine Schrift“. Frische Installation im Flugmodus. 15 synthetische Zeilen, OCR-Vorschlag „Ioh sehreibe“ auf „Ich schreibe“ korrigiert, Auswahl als Wortformen gespeichert, Zeile ausgeschlossen, keine Einzelbuchstaben freigegeben. Als Nächstes Prozessende, echte Dateidialoge und Screenshots.

- Erster A51-Lauf mit isolierter App-ID 28/28. Zwischenstand direkt aus dem mit bundletool geprüften AAB auf API 37 über den Vorgänger installiert. Profil und gespeicherte Vorschau geöffnet. Nach Löschen des Profils blieb das Dokument mit Hinweis auf die fehlende Schrift erreichbar, danach einzeln gelöscht. check_rc.py bestätigt 2/4/5 pixelgleich, Tabellengeometrie, 69 bzw. 121 Masken, vier Papiere und sichtbare Varianten. Weitere Korrektur in StudioModel, Editor, Studio und PdfOnlyTest für Matheprofile mit unverändert übernommenen Textseiten. Anschließend erneute Testläufe und erneutes Update von lokalem Code 1.

- Erster API-37-Lauf 26/28. Beide Abweichungen in PositionTest betreffen echte Vektorobjekte (gefülltes Rechteck und Rahmen, in den Quell-PDFs geprüft), jetzt als mixed erwartet. Frische Android-PDFs in release/rc1/pdf. Das Zwischenbundle enthielt noch CAMERA aus main und MockAiSolver über Hilt. Kamera aus dem Hauptmanifest entfernt, unbenutzte Kamera-/Editoransichten, Mock-Anbindung und Abo nur im Debug-Build, ungenutzte Retrofit- und Logging-Abhängigkeiten entfernt. Neuaufbau mit getrennten Testpaketen, anschließend Bundle- und Pixelprüfung.

- StudioModel, Studio und MainActivity speichern wartende PDF-Daten privat und bereinigen sie beim Start. Coverage berücksichtigt Funktionen, PageLayers und Editor warnen beim Neusatz vor entfallenden Grafiken. Erweitert wurden PdfOnlyTest, SmokeNavigationTest, OfflineFlowTest und AcceptanceTest mit rc-layout.pdf. Erster Gesamtlauf scheiterte bei lintRelease am veralteten CAMERA-Entfernungseintrag. Entfernt, erneuter Test- und Bundle-Build sowie Gerätetests gestartet.

- SDK 36 r02 und bundletool 1.18.3 mit Anbieter-Prüfsummen geprüft. Vorheriges AAB mit SHA-256 2e40f115… als lokal signierte APK auf API 37 im Flugmodus installiert. Synthetisches Profil und Dokument „Meine Notizen“ für den Updatetest angelegt. Gradle 8.11.1 und AGP 8.9.2, Ziel 36, Version 1.0.0 (2). Kamera entfernt, Abo-Code nach debug verschoben, Auth-Link auf Netzwerkvariante begrenzt. Als Nächstes ausstehende PDF über Prozessende retten und Matheausdrücke testen.

- Beginn bei sauberem `android_moudy` auf `1ef496921240db1b5606b59060f0118d4a7fe927`. Keine AGENTS.md gefunden. JDK 21.0.13.1, SDK 35 und 37, Galaxy A51 mit bisheriger Debug-App, AVD Medium_Phone. Stand vom 19.12. geprüft. Vorherige Berichte folgen unten. Ziel ist das lokale OCR-Release ohne produktive Kontokonfiguration. Kein Upload-Schlüssel konfiguriert. Nächster Schritt ist die Umstellung des bisherigen Targets 35 auf API 36 samt Prüfung der OCR-Bibliotheken und des Manifests.

---

# HANDWRITING · Vereinfachter PDF-Ablauf · 19.12.2026

Ausgangspunkt war der saubere Stand `25e2c2e` auf `android_moudy`. [Rundgang mit sechs neuen Aufnahmen](Bilder_APP/index.html#pdf-start) · [Ein begonnenes Profil](Bilder_APP/54-Profil.png) · [Vorschau](Bilder_APP/55-Vorschau.png) · [Stil ändern](Bilder_APP/56-Stil.png)

## Was sich geändert hat

- In `presentation/studio/Home.kt`, `Welcome.kt`, `Studio.kt`, `Profiles.kt` und `NoteReview.kt` führt „PDF erstellen“ direkt zur Dateiauswahl oder zu „Meine Handschrift einrichten“. Die Profilkarte zeigt die Zahl der brauchbaren Einzelzeichen. „Schriftprobe ergänzen“ behält die bisherige Probe. Vorlagentypen folgen erst nach „Vorlage verwenden“. Erkennungsdetails und die Möglichkeit, das Blatt als getrenntes Profil zu speichern, sind aufklappbar. Keine Konto- oder Schreibpflicht.
- `handwriting/model/Coverage.kt` trennt die Eignung für Text und Mathematik. `StudioModel.kt` und `Studio.kt` merken sich die ausgewählte URI und den Buchstabenbedarf im Android-Zustand. Beim Übergang von einem Matheprofil zu einem Textprofil bleiben bereits gelesene Layoutdaten und Hintergrunddatei im laufenden Vorgang verfügbar. Erst nach abgeschlossener Profilspeicherung startet die Fortsetzung. `document/sample/Import.kt` unterscheidet fehlenden Dateizugriff beim Öffnen von anderen PDF-Fehlern.
- `Editor.kt` und `PdfLayout.kt` zeigen die umgewandelte Seite direkt im Originalformat. „PDF speichern“ bleibt sichtbar. „Stil ändern“ öffnet die Einstellungen für Schrift, Tinte, Papier und Variation. Hinweise zu Überläufen, Ersatzschrift und problematischen Seiten nennen die Seiten und den nächsten Schritt. Die früheren Reiter und die zweite Speichern-Aktion entfallen.
- Angepasst wurden außerdem `SmokeNavigationTest.kt`, `PdfOnlyTest.kt`, `README.md`, `Bilder_APP/index.html`, die Aufnahmen 51–56 und `verification/check.py`.

## Tatsächlich geprüfte Abläufe

Auf `Medium_Phone` mit API 37 im Flugmodus, deutscher App-Sprache und ohne Konto wurden synthetische Dateien über den Android-Dateidialog und „Teilen“ verarbeitet.

1. Ohne Profil „PDF erstellen“ gewählt, über „Vorlage verwenden“ die ausgefüllte allgemeine `verification/Demo.pdf` importiert und das Profil gespeichert. Die automatische Dateiauswahl öffnete die getippte Testdatei `Notiz.pdf`. Direkt aus der Vorschau im Originalformat gespeichert.
2. Aus der allgemeinen Vorlage mit einem einzigen eingetragenen „a“ ein Profil erzeugt. Eine getippte PDF per ACTION_SEND mit Leserecht geöffnet. „1 von 8 Buchstaben erkannt“ und „Schriftprobe ergänzen“ geprüft. Das ausgefüllte Blatt ergänzte dasselbe Profil. Revision 2 enthielt 124 unterschiedliche Zeichen und die ursprüngliche Varianten-ID des „a“. Die Vorschau der geteilten Datei öffnete sich ohne erneute Auswahl. „Stil ändern“ geöffnet, geschlossen und die PDF gespeichert.
3. Mit fertigem Profil erneut „PDF erstellen“ gewählt. Die Dateiauswahl führte direkt zur Vorschau und zum Speichern. Die drei über den Dateidialog gespeicherten Testausgaben wurden mit PyMuPDF geprüft. Jeweils eine Seite mit 595 × 842 pt, 38 Handschriftmasken für 38 Zeichen ohne Leerzeichen und keine verbliebenen Textoperationen.
4. Eine reine Mathematikvorlage mit Ziffern und zwei Klammern wurde als Matheprofil akzeptiert. Bei normalem Text verlangte die App Buchstaben. Nach Ergänzung über die allgemeine Vorlage öffnete sich die Vorschau. Vor und nach der Ergänzung blieb die ID der privaten PDF-Hintergrunddatei identisch. Die gemischte Ebenen-PDF erforderte eine Bestätigung für die Seiten 2, 4 und 5.

## Build und Gerät

- Unter `android` die Gradle-Aufgaben `testDebugUnitTest assembleDebug assembleDebugAndroidTest lintDebug` sowie `bundleRelease` mit `-PHW_OCR=true --offline --max-workers=3` ausgeführt. 165/165 JVM-Tests und 27/27 Android-Tests über `am instrument -w` im Emulator bestanden. Lint meldete 0 Fehler und 13 Warnungen. `python verification/check.py --device-log` mit dem aktuellen Emulatorprotokoll bestätigte die PDF-Referenzen, 56 Aufnahmen, 14 PDF-Links, APK, Bundle und Release-Berechtigungen. `git diff --check` blieb ohne Befund.
- Auf dem Galaxy A51 (SM-A515F, Android 12) die bestehende Debug-App per `adb install -r` aktualisiert und gestartet. Erstinstallation unverändert. SHA-256 der installierten APK und des Builds identisch (`a9cb8affaaf9a6515aff9a2619df2cc31651a6947ecf27dff92d548f6da5a6aa`). Dort zeigte das vorhandene Profil „1 of 8 letters recognized“. „Create PDF“ öffnete die Einrichtung mit „Add handwriting sample“. Die englische Sprache entspricht der Geräteeinstellung. Keine Testdaten auf das Handy übertragen. Keine Veröffentlichung.

**Grenzen.** Die Unterscheidung zwischen Text und Rechnung ist eine Heuristik. Ausgeschriebene Funktionen und gemischte Formeln können Buchstaben erfordern. Bei verlorenem Android-Leserecht muss die Datei erneut gewählt werden. Ein erzwungenes Prozessende mit entzogenem Leserecht wurde nicht simuliert. Die Qualität echter Goodnotes-Handschrift bleibt mit eigenen freigegebenen Beispielen zu prüfen.

---

# HANDWRITING · Schriftproben und getippte PDF · 19.12.2026

Ausgangspunkt war der saubere Branch `android_moudy` bei `80f8cee`. Lokal umgesetzt, auf dem Samsung Galaxy A51 installiert und ohne Veröffentlichung geprüft. [Anleitung](README.md) · [Sieben neue Aufnahmen](Bilder_APP/index.html#pdf-start) · [Originalformat](verification/Originalformat-Blau.pdf) · [Neues Papier](verification/Neues-Papier.pdf)

## Änderungen

- Unter `android/app/src/main` wurden `AndroidManifest.xml`, `presentation/navigation/AppNavigation.kt` und in `presentation/studio` die Dateien `Studio.kt`, `StudioModel.kt`, `Welcome.kt`, `Home.kt`, `Profiles.kt`, `NoteReview.kt` und `WordLibrary.kt` geändert. Einstieg über PDF mit Profilprüfung, zwei externe Probenwege, keine leere Dokumentanlage, keine manuelle Schreibfläche und kein geteilter Klartext als Inhalt. Onboarding, Konto, bestehende Dokumente und Profilrevisionen bleiben erhalten. Geteilte PDFs warten im ViewModel während der Einrichtung.
- `document/sample/Notebook.kt`, beide Varianten von `ScanReader.kt` unter `src/ocr` und `src/noOcr`, `LetterDrafts.kt`, `handwriting/model/Coverage.kt` und `HandwritingProfile.kt` verarbeiten Zuordnungsvorschläge, plausible Einzelzeichen, Unsicherheiten und Herkunft. Acht verschiedene echte Buchstaben oder acht Ziffern und Mathezeichen zusammen mit mindestens zwei Mathezeichen erlauben die Verwendung. Persönliche Umlautpunkte und Grundformen haben Vorrang. Weitere Schätzungen nutzen bei guter Abdeckung angepasste Caveat-Formen. Mathezeichen werden nicht erraten.
- `data/model/DocumentContent.kt`, `document/pdf/ReadingOrder.kt`, `PaperPainter.kt`, `handwriting/render/Paper.kt`, `PdfFormula.kt`, `presentation/studio/Editor.kt` und `PdfLayout.kt` verwenden dieselben Layoutdaten für Vorschau und Export. Originalpositionen sind Standard. Neues Papier bietet A4 und Letter, vier Papierarten, Ränder und Umbruch. Beide Modi unterstützen Profil, Tinte und Variation.
- `SmokeNavigationTest.kt`, `ProfilePdfTest.kt`, `PdfOnlyTest.kt`, `verification/check.py`, zwei PDF-Ausgaben, `Bilder_APP/44…50`, `Bilder_APP/index.html` und `README.md` dokumentieren und prüfen den Ablauf.

## Prüfung und Installation

- Debug-Build und alle 164 JVM-Tests jeweils mit und ohne `-PHW_OCR=true` bestanden. Mit OCR zusätzlich `assembleDebugAndroidTest`, `lintDebug` mit 0 Fehlern und 13 Warnungen sowie `bundleRelease` erfolgreich. Kein Upload. Die Warnungen betreffen Ressourcen, API-Stände, Speicherprüfung und mitgelieferte Bibliotheken.
- Auf dem API-37-Emulator bestanden alle 27 Instrumentierungstests. Abgedeckt sind unter anderem die Profilsperre, geteilte PDF nach Drehung, die beiden Vorlagen inklusive Mathe-Ergänzung, getrennte und verbundene Zeichen, geschätztes ä und q im Export, Vorrang für das nachimportierte ä, Vorschau und beide Ausgabearten. Die JVM-Tests prüfen zusätzlich Spalten, kurze Tabellenzeilen, die Formelerkennung und alte Dokumentdaten.
- Manuell im Emulator mit synthetischen Daten ohne Konto eine geteilte `Ebenen-Eingabe.pdf` über die Einrichtung mit `Demo.pdf` fortgesetzt. Beide Ausgaben im Dateidialog gespeichert. `verification/check.py --device-log` prüft die fünf Seiten einschließlich Bild, Tabellenlinien, Drehung und drei unveränderter Seiten sowie 69 Zeichen in blauer Tinte auf einer karierten A4-Seite. Galerie mit 50 unterschiedlichen PNGs und 14 PDF-Links geprüft. Bild-PDF als Inhalt abgewiesen. In der alten APK angelegtes Dokument „Archivtest2026“ nach Update unter „Zuletzt bearbeitet“ schreibgeschützt geöffnet.
- Auf dem Galaxy A51 (SM-A515F, Android 12) die OCR-Debug-APK mit `adb install -r` aktualisiert. Der Zeitpunkt der Erstinstallation blieb gleich. Der SHA-256-Wert der installierten APK stimmt mit dem lokalen Build überein (`3f9a6f219c07f6e5027e099dfa99c55fa5d51b09f1703aa72677fb087f06cd57`). Startseite, vorhandenes Profil mit einem echten Zeichen und Weiterleitung zu beiden Probenwegen auf dem Gerät geprüft.
- Auch auf dem A51 bestanden **27 von 27** Instrumentierungstests in 184 Sekunden. Getrennte App-ID `com.handscript.app.a51test` mit identischem Quellstand und OCR zum Schutz der vorhandenen App-Daten. Beide temporären Testpakete wurden anschließend entfernt. Danach Start, Prüfsumme und vorhandenes Profil erneut verifiziert.

## Offene Grenzen und nächster Schritt

Es lagen keine realen Goodnotes-Seiten vor. Die dreiseitige synthetische Mitschrift ergab 15 Zeilen. Die lokale OCR las „Ioh sehreibe“. „Ich schreibe“ ließ sich korrigieren und bestätigen. Die sieben verschiedenen Buchstaben reichten erwartungsgemäß noch nicht. Die optionale OCR liefert nur Beschriftungsvorschläge. Die Schrift selbst wird ohne generative KI zusammengesetzt. Verbundene Formen bleiben bei unklarer Trennung ganze Wörter. Geschätzte Formen sind Annäherungen.

Bei Prozessende kann erneutes Teilen erforderlich sein. Neues Papier übernimmt ausschließlich umwandelbaren Text und lässt nach Bestätigung problematische Seiten weg. Komplexe Spalten, Tabellen und Formeln im Originalformat prüfen. Für einfache, eindeutig markierte und vollständig belegte Formeln steht beim Neusatz der Mathematik-Renderer zur Verfügung.

Als Nächstes eine echte ausgefüllte allgemeine Vorlage sowie freie Notizen derselben Person jeweils als Goodnotes-PDF mit und ohne Textebene testen. Für dieselben Zeilen die Anzahl korrekt zugeordneter Einzelzeichen, die ausgeschlossenen Verbindungen und die Abweichungen geschätzter Umlaute vor und nach dem Nachimport vergleichen.

---

# HANDWRITING · Mitschriften ohne KI · 16.12.2026

**Stand 17:26** · android_moudy, Ausgangspunkt 9fe1676. Zu Beginn sauber. Lokal umgesetzt und mit synthetischen Daten geprüft. Keine Veröffentlichung. Frühere Abnahmen folgen als Archiv.

- [Anleitung](README.md#eigene-mitschrift-ohne-ki-verwenden), [Galerie 39–43](Bilder_APP/index.html#mitschrift), [dreiseitige Test-PDF](verification/Mitschrift-Demo.pdf) und [SAF-Ausgabe](verification/Mitschrift-Ausgabe.pdf). Die Seiten enthalten dieselben fünf mit Caveat gesetzten Zeilen als Bilder. Die reale Handschrift einer Person bleibt offen.
- **Mitschrift**. Unter `android/app/src/main/java/com/handscript/app` lesen `document/sample/Notebook.kt` und `NoteMatch.kt` bis zu sechs Seiten über PdfInput und den bestehenden PDF-Worker. InkList oder gerenderte Seiten, Projektion dunkler Pixel auf Zeilen und Spalten, einstellbarer Ausschnitt, vorhandener PDF-Text bei passender Zeilenzahl und Vergleich mit einem 24 × 12 Raster bestätigter Tintenproben. Eigene Beschriftung für unbekannte Wörter erforderlich. In NoteReview werden Wörter, bei klaren Zwischenräumen optional Einzelbuchstaben und geeignete Verbindungen gespeichert. Bei schlecht getrennten Zeilen oder gemischten Ink- und Bildseiten kann der flache Export helfen. Keine KI oder OCR im neuen Ablauf.
- **Profil und Ausgabe**. Optionale JSON-Felder für Wörter, Verbindungen und Ersatzformen. Versionsspeicher unverändert. PersonalForms und WordLibrary unterstützen je fünf Varianten und bis zu 300 verbundene Formen pro Profil. Wortkorrektur aus dem Editor mit Häufigkeitsliste, Stifteingabe, Löschen oder Ersetzen. SequenceMatcher priorisiert exakte Wörter und anschließend die längste Verbindung in beiden Textmodi. PDF-Anker müssen geometrisch zusammenpassen. LetterDrafts passt Caveat an verfügbare Breiten und Neigungsproben an. Die Vorschau kennzeichnet die Ersatzformen. Eigene Zeichen verdrängen sie. Keine freie Rekonstruktion unbekannter Handschrift oder automatische Verbindung aller Einzelbuchstaben.
- **Manuell am Medium_Phone API 37**. Schreibgeschützter Emulator im Flugmodus. Android-Teilen mit URI-Leserecht, 15/15 synthetische Zeilen. „Ich schreibe“ beschriftet und eine wiederholte Zeile vorgeschlagen. „sch“ separat gespeichert. Nach Prozessneustart den Text „Ich schreibe heute Ich schreibe schnell“ importiert, u, t, n, l angenähert und mit Androids Dateidialog gespeichert. Die Ausgabe enthält 14 platzierte Masken, darunter zwei wiederholte Wortbilder. SHA-256 `4fd42e1cc4b8e1dc20b2a016c740965f38693da63965be1e31ceb7c028054b2c`. Mit simulierten Stiftstrichen „Ich“ ersetzt, als neue Revision mit zehn Strichen bestätigt. Anschließend die zusätzliche halbautomatische Übernahme von sch, ch und ei im selben Profil geprüft. Der SAF-Export stammt vor dieser zusätzlichen Auswahl und vor der Korrektur.
- **Standard-Build**. Unter android `.\gradlew.bat testDebugUnitTest assembleDebug connectedDebugAndroidTest lintDebug bundleRelease --offline --max-workers=3 --continue` erfolgreich. 160/160 JVM einschließlich PersonalWritingTest und 23/23 Android einschließlich NotesTest. Der erste Test zur Teilwortextraktion erwartete die ganze Eingabe „sch“ ebenfalls als Teilwort. Mit „schu“ beide inneren Folgen „sch“ und „ch“ bestätigt. Lint im Offline-Lauf 0 Fehler und 13 Warnungen einschließlich der drei bekannten transitiven TLS-Hinweise. Kein erneuter Test der optionalen Auth-/OCR-Builds.
- `android/app/build/outputs/apk/debug/app-debug.apk` 36.578.539 Bytes, SHA-256 `23c5187861a2a2e1fcac059f0cb71977c7939da29b6be21d5d1cb53ef29aed59`. Unsigniertes `android/app/build/outputs/bundle/release/app-release.aab` 11.987.335 Bytes, SHA-256 `0820416aa17f83624ad0471d628d3454f3357502c34077f5d7d7ed4feabadc91`. Galerie mit 43 PNGs und zwölf PDF-Zielen, PDF-Referenzen und Release-Manifest geprüft.

**Wiederholen** im Projektstamm mit `$env:PYTHONPATH="$env:TEMP\hw-view"`, `python verification/check.py` und `git diff --check`. Die nächste reale Prüfung erfordert eigene, freigegebene Goodnotes-Seiten, bearbeitbar und flach. Vorgehen in [PILOT.md](PILOT.md#mitschriften-ohne-ki). Bei Fehlern zuerst `Notebook.lines`, `NoteLine.regions` und `NoteMatch.suggest` prüfen.

---

# HANDWRITING · Technische Abnahme am 16.12.2026

Branch android_moudy · HEAD 220b2f735a202b7672bbf90008ade55b2103d8cc · zu Beginn sauber, Änderungen des Nachtauftrags bereits in HEAD.

## Laufendes Protokoll, neuester Stand zuerst

**Abschluss um 02:26 · Lokal geprüft.** 156/156 JVM- und 22/22 Android-Tests im Standard-Build bestanden. Lint meldet 0 Fehler und 29 Warnungen. Debug-APK, unsigniertes Offline-Bundle, PDF- und Galerieprüfung sowie `git diff --check` erfolgreich. Kein Commit, Push, Deployment oder externer Upload. Alle neuen Ergebnisse liegen im Arbeitsbaum. Der Nachtauftrag weiter unten ist archiviert.

### PDF und Handschrift

- **Frisch exportiert.** Medium_Phone, Android 17 / API 37, x86_64, Flugmodus, schreibgeschützt mit `-read-only -no-window -no-snapshot -no-audio -gpu swiftshader_indirect`. Über Android-Teilen das synthetische Profil [Demo](verification/Demo.pdf) und die [Eingabe](verification/Ebenen-Eingabe.pdf) geöffnet. Originalpositionen, Vorschau, Neu mischen, Prozessneustart, Stilkorrektur, SAF und Google Docs PDF-Viewer auf allen fünf Seiten geprüft. [Neue Ausgabe](verification/Ebenen-Abnahme.pdf) aus Downloads per adb pull gesichert. SHA-256 `c4467ea30ca19fa5bffb7b11cdd689430af3d0f65c57edeb6bba37808909aa08`. Die frühere Ebenen-Ausgabe bleibt als Referenz erhalten. [Sprung](verification/Abnahme-Sprung.png), [Vorschau](verification/Abnahme-Vorschau.png), [Viewer](verification/Abnahme-Viewer.png).
- **Behoben** in `presentation/studio/Editor.kt`. Der Sprung änderte nur den Seitenindex. Jetzt scrollt PageView nach dem Laden zur skalierten Markierung, auch auf der bereits geöffneten Seite. Nach Neumischen blieb der Seed beim Neustart erhalten. 100 % sperrte die Ausgabe trotz Bestätigung der drei Originalseiten. Bei 90 % war eine weitere automatische Anpassung sichtbar und der Export freigegeben.
- **Messung** mit PyMuPDF an diesem Export. Seitenmaße, Drehung, CropBox, Bilder und Vektoren erhalten. Auf Seite 1 und 3 sind 65 und 4 Masken vorhanden, ohne verbliebene Textausgaben. Die maximale Grundlinienabweichung beträgt 0,119 bzw. 0,046 pt. Die linken Maskenkanten liegen bis 4,494 bzw. 2,798 pt vom Zeichenursprung entfernt. Die Kontur einer Handschrift kann abweichen. Seite 2 (Bild), 4 (Text-Clip) und 5 (gemeinsam verwendete Form) waren vor dem Speichern gekennzeichnet und blieben gerendert pixelgleich. Der zusätzliche Android-Test prüft eine sichtbar ausgeschnittene Schrift.
- **[Schriftvergleich](verification/Schriftvergleich.pdf)** mit sechs [Originalen](verification/Vergleich), Seed 35 und „So sieht es aus. So schreibe ich. Sie steht still.“ Je Modus feste Probe, wechselnde Proben ohne geometrische Variation und wechselnde Proben mit 80 % Variation. Nach JSON-Neuladen gleiche Glyphen, Positionen und Pixel bei erneutem Export. Zwischen den Einstellungen sichtbare Unterschiede. Einzelprobe und Mehrfachproben synthetisch geprüft. Auch der bestehende CompactTest prüft den Seedwechsel. Für eine Änderung der Paarabstände oder Normalisierung fehlte ein konkreter Befund.
- **Einzelmessung im Emulator** mit laufendem Docker, bereits geladenem Profil und `android/app/src/androidTest/assets/pages24.pdf` (18.734 Bytes, 24 Seiten, wiederverwendetes Bild 900 × 600, enge Tabelle). 3.197 ms Import inklusive privater Hintergrunddatei. 4.248 ms ab Importbeginn bis zur ersten mit PaperPainter auf Bitmap gerenderten Seite einschließlich Hintergrund bei zweifacher Auflösung. Der tatsächliche Compose-Bildschirmaufbau ist darin nicht gemessen. 1.039 ms Export bis zum Schließen der privaten PDF ohne SAF. [Ausgabe](verification/Vergleich/pages24-output.pdf) mit 319.502 Bytes. Test der Zellgrenzen und Nachbarmasken, Abbruch am Importbeginn und auf Exportseite 3, Neuöffnung nach Entfernen der Quelle und Kontrolle der temporären Dateien bestanden.

### Builds und Prüfkommandos

Alle vier Debug-APKs, Test-APKs und Release-Manifeste erfolgreich erzeugt. [Messprotokoll mit SHA-256](verification/build-matrix.json). Der gemeinsame Ausgabepfad enthält zuletzt die Standardvariante. Die Größen sind Einzelwerte dieser inkrementellen Builds.

| Variante | Debug-APK in Bytes | Netzwerk im Release | Android-Prüfung |
| --- | ---: | --- | --- |
| Standard | 36.578.539 | nein | 22/22 einschließlich AcceptanceTest sowie manueller SAF-Durchlauf |
| HW_AUTH | 36.667.562 | ja | 3/3 AuthTest und PDF-Hintergrund, zusätzlich 2/2 LiveAccountTest mit lokalem Testserver im separaten Debug-Build |
| HW_OCR | 75.006.573 | nein | 2/2 ScanTest und PDF-Hintergrund |
| HW_AUTH und HW_OCR | 75.006.573 | ja | 10/10 ScanTest, PositionTest, AuthTest und SmokeNavigationTest nach frischer Installation im Flugmodus. Start ohne Konto, erste OCR mit DE/EN, PDF und Navigation bestanden |

Alle Debug-Manifeste enthalten INTERNET, ACCESS_NETWORK_STATE, CAMERA und BILLING. Kein Release-Manifest enthält CAMERA oder BILLING. INTERNET und ACCESS_NETWORK_STATE sind dort nur mit Auth vorhanden. Alle Varianten besitzen eine eigene dynamische Receiver-Berechtigung. Nur für Standard wurde das Bundle erzeugt.

Ab `android` je Variante das erste Kommando mit den jeweiligen Flags ausgeführt. Auth erhielt `-PHW_AUTH=true -PSUPABASE_URL=https://auth.invalid -PSUPABASE_ANON_KEY=sb_publishable_synthetic`, OCR erhielt `-PHW_OCR=true`. Die beiden letzten Befehle liefen abschließend ohne Flags.

```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest processReleaseManifest --max-workers=3 --offline :app:dependencies --configuration releaseRuntimeClasspath
.\gradlew.bat testDebugUnitTest assembleDebug connectedDebugAndroidTest --max-workers=3 --offline
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug bundleRelease --offline --continue :app:dependencyInsight --configuration debugRuntimeClasspath --dependency bcpkix
```

Jeweils direkt nach Bau im Projektstamm `python verification/build_record.py standard` bzw. mit auth, ocr oder combined. Für die Vergleichsdateien vor dem Bauen bei Bedarf `python verification/acceptance_fixtures.py` ausführen. Nach Installation beider Debug-APKs per `adb install -r -t` auf dem Test-AVD mit `adb shell am instrument -w -e class com.handscript.app.AcceptanceTest com.handscript.app.debug.test/androidx.test.runner.AndroidJUnitRunner` die Android-Beispiele neu erzeugen. Vor Deinstallation mit `python verification/collect_acceptance.py` sichern. Die SAF-Datei separat über die App erzeugen. Ein späterer Aufruf von check.py prüft die gesicherten Referenzen.

- **Mathe-Test** zusätzlich acht isolierte Wiederholungen bestanden. Kein reproduzierbarer Timeout. Testablauf und 15-Sekunden-Grenze blieben unverändert.
- **TLS und PDF**. Die vier Release-Abhängigkeitsberichte und die Standard-Debug-Analyse zeigen PDFBox-Android 2.0.27.0 mit Bouncy Castle jdk15to18 1.72 (bcpkix, bcprov, bcutil). Drei TrustAllX509TrustManager-Hinweise in bcpkix. Prüfung per `javap -c -p` zeigt in JcaJceUtils$1 zwei leere Methoden und in $2 die leere Clientprüfung. Im App-Code keine eigene TrustManager- oder HostnameVerifier-Konfiguration gefunden. Der Kontoclient nutzt OkHttp 4.12.0. Keine Einträge für JcaJceUtils im R8-Mapping des Standard-Bundles. Daraus allein lässt sich das TLS-Verhalten eines ausgelieferten Auth-Builds nicht bestimmen. Keine Bibliothek geändert.
- **Standardartefakte** unter `android/app/build/outputs`. `apk/debug/app-debug.apk` hat SHA-256 `457bc96fbaba808e51baa23d02319b491a053363655634b174937399dfc8674a`. `bundle/release/app-release.aab` hat 11.904.406 Bytes und SHA-256 `ab296651dc7f6aca9d0fc14bb8c75453702f9b7812428dae5b3eeeb5ff117448`. Berichte unter `android/app/build/reports` in tests/testDebugUnitTest, androidTests/connected/debug und lint-results-debug.html.

### Server und verbleibende Abnahme

Zwei Läufe gegen lokales Supabase Auth, Mailpit und PostgREST erfolgreich. Migration 20261216010000 angewendet. Eigene Datensätze in beiden Tabellen angelegt und geändert, fremdes Lesen, Anlegen und Ändern verweigert. Der Löschhandler verwendete die Identität des gültigen Tokens auch bei abweichender ID im Request. Beide Konten und abhängige Zeilen nachweislich entfernt. Android prüfte gültige Links, erneute Verwendung und Sitzungswiederherstellung nach Prozessende. Ablaufmeldungen waren simuliert, die lokale PKCE-Frist wurde mit Testuhr geprüft. Die echte Wartezeit bis zum Ablauf eines Mail-Links bleibt offen.

**Offen** ist die Ausführung über das Supabase Edge Gateway. Die CLI blieb beim Einrichten stehen, HTTP 503. Die automatische Freigabeprüfung blockierte den manuellen Containerstart mit lokaler Servervariable. Der produktive Handler lief daher mit Deno auf Loopback. [Anleitung und Kommandos](supabase/README.md) für beide Pfade. Testbrücke, adb reverse, temporärer privater Schlüssel, Test-AVD und eigener Stack entfernt bzw. beendet. Docker Desktop blieb nach dem Start wegen anderer automatisch gestarteter Container aktiv.

**Nächster ausführbarer Schritt** im Projektstamm zur Referenzprüfung von [verification/check.py](verification/check.py).

```powershell
$env:PYTHONPATH="$env:TEMP\hw-view"
python verification/check.py
git diff --check
```

Für die ausstehende Integration den isolierten Teststack gemäß Anleitung mit funktionsfähiger Edge Runtime starten. Im Testverzeichnis `supabase functions serve delete-account` für `supabase/functions/delete-account/index.ts` ausführen. In einer zweiten Shell im Projektstamm mit den Lab-Variablen und ohne HW_LOCAL_DENO `python supabase/tests/local_stack.py` wiederholen. Für [PILOT.md](PILOT.md) fehlen zwei freigegebene Goodnotes-Exporte derselben ausgefüllten V2-Vorlage, bearbeitbar und flach. Die persönliche Wiedererkennbarkeit bleibt offen. Für weitere Gerätemessungen fehlt ein physisches Android-Gerät oder ein älteres Systemabbild.

### Zwischenstände

02:22 · Standard 3/3 weitere isolierte Math-Tests (5,475–6,399 s), danach Gesamtlauf mit 22/22 Android und Unit-Build grün. Unverändertes Timeout. Emulator beendet. Temporärer Supabase-Stack gezielt mit stop --project-id hw-sb-220b2f7-lab --no-backup entfernt. Keine übrig gebliebenen Projektcontainer oder Volumes. Docker Desktop läuft wegen anderer Container weiter. Zweiter Backend-Lauf mit wiederholtem Mail-Link und PKCE-Abweisung bestanden. Lint, Bundle, endgültiger Dateivergleich laufen.

02:19 · Auth allein 3/3, OCR allein 2/2, Kombination 10/10 mit ScanTest, PositionTest, AuthTest und SmokeNavigationTest. Vor kombiniertem Build beide eigenen Test-APKs entfernt, frische Installation und Start im Flugmodus. Fünf weitere einzelne Mathe-Läufe bestanden (5,162–5,630 s Testlaufzeit). Neue Prüfung der sechs Vergleichs-PDFs und der 24 Seiten inkl. Spalten- und Maskengrenzen bestanden. Offline-Berechtigungsprüfung im kombinierten Manifest erwartungsgemäß rot. Für den Abschluss Standardvariante wiederherstellen und separat prüfen.

02:16 · Reale Android-Bestätigung und Passwort-Reset zusätzlich im Auth-Debug-Build mit temporärer HTTPS-Testbrücke über adb reverse. LiveAccountTest#create und nach am force-stop #resumeAndDelete 2/2. Übertragung der echten Mailpit-Links per ACTION_VIEW, Wiederholung und simulierte otp_expired-Rückmeldungen abgewiesen. Account nach Neustart verifiziert, neues Passwort, Ab-/Anmeldung, Deno-Löschhandler und verweigerte Anmeldung. Die Testbrücke musste Connection: close senden, um bei HTTP/1.0 keine geschlossene Verbindung wiederzuverwenden. Der Produktclient blieb unverändert. Kein privater Schlüssel im Projekt. Als Nächstes Build-Matrix und wiederholter Mathetest.

02:13 · CLI 2.122.1 start und functions serve lieferten keine laufende Edge Runtime, /functions/v1/delete-account antwortete mit 503. Ein manueller Containerstart mit Übergabe der lokalen Serverumgebung wurde vor Ausführung von der automatischen Prüfung abgewiesen. Sichere Alternative mit Deno 2.9.9 auf Loopback und beschränktem Netzzugriff umgesetzt. supabase/tests/local_stack.py mit HW_LOCAL_DENO=1 erfolgreich. Zwei Konten, Mailpit, PKCE, Refresh, Logout, Reset, echtes PostgREST und produktiver removeAccount-Handler gegen lokales Auth. Login nach Löschung verweigert und Kaskaden mit separater lokaler Admin-Abfrage bestätigt. Vorläufe zeigten 404 bei erneuter Codeverwendung und 400 bei PATCH ohne Filter, Test entsprechend konkretisiert.

02:08 · Android AcceptanceTest 3/3 per am instrument. verification/collect_acceptance.py liest sechs neue PDFs, comparison.csv und timings.txt aus dem Debug-Cache. Schriftvergleich.pdf enthält Ausschnitte. Pro Satz 6 kleine s. Freier Umbruch nutzt 1/2/2 verschiedene s, Layout 1/3/3. Keine Überläufe. 24-Seiten-Messung mit Bildern und knapper Tabelle, 3197 ms Import, 4248 ms bis erste gerenderte Seite, 1039 ms Export. Abbruch beim Importstart und auf Ausgabeseite 3, Neuöffnung ohne Quell-PDF, keine zusätzlichen .part-/hw_in_-Dateien. Echte sichtbare Clip-Maske pixelgleich. Supabase-Migration 20261216010000 in lokaler Datenbank bestätigt. Nächster Schritt Mailpit, PKCE, PostgREST und Edge Function.

02:06 · verification/check.py wertet ausdrücklich Ebenen-Abnahme.pdf aus. 69 Masken, größte Abweichung zur Grundlinie 0,119 pt, linke Konturkante zum ursprünglichen Zeichenursprung 4,494 pt. 17 Zeichen in Tabellenzellen, Vektoren und Bilddaten erhalten, kein Text in get_texttrace auf 1/3, restliche drei Seiten pixelgleich. Der Clip der alten Fixture lässt nur eine blaue Fläche sehen, daher zusätzliche sichtbare Textmaske im neuen Test. Nächster Schritt Qualitätsvergleich und Zeitmessung.

02:04 · Editor.PageView verwendet nach der Größenmessung BringIntoViewRequester. Derselbe gespeicherte Entwurf nach APK-Update und Neustart wieder geöffnet. Erneuter Sprung auf derselben Seite zeigt rote Markierung, siehe verification/Abnahme-Sprung.png. Bei 90 %, Variation 80 %, Revision 1 und Seed -4621731518040089514 Export erlaubt. Android-Download via SAF, adb pull nach verification/Ebenen-Abnahme.pdf (60.582 Bytes). Vorschau und Docs-PDF-Viewer als Abnahme-Vorschau.png und Abnahme-Viewer.png. Docker Desktop erfolgreich gestartet, CLI 2.122.1 separat im TEMP, isolierter Stack im Aufbau.

02:01 · Standard-Debug im AVD API 37, Flugmodus, ACTION_SEND Demo.pdf und Ebenen-Eingabe.pdf. Nach Neumischen bei 100 % Überlauf Seite 1 (192,142) pt reproduziert. Status 2/4/5 sichtbar, Export trotz Bestätigung gesperrt. Fehler reproduziert: nach Scrollen bis zum Seitenende bewirkt „Zum ersten Überlauf“ auf derselben Seite nichts. Editor wechselt nur die Seitenzahl. Als Nächstes gezielt den markierten Bereich in die Ansicht holen und erneut über SAF prüfen.

Beginn 01:59. Kein AGENTS.md gefunden. README, PILOT, Fortschritt, check.py und Supabase-Anleitung geprüft. Git-Status und Diff leer. Ein AVD Medium_Phone. Kein angeschlossenes Gerät. Keine freigegebenen Goodnotes-Dateien in verification. Docker-CLI vorhanden, Engine-Pipe fehlt, Supabase-CLI fehlt. Nächster Schritt frischer SAF-Export mit dem Standard-Build.

# HANDWRITING · Nachtauftrag 16.12.2026

Branch android_moudy · Baseline cc25fa5f94f5c8caa17dacb9aea35e0a26114f7d · anfangs sauber · allein, keine Veröffentlichung.

## Jetzt

**Abschluss am 16.12.2026 um 01:51.** Aktueller Arbeitsbaum lokal geprüft. 156 JVM- und 19 Android-Tests sowie ein gesonderter Offline-OCR-Test bestanden. Debug-APK, unsigniertes Offline-Release-Bundle, Lint, SQL- und PDF-Prüfungen erfolgreich. Keine Veröffentlichung. Offen bleiben die echte Supabase-Abnahme und reale Goodnotes-Dateien. Die letzte Version ist im Arbeitsbaum, HEAD unverändert.

**Fortsetzung** Zuerst Git-Status, Diff und diese Datei prüfen. Für die nächste lokale Prüfung im Projektstamm `$env:PYTHONPATH="$env:TEMP\hw-view"` und `python verification/check.py` ausführen. Für die Serverabnahme in `supabase/functions/delete-account/handler.ts` bei `removeAccount` ansetzen. Reproduzierbar mit `node supabase/tests/delete-account.mjs`. Bei bereitstehender CLI und Docker im getrennten lokalen Testprojekt anschließend nach [Anleitung](supabase/README.md) `supabase start`, `supabase migration up --local` und `supabase functions serve delete-account` ausführen. Registrierung, Bestätigung, Reset und Löschung mit zwei Wegwerfidentitäten vollständig abnehmen. Für reale Schriftproben ist die nächste Stelle `document/sample/Import.kt`, `PdfInput.samples`. Testplan in PILOT.md.

### Ergebnis und Grenzen

- **0–1 verifiziert.** Arbeit im lokalen Arbeitsbaum, ohne Unteragenten, Commit, Push, Deployment oder Veröffentlichung. Kein AGENTS.md gefunden. Gradle-Modul `:app`, Temurin 21, compileSdk und targetSdk 35, minSdk 26. Test-AVD Medium_Phone, API 37 im Flugmodus, schreibgeschützt ohne Snapshots gestartet und nach Abschluss der Instrumentierung beendet.
- **2 implementiert und an synthetischen Beispielen verifiziert.** Android-Teilen → Originalpositionen → Vorschau → SAF → zweiter Android-PDF-Viewer. [Eingabe](verification/Ebenen-Eingabe.pdf) 21.219 Bytes, [Ausgabe](verification/Ebenen-Ausgabe.pdf) 60.592 Bytes. Alle fünf Seiten mit ihren Maßen und Drehungen, Bilddaten und sieben Vektorelemente der ersten Seite erhalten. Ersetzte Seiten 1 und 3 enthalten keinen extrahierbaren Originaltext. Seiten 2, 4 und 5 sind als Bildseite, Clip und gemeinsame Form gekennzeichnet und bei MuPDF pixelgleich. Vier Masken auf der gedrehten und beschnittenen Seite liegen im ursprünglichen Wortbereich. Beim synthetischen Profil war bei 100 % ein Überlauf auf Seite 1 bei (192,142) pt markiert. Bei 90 % konnte exportiert werden. Vorschauinnenbereich nach Neumischen, erzwungenem Prozessende und erneutem Öffnen pixelgleich. Dieser SAF-Export stammt vom Durchstich vor der späteren zusätzlichen Prüfung auf Zeilenüberschneidungen.
- **3–4 implementiert und synthetisch verifiziert.** NightWritingTest 5/5 mit Einzel- und Mehrfachproben, Wort- und Satzkontext, Großschreibung, Umbrüchen und parallelen Zeilen. CompactTest.demo vergleicht zwölf tatsächlich gerenderte Android-PDFs. Je eine und drei synthetische s-Masken in beiden Modi, identische Pixel nach JSON-Neuladen, andere Pixel bei Seedwechsel. Für diesen Vergleich im Positionsmodus werden synthetische Anker ohne Hintergrund verwendet. Die eigene Handschrift einer realen Person und die Wiedererkennbarkeit sind offen.
- **5 implementiert, lokal teilverifiziert.** Konto im Studio erreichbar, AuthTest 2/2 mit AndroidKeyStore und simulierten HTTP-Antworten. Online-Manifest mit Internet und Netzwerkstatus, ohne Kamera/Billing. Ungültiger Reset-Link kalt und warm im AVD abgewiesen. SQL-Migration unter PGlite 0.6.3 mit zwei UUIDs und anon inklusive Fremdzugriffen und Kaskade bestanden. Sieben HTTP-Szenarien des Löschhandlers bestanden. Echte Supabase-Auth, Mailbox, serverseitige JWT-Prüfung, reale RLS mit PostgREST und Deno-Funktion **extern offen**. Keine lokale Supabase-CLI, Docker Desktop gestoppt, keine erreichbare Instanz. [Konfiguration und Testablauf](supabase/README.md).
- **6 OCR-Prototyp separat verifiziert.** Gebündeltes lateinisches Modell, `-PHW_OCR=true`. 75.088.493 Byte Debug-APK bei diesem Versuch. ScanTest 1/1 im Flugmodus. Reines Bild mit DE/EN, gemessene Zeilenrahmen, Korrekturansicht und Textkopie manuell geöffnet. Bis sechs Seiten mit maximal 1.920 Pixeln an der langen Kante, Prüfbilder auf 800 Pixel reduziert. Kein Bildtextaustausch. [Rundgang mit 38 Aufnahmen](Bilder_APP/index.html#ebenen), davon zehn neue Android-Screenshots.

### Arbeitsbaum und Entscheidungen

- `document/sample/PositionReader.kt`, `PageLayers.kt`, `PdfWorker.kt`, `Import.kt` und `document/pdf/PaperPainter.kt` teilen sich die Arbeit. Im isolierten Prozess werden Textausgaben seitenweise entfernt und die restlichen Inhalte samt Ressourcen in eine private PDF kopiert. Die endgültige Handschrift wird als Form mit CropBox-, UserUnit- und Rotationsmatrix ergänzt. Keine weißen Rechtecke. Die Vorschau rendert den Hintergrund mit maximal 1.600 Pixeln Kantenlänge. Der Android-Renderer läuft im App-Prozess. Die Speichergrenzen sind unverändert, ein quadratisches Vorschau-Bitmap benötigt höchstens 10.240.000 Bytes für ARGB-Pixel. Gesamtspeicher und Laufzeit auf schwächeren Geräten bleiben zu messen.
- `StudioModel.read` persistiert die Layer-ID und Seitenstatus im Dokument. Die Kopie liegt unter `files/layers/<uuid>.pdf` und wird beim Löschen oder als verwaiste Datei beim Start entfernt. Quell-URI und unbereinigte Eingabedatei werden für das Wiederöffnen nicht benötigt. Abbruch vor dem Speichern entfernt die temporäre Kopie. Ungespeicherte Prüfdaten sind flüchtig. Problematische Form-XObjects, Clipping, nicht zuordenbare Zeichen und Bildseiten bleiben seitenweise erhalten und verlangen Bestätigung. Interaktive PDFs können abgelehnt werden. Keine Garantie für beliebige PDFs, komplexe Schriften, unsichtbare Ebenen oder Schnittmasken. Kein Verfahren zum Schwärzen.
- `DocumentContent`, `Glyph`, `Paper.kt`, `WordForms.kt`, `LineFit.kt`, `Editor.kt`, `PdfLayout.kt` und `Profiles.kt` verwenden kompatible JSON-Ergänzungen, Room bleibt auf Version 2. Bestehende Dokumente verwenden Render-Version 1. Bei Version 2 erhält nur eine zur Position passende Probe Vorrang, mit normaler Probe als Rückfall. Die Abstände reduzieren sich bis auf 20 %, danach verkleinert sich die ganze Wortgruppe höchstens um 6 %. Überlauf sperrt den Export, die App zeigt Seite und Bereich. Vergleich paralleler Handschriftbegrenzungen, keine vollständige Tabellen- oder Kollisionsanalyse für Grafik und Ersatzschrift.
- `MainActivity`, `presentation/studio/Studio.kt`, `Welcome.kt`, `Account.kt`, `auth/AuthRepository.kt` und `SessionVault.kt` trennen lokalen Namen von Auth und schützen PKCE und Sitzung über AndroidKeyStore. Die frühere Klartext-Debug-Sitzung wird entfernt. Der Online-Dialog sendet keine lokalen Dokumente oder Proben. Auth ist nur mit `-PHW_AUTH=true` und öffentlichen Einstellungen aktiv. Keine Service-Role in der App. Die Tabellen werden erst bei explizitem Anlegen gefüllt. Das Standard-Release bleibt offline. Die App bestätigt eine Kontolöschung nur bei erfolgreicher Antwort mit `deleted=true`.
- `ScanReader.kt` in den alternativen Source-Sets, `ScanReview.kt` und `ScanTest.kt` sind vom Positionsmodus unabhängig. `verification/layer_fixtures.py` erzeugt die neuen Test-PDFs. `verification/check.py` liest die gespeicherten Android-Exporte und die vorhandenen Testergebnisse. Die historischen 653 Zeichen stammen aus dem alten Layout-Beispiel.

### Prüfungen am 16.12.2026

Im Verzeichnis `android` mit `.\gradlew.bat` ausgeführt.

1. Baseline `:app:testDebugUnitTest --rerun :app:assembleDebug :app:connectedDebugAndroidTest :app:lintDebug :app:bundleRelease --offline --continue` erfolgreich. 151 Unit und 15 Android, 0 Lintfehler und 29 Warnungen.
2. `assembleDebug processReleaseManifest -PHW_AUTH=true -PSUPABASE_URL=https://auth.invalid -PSUPABASE_ANON_KEY=sb_publishable_synthetic --offline` erfolgreich. Manifest manuell geprüft. Separat `connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=com.handscript.app.AuthTest' --offline` und entsprechend PositionTest erfolgreich. Die Sonderfälle umfassen ﬁ mit ToUnicode, Private-Use-Zuordnung, Kontur, lokalen Grafik-Clip und schrägen Text bei 270°.
3. `connectedDebugAndroidTest -PHW_OCR=true '-Pandroid.testInstrumentationRunnerArguments.class=com.handscript.app.ScanTest'` erfolgreich. Gradle durfte das Modell herunterladen. Auf dem AVD war der Flugmodus vor Installation und Erstnutzung aktiv.
4. Erster Gesamtlauf `testDebugUnitTest assembleDebug connectedDebugAndroidTest lintDebug bundleRelease --offline --continue` mit 155/155 Unit, 18/19 Android. SmokeNavigationTest.insertMathAtSelection wartete 15 Sekunden auf √(9). Tastatur beim Öffnen der Symbolpalette ausgeblendet. Test unverändert. Stil-Miniatur aktualisiert jetzt auch beim Neumischen, Satzkontext über Seitengrenzen ergänzt.
5. Wiederholung `testDebugUnitTest assembleDebug connectedDebugAndroidTest --offline --max-workers=3` erfolgreich. 156/156 Unit und 19/19 Android, inklusive V1/V2, Ink, älterer Revision, Abbruch, Neuöffnung, Rotation, Freitext, Mathe und Kontorepository. Berichte unter `android/app/build/reports/tests/testDebugUnitTest/index.html` und `android/app/build/reports/androidTests/connected/debug/index.html`.
6. Im Projektstamm `node supabase/tests/delete-account.mjs` und mit `$env:NODE_PATH="$env:TEMP\hw-night-postgres\node_modules"` auch `node supabase/tests/rls.cjs` erfolgreich. Node 24, PGlite im temporären Verzeichnis.
7. `testDebugUnitTest assembleDebug lintDebug bundleRelease --offline --continue` erfolgreich. Lint 0 Fehler und 29 Warnungen wie bei der Baseline, darunter drei TrustAllX509TrustManager-Hinweise in der transitiven Bouncy-Castle-Bibliothek 1.72. Bericht `android/app/build/reports/lint-results-debug.html`. Die Abhängigkeiten und das TLS-Verhalten vor einem Online-Release gesondert bewerten.
8. Nach dem Bundle im Projektstamm `python verification/check.py` mit PyMuPDF 2.2 erfolgreich. Alle synthetischen Paare, Bild-PDF, 38 eindeutige PNGs, zehn PDF-Verweise, beide Gradle-Berichte, Archivintegrität und Release-Manifest geprüft. Standard-Release ohne Internet, Netzwerkstatus, Kamera und Billing. `git diff --check` erfolgreich mit Windows-Zeilenendenhinweis zu AuthRepository.kt.

| Lokales Artefakt | Bytes | SHA-256 |
| --- | ---: | --- |
| `android/app/build/outputs/apk/debug/app-debug.apk` | 36.667.562 | `ca1b95aa93d0f207afe98ff1494b1bcbada4c04725ba3fd945ad47ae04b36a33` |
| `android/app/build/outputs/bundle/release/app-release.aab` | 11.902.075 | `ceff007af1d3a2b31666eb9e55a655173c2c35e73e6a1dab0880b597f6f95e3e` |

Die Artefakte sind die Standardvariante ohne eingebettetes OCR-Modell und ohne aktive Auth-Konfiguration. Der getrennte OCR-Test und der Test des Netzwerk-Manifests sind oben dokumentiert. Ein kombinierter Netzwerk- und OCR-Build wurde nicht abgenommen.

## Archiv bis zum Nachtauftrag
# HANDWRITING · Fortsetzung
16.12.2026 · Branch android_moudy · HEAD d9d75e0875099cbc48a63b29f6f776e7e04834ca

Aktiv ist die externe Abnahme von Paket 5 und des PDF-Positionsmodus. Debug-APK gebaut, 151 Unit- und 15 Instrumentierungstests bestanden, Lint 0 Fehler und 29 Warnungen. V1 mit 117 Feldern und V2 mit 64, 126 bzw. 46 Feldern synthetisch geprüft. 28 Aufnahmen in Bilder_APP, davon 21–28 zum PDF-Modus. Galerie mit acht lokalen PDF-Links. Die App arbeitet offline ohne Kontopflicht. Die freiwillige Namenseingabe mit optionaler Gerätebestätigung ist keine App-Sperre. Der Emulator hatte keine Gerätesperre. Keine neuronale Erzeugung. Vergleich und Quellen in TECHNOLOGIE.md.

APK und unsigniertes AAB lokal. Die lokalen Änderungen sind uncommittet. Kein Upload, Kauf oder Play-Release. Vor dem Auftrag sauberer Arbeitsbaum. Das pauschale Leeren wurde durch die Ausführungsrichtlinie blockiert. Die alten Root-Dokumente, Backend-Dateien, Screenshots und Skripte wurden gezielt entfernt. Git, Android-Quellen, Wrapper, lokale SDK-Konfiguration und leere Ordner blieben erhalten. Git zeigt deshalb viele beabsichtigte Löschungen und neue unversionierte Dateien. Keine Fremdänderungen bei der Erstprüfung. Kein AGENTS.md und kein Plan-PDF gefunden.

## Nächster ausführbarer Schritt

Auf einem entbehrlichen Test-AVD in C:\handwriting\android die Methode PositionTest.coordinates in app/src/androidTest/java/com/handscript/app/PositionTest.kt mit `.\gradlew.bat connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=com.handscript.app.PositionTest#coordinates'` wiederholen. Danach in document/sample/Import.kt, PdfInput.positioned, eine freigegebene mehrspaltige Text-PDF mit dem synthetischen Testfall vergleichen. In PdfInput.samples eine echte V2-Goodnotes-Probe auf Basis von verification/Handwriting-Start.pdf zuerst bearbeitbar, dann flach importieren. Dazu fehlen zwei freigegebene Goodnotes-Exporte derselben handschriftlich ausgefüllten Vorlage. Anleitung und Sollwerte stehen in PILOT.md.

1. Echte Probe auf einem physischen Android-Gerät im Flugmodus prüfen. Profile speichern und neu öffnen, beide Eingabewege, visuelle Deckung, zweite Viewer-App und Goodnotes prüfen. Ergebnisse getrennt je Exportart festhalten.
2. Mindestens eine ältere Android-API, physisches Tablet, Stift und vollständigen TalkBack-Durchlauf mit Audio nachholen. Der lokal installierte Emulator ist Medium_Phone, API 37, x86_64, 2048 MB. Der alte Textparser wurde auch auf diesem Emulator direkt aufgerufen. Keine echte Ausführung auf API 26–34.
3. Stabilität, Datenschutz, Parser, Signierung, Play-Account, Geräte- und Pilotwerte mit Verantwortlichen nach PILOT.md klären. Figma-Verbindung und externe Zugangsdaten lagen nicht vor. Der navigierbare Compose-Ablauf ist die Referenz.

## Stand je Paket

| Paket | Stand | Einstieg und Nachweis |
|---|---|---|
| 0 | verifiziert | Temurin 21, Wrapper 8.10.2. Baseline 134 Unit-Tests, Debug-Build erfolgreich. |
| 1 | implementiert | document/sample/CompactSheet, Sheet, Register, InkMask, PdfWorker und PdfInput. Synthetische Seiten mit Crop, Rotation und InkList verifiziert. Echte Goodnotes-Abnahme blockiert. |
| 2 | implementiert | handwriting/storage/HandwritingProfileStore, data/local/ProfileHead, Room 1→2, DocumentContent und Glyph. Synthetische Migration, alte Revision und Wiederöffnung verifiziert. |
| 3 | implementiert | handwriting/render/Paper.kt, NaturalWriting.kt und document/pdf/PaperPainter.kt. Gemeinsame Positionen, Masken, Striche, SAF und Sharesheet. Beide synthetischen Pfade verifiziert. PositionReader, TextLayout und PaperPainter verarbeiten seitenweise Größen, Grundlinien und Positionen. Nachweis durch PositionTest und AnchorTest. |
| 4 | implementiert | MainActivity, presentation/studio/StudioModel, Studio, Design, Welcome, Home, Editor, Profiles und CropDialog. Die jüngste Designvorgabe führte zu einem hellen Hintergrund mit Indigoblau. Dokumentfarben bleiben erhalten. DE/EN, Drehung, Dunkelmodus, Schriftgröße und Touch stichprobenartig geprüft. TalkBack-Fokus per Tab auf Speichern, Titel und Text sowie Tastatureingabe sichtbar geprüft. Audio und Handballenerkennung offen. |
| 5 | in Arbeit | Lokale Tests und Builds siehe unten. Pilot und Veröffentlichung blockiert, Messblatt und Store-Entwurf in PILOT.md. |
| 6 | in Arbeit | Mehrere Profile, Wechsel echter Varianten, stabile Buchstabenvariation, Mathepalette, Lücken aus Editor, Text-/PDF-Empfang, Formelseite Beta und Lernkarten im Debug-Editor. Weitere Experimente offen, Abhängigkeiten siehe PILOT.md. |

## Verträge und Risiken

Quellen unter android/app/src/main/java/com/handscript/app. V2 in verification/Handwriting-Start.pdf, Handwriting-Komplett.pdf und Handwriting-Mathe.pdf. V1 in verification/template-v1.pdf. Keine gemischten Versionen pro Import. Die Dokumentoption naturalness speichert die Variationsstärke. Ältere Dokumente starten mit 0, neue mit 0,8. Keine Daten aus realen Proben. JSON v2 ergänzt Sprache, Revision, Richtung, Herkunft und transparente PNG-Masken. Room veröffentlicht den Kopf nach privatem Dateischreiben. Alte referenzierte Revisionen bleiben erhalten, unreferenzierte werden beim Start gesammelt. Profil-Löschung entfernt die Revisionen. Dokumente speichern Inhalt, Stil, Seed und Fallback. Ein abgebrochener Import beginnt neu. Kein WorkManager, keine eigene Verschlüsselung, kein Backup, keine Telemetrie. Details im README.

Offen bleiben insbesondere die Feldheuristik bei echten Handschriften, Sonderfälle der Textreihenfolge und Trennungen, komplexe Formeln, große Datenmengen und die externe Zielkopie bei fehlerhaftem SAF-Anbieter. Ein PDF-Export hat keine verifizierte durchsuchbare Textebene. Keine OCR. Dateien aus unbekannter Quelle vor Veröffentlichung weiter absichern. Der ältere PdfBox-Port läuft isoliert, Android PdfRenderer im Hauptprozess. Die drei TrustAllX509TrustManager-Warnungen betreffen die transitive Bouncy-Castle-Bibliothek bcpkix-jdk15to18 1.72. Abhängigkeit vor Veröffentlichung prüfen. Das zusammengeführte Release-Manifest enthält keine Internet-, Kamera-, Netzwerkstatus- oder Billing-Berechtigung.

## Prüfungen

Befehle ab android, außer dem Python-Check ab Repository-Root. Der Emulator wurde über emulator.exe -avd Medium_Phone -read-only -no-window -no-snapshot -no-audio -gpu swiftshader_indirect und adb shell cmd connectivity airplane-mode enable betrieben. Die Read-only-Sitzung wird beim Beenden verworfen.

- `.\gradlew.bat clean testDebugUnitTest assembleDebug` als Baseline.
- `.\gradlew.bat testDebugUnitTest assembleDebug connectedDebugAndroidTest lintDebug bundleRelease --continue`. Debug-APK in app/build/outputs/apk/debug/app-debug.apk und unsigniertes AAB in app/build/outputs/bundle/release/app-release.aab. Berichte unter app/build/reports/tests/testDebugUnitTest, app/build/reports/androidTests/connected/debug und app/build/reports/lint-results-debug.html.
- `python verification/check.py` mit PyMuPDF prüft synthetische PDF-Artefakte, Test-XMLs, ZIP-Integrität und Release-Manifest. Die Beispieldateien sind manuell gesicherte Referenzen. Erzeugung und Grenzen siehe README.
- Android mit SAF und Sharesheet, adb shell am force-stop com.handscript.app.debug, Neuöffnung, zwei A4-Exporte mit MuPDF gerendert. verification/manual-export.pdf enthält miag, verification/typed-export.pdf enthält den korrigierten Text „Mia mag“ und „Apfelmus“. Für V2 zusätzlich das exportierte verification/Mathe-Beispiel.pdf im Android-PDF-Viewer von Docs im Flugmodus geöffnet, Umbruch visuell geprüft und verification/Android-PDF-Viewer.png gesichert. Goodnotes selbst bleibt ungeprüft.
- Einzelmessung im Emulator mit sechs synthetischen Masken, A4 16 pt, 28 kurze Zeilen pro Seite. 10 Seiten in 149 ms, 30 in 396 ms bis zur geschlossenen privaten PDF inklusive Layout. Keine SAF-Zeit, keine Hochrechnung auf Mittelklassegeräte. Abbruch nach Seite 3 und vollständiger Neustart im Test. Der knappe Speicher wurde injiziert, nicht physisch hergestellt.

- Nach der V2-Änderung denselben Gradle-Gesamtbefehl vollständig wiederholt, Log im temporären Verzeichnis hw-qa4.log. Android-Tests enthalten insertMathAtSelection mit Auswahl, Wurzel, Undo und Redo. Ein echter Stift und eine gesicherte Geräteanmeldung wurden nicht getestet.
- verification/check.py bestätigt zwölf synthetische PDF-Dateien, 20 verschiedene PNGs mit Originalmaßen, sechs Galerieziele, Testberichte, APK und AAB. Bilder_APP/index.html lokal in Edge geprüft. Kopie für die Weitergabe in android/app/build/outputs/Handwriting-Rundgang.zip, 27 Dateien einschließlich Galerie. Der Build-Ordner ist flüchtig.

## Originalpositionen für Text-PDFs

- In Studio.kt führt PDF öffnen nach der Auswahl zur ImportOptions-Ansicht in PdfLayout.kt. Identisch bei ACTION_SEND. StudioModel.read unterstützt PdfMode.SAMPLE, FLOW und POSITIONED. Der neue Modus bewahrt extrahierten Text, feste Koordinaten und gemischte Formate. Die bearbeitbare Kopie ist ein eigener Entwurf. Nach dem Neustart braucht die App keine externe URI mehr.
- DocumentContent.originalLayout ist optional. Version 1 des Binärformats speichert Punktmaße und Text mit Ankern komprimiert. Alte Dateien verwenden weiter den normalen Umbruch. Nur Text, keine Grafiken oder OCR. Bei mehreren Spalten kann die fließende Kopie Inhalte zeilenweise mischen. Die platzierte Ausgabe verwendet die gespeicherten Zeichenursprünge. Details und Grenzen in README.md.
- Mit PyMuPDF und Python im Repository `python verification/layout_fixtures.py` zum Erzeugen des Testeingangs. Das Lernblatt verification/Layout-Eingabe.pdf und das aus dem Android-Dateidialog übernommene Ergebnis verification/Layout-Ausgabe.pdf haben 480 × 610 und 640,5 × 402,25 pt. Das Prüfskript `python verification/check.py` rekonstruiert 653 Ursprünge und Schriftgrade am synthetischen Demo-Profil. Beide Seiten unter 0,001 pt maximaler Abweichung. Das ist keine Messung der Ähnlichkeit echter Handschriften. Beide PDF-Optionen und die Kopie am AVD geprüft. Prüfungen der Galerie in Edge bei 390 und 1280 Pixeln Breite bestanden.
- Der frühere ZIP-Stand mit 27 Dateien ist durch die aktuelle Galerie mit 37 Dateien ersetzt. Das Archiv liegt in android/app/build/outputs/Handwriting-Rundgang.zip.

## Protokoll
- Sauberer Checkout, keine AGENTS.md oder Plan-PDF. Vollständiges Leeren durch Ausführungsrichtlinie blockiert. Android-Bestand für Auftrag erhalten. Temurin 21 verfügbar.
- 0 verifiziert. .\gradlew.bat clean testDebugUnitTest assembleDebug unter android, 134 Tests grün, app/build/outputs/apk/debug/app-debug.apk. Alte Root-Dokumente, Backend, Screenshots und Skript gezielt entfernt, leere Verzeichnisse verblieben. AVD Medium_Phone API 37 read-only gestartet. 1 in Arbeit in document/sample. Als Nächstes Template und InkMask synthetisch prüfen.
- Erster Compile in Sheet.write scheiterte an PdfDocument.use, auf try/finally umgestellt. 1/2 in Arbeit. API 35 Text nativ, InkList und ältere Text-API über isolierten PdfWorker. Nächste Prüfung .\gradlew.bat compileDebugKotlin.
- 1 implementiert, Prüfung offen. Sheet.kt, Ink.kt, Import.kt und PdfWorker.kt. 2 in Arbeit, Room-Migration 1 → 2 mit unveränderlichen JSON-Revisionen. Kein WorkManager, abgebrochene Importe neu wählen.
- compileDebugKotlin erfolgreich nach PdfDocument-Fix. ProfileHead und HandwritingProfileStore umgesetzt, Prüfung ausstehend. 3 in Arbeit, Layout in handwriting/render/Paper.kt, nächster Test testDebugUnitTest.
- 2/3 implementiert, Prüfung läuft mit connectedDebugAndroidTest für OfflineFlowTest. Paper.kt und PaperPainter.kt teilen Seiten und Zeichenpositionen. 4 in Arbeit, Compose-Graph mit lokaler Startseite, Prüfung, Profil und Editor.
- 1–3 synthetisch erstmals grün. .\gradlew.bat connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=com.handscript.app.OfflineFlowTest' auf Medium_Phone API 37, 2/2. Leere/gefüllte Vorlage, sechs Zeichen, PDF-Reopen und doppelte Textextraktion. Persistenz bisher nur aus Arbeitsspeicher gelesen, echter Neustart folgt.
- 4 implementiert. 5 in Arbeit. assembleDebug und Unit-Lauf erfolgreich. OfflineFlowTest via adb im Flugmodus erneut 2/2. Zweiter Renderer MuPDF zeigt A4 595×842 und miagä?. bundleRelease scheiterte in R8 wegen optionalem com.gemalto.jp2.JP2Decoder. PDFBox liest nur Text und InkList, Bilddekodierung liegt beim Android-Renderer. Nächster Schritt gezielte R8-Regel und erneuter Build.
- 5 synthetisch 143 Unit-Tests und 7 OfflineFlowTest grün, bundleRelease nach enger JP2-Regel erfolgreich. API 37 im Flugmodus. 10/30 Seiten Standardschrift 113/319 ms, je 28 kurze Zeilen pro Seite, inklusive Layout ohne SAF, kein Mittelklasse-Nachweis. Revisionen und Room 1→2 nach DB-Neuöffnung, Page-Rasterüberlappung, Drehung/Crop, InkList, Bildseite, Passwort, ungültige PDF und Abbruch geprüft. Weiter mit SmokeNavigationTest und Prozessneustart.
- Manuell auf AVD API 37 im Flugmodus über SAF Probe.pdf importiert, Profil gespeichert, force-stop, ACTION_SEND text/plain miag, gespeichert und Sharesheet geöffnet. Text.pdf via SAF, Apfel zu Apfelmus ergänzt, Fallback bestätigt, gespeichert und nach force-stop wieder geöffnet. MuPDF zeigt beide A4-Exporte in verification. DE/EN, DE 200 % Start, Querformat und Nachtmodus stichprobenartig. Namensfeld nach Import leer, Scrollposition bei Fallback verloren. Weiter UI-Fixes und Export vor SAF vorbereiten.
- Namensfeld und Fallback-Scroll korrigiert, Ausgabe vor SAF vorbereiten. Debugwerkzeuge separat, Release-Berechtigungen eingeschränkt. lintDebug 0 Fehler, 32 Warnungen. connectedDebugAndroidTest 7/9, Espresso 3.6.1 auf API 37 meldet NoSuchMethodException InputManager.getInstance. Testabhängigkeit auf 3.8.0-alpha04 angehoben, Wiederholung läuft.
- Espresso 3.8.0-alpha04 nur androidTest, .\gradlew.bat connectedDebugAndroidTest 9/9 grün (ACTION_SEND Text, Rotation). CropDialog und Begrenzung extrem flacher Striche ergänzt. Nächster Schritt Vollbuild und SAF-Kontrolle.
- Gesamtlauf testDebugUnitTest assembleDebug connectedDebugAndroidTest lintDebug bundleRelease --continue erfolgreich. Mit importierten Masken 10/30 Seiten 192/390 ms. SAF nach Vorberechnung nochmals geprüft, Fallback scrollt stabil, direkt nachgeschriebenes o nutzbar. SEND-PDF ohne Rechte abgewiesen, mit explizitem URI-Grant 6/6, Zuschneiden und Profilname OK. Gleiche Vorgabenamen bei mehreren Profilen und verkürzte Strichenden nach Glättung aufgefallen.
- Übernahme als zusätzliche Varianten mit Duplikatprüfung und maximal fünf pro Zeichen, neue Vorgabenamen, Glättung bewahrt Endpunkte. 6 frühe Erweiterung in Arbeit. Lernkarten nur als lokales Experiment im Debug-Build, anschließend vollständiger Testlauf.
- 6 Lernkarten im Debug-Editor, Importduplikate und Tests ergänzt. Im Folgelauf UI-Tests grün, Lint beanstandete StateFlow.value in Profiles.kt:110. Korrigiert mit collectAsState. PILOT.md und README.md angelegt. Weiter gesamter Verifikationslauf.
- Gesamtlauf 146 Unit, 9 Instrumentierung, Lint 0/29 und beide Builds grün. Anschließend neuer completeAlphabet-Test über alle 117 Felder, 4 Anführungszeichen als UNCLEAR abgelehnt. Zweiteilige Anführungszeichen mit begrenzter Breite zugelassen und optische Höhe korrigiert.
- 15.12.2026 Abschluss. Vollbuild in 1 min 47 s erfolgreich. 146 Unit- und 10 AVD-Tests ohne Fehler oder Auslassungen, einschließlich 117/117 synthetischer Felder, 0 Lint-Fehler und 29 Warnungen. TalkBack-Fokus plus Tastatur stichprobenartig geprüft, Audio im AVD deaktiviert. verification/check.py und git diff --check erfolgreich. Pilot-CSV leer, Auswertung mit zwei fiktiven Zeilen getestet. Debug-APK SHA-256 e7317533ead45c04a352eac6518052eb27fafc0e96ceaed8265d6bbffe510609, AAB SHA-256 6ac3a7d12c650f615a7b611efa9515440a024dd7e6e127bce22aaa8034941692.

- Neuer Auftrag ab 20:12. Ausgangsänderungen verbleiben im Arbeitsbaum. In Arbeit kompakte Vorlage, natürliche Varianten, vereinfachte Oberfläche mit lokaler Anmeldung, Technikrecherche und echte AVD-Bilder unter Bilder_APP. Nächster Schritt V2-Import gegen V1-Fixtures prüfen.
- CompactSheet V2 mit Start, Komplett und Mathe. V1 bleibt als eigener Decode-Pfad. NaturalWriting skaliert Abweichungen anhand der gemessenen Variantenbreite. Studio-Redesign in Arbeit. Erstprüfung hw-modern.log.
- Unit-Build grün, erste V2-Instrumentierung WrongSheet. Schrift im Suchbereich kann diagonales Raster erfüllen. Ecksuche prüft jetzt die vollständige dunkle Fläche.
- Eckprüfung behoben, CompactTest V2 leer und voll für Start, Komplett und Mathe plus synthetisches Demo-Profil grün. Neue A4-PDFs in verification. App-Einstieg, Profil, Vorlagen und persönlicher Start per AVD sichtbar. Editor nun mit Reitern Text/Stil/Vorschau, Mathepalette und Variationsregler. Nächster Schritt Editor build und Screenshots.
- Editor gebaut, Eingabe und A4-Export mit Wurzeln und Potenzen im AVD erfolgreich. Bilder_APP angelegt. Vor der Aufnahme prüfe ich den Wechsel vom Einstieg zum Teilen, App-Icon und vollständige Testreihe.
- TECHNOLOGIE.md mit Primärquellen erstellt. QA2 mit 149 Unit-Tests, 11/12 Android-Tests. SmokeNavigationTest.kt Zeile 37 fordert Scrollen am jetzt festen Reiter Vorschau. Test auf Sichtbarkeit und Klick ändern, danach erneut Gesamtbuild.
- 20 echte Emulatoraufnahmen gesichert, einschließlich Profil, Mathe, Import, 126/126 synthetische Proben, Schreibfläche mit simuliertem Fingerstrich, Editor im Querformat, Neustart und Neuöffnung. Als Nächstes Regression für Zeichenpalette und Galerie.
- Bilder_APP/index.html mit Originalbildern und PDF-Links erstellt. Neuer Mathe-Test braucht ExperimentalTestApi für die Auswahl. Opt-in nur am Test gesetzt. QA4 läuft.
- QA4 erfolgreich, 149 Unit- und 13 Android-Tests. Zweitprüfung des exportierten Mathe-Beispiels im Android-Viewer der vorinstallierten Docs-App im Flugmodus. Ergebnis in verification/Android-PDF-Viewer.png. Pilot-Skript noch auf sechs Felder begrenzt, Anpassung an V2 und Galerieprüfung folgen.
- Galerie und ZIP geprüft. pilot.py gruppiert nun nach Blatt und Exportart. Grenzen für Legacy, V1 und alle V2-Blätter mit synthetischen Zählern geprüft. Test-AVD beendet. Offen sind Originalproben, Blindvergleich, Hardware und Veröffentlichung.

- 16.12.2026 · Neuer Auftrag für PDF mit Originalpositionen und Schriftgrößen. Bestand inklusive bisheriger lokaler Änderungen beibehalten, kein AGENTS.md. Zuerst Datenmodell und isolierten Extraktor prüfen, danach Vorschau, Export, Messungen und Screenshots.
- Positionsmodus in Arbeit. PositionReader und TextLayout lesen Ursprung, Vorschub, Größe, Versalhöhe und Drehung. PaperPainter nutzt pro Seite ein eigenes Format. Bei Bruchteilen von Punkten korrigiert PDFBox die Seitenrahmen der selbst erzeugten Ausgabe. Nächste Prüfung mit Mischformat, CropBox und Rotation.
- Erster Kompiliertest erfolgreich. PositionTest wies auf das überlesene Versionsfeld in TextLayout.unpack hin. Version 1 explizit geprüft. Layoutansicht und erneuter Test folgen.
- PositionTest mit 2/2 grün. CropBox, vier Drehungen, Leerseite, Punktgrößen, Koordinaten und erneutes Einlesen der Standard-Ausgabe geprüft. Sitzung des Emulators wurde unterbrochen, neuer schreibgeschützter AVD gestartet.
- SAF und Teilen im Emulator geprüft. 8 neue Aufnahmen 21 bis 28 sowie Ansicht 07 aktualisiert. Gemischtes Biologie-PDF als Layout-Ausgabe.pdf exportiert, in Android Docs Viewer geöffnet, nach Prozessneustart wieder geladen. MuPDF-Messung am synthetischen Profil mit 653 Masken ergibt maximale Ursprungsabweichung 0,000104 pt. Nächster Schritt Vollbuild, Galerie und Prüfsystem.
- 151 Unit- und 15 Android-Tests bestanden. Lint 0 Fehler und 29 Warnungen. R8 meldet fehlenden optionalen JP2Encoder der PDFBox. Nur selbst erzeugte Android-Seiten erhalten korrigierte Seitenrahmen. Kein JPEG-2000-Encoding. Gezielte Regel gemäß missing_rules.txt und Bundle erneut prüfen.
- 16.12.2026 · Nach JP2-Regel unter android .\gradlew.bat bundleRelease erfolgreich. Log hw-positions-release.log im TEMP-Verzeichnis. APK und unsigniertes AAB mit python verification/check.py geprüft, 151 + 15 grün. 28 PNGs und acht PDFs im Rundgang, ZIP-Integrität und git diff --check erfolgreich. Temporären AVD beendet.

Fortsetzungsprompt – Lies HANDWRITING_FORTSCHRITT.md, gleiche Arbeitsbaum und Diff ab, wiederhole PositionTest.coordinates und prüfe den nächsten offenen Abnahmepunkt.
- Nachtauftrag 0 verifiziert. Unter android .\gradlew.bat :app:testDebugUnitTest --rerun :app:assembleDebug :app:connectedDebugAndroidTest :app:lintDebug :app:bundleRelease --offline --continue erfolgreich. 2 in Arbeit. PageLayers, PositionReader, PdfWorker und Import bereiten schreibgeschützte Eingabe und private Ausgabe vor. StudioModel bindet bereinigte Seite an Dokument-ID. Nächster Schritt Editor.PageView und realer Export.
- 2 Zwischenprüfung .\gradlew.bat connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=com.handscript.app.PositionTest' --offline 3/3 grün. Ebenen-Eingabe.pdf enthält fünf synthetische Seiten. Bild, Farbe, Linien, Leerseitenersatz durch Bild, Crop/Drehung, Clip und gemeinsame Form sowie Textanzahl geprüft. Nächster Eingriff Zeilenmessung und Varianten in Paper.kt.
- 2–4 umgesetzt. LineFit begrenzt Wortgruppen, passt Abstand vor maximal 6 % Verkleinerung an, sperrt verbleibenden Überlauf mit Markierung und Koordinate. WordForms mit BreakIterator und getaggten Glyphen. Neues renderVersion=2, alte bleiben 1. NightWritingTest 3/3 grün, testDebugUnitTest assembleDebug --offline. Im AVD 100 % Überlauf Seite 1 (192,142), bei 90 % gelöst, neu gemischt und neu gestartet. Pixelvergleich im Vorschauinnenbereich identisch. Finale Ebenen-Ausgabe.pdf 60.592 Bytes wieder in Docs geprüft. 5 beginnt jetzt mit Konto, PKCE, verschlüsselter Sitzung und lokaler Migration.
- 5 AuthRepository und SessionVault kompilieren, compileDebugKotlin --offline grün. MainActivity, Account, Studio und Personal enthalten Konto-Dialog, Rückkehr und lokale Trennung. Online-Build mit synthetischer .invalid-Adresse in Prüfung. Als Nächstes SQL und autorisierte Löschung lokal vorbereiten.
- 5 Netzwerk-Build assembleDebug processReleaseManifest -PHW_AUTH=true -PSUPABASE_URL=https://auth.invalid -PSUPABASE_ANON_KEY=sb_publishable_synthetic --offline grün. Merge mit INTERNET und ACCESS_NETWORK_STATE, ohne Kamera/Billing. Screenshots 29–36 im AVD. Kalter und warmer ungültiger Reset-Link korrekt abgewiesen. SQL-Migration lokal in PGlite 0.6.3 für zwei UUIDs und anon mit auth.uid()-Ersatz inkl. Kaskade grün. Node 24, node supabase/tests/delete-account.mjs 7/7 mit simuliertem fetch. AuthTest mit Keystore und OkHttp-Interceptor in Prüfung.
- 6 Erweiterung. Als optionaler Build HW_OCR wird das gebündelte lateinische ML-Kit-Modell geprüft. Separate Korrektur und neue Textkopie, kein Entfernen von Bildtext. Keine bestehende OCR-Abhängigkeit im Gradle-Cache. Parallel weitere PDF-Sonderfälle in PositionTest.
- 6 PositionTest 4/4 auf Medium_Phone. special.pdf enthält ﬁ mit ToUnicode, PUA, Pfad, lokalen Grafik-Clip, schrägen Text auf 270°-Seite. ScanReader, ScanReview und Test für den Build mit HW_OCR in Prüfung.
- 6 ScanTest auf API 37 im Flugmodus grün. Gebündeltes Modell in 75.088.493 Byte Debug-APK, zwei echte Bildzeilen synthetisch DE/EN erkannt. AVD-Bedienung über ACTION_SEND, Korrektur mit Rahmen, Textkopie im Editor. Bilder_APP 37–38. LineFit ergänzt überlappende parallele Schriftproben, Sprung zur ersten betroffenen Seite. Volltest des Standard-Builds gestartet.
- 6 Zwischenstand 155/155 Unit im ersten Gesamtlauf. Ergänze CompactTest.demo um Pixelfolgen bei Neuladen und zweiten Exporten aus echten synthetischen s-Masken in beiden Modi. Letzte Prüfungen mit demselben Gesamtkommando wiederholen.
- 6 Erster Gesamtlauf 155/155 Unit, 18/19 Android. SmokeNavigationTest.insertMathAtSelection Timeout Zeile 40 beim Warten auf √(9). Lint 0 Fehler/29 Warnungen. Nächster Eingriff EditorText Tastatur und Stil-Miniatur (Seed im remember-Schlüssel fehlte). Erneuter Volltest ohne gleichzeitigen R8-Start.

## 29.12.2026 · Ergänzungsvorlage und Android-Druck-PDFs

Im isolierten Handwriting01 wurde ein Profil mit einem Buchstaben über eine individuelle PDF auf acht Buchstaben ergänzt. Die ursprüngliche Glyphe blieb unverändert. Eine Android-Druck-PDF mit einer Schnittmaske über die volle Seite lässt sich jetzt umwandeln. Engere Masken bleiben geschützt. Zwei Exporte wurden unabhängig gerendert. Der Cloud-Debug-Build und die Positions- und Importtests waren erfolgreich. [Produkt-Audit und Exporte](PROJECT_MANAGEMENT/reports/INITIAL_PRODUCT_AUDIT.md) · [Gerätetests](PROJECT_MANAGEMENT/test-results/android-continuation.txt) · [Fortsetzung](PROJECT_MANAGEMENT/14_SESSION_HANDOVER.md)

## 30. Dezember 2026 · Fortsetzung 02, erste Prüfungen

[Android](PROJECT_MANAGEMENT/test-results/continuation/android-audit.txt) mit 50 bestandenen Tests, [Wiederholung V4](PROJECT_MANAGEMENT/comparisons/continuation/revised/metrics.json) und V3-Neusatz im Flugmodus. Die Auswahllisten helfen auf der getrennten Seite deutlich häufiger, die Zahl der Einzelvorschläge sank. Weiter mit unabhängiger Drittseite und Prüfung der installierbaren Preview.

## 01.01.2027 · Prüfpaket 17

Zwei Auth02-Ansichten, 48 Instrumentierungsprüfungen, 593 Android-Unit-Tests, 195 Deno-Tests, 50 portable Swift-Tests und 12 lokale Prüfungen der Apple-Buildskripte bestanden. Private Dateien und Versionswechsel im isolierten Backend mit Android und Swift unter Linux geprüft. Ausgefüllte synthetische Vorlage importiert, [beide PDF-Wege](PROJECT_MANAGEMENT/test-results/Flow17/index.html) und [Konfliktkopie nach Neustart](PROJECT_MANAGEMENT/test-results/Flow17/phone-de-compare.png) geprüft. Der App-Renderer hat die [Vorher-Fassung](PROJECT_MANAGEMENT/test-results/Flow17/Vorher.pdf) und den [Dreisatz](PROJECT_MANAGEMENT/test-results/Flow17/Dreisatz.pdf) erzeugt. Null echte Modellaufrufe und keine Veröffentlichung. Apple-Hardware, vollständige Übernahme, Anbieter und weitere Produktpfade offen. [Bericht und nächste Schritte](PROJECT_MANAGEMENT/reports/PRODUCT_FLOW_ABNAHME.md) · [Labor und Mac](release/flow-17/ANLEITUNG.md).

## 02.01.2027 · Galaxy A51

[Version 17 für das Handy](release/phone-17/INSTALLATION.md) als Update über Version 13 installiert. Alte Debug-App mit Androids Option zur Datenaufbewahrung entfernt. Android bestätigt genau ein installiertes Paket und einen Starteintrag. 292 Release- und 301 Debug-Tests sowie der isolierte Updateversuch bestanden. Der Test mit einer wiederhergestellten privaten Datei erfolgte auf dem Emulator. Persönliche Anmeldung, Serverbetrieb und Zuordnung der früheren lokalen Bibliotheken bleiben offen. [Geräteprotokoll](PROJECT_MANAGEMENT/reports/V07_PHONE_17.md)

## 02.01.2027 · Design 18

Auf dem Galaxy A51 ist 1.0.4 als einzige HANDWRITING-App installiert. „Handschrift hinterlegen“ ist auf dem 450 dp breiten Testtelefon 3,6-mal so hoch wie zuvor. Sobald das Profil fertig ist, stehen beide PDF-Aktionen im Vordergrund. [Galerie und Schätzrechner](PROJECT_MANAGEMENT/test-results/Design18/index.html) · [Marktvergleich mit 14 Angeboten](PROJECT_MANAGEMENT/reports/DESIGN18_MARKT.md) · [Designbericht und Testnachweise](PROJECT_MANAGEMENT/reports/DESIGN18.md)

593 Android-Unit-Tests, 16 Oberflächentests, zwei lokale Kontodurchläufe, 51 portable Swift-Tests und 12 Prüfungen der Apple-Buildskripte bestanden. [Apple-Projekt für den Mac](release/design-18/INSTALLATION.md) vorbereitet. Xcode, echte Konten und die Wirkung bei Nutzern bleiben offen. Keine Veröffentlichung und keine kostenpflichtigen KI-Aufrufe.
