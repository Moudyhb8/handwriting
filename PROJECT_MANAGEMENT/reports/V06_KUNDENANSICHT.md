# HANDWRITING · Bedienung aus Kundensicht

## Grundlage

- [Android Layout](https://developer.android.com/design/ui/mobile/guides/layout-and-content/layout-basics) und [Material-Komponenten](https://developer.android.com/design/ui/mobile/guides/components/material-overview) empfehlen, zusammengehörige Schritte zu gruppieren und die wichtigste Handlung hervorzuheben. Die Hauptaktion hängt vom Stand der Handschrift ab.
- [Android Accessibility](https://developer.android.com/guide/topics/ui/accessibility/apps) und [Compose](https://developer.android.com/develop/ui/compose/accessibility/api-defaults) empfehlen mindestens 48 dp große Bedienflächen und eindeutige Beschriftungen. [Schriftvergrößerung](https://developer.android.com/about/versions/14/features#non-linear-font-scaling) erfordert Tests mit vergrößerter Systemschrift.
- Das GOV.UK Design System empfiehlt [Details auf Anfrage](https://design-system.service.gov.uk/components/details/) und [konkrete Fehlerhilfen](https://design-system.service.gov.uk/components/error-message/). Bei HANDWRITING bleiben Warnungen, Freigaben und der jeweils nächste Schritt sichtbar. Technische Angaben und selten benötigte Einstellungen dürfen warten.

## Ausgangslage

Zuvor fragte die Begrüßung nach einem optionalen Namen und die Startseite erklärte dieselbe PDF-Auswahl mehrfach. Auch bei einer leeren Bibliothek erschienen Werkzeuge ohne Funktion. Für den Nutzertest wurde eine eigene lokale Installation ohne Anbieterzugänge, Echtdaten oder Verbrauch erstellt.

## Umsetzung

- Gaststart und Beispiel stehen vorn. Anzeigename und Sprache liegen im Profil. Suche und Sortierung erscheinen ab zwei gespeicherten Dokumenten.
- Die Startkarte wählt Einrichtung, Ergänzung oder Dateiauswahl anhand der verfügbaren Schrift. Beim Vorlagenspeichern zeigt erst ein erfolgreicher Schreibvorgang die Importansicht.
- In den Notizen stehen Ausschnitt und Fehlerhilfe zusammen. Unsichere Vorlagenfelder stehen in der Detailansicht oben. Ein fehlender Buchstabe wird nicht ungeprüft übernommen.
- Die Vorschau hält die PDF-Aktionen erreichbar. Bei Überlauf lässt sich die Schrift direkt verkleinern. Lange Zeichenlisten und Feinabstimmung lassen sich bei Bedarf einblenden.
- Die Aufgabenwahl beginnt mit PDF, Bildern oder Kamera. Bildwerkzeuge folgen erst nach der Auswahl. Die Online-Variante behält Empfänger, Datenumfang, Prüfung und Freigabe. Die Kontodialoge haben beschriftete, über die ganze Zeile bedienbare Zustimmungen.

Erste Prüfung mit 282 Debug- und 273 Release-Tests sowie 36 statischen Datenschutzprüfungen erfolgreich. Der erste Datenschutzlauf verlangte die explizite Kennzeichnung als KI-Antworten. Der Hinweis wurde präzisiert und der Test unverändert wiederholt.

## Geräteprüfung

[Installationsanleitung](../../release/ui-11/INSTALLATION.md) · [Rundgang](../screenshots/UI_11/index.html) · [Eingabe](../../release/ui-11/Beispiel-Text.pdf) · [Export](../../release/ui-11/Beispiel-Ausgabe.pdf)

Auf Medium_Phone mit API 37 im Flugmodus. Die Kennungen `com.handscript.app.ui11` und `com.handscript.app.ui11.qa` sind von der bisherigen App getrennt. Die Eingaben sind synthetisch. Keine Übernahme persönlicher Profile und keine Installation auf dem verbundenen Telefon.

1. Ohne Konto gestartet, Profil und leere Bibliothek geöffnet. Über die Schreibvorlage im Android-Dateidialog zwei A4-Seiten gespeichert. Die anschließende Ansicht bot direkt den Import an.
2. Die ausgefüllte Vorlage aus `verification/Demo.pdf` über die App eingelesen. Nach dem Speichern der Schrift erschien die Auswahl für den getippten Text. Stil geöffnet, die PDF über Android gespeichert und die Ausgabe erneut gerendert. Das Format 420 × 520 pt ist erhalten. In allen vier Textbereichen liegt sichtbare Schrift. Die Kontrolle berücksichtigt die Vektorpfade dieser Version. Allein nach Bildmasken zu zählen hätte die Schrift übersehen.
3. Das Rechenblatt mit drei Aufgaben führte zu drei Ergebnissen. In der Bibliothek und nach dem Sprachwechsel blieben die Dokumente erhalten. Englische Notizenprüfung mit einer weiteren synthetischen Datei geöffnet.
4. Kleines Fenster mit 320 dp Breite und 140 sowie 200 Prozent Schrift, Englisch im Dunkelmodus, Tablet und Querformat geprüft. Beim ersten zusätzlichen Lauf mit 200 Prozent blieben zwei von 13 Aktionen außerhalb des sichtbaren Ausschnitts. Der Dialog scrollt jetzt den Titel zusammen mit dem Inhalt und hält die Entscheidungen sichtbar. Bei sehr niedriger Resthöhe, etwa mit Tastatur, kann der komplette Dialog scrollen.
5. Die beiden neuen Prüfungen zu Einwilligung und Seitenauswahl arbeiten ohne Server. Die Kontoansicht verwendet einen Client, der jeden Verbindungsversuch abbricht. Die Testauswahl endet mit einem lokalen Datenobjekt ohne Übertragung.

Die Galerie dokumentiert die Schritte während der Entwicklung der Vorschau 11. Die Aufnahmen zeigen keine echten Kundendaten. Alle 21 Abbildungen und internen Verweise im lokalen Edge bei 320, 390 und 1280 Pixeln geprüft.

## Ergebnis vom 31.12.2026

[APK für Android ab 8](../../release/ui-11/HANDWRITING-UI-11.apk) · [Prüfsummen](../../release/ui-11/SHA256SUMS.txt) · [Prüfung](../test-results/UI_11/Pruefung.txt) · [Android](../test-results/UI_11/raw.csv) · [Große Schrift](../test-results/UI_11/large.csv)

| Bereich | Ergebnis |
|---|---|
| Projekt | 282 Debug- und 273 Release-Tests bestanden. Alle 36 statischen Datenschutzprüfungen erfolgreich. |
| Android auf Deutsch | 96 bestanden. 14 wegen fehlender externer Beispieldaten oder Laufparameter übersprungen. Keine Fehlschläge. |
| Android auf Englisch | Alle 13 wiederholten Bedienprüfungen im Dunkelmodus mit 320 dp Breite und 200 Prozent Schrift bestanden. |
| Android Lint | Keine Fehler. Je Variante 41 Warnungen, davon 37 UseKtx, eine UnusedAttribute und drei TrustAllX509TrustManager aus der Abhängigkeit bcpkix-jdk15to18. |
| Lokaler Build | Optimierte APK mit Testschlüssel, v2-Signatur geprüft, zipalign mit 16 KiB erfolgreich. Android 8 ist die Mindestversion. Geprüft wurde API 37. Keine Internetberechtigung in dieser APK. |
| Aktualisierung | Update der Testinstallation per adb install -r. Erstinstallation unverändert. SHA-256 der installierten Datei stimmt mit der ausgelieferten APK überein. „Meine Schrift“, „Am See“ und „Lösungen“ blieben erhalten. „Am See“ aus der Bibliothek geöffnet und nach dem Sprachwechsel erneut exportiert. Beide Exporte waren bytegleich. |

Der Nachweis gilt für die lokale Bedienung mit synthetischen Testdaten im Emulator. Das Update wurde innerhalb der Vorschau 11 geprüft. Ein Test auf einem physischen Telefon, eine Prüfung der gesprochenen TalkBack-Ausgabe, Beobachtungen mit echten Nutzern und eine erneute Prüfung mit Live-Konten stehen aus. Die Testversion ist vom Play-Paket getrennt. Es erfolgten keine Veröffentlichung, keine Änderung am Server und kein KI-Aufruf.

## Reproduktion

Unter `android` für die getrennte Vorschau mit lokalem Testschlüssel ausführen.

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:assembleRelease :app:lintDebug :app:lintRelease -I ../PROJECT_MANAGEMENT/verification/ui-preview.gradle -PHW_OCR=true -PHW_AUTH=false -PHW_LUNA=false -PHW_GOOGLE=false --offline --continue --max-workers=3
```

Debug- und Android-Test-APK aus `app/build/ui11/outputs/apk` ausschließlich auf einem isolierten AVD installieren. Der vollständige Lauf verwendet `adb -s emulator-5582 shell am instrument -w -r com.handscript.app.ui11.qa.test/androidx.test.runner.AndroidJUnitRunner`. Das Protokoll trennt Status 0 von wegen fehlender Voraussetzungen übersprungenen Fällen. Die Prüfung mit großer Schrift umfasst CustomerUiTest, SmokeNavigationTest, StudioAccessibilityTest, ToggleAccessibilityTest und LocalCorrectionDialogTest. Ab Repository zusätzlich `python PROJECT_MANAGEMENT/release/privacy/check_privacy.py` ausführen.
