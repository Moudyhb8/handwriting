# Design 18 · HANDWRITING

**[Zur Galerie mit Vorher-Nachher-Vergleich und interaktivem Schätzrechner](../test-results/Design18/index.html)** · [Lokale Pakete](../../release/design-18/INSTALLATION.md) · [Marktvergleich](DESIGN18_MARKT.md)

Die Schrifteinrichtung ist auf dem 450 dp breiten Testtelefon von 56 auf **203 dp** gewachsen. Das entspricht dem 3,6-Fachen der bisherigen Höhe. Die gesamte blaue Fläche reagiert auf einen Tipp. Die fertige Schrift zeigt bis zu vier eigene Zeichen im kleinen Profilzugang. Die feste Illustration „Aa“ im ersten Schritt ist eine Dekoration mit einer mitgelieferten Musterschrift.

## Ausgangslage am 02.01.2027

Basis main 4ab3320 einschließlich der lokalen Arbeiten für das Galaxy A51. [Stand 17](V07_PHONE_17.md) und frühere Dateien bleiben erhalten. Im bisherigen [Startbildschirm](../test-results/Flow17/phone-de-home.png) hat die Schrifttaste mit 112 Pixeln weniger Höhe als jede der beiden PDF-Karten mit 292 und 244 Pixeln. Bei 2 Pixeln je dp sind das 56, 146 und 122 dp. Die [Einrichtung](../test-results/Flow17/phone-de-setup.png) erklärt zuerst drei Dinge und zeigt erst danach die Auswahl. Ziel ist ein erkennbarer erster Schritt. Nach der Einrichtung soll die Benutzeroberfläche die beiden PDF-Wege gleichwertig zeigen.

## Was wir aus anderen Apps übernehmen

[14 Angebote, Reichweite, Bedienideen, deutsche und englische Storetexte, Versuchsplanung](DESIGN18_MARKT.md)

- [Duolingo beschreibt die Orientierung am nächsten Schritt](https://blog.duolingo.com/new-duolingo-home-screen-design/). Für HANDWRITING ist das zunächst die eigene Schrift. Nach der Einrichtung verschwinden die große Aufforderung und die dekorative Illustration. Bei einer begonnenen Probe heißt die Aktion „Handschrift fertigstellen“.
- [Calligraphr führt über eine ausgefüllte Vorlage zu den eigenen Zeichen](https://www.calligraphr.com/en/docs/tutorial1/). In HANDWRITING steht die empfohlene Vorlage zusammen mit der zweiten Möglichkeit „Eigene Mitschrift hochladen“ direkt unter der Überschrift. Hinweise zum privaten Inhalt und zum Konto bleiben bei der Auswahl.
- [Apple empfiehlt einen kurzen, interaktiven Einstieg](https://developer.apple.com/design/human-interface-guidelines/onboarding). Die zwei Beispiele in der Einführung sind antippbar und überspringbar. Auf der Startseite hat jede Aktion einen kurzen Satz. Blau kennzeichnet den Lösungsweg, Petrol die Umwandlung. Titel und Symbole unterscheiden die Aktionen auch ohne Farbe.
- [Die Android-Fensterklassen](https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes) richten sich nach dem verfügbaren Platz. Unsere Spaltenwechsel richten sich zusätzlich nach der Schriftgröße. Auf der Android-Startseite passen die beiden PDF-Aktionen ab 700 dp nebeneinander, bei großer Schrift stehen sie untereinander. Die Wahl der konkreten Schwellen, Farben und Radien ist eine Gestaltungsentscheidung.

## Skills und Werkzeuge

Gesichtet wurden die lokalen Skills, der [kuratierte Codex-Katalog](https://github.com/openai/skills/tree/main/skills/.curated), das [Pluginverzeichnis](https://chatgpt.com/plugins) und öffentliche Sammlungen. Die Auswahl ist auf mobile Dokument-Apps zugeschnitten. Fremde Skills wurden als Quellen gelesen. Es wurde kein fremder Programmcode aus diesen Sammlungen installiert oder ausgeführt.

| Bereich | Relevante Fähigkeiten und recherchierte Werkzeuge | Einsatz für HANDWRITING |
|---|---|---|
| Informationsarchitektur | [UI UX Pro Max](https://github.com/nextlevelbuilder/ui-ux-pro-max-skill), Mobbin, Product Design | Eine dominierende nächste Aktion, zwei gleich gewichtete PDF-Wege, weniger Erklärung vor der ersten Entscheidung |
| Komponenten und Markenbild | [Figma](https://github.com/openai/skills/tree/main/skills/.curated/figma), figma-use, figma-code-connect-components, figma-create-design-system-rules, figma-create-new-file, figma-generate-design, figma-generate-library, figma-implement-design | Gemeinsame Farbrollen und wiederverwendbare Schaltflächen direkt in Compose und SwiftUI. Die vorhandene Stiftillustration und die mitgelieferte Caveat-Schrift dienen als wiedererkennbares Motiv. |
| Bild- und Dokumentprüfung | screenshot, pdf, playwright, playwright-interactive, Canva | Echte Android-Komponenten im Emulator, Größenprüfung und Bildvergleich mit synthetischen Daten. Browserwerkzeuge eignen sich für die Galerie. |
| Positionierung und Texte | [Marketing Skills](https://github.com/coreyhaines31/marketingskills), copywriting, copy-editing, signup, [onboarding](https://github.com/coreyhaines31/marketingskills/blob/main/skills/onboarding/SKILL.md), cro | Den Nutzen am Ergebnis zeigen. Anmeldung und Schrifteinrichtung als getrennte Schritte erklären. Texte auf Deutsch und Englisch abgleichen. |
| Kaufentscheidung und Bindung | paywalls, emails, social, ads, seo-audit | Nach der Produktprüfung für Storetext, Rückkehr und verständliche Preisangebote einsetzbar. Keine Live-Kampagne oder Bezahlschranke in diesem Auftrag. |
| Marktvergleich und Feedback | notion-research-documentation, notion-spec-to-implementation, define-goal, [Analyseplanung](https://github.com/coreyhaines31/marketingskills/blob/main/skills/analytics/SKILL.md) | Beobachtungen, Annahmen und Akzeptanztests im Projektordner. Die erste gespeicherte PDF ist der vorgeschlagene Erfolgsmaßstab. |
| Schätzungen und Experimente | jupyter-notebook, AB-Testing, PostHog, Amplitude EU, Funnel, Supermetrics | Rechenmodell mit veränderbaren Annahmen und Bandbreiten. Keine Kontodaten, keine Telemetrie, keine externen Analyseverbindungen. |

Die Werkzeuge in der Tabelle sind recherchierte Optionen. Für die Umsetzung genügten die vorhandenen Projektwerkzeuge. Für spätere Tests der Storebilder bieten [Google Play](https://support.google.com/googleplay/android-developer/answer/12053285?hl=en) und der [Apple App Store](https://developer.apple.com/app-store/product-page-optimization/) eigene Vergleichsverfahren.

## Maße und Farben

| Rolle | Heller Modus | Verwendung |
|---|---|---|
| Papier und Karten | `#F5F7FC` und `#FFFFFF` | Ruhiger Hintergrund, klar abgegrenzte Aktionen |
| Haupttext | `#17213B` | Titel, Auswahl und Dokumente |
| Primäraktion | `#3649C5` bis `#25359C` | Weiße Schrift, gesamte Fläche antippbar |
| Umwandlung | `#086B65` | Eigenständige Kennfarbe des PDF-Symbols |
| Schrifteinrichtung | ab 176 dp auf Android bzw. 176 pt auf Apple | Skalierbarer Titel, Erläuterung, Pfeil und bei ausreichend Platz ein dekoratives „Aa“ |
| Android-Text | 25–34 sp für die Hauptaktion, 20 sp für PDF-Titel, 15–16 sp für Erklärungen | Automatische Zeilenumbrüche, vertikal scrollbar |

Die Zielgrößen folgen [Android mit mindestens 48 dp](https://developer.android.com/develop/ui/compose/accessibility/api-defaults) und [Apple mit 44 pt](https://developer.apple.com/design/human-interface-guidelines/buttons). Die Lesbarkeit prüfen wir anhand von [WCAG 2.2, Kontrastminimum](https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum) mit 4,5 zu 1 für normalen Text. [Android unterstützt bis zu 200 Prozent Schriftvergrößerung](https://developer.android.com/about/versions/14/features). Die Prüfung einzelner Elemente ist keine vollständige Barrierefreiheitsabnahme.

## Messwerte

Auf den Android-Aufnahmen mit 900 × 1.920 Pixeln und 320 dpi wurde die Ausdehnung der von der Papierfarbe abweichenden Flächen entlang der Spalten 185, 450 und 700 geprüft. Alle drei Messungen ergeben denselben Wert. Kleine Antialiasing-Ränder sind eingeschlossen.

| Aktion | [Version 17](../test-results/Flow17/phone-de-home.png) | [Version 18](../test-results/Design18/phone-de-home.png) |
|---|---:|---:|
| Schrifteinrichtung | 112 px | 406 px |
| Aufgaben lösen | 292 px | 171 px |
| PDF umwandeln | 244 px | 171 px |
| Anteil der Schrifteinrichtung an der gemeinsamen Höhe | 17 % | 54 % |

Weiß auf den beiden Endfarben der Hauptaktion erreicht rechnerisch 7,20 und 10,15 zu 1. Haupttext auf dem hellen Papier erreicht 14,88 zu 1. Erklärungen auf Weiß erreichen 6,74 zu 1 und auf der dunklen Karte 8,85 zu 1. Das sind Farbkontraste im Entwurf. Die Änderung der Nutzung lässt sich erst mit beobachteten Abschlüssen beziffern.

## Technische Prüfung

- Im [Geräteprotokoll](../test-results/Design18/device.txt) sind alle 16 Android-Oberflächentests bestanden. Zwei Tests prüfen Barrierefreiheit, fünf die Bedienung und je drei das neue Design auf 450 und 320 dp Breite auf Deutsch sowie 900 dp Breite auf Englisch. Die 27 Aufnahmen zeigen auch Dunkelmodus, doppelte Systemschrift und eine eingerichtete synthetische Handschrift. Bei der ersten Prüfung war „Überspringen“ nur 40 dp hoch. Die Schaltfläche misst nun 52 dp. Der Test für zentrierten Text misst jetzt die Breite der sichtbaren Zeile. Nach einem Zeitlimit beim Wechsel auf den schmalen Bildschirm erfasst der Test die gesamte Ansicht und prüft Abmessungen und Sprache.
- Im [lokalen Testsystem](../test-results/Design18/journey/device.txt) liefen die beiden Durchgänge mit Testkonten auf Deutsch und Englisch erfolgreich. Geprüft wurden unter anderem Einführung, Startseite, Schrifteinrichtung über die PDF-Aktionen und Verhalten bei unterbrochener Verbindung. [Startseite](../test-results/Design18/journey/phone-de-home.png) und [Auswahl](../test-results/Design18/journey/phone-de-setup.png) stammen aus diesem Ablauf. Die temporären Testcontainer, Datenträger und Netzwerke sind entfernt.
- Die [Galerie](../test-results/Design18/index.html) wurde in Edge mit 320 und 1.280 Pixeln Fensterbreite geprüft. Alle 54 Kombinationen aus Fensterbreite, Gerät und Ansicht passen ohne seitlichen Überlauf. Der Rechner lieferte bei den geprüften Annahmen 150, 175 und 210 erste PDF-Abschlüsse. Das Zurücksetzen stellt die Ausgangswerte wieder her. Diese Zahlen sind Rechenbeispiele.
- 301 Debug- und 292 Release-Unit-Tests erfolgreich. Die [APK-Prüfung](../test-results/Design18/apk.txt) bestätigt die Signatur der bisherigen Installation, Paketkennung, Verschlüsselung des Transportwegs in der Konfiguration, Rücksprungziele und deaktivierte Sicherung. Kein Debugmodus und kein lokaler Labordienst in der Gerätefassung.
- Der vollständige Android-Lint-Lauf am ersten Release-Stand hatte keine Fehler und 51 Hinweise. 46 betreffen Kotlin-Kurzformen, einer das versionsabhängige Sprachattribut, einer einen im ViewModel über den Anwendungskontext gebildeten ContextWrapper. Drei Zertifikatshinweise stammen aus der bestehenden Bibliothek bcpkix-jdk15to18. Die letzten Anpassungen an Schaltflächen und Kurztext wurden erneut mit Release-Build, Lint Vital und Unit-Tests geprüft.
- iPhone und iPad haben einen gemeinsamen SwiftUI-Stand. 51 Swift-Tests, der SwiftUI-Syntaxlauf und 12 lokale Prüfungen der Buildskripte bestanden. Zwei Skripttests brauchten Schreibzugriff für Git Bash im temporären Testordner und liefen beim Wiederholen erfolgreich. Alle 71 Dateien im [Archiv](../../release/design-18/HANDWRITING-Apple-18.zip) wurden mit dem Projekt verglichen. Xcode, Simulator, VoiceOver und Apple-Hardware sind hier ungeprüft.

## Installation auf dem Galaxy A51

Am 02.01.2027 wurde [Version 18 (1.0.4)](../../release/design-18/INSTALLATION.md) als Update über Version 17 installiert. Android meldete dieselbe Paketkennung, dasselbe Erstinstallationsdatum und dasselbe Datenverzeichnis. Die Prüfsumme der installierten APK stimmt mit der lokalen Datei überein. Es gibt eine installierte HANDWRITING-App mit einem Starteintrag. Der Start war erfolgreich, der Prozess lief und beim Start wurde kein Absturz gemeldet.

Persönliche Daten und die Anmeldung mit einem echten Konto wurden auf dem Galaxy nicht geprüft. Die neuen Bibliotheksfunktionen wurden nur im isolierten Testsystem abgenommen. Die automatische Zuordnung älterer lokaler Bibliotheken bleibt offen. Es gab weder kostenpflichtige KI-Aufrufe noch eine Veröffentlichung.

## Reproduktion unter Windows

Voraussetzung für die Benutzeroberfläche ist das vorhandene, isolierte Auth02-Labor. Der [Gerätehelfer](../verification/accounts/Test-Design18.ps1) startet eine schreibgeschützte Kopie und spricht nur diesen Emulator an. Für den Kontotest muss Docker Desktop laufen. Die lokalen Konfigurationswerte bleiben außerhalb der Dokumentation.

```powershell
$env:AUTH02_HOME='C:\hw-auth02'
$localPublicPlaceholder=(Select-String -Path PROJECT_MANAGEMENT/verification/accounts/accounts.gradle -Pattern 'SUPABASE_ANON_KEY"\) == "([a-z_]+)"').Matches.Groups[1].Value
if (-not $localPublicPlaceholder) { throw 'Laborplatzhalter fehlt' }
Push-Location android
.\gradlew.bat --offline -PHW_AUTH=true -PHW_LUNA=true -PHW_GOOGLE=false -I ../PROJECT_MANAGEMENT/verification/accounts/accounts.gradle -PSUPABASE_URL=https://localhost:56343 "-PSUPABASE_ANON_KEY=$localPublicPlaceholder" :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest
.\gradlew.bat --offline -PHW_AUTH=true -PHW_LUNA=true -PHW_GOOGLE=false -PHW_PHONE_UPDATE=18 :app:assembleRelease :app:testReleaseUnitTest :app:lintRelease
Pop-Location
python -B PROJECT_MANAGEMENT/verification/accounts/verify_phone17.py --18
.\PROJECT_MANAGEMENT\verification\accounts\Test-Design18.ps1 -Journey
python -B ios/Scripts/test_ci.py
```
