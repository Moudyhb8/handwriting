# RC2 · Lokale Abnahme am 20.12.2026

Maßgeblich ist das [AAB 1.0.0 (3)](RELEASE.md) mit SHA-256 `02bfddb8c98711d1c20770023a41946707248ab0d8b4adfa6535e93a8cf8d392`. Der erste Zwischenbau zeigte „Namen entfernen“ bei leerem Namen. Nach der Korrektur wurden Bundle, APK und Tests erneuert. Die Ergebnisse im Folgenden gehören zur letzten Fassung, sofern nicht ausdrücklich anders bezeichnet. Alle Eingaben sind synthetisch.

## Welche Version wurde wo geprüft?

| Prüfobjekt | Ergebnis |
|---|---|
| [JVM Debug](reports/testDebugUnitTest.zip) und [JVM Release](reports/testReleaseUnitTest.zip) | Je 168 bestanden, keine Fehler oder Auslassungen |
| [Instrumentierung auf Medium_Phone](reports/android-avd.txt) · API 37 · `com.handscript.app.debug` | 29 von 29 in 64,308 s |
| [Instrumentierung auf Galaxy A51](reports/android-a51.txt) · SM-A515F · Android 12 · `com.handscript.app.a51test` | 29 von 29 in 200,446 s |
| Aus dem AAB abgeleitete Universal-APK · Medium_Phone · `com.handscript.app` | Update von RC1 und Neuinstallation, DE/EN, Flugmodus, Vorlagen und OCR, Teilprofil, Freigaben, zwei Layouts und zweiter Viewer geprüft |
| [Lint Debug](reports/lint-debug.txt) und [Lint Release](reports/lint-release.txt) | Je 0 Fehler und 49 Warnungen, [keine neuen Meldungen gegenüber RC1](reports/lint-diff.txt) |
| [RC2-Prüfung](reports/rc-check.txt) und [Regression](reports/regression.txt) | Erfolgreich, einschließlich PDFs, Verpackung, Berechtigungen und Store-Assets |

Die Android-Tests liefen mit OCR und ausgeschalteter Kontoanbindung auf Debug-Paketen. Der [erste A51-Lauf](reports/android-a51-first.txt) mit dem Zwischenstand scheiterte in vier UI-Tests. Das Gerät war im Ruhezustand und Compose fand keine Oberfläche. Im abschließenden Lauf mit aktivem Bildschirm und korrigiertem Build waren alle Tests erfolgreich. Der separate A51-Build nutzte [a51.gradle](../../verification/a51.gradle), ein eigenes Ausgabeverzeichnis und das Suffix `.a51test`. Vorher und nach dem Entfernen beider temporärer Pakete war die persönliche Debug-App unter ihrer bisherigen ID vorhanden. Kein Austausch persönlicher Daten. Die Release-APK wurde ausschließlich auf dem Emulator installiert.

## Release-APK im Flugmodus

1. **Update.** Aus dem unveränderten RC1-Bundle wurde mit demselben lokalen Testschlüssel eine Universal-APK erzeugt. [Profil und „Der Mond“](screens/rc1base.png) unter Code 2 angelegt. Installation von Code 3 über `adb install -r` ließ die [Erstinstallation um 23:27:29](reports/update.txt) unverändert. [Profil und Dokument](screens/updated.png) blieben erhalten. Das [alte Dokument](screens/restored.png) ließ sich mit der Schrift wieder öffnen. Das ist kein Test der Play-Signaturkette.
2. **Erster Start.** Das Paket auf dem separaten Emulator entfernt und die geprüfte APK im Flugmodus frisch installiert. In [Deutsch](screens/dehome.png) und nach Löschen der Testdaten auf [Englisch](screens/enhome.png) führte der direkte Start ohne Konto zur Einrichtung. [Mein Profil](screens/profile.png) enthielt weder „Online-Konto“ noch das Entfernen eines nicht gespeicherten Namens. [Datenschutz](screens/datenschutz.png) war offline lesbar.
3. **Vorlage und fertiges Profil.** Über „Vorlage verwenden“ die ausgefüllte [Demo](pilot/Moderation/Demo.pdf) importiert. Nach dem Speichern öffnete sich der Dateidialog automatisch. [Lernblatt](pdf/Lernblatt.pdf) und [Worksheet](pdf/Worksheet.pdf) getrennt konvertiert. Unter „Stil ändern“ Blau gewählt. Der spätere Weg über „Getippte PDF wählen“ öffnete die Dateiauswahl und anschließend direkt die Vorschau. Originalformat über den Android-Speicherdialog gesichert.
4. **Freigaben.** In Android Files das Worksheet ausgewählt, [Teilen](screens/realshare.png) und HANDWRITING gewählt. [Systemauszug](reports/share.txt) bestätigt den Absender DocumentsUI, ACTION_SEND, die Datei und die Leseberechtigung. [Die englische Vorschau](screens/actual.png) erschien ohne weitere Dateiauswahl. Für den Gegenversuch eine gültige MediaStore-URI als EXTRA_STREAM ohne Lesefreigabe an die App gesendet. Es erschien [„Access to this PDF was lost“](screens/lost.png). „Choose another PDF“ und erneute Auswahl führten [zur Vorschau](screens/reselect.png). Das simuliert fehlendes Leserecht beim Öffnen, keinen nachträglichen Entzug während des Lesens.
5. **Notizen und begonnene Probe.** Mit frischen Testdaten [Mitschrift-Demo](pilot/Moderation/Mitschrift-Demo.pdf) über die Notizoption importiert. Die [lokale OCR](screens/ocr.png) zeigte 15 Zeilen. „Ioh sehreibe“ auf [„Ich schreibe“](screens/notecorrect.png) korrigiert und geprüfte Einzelzeichen übernommen. Die [Übersicht](screens/partial.png) zeigte „7 von 8 Buchstaben erkannt“ und „Schriftprobe ergänzen“.
6. **Wartende PDF.** Zusätzlich das Lernblatt über Android ACTION_SEND mit Daten-URI, EXTRA_STREAM und Lesefreigabe gestartet. Nach dem Einlesen [wartete die PDF](screens/shared.png). Nach `am force-stop` und [Neustart](screens/resume.png) waren die PDF und der Profilstand weiterhin vorhanden. Die [Teilprobe](pdf/Teil.pdf) mit zwei gefüllten Buchstabenreihen ergänzte das Profil. „Der Mond“ öffnete automatisch, ohne neue Inhaltsauswahl.
7. **Kleines Display.** Bei 1080 × 1920 Pixeln, 540 dpi, 320 dp und 130 % Systemschrift erschienen fehlende und angenäherte Zeichen zusammen auf [Deutsch](screens/smde.png) und [Englisch](screens/smen.png). Die frühere [deutsche Fassung](../../verification/marketing/320-de.png) zeigte kaum Papier. Nun waren Titel und erste Textzeilen direkt sichtbar. Bis zu vier Zeichen pro Gruppe, beide Korrekturaktionen und der deaktivierte Speicherknopf blieben sichtbar. Über die Vorlage Demo.pdf ergänzt, [zur Vorschau zurückgekehrt](screens/full.png) und [gespeichert](screens/smallsave.png). Scrollen ist für längere Seiten und Optionen weiterhin nötig.
8. **Neues Papier.** Im englischen Stilmenü das Layout gewechselt. Die [Warnung vor entfallenden Bildern und Linien](screens/newpage.png) blockierte das Speichern bis zur ausdrücklichen Bestätigung. Das linierte A4-Ergebnis wurde lokal gespeichert. Das Originalformat und die A4-Datei im separaten Android-Viewer `com.google.android.apps.docs/com.google.android.apps.viewer.PdfViewerActivity` geöffnet und betrachtet. [Original](screens/viewer.png) · [A4](screens/viewerA4.png).

## Gespeicherte Ausgaben und technische Prüfungen

| Android-Export | Mit PyMuPDF geprüft |
|---|---|
| [Mond-Blau](pdf/Mond-Blau.pdf), [Direkt](pdf/Direkt.pdf), [Wiederaufnahme](pdf/Wiederaufnahme.pdf) | Je eine Seite, 470 × 558 pt, 181 Bildplatzierungen, sieben Grafikobjekte und kein extrahierbarer Computertext |
| [Moon-Blue](pdf/Moon-Blue.pdf) | 470 × 558 pt, 155 Bildplatzierungen, sieben Grafikobjekte |
| [Moon-A4](pdf/Moon-A4.pdf) | 595 × 842 pt, 155 Bildplatzierungen, Linien und extrahierbare Seitennummer 1 / 1 |

Die neue Instrumentierung erzeugte die Belege im privaten Debug-Cache unter `cache/exports`. Sie wurden über `adb exec-out run-as` ausgelesen. In der Ebenen-PDF blieben Seiten 2, 4 und 5 pixelgleich. Seiten 1 und 3 ergaben 69 Masken. Beim zweispaltigen und tabellarischen Testblatt waren es 121. Vier Papiertypen, A4 und Letter, Varianten und 24-seitige Dokumente wurden erneut geprüft. Die [A51-Einzelmessung](reports/timings-a51.txt) ergab 29,103 s vom Start bis zum ersten Vorschaubild und 3,505 s für den privaten Export, [AVD](reports/timings-avd.txt) 6,538 s und 1,411 s. Das sind synthetische Debug-Messungen.

Im Lint-Vergleich wurden Pfadpräfixe und Zeilennummern normalisiert, dann Dateipfad, Meldung, Regel und Häufigkeit verglichen. Identisch sind 23 KTX-Hinweise, 13 Versionshinweise, sechs ungenutzte Ressourcen, zwei Speicherabfragen, ein Versionsvergleich, ein Attribut für neuere APIs und drei TLS-Warnungen aus dem transitiven bcpkix-JAR 1.72. Diese wurden nicht unterdrückt. Beide Release-Manifeste enthalten kein Internetrecht. Vor einer Netzwerkvariante die TLS-Befunde erneut untersuchen. Die Compilerwarnung zur veralteten Billing-Methode stammt aus dem Debug-Quellensatz. Kein neuer Release-Blocker aus Lint.

Die zehn Aufnahmen aus dem Marketingentwurf wurden visuell mit den Release-Ansichten in beiden Sprachen verglichen. Layout, Texte und Aufgaben stimmen überein. Zeitstempel und zufällige Schriftvarianten können abweichen. Kein Ersatz erforderlich. Die Play-Bilder bleiben getrennt von den Abnahmebildern.

## Wiederholung

Nach dem [Build](RELEASE.md) die beiden Debug-APKs ausschließlich auf einem entbehrlichen Testgerät installieren. Gezielter Aufruf über `adb -s SERIAL shell am instrument -w com.handscript.app.debug.test/androidx.test.runner.AndroidJUnitRunner`. Auf dem A51 mit `-I ../verification/a51.gradle` und freiem temporärem Ausgabeverzeichnis in `HW_DEVICE_BUILD` nur die Debug-APKs bauen. Vor Installation die Paketkennung und das Fehlen dieser Testpakete prüfen. Den Runner dort mit `com.handscript.app.a51test.test` starten. Bildschirm während der UI-Tests aktiv halten.

Aus dem Projektstamm mit PyMuPDF und den lokalen Artefakten ausführen. Die erste Prüfung bezieht sich auf RC2, die zweite weiterhin auf die historischen RC1-Belege. Die dritte berücksichtigt außerdem das aktuelle Buildverzeichnis und die abgelegten Referenzen.

```powershell
python verification/check_rc.py --rc2
python verification/check_rc.py
python verification/check.py --device-log release/rc2/reports/android-avd.txt
git diff --check
```

Kein Test mit echten Personen, keine Abnahme von Goodnotes, Play-Installation, 16-KB-Laufzeit oder Netzwerkverkehr. [Nutzertest vorbereiten](../../PILOT.md).
