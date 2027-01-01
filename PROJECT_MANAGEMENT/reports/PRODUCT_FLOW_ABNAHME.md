# HANDWRITING 17 · Lokale Abnahme am 01.01.2027

**Android-Telefon und Tablet** bieten im isolierten Emulator eine bestätigte E-Mail-Anmeldung, eine kurze Einführung, zwei Hauptaktionen und die Dokumentliste. Für den geprüften Weg über ein synthetisches Arbeitsblatt kann man eine Lösung speichern, b) erklären und ändern, die Änderung zurücknehmen und eine private PDF erneut laden. Der Dialog verwendet feste Testantworten. Bei gleichzeitigen Änderungen an einem Dokument auf neuem Papier kann Android beide Fassungen vergleichen und eine eigene Kopie anlegen. Eine vollständige eigene Schrift und beliebige Aufgaben sind damit nicht abgenommen.

**iPhone und iPad** haben einen gemeinsamen Swift-Quellstand. Anmeldung, Kontoprofile, bearbeitbare Dokumente, Fragen, Vorschläge und private PDF-Dateien sind im Code angebunden. Ein Swift-Client unter Linux hat das Android-Dokument geändert. Android hat die Fassung geöffnet. Der separate Dateitest hat zwei Android-PDFs übermittelt. Ein neues Apple-Gerät kann hier noch keine installierbare App beziehen. Es fehlen Xcode, native Prüfung, Signierung und eine genehmigte, erreichbare Testumgebung.

[Interaktive Galerie](../test-results/Flow17/index.html) · [Lokale Anleitung](../../release/flow-17/ANLEITUNG.md) · [Android-App](../../release/flow-17/HANDWRITING-17.apk) · [Instrumentierung](../../release/flow-17/Test-17.apk) · [Xcode-Quellen](../../release/flow-17/HANDWRITING-Apple-17.zip) · [SHA-256](../../release/flow-17/SHA256SUMS.txt)

## Was sich ausprobieren lässt

Für die vorbereitete Testreise im Projektstamm in PowerShell `.\release\flow-17\Start-Labor.ps1 -Modus Demo` aufrufen. Sie benötigt das vorhandene Auth02-Labor. Der [automatische Starttest](../test-results/Flow17/starttest2.txt) prüfte die beiden ausgelieferten Test-APKs, den Start einer schreibgeschützten Emulatorinstanz, zwei temporäre Server, die Registrierung und das vorbereitete Konto. Für einen leeren Start gibt es den Modus Manuell. Die interaktive Windows-Fensterführung, die Android-Dateiauswahl und das manuelle Öffnen von Mailpit im Browser wurden nicht durchgeklickt. Der Modus Pruefen führt keine Installation aus.

|Schritt|Im Labor beobachtet|Offene Abnahme und Auswirkung|
|---|---|---|
|Erster Start|Registrierung, Mailpit und PKCE-Rücksprung in DE und EN. Neues Konto ohne Produktzugriff vor Bestätigung.|Echte Zustellung, Google, Apple, Identitätsverknüpfung und alle Wiederherstellungsvarianten fehlen. Kein Nachweis einer plattformübergreifenden Provider-Anmeldung.|
|Einführung und Start|[Telefon](../test-results/Flow17/phone-de-intro.png), [Startseite](../test-results/Flow17/phone-de-home.png), [Tablet](../test-results/Flow17/tablet-de-home.png) und [Englisch](../test-results/Flow17/tablet-en-home.png). Der frühere Pfeil in der Rechnung war in der Musterschrift ungültig und wurde ersetzt.|Die Einführung lässt sich überspringen. Hilfewiederholung, große Schrift, Bildschirmleser, kleine Fenster und weitere Ausrichtungen brauchen vollständige Tests.|
|Profil|[Vorlage oder Mitschrift](../test-results/Flow17/phone-de-setup.png). Eine [leere Vorlage](../test-results/Flow17/phone-de-blank.png) lässt sich nicht speichern. Nach der [synthetisch ausgefüllten Vorlage](../test-results/Flow17/phone-de-filled.png) ist die Funktion verfügbar. Swift hat anschließend mindestens 24 Buchstaben, ö und das Semikolon geprüft.|Die Formendaten sind technische Testdaten. Die Instrumentierung übergibt die PDF an den App-Import und öffnet die echte Prüfansicht isoliert. Systemauswahl, freie Mitschrift, Variantenqualität und die vollständige Freigabe mit persönlichen Proben sind offen. Keine Bewertung menschlicher Ähnlichkeit.|
|Offline und Rückkehr|[Verbindungssperre](../test-results/Flow17/phone-de-paused.png) über ein simuliertes Ereignis mit bestehender Sitzung. Erneut versuchen lädt den bestätigten Kontostand. Die Einrichtung bleibt erreichbar.|Der Emulator ist im Flugmodus mit lokalem Tunnel. Abbruch genau während Auftrag, Upload oder Systemexport, Prozessende und Wiederanmeldung auf allen Geräten sind nicht vollständig geprüft.|
|Aufgaben lösen|Das [synthetische Schulwegblatt](../../android/app/src/androidTest/assets/flow17.pdf) wird über den realen PDF-Import der App eingelesen. Die Instrumentierung übergibt die Datei an das Modell der Oberfläche. Sie tippt zweimal auf die bestätigte Sendeaktion. Der Server erhält nur einen Arbeitsblattauftrag.|Kein physischer Dateiauswahldialog. Der Testanbieter liefert die festgelegte passende Antwort. Er belegt keinen Lernerfolg oder eine Erkennungsqualität bei beliebigen Aufgaben.|
|b) bearbeiten|Meine Dokumente → Lösungen → Lösung anpassen → b). „Warum 0,4?“ fragen. Nach ausdrücklicher Zustimmung erscheint die Erklärung. Weiter anpassen → Lösung ändern → „Mit Dreisatz“. Bisherige und vorgeschlagene Fassung prüfen. Übernehmen schreibt Revision 2 und Rückgängig Revision 3.|Der Test deckt die Einzelaufgabe ab. Nachfragen mit Bezug auf frühere Vorschläge, 12,5-km-Korrektur, Abhängigkeiten von a) und c), atomare Folgeänderungen und ein vollständiger Verlauf sind offen.|
|Gerätewechsel|Swift meldet sich über eine zweite GoTrue-Sitzung im selben Konto an. Er liest Profil und alle drei Aufgaben. Revision 4 ändert Papier, Tintenfarbe, Abstand und Rand. Android liest die Fassung nach Prozessende.|Tatsächliche iPad-Anmeldung, Stift, Mehrfenster, native Apple-Vorschau, Verknüpfung mit anderen Anbietern und fortlaufende Arbeit während Netzwechsel sind nicht belegt.|
|PDF-Ausgabe|Der Android-Renderer schreibt mit dem eben aus der Vorlage übernommenen Profil eine PDF. Die App-Schnittstelle speichert sie als Revision 5 im privaten Bucket. Erneutes Speichern derselben Datei erzeugt keine neue Fassung. Nach Prozessneustart stimmt jedes Byte überein.|Test mit internem Export und Download. Der Systemdialog mit persönlicher Schrift und fehlendem Speicher ist nicht vollständig geprüft. Export auf neuem Papier bis 16 MiB. Große Dateien müssen bei Abbruch vollständig wiederholt werden.|
|PDF umwandeln|Dieselbe getippte Datei wird über den Umwandlungsweg im App-Modell eingelesen und exportiert. Keine Lösung, keine Änderung des eigenen Profils und kein zusätzlicher Modellauftrag.|Systemauswahl und Bedienung des zweiten Wegs sind nur teilweise geprüft. Freie Scan-Transkription und die Übertragung vollständiger Originalebenen fehlen. Scans sind kein gesicherter Produktweg.|
|Konto und Löschen|[Privater Speichertest](../test-results/Flow17/storage5.txt) prüft unter anderem den Fremdzugriff, abgelaufene Dateien, erneute Anmeldung, Entfernung aller Versionen und das Löschen über die Storage-API.|Der Aufräumjob wurde im Labor aufgerufen. Der produktive Zeitplan, unterstützte Weblöschung, Providerwiderruf und Aufbewahrung von Backups sind offen. Ohne laufenden Job können unzugängliche Objekte bestehen bleiben.|

## Wenn zwei Geräte gleichzeitig speichern

Ein zweiter angemeldeter Client bearbeitet die Version, die im Android-Editor bereits geöffnet ist. Der Server bestätigt dafür Revision 6 mit 24 mm Seitenrand. Android versucht anschließend, einen Rand von 19 mm auf Grundlage von Revision 5 zu speichern. Der Server weist die Änderung mit HTTP 409 ab. Die App sichert den eigenen Entwurf im privaten Ordner des Kontos. **Vergleichen** liest die andere Fassung mit einer neuen Sitzungsprüfung. **Später** lässt den Entwurf zur späteren Entscheidung stehen.

![Vergleich der beiden Seitenränder in der deutschen Handyansicht](../test-results/Flow17/phone-de-compare.png)

Nach einem erzwungenen Prozessende erscheint der ungelöste Konflikt wieder. **Als Kopie behalten** legt die eigene Fassung mit einer getrennten Dokument-ID und denselben drei Teilaufgaben an. Nach einem zweiten Prozessende lässt sich diese Kopie öffnen. Der zweite Client kontrolliert die genauen Ränder, zwei getrennte Dokumente und die unveränderten Aufgaben. Die fertige PDF des Originals wird nicht als Export der Kopie ausgegeben. Die Zahl der Modellaufträge bleibt unverändert. [Telefonprotokoll](../test-results/Flow17/device28.txt) · [Tabletprotokoll](../test-results/Flow17/device29.txt) · [Vergleich auf dem Tablet](../test-results/Flow17/tablet-de-compare.png) · [Englische Ansicht](../test-results/Flow17/phone-en-compare.png).

Der Vergleich zeigt Text, Titel und ausgewählte Stileinstellungen. Änderungen der Handschrift selbst, eine Löschung während der Bearbeitung, der Verbindungsabbruch genau nach Annahme der Kopie sowie die Übernahme älterer lokaler Dateien sind damit nicht geprüft. Die Apple-Quellen enthalten die Auswahl und eine Bindung des Editors an seine Ausgangsrevision. Der Swift-Test prüft die eigenständige Zuordnung der Aufgaben zur Kopie. Ungesicherte Apple-Entwürfe können beim Beenden der App verloren gehen. Die Wiederaufnahme auf Apple-Geräten und die native Bedienung sind offen.

## Dasselbe Blatt mit derselben Schrift in beiden Modi

Im Folgenden steht links die von der App privat gespeicherte Lösung nach dem Gerätewechsel und rechts die reine Umwandlung. Beide Eingaben verwenden das [Schulwegblatt](../../android/app/src/androidTest/assets/flow17.pdf). Die Umwandlung muss die Fragen enthalten. In der Lösung stammen die Ergebnisse vom lokalen Testanbieter.

|Aufgaben lösen|PDF umwandeln|
|---|---|
|[![Lösung](../test-results/Flow17/phone-de-template.png)](../test-results/Flow17/phone-de-template.pdf)|[![Umwandlung](../test-results/Flow17/phone-de-convert.png)](../test-results/Flow17/phone-de-convert.pdf)|

[Tablet-Lösung](../test-results/Flow17/tablet-de-template.pdf) · [Tablet-Umwandlung](../test-results/Flow17/tablet-de-convert.pdf) · [PDF-Prüfung aller vier Ansichten und Sprachen](../test-results/Flow17/pages.txt)

## Gerenderte Ergebnisse

[Vorher als A4-PDF](../test-results/Flow17/Vorher.pdf) · [Mit Dreisatz als A4-PDF](../test-results/Flow17/Dreisatz.pdf) · [Messung](../test-results/Flow17/pdf-comparison.txt)

|Bisheriger Rechenweg|Vorschlag mit Dreisatz|
|---|---|
|![Ursprüngliche Fassung](../test-results/Flow17/Vorher.png)|![Dreisatz](../test-results/Flow17/Dreisatz.png)|

Die Vorschauen sind Ausschnitte der echten PDFs. [FlowRevisionTest](../../android/app/src/authPreviewTest/java/com/handscript/app/FlowRevisionTest.kt) verwendet den Android-Renderer, eine festgelegte Musterschrift und dieselbe Ausgangsstruktur. Dieser isolierte Renderfall ist getrennt von der Bedienprobe. Die vier Abschnitte ab 07:38 Uhr enden um 07:50, 07:56, 08:20 und 08:28 Uhr. Die 24 Minuten entsprechen 0,4 Stunden. Bei 12 km sind das 30 km/h. Mit neun Minuten Verzögerung ist die Ankunft 08:37 Uhr, zwei Minuten zu spät. Ein weiterer PDF-Leser verglich bei 72 und 144 dpi alle Bildzeilen. Nur die drei Rechenschritte in b) unterscheiden sich. Der übrige Inhalt ist pixelgleich. Zur Stabilisierung wird die Handschrift pro Aufgabe aus dem lokalen Textabschnitt abgeleitet.

Die Umwandlung ist eine lokale PDF mit Originalebene. Sie steht daher noch nicht vollständig auf dem zweiten Gerät zur Verfügung. Beim Ergebnis von c) nennt die Laborlösung die Uhrzeit 08:37. Die ausdrückliche Angabe „zwei Minuten zu spät“ ist nur im getrennten A4-Vergleich zu sehen. Die festgelegten Antworten sind kein Nachweis mathematischer Qualität.

## Prüfergebnisse und Reproduktion

|Prüfung|Ergebnis|
|---|---|
|[Android-Build](../test-results/Flow17/verify7.txt) und [Bestandszählung](../test-results/Flow17/inventory.txt)|301 Debug und 292 Release, alle bestanden. Release-Lint 0 Fehler und 44 Warnungen. Unsigniertes Release-APK und AAB im Build-Ordner.|
|[Telefon](../test-results/Flow17/device28.txt) und [Tablet-Ansicht](../test-results/Flow17/device29.txt)|Dieselben [Debug-Signaturen und Paketnamen](../test-results/Flow17/package.txt) und identischen APK-Hashes. Je fünf UI-Tests, ein Renderer-Test und neun Instrumentierungsschritte je Sprache. 48 Durchführungen auf einem AVD in zwei Konfigurationen.|
|[Backend](../test-results/Flow17/denofinal.txt) und [Kontodaten](../test-results/Flow17/flowReview.txt)|195 Deno-Tests. Darüber hinaus PostgREST, fünf kollidierende Wiederholungen, Sitzungsprüfung, fremde Daten, abgelehnte Revision und Löschmarken.|
|[Swift](../test-results/Flow17/swift9.txt), [Dateitransfer](../test-results/Flow17/storage5.txt) und [Apple-Prüfskripte](../test-results/Flow17/iosCI3.txt)|50 portable Swift-Tests und 12 lokale Prüfungen der Buildskripte bestanden. 62 Xcode-Tests im Quellbestand ermittelt. Auf Apple-Plattformen wurde davon keiner ausgeführt.|
|[Projektsteuerung](../test-results/Flow17/management.txt) und [Pilotwerkzeuge](../test-results/Flow17/pilot.txt)|3 beziehungsweise 9 Tests bestanden. Keine Testpersonen und keine echten Pilotdaten.|

Gegenüber dem historischen Vergleich von 262/255 Android- und 183 Backendtests ist der jetzt ausgeführte Bestand größer. Die früheren 42 Android-Gerätetests, 100 PDF-Fälle und 27 Signaturprüfungen sind nicht als vollständig wiederholte Serien ausgewiesen. Die zwei neuen Laborsignaturen sind geprüft. Ausstehend sind insbesondere der Updatepfad mit alten Daten, die Messung der ersten tatsächlich sichtbaren Seite und die gesamte frühere Geräteabnahme.

Zusätzlich zur Bedienprobe liefen vier [PDF-Prüfungen mit Speicherstichproben](../test-results/Flow17/measurements.txt). Die fünfseitigen Beispiele zu Hintergründen, Sonderfällen und Drehungen bestanden. Einschließlich Prozessstart und Testprüfungen dauerten sie 5,052 s, 2,495 s und 2,434 s. Der höchste gemessene PSS-Wert dieser drei Tests betrug 264.818 KiB. Das ist der anteilige Speicher des Prozesses zum Messzeitpunkt. Für die fünf Seiten sind Import- und Exportzeit nicht einzeln erfasst.

Die vorhandene 24-Seiten-Prüfung mit Renderfassung 2 benötigte im Debug-Emulator 3,350 s für den Import. Nach 4,629 s war die erste Seite in einen Bildpuffer gezeichnet. Der Export dauerte 0,977 s. Der größte der 14 PSS-Messwerte betrug 205.222 KiB. Alle 24 Seiten waren im unabhängigen PDF-Leser darstellbar. Nach abgebrochenem Import und Export blieben keine temporären Teile zurück. Die Stichproben können kurze Speicherspitzen übersehen. Eine Messung bis zur ersten sichtbaren Seite in der aktuellen Nutzeroberfläche fehlt.

Bei Lint betreffen 39 Meldungen Kotlin-Komfortfunktionen, eine ein ungenutztes Attribut und eine den im ViewModel gehaltenen ContextWrapper. Der Wrapper verwendet den Anwendungskontext. Die zusätzliche Empfehlung zum Kotlin-Stil betrifft den expliziten Schreibvorgang in den Einstellungen. Der Rückgabewert der Speicherung wird für die Wiederaufnahme geprüft. Die drei höher priorisierten TLS-Meldungen stammen aus bcpkix-jdk15to18 1.72. Die tatsächliche Erreichbarkeit dieser Bibliothekspfade im Release bleibt gesondert zu prüfen. Keine Warnung wurde abgeschaltet.

[Galerieprüfung](../test-results/Flow17/gallery.txt) · [Vorlagen der E-Mails](../test-results/Flow17/mail.txt) · [Prüfbefehle](../verification/accounts/FLOW17.md) · [Datenvertrag und Löschung](../SYNC_ABNAHME.md) · [Aktionen und Fehler](../FLOW_BACKEND_MATRIX.md) · [Anmeldung und Originalquellen](../AUTH_AND_PLATFORM_STATUS.md) · [Kosten](../AI_COSTS.md) · [Store-Entwurf](FLOW17_STORE.md) · [Externe Freigaben](../MOUDY_TODO.md)

## Betrieb und Fortsetzung

0 USD tatsächliche Modellkosten. Der lokale Deno-Dienst simuliert die Modellantworten. Arbeitsblatt, Frage und Änderung erzeugten jeweils einen simulierten Vorgang. Anmeldung, Listenzugriff, Stiländerungen, Profilübertragung, Vorschau, Übernahme, Rücknahme und Dateispeicherung lösen keinen zusätzlichen Modellauftrag aus. Das serverseitige Budget blieb unverändert. Der aktuelle Entwicklungsauftrag erlaubt keine kostenpflichtige Anfrage.

Die Vorlage für 30 Personen ist vorbereitet. Eine Nutzung mit echten Daten bleibt gesperrt. Neben den Lücken oben fehlen die sichere Übernahme bestehender Profile und lokaler Dokumente, Vergleich paralleler Schriftänderungen, vollständige Quotenanzeige, eine Betriebserprobung mit wirklichen Geräten und eine erneute Datenschutzprüfung. Eine konfliktbehaftete Bearbeitung wird nicht still über die neuere Serverfassung geschrieben. Der nächste konkrete Arbeitsschritt steht in [03_NEXT_ACTION](../03_NEXT_ACTION.md). Kein Push, kein Upload, kein Live-Eingriff, keine Änderung der persönlichen Geräteinstallation. Die früheren Releases blieben erhalten.

## Chronik der Zwischenstände

Die folgenden Notizen sind zeitlich geordnet. Die oben stehende Abnahme ersetzt frühere Zwischenziele und Fehlerstände.

### Anfangszustand

Branch main, 3a0d8c3, Arbeitsbaum anfangs sauber. Der übergebene Status auf ai_mode war älter. Der Auftrag wurde bytegleich übernommen. MainActivity und HandwritingApp sperren das Studio bereits bei fehlender Anmeldung. Alte Freigaben können bei Netzverlust weitergelten. Android verwirft geteilte Eingaben vor Anmeldung. Apple 16 hält Kontobibliotheken getrennt und verwendet vier optionale hw_ink-RPCs. Stand 10 Migrationen, keine Änderung an produktiven Diensten. Lokales Auth02-Labor mit Mailpit und Swift-Docker verfügbar. Kein Xcode.

### V07-051

Elf Migrationen mit Mailpit und PostgREST geprüft. Zwei Sitzungen, Fremdzugriff, fünf gleichzeitige Wiederholungen, Konflikt, Rücknahme, Löschmarke und Kontolöschung bestanden. Android-Basisbuild und Debug-Tests bestanden. [Lokaler Server](../test-results/Flow17/flow17.txt)

Weiter mit V07-050 Kontostand auf beiden Clients vor Freigabe prüfen und Android-Gerätedaten je Konto trennen.

### V07-050

Android-Debug, Kompilierung der Geräteprüfungen und JVM-Tests erfolgreich. Online-Prüfung mit Kontostand, getrennte Room-Bibliotheken und zwei Hauptaktionen implementiert. Die Geräteabnahme steht aus. [Android](../test-results/Flow17/android2.txt)

Weiter mit Apple-Zugangssperre mit erneuter Sitzungsprüfung und gemeinsame Schriftübertragung prüfen.

### V07-051

Schriftformat v1 und Kontostand auf beiden Clients eingebunden. Apple-Syntaxprüfung nach Korrektur bestanden. Ein früherer Swift-Test verlangte weiteren Zugriff nach Netzverlust und wird auf die neue Sperre umgestellt. 

Weiter mit In ios/Handwriting/Core/InkVault.swift den Austausch von Textdokumenten mit AccountReplica.kt ergänzen, dann gemeinsame Vertrags- und Offline-Tests ausführen.

### V07-051

Zwei echte GoTrue-Sitzungen mit dem Swift-Client im Loopback-Test. Schrift und Textdokument von Sitzung 1 geladen, in Sitzung 2 geändert und in Sitzung 1 als Revision 2 gelesen. Dazu 48 portable Swift-Tests. Der erste Android-Emulatortest fand eine zu kleine Schaltfläche. [Swift mit PostgREST](../test-results/Flow17/swiftFlow3.txt)

Weiter mit Android auf Auth02 nach der Korrektur testen. supabase/tests/flow17_device.py nur im Prüflabor mit Flugmodus starten.

### V07-054

Die Erweiterung von ai-solve trennt ask und revise. 55 Deno-Tests ohne Netz bestanden. Der lokale SQL-Test sperrt fremde, entfernte und veraltete Aufgaben und begrenzt den Kontext auf die angefragte Aufgabe. Android-UI-Prüfungen 5/5, Registrierungslauf noch offen. [Dialogtest](../test-results/Flow17/deno.txt) · [Datenbank](../test-results/Flow17/flowReview.txt)

Weiter mit In Editor.kt den geprüften Vorschlag für eine Aufgabe anzeigen und mit CAS speichern. Dann den Registrierungs- und PDF-Lauf auf Auth02 fortsetzen.

### V07-053

Auth02 hat zwei A4-PDFs mit dem App-Renderer erstellt. Der erste Sichttest zeigte die Grundformel nach dem Zahlenwert. Nach der Korrektur stehen Umrechnung, Formel und Einsetzen in der richtigen Reihenfolge. Die zweite Fassung ändert nur b). Die Beispielschrift ist synthetisch. Erste Android-E-Mail-Anmeldung mit lokaler Bestätigung und Kontostand erfolgreich, der Test scheiterte beim Schließen der Activity. [Vorher](../test-results/Flow17/Vorher.pdf) · [Dreisatz](../test-results/Flow17/Dreisatz.pdf)

Weiter mit Auth02-Lauf 5 in PROJECT_MANAGEMENT/test-results/Flow17/device5.txt prüfen, danach Verbindungssperre, gemeinsame Profile und Wiederaufnahme abgleichen.

### V07-050

Auth02 schreibgeschützt im Flugmodus. Fünf UI-Tests, zwei App-Reisen DE und EN mit Registrierung, Mailpit, PKCE, Profilabgleich, simulierter Netzsperre und erneuter Freigabe sowie ein PDF-Test bestanden. Das Start-Intent wurde beim Rücksprung zu stark verändert. Die Korrektur ist auf dem Emulator bestätigt. [Emulator](../test-results/Flow17/device5.txt)

Weiter mit V07-051 privaten Dateitransport und V07-054 Testdialog an der echten Android-Laborversion prüfen.

### V07-054

Android auf Auth02, beide Sprachen. Nach E-Mail-Bestätigung b) geöffnet, Frage und Änderung mit zwei kontrollierten Testantworten über ai-solve geprüft. Erst Übernehmen schreibt Revision 2. Rückgängig schreibt Revision 3 ohne weiteren KI-Aufruf. Die Fünf-Sekunden-Sperre bleibt wirksam. [Dialogtest](../test-results/Flow17/device8.txt)

Weiter mit In supabase/tests/flow_storage.py den echten privaten Storage-Dienst initialisieren und danach den Besitzerzugriff prüfen.

### V07-051

Echter lokaler Storage-Dienst v1.84.19 mit eigenem Datenverzeichnis und Storage-Schema gestartet, Zugang nur über die Testumgebung. Anschließend wurden die temporären Container und Volumes entfernt. Android prüft die Fassung beim erneuten Öffnen und speichert Vorschläge erst nach Bestätigung des Servers lokal. [Speicherstart](../test-results/Flow17/storage1.txt)

Weiter mit In supabase/migrations/20270101020000_private_files.sql Dateiverweise an Titel, Konto und Revision binden. Danach supabase/tests/flow_storage.py mit zwei Konten ausführen.

### V07-055

Tablet-Ansicht im schreibgeschützten Auth02-Emulator bei 1600 × 1200 und 240 dpi geprüft. Fünf UI-Tests und beide Abläufe in DE und EN bestanden. Bildschirmgröße und Dichte anschließend zurückgesetzt. Getrennte Aufnahmen der Einführung, Startseite, Schriftauswahl und Verbindungssperre liegen vor. [Tablet-Test](../test-results/Flow17/device9.txt) · [Ansicht](../test-results/Flow17/tablet-de-home.png)

Weiter mit In supabase/functions/account-file/handler.ts den geprüften Upload, Abruf und Bereinigung mit der neuen Storage-Migration verbinden. Den Android-Rückweg nach Änderung in Swift in device10.log kontrollieren.

### V07-051

Android → portable Swift-Kernbibliothek → Android über zwei reale Anmeldungen im isolierten Backend bestanden, je einmal DE und EN. Schrift inklusive ö und alle drei Teilaufgaben in Swift geladen. Seitenrand von 16 auf 22 geändert und Revision 4 auf Android mit derselben Schrift wieder geöffnet. Unverändert zwei simulierte Anfragen für Frage und Dreisatz. Die Prüfung per Einmallink wurde zuvor korrekt abgelehnt, daher reguläre Passwortanmeldung für Sitzung 2. [Android und Swift](../test-results/Flow17/device12.txt)

Weiter mit Im Test supabase/tests/flow_storage.py nach aktueller Passwortanmeldung Kontolöschung und Bereinigung kontrollieren. Danach FlowRevisionTest über Android auf stabile Schriftvarianten in c) prüfen.

### V07-051

Privater Dateidienst über Deno, PostgREST und Storage v1.84.19 mit zwei Konten geprüft. Manipulierte, halbe, unbestätigte und fremde Uploads abgewiesen. Nur vollständige Fassung sichtbar. Wiederholung ohne Duplikat, Abbruch, Fristablauf, Löschwarteschlange und Kontolöschung nach erneuter Anmeldung bestanden. Alle isolierten Testobjekte danach entfernt. [Privater Dateitest](../test-results/Flow17/storage4.txt)

Weiter mit Android-Export in StudioModel.prepareExport und AccountReplica mit account-file verbinden. Erst die bestätigte Dateifassung wieder öffnen und den Hash im zweiten Client prüfen.

### V07-053

Zwei echte A4-Exporte aus dem Android-Renderer im zweiten PDF-Leser verglichen. Buchstabenwahl und Stiftverlauf hängen bei Lösungen jetzt vom Abschnitt ab. 72 dpi unterscheiden sich nur in Zeilen 242 bis 311, 144 dpi in 485 bis 623. a), Endergebnis, c) und Fußzeile pixelgleich. [Pixelvergleich](../test-results/Flow17/pdf-comparison.txt) · [Vorher](../test-results/Flow17/Vorher.pdf) · [Nachher](../test-results/Flow17/Dreisatz.pdf)

Weiter mit In PreviewJourneyTest.adjustment den Übergang von der echten synthetischen Test-PDF zu drei Aufgaben prüfen. Bei abweichender Anzahl die Seitenextraktion mit dem kontrollierten Anbieter vergleichen.

### V07-054

Apple-Dialog mit Auswahl, Zustimmung, Vorschau, Übernahme und Rücknahme in SwiftUI implementiert. 50 portable Swift-Tests einschließlich Seitenauswahl und Einzeländerung bestanden. SwiftUI nur syntaktisch geprüft. Android-Abgleich jetzt mit Farbwahl, Papier, Zeichenabstand und vollständiger Test-PDF. Testbrücke nach einem Verbindungsfehler beim Upload korrigiert. [Swift-Tests](../test-results/Flow17/swift7.txt)

Weiter mit Lauf 17 prüfen und das getestete APK-Paar in release/flow-17 gegen die Prüfsummen vom Auth02-Emulator abgleichen.

### V07-055

Kompletter Android-Lauf 17 auf Auth02 bestanden. Fünf UI-Tests, ein Renderer-Test und fünf Schritte in je zwei Sprachen. Die echte PDF kommt nach App-Neustart bytegleich aus dem privaten Storage. Swift hat zuvor Farbe, Rand, Papierformat und Abstand in Revision 4 geändert. Sämtliche Antworten aus dem kontrollierten Testanbieter. [Telefon](../test-results/Flow17/device17.txt)

Weiter mit Den neuen Tablet-Lauf 18 und anschließend die neu gebaute Telefonfassung gegen release/flow-17 prüfen. Dann die Quellen für den Mac in ein lokales Archiv packen.

### V07-055

Identische Test-APKs auf den beiden Auth02-Bildschirmgrößen installiert und per SHA-256 verglichen. Je 16 Tests bestanden. 298 Android-Debug- und 289 Release-Unit-Tests, 195 Deno-Tests, 12 lokale Apple-Buildprüfungen, 9 Pilotauswertungen und 3 Tests des Projektboards bestanden. Unsigniertes Android-Bundle. Lint 0 Fehler und 43 Warnungen. [Telefon](../test-results/Flow17/device19.txt) · [Tablet](../test-results/Flow17/device18.txt) · [Prüfsummen](../../release/flow-17/initial/SHA256SUMS.txt)

Weiter mit Swift-Transfer in supabase/tests/flow_storage.py --swift überprüfen. Die neuen lokalen Mac-Quellen anschließend erneut in release/flow-17/HANDWRITING-Apple-17.zip aufnehmen.

### V07-051 · Dokumentkonflikt im selben Konto

Lauf 20 erreichte das neue Fenster. Das Scrollen der festen Schaltfläche schlug im Test fehl. Der Screenshot des gesicherten Betriebssystemfensters war korrekt geschwärzt. Der Test klickt die sichtbare Schaltfläche jetzt direkt an und zeichnet ausschließlich das geprüfte synthetische Dialogfenster. Der Schutz der App bleibt aktiv. [Lauf 21](../test-results/Flow17/device21.txt) und [Lauf 22](../test-results/Flow17/device22.txt) haben zusammen 44 Instrumentierungsprüfungen bestanden. Das Apple-Projekt hat zusätzlich einen Vergleich und eine Kopierfunktion erhalten. [50 Swift-Tests](../test-results/Flow17/swift9.txt). Der nächste Schritt ist die Abnahme der Vorlagen ohne vorbereiteten Schriftimport.

### V07-052 und V07-053 · Vorlage bis PDF

Die erfolgreiche Prüfung einer kleinen, künstlichen Testschrift reichte nicht für die vollständige Vorlage. Beim ersten Durchlauf scheiterte das Speichern. Die Kontoprüfung erlaubte nicht alle Vorlagenzeichen. Außerdem erzeugt der Renderer zwei zusätzliche Ersatzformen für den senkrechten Strich und das Sternchen. Android prüft jetzt alle Vorlagenzeichen und behält die beiden rein automatisch erzeugten Ersatzformen in der Darstellung. Die Kontodaten enthalten die Proben der Vorlage. Die Android-Prüfung der Codierung und der Swift-Transfer umfassen das Semikolon. Die synthetische Vorlage wird mit der im Projekt enthaltenen Musterschrift erzeugt.
