# HANDWRITING

**Apple-Build 16** · [Projekt und Schriftbibliothek](ios/README.md) · [Quellpaket](release/ios-16/HANDWRITING-iOS-16.zip) · [Apple-Prüfbericht](PROJECT_MANAGEMENT/reports/V07_APPLE_16.md). Auf iPhone und iPad gehören lokale Dokumente jeweils zu einem Konto. Ausgewählte Handschriften lassen sich nach ausdrücklicher Bestätigung über Supabase auf einem zweiten Gerät wiederherstellen. Die Funktion ist lokal geprüft und noch nicht veröffentlicht.

**Kontopflicht ab Testfassung 15** · [Android mit lokalem Kontodienst](release/accounts-15/INSTALLATION.md) · [iPhone und iPad](ios/README.md) · [Prüfbericht](PROJECT_MANAGEMENT/reports/V07_KONTOPFLICHT_15.md). Die älteren Release-Pakete und Bilder dokumentieren ihren jeweiligen Stand.

[Website öffnen](PROJECT_MANAGEMENT/marketing/site/index.html) · [English](PROJECT_MANAGEMENT/marketing/site/en.html) · [Website-ZIP 15](HANDWRITING-Website-15.zip) · [Website prüfen](PROJECT_MANAGEMENT/marketing/site/README.md)

[Android RC 2 · Abnahme und Signierung](release/rc2/RELEASE.md) · [Play-Unterlagen RC 2](release/rc2/play/README.md) · [Archiv RC 1](release/rc1/RELEASE.md) · [Play-Unterlagen RC 1](release/rc1/play/Console.md) · [Marketing-Entwurf](release/play/README.md) · [Marketingbericht](MARKETING_BERICHT.md) · [Test mit eigener Handschrift](PILOT.md)

Native Android-App für persönliche Schriftprofile und A4-Dokumente. Die lokale Ausgabe setzt Zeichen aus eigenen Proben neu zusammen. Sie ist digital erzeugt. Bitte keine Unterschriften eingeben oder nachbilden.

[Aktueller Rundgang](Bilder_APP/index.html#rc1) · [Originalformat](verification/Originalformat-Blau.pdf) · [Neues Papier](verification/Neues-Papier.pdf) · [Schriftvergleich](verification/Schriftvergleich.pdf) · [Technik und Recherche](TECHNOLOGIE.md)

## Erste Schritte

1. Anmelden oder ein Konto erstellen und die E-Mail-Adresse bestätigen. Anschließend **Handschrift einrichten** wählen. Ist die Schrift schon bereit, öffnet **Getippte PDF wählen** die Dateiauswahl. Bei einem begonnenen Profil führt **Schriftprobe ergänzen** direkt zu den beiden Importwegen.
2. **Vorlage verwenden** öffnet [Allgemein](verification/Handwriting-Komplett.pdf) oder [Mathematik](verification/Handwriting-Mathe.pdf). Das Blatt speichern, außerhalb der App mit dunkler Tinte ausfüllen und als PDF importieren. Eckmarken und Seitencode frei lassen. Auch [V1](verification/template-v1.pdf) und [Schnellstart](verification/Handwriting-Start.pdf) bleiben importierbar. Alternativ **Eigene Notizen importieren** wählen.
3. Das Profil speichern. Bei einem begonnenen Profil fügt **Schriftprobe ergänzen** die neuen Zeichen der bisherigen Schrift hinzu. Unter **Erkennungsdetails** lassen sich die Ausschnitte prüfen. Vor der Anmeldung eingehende Dateien werden verworfen. Teile die PDF nach der Anmeldung erneut. Eine bereits eingelesene PDF bleibt auch nach einem Neustart verfügbar. Bei fehlendem Zugriff vor dem Einlesen die Datei erneut wählen.
4. Eine **getippte PDF** wählen, falls noch keine vorliegt. Die Vorschau zeigt sofort das Originalformat. **PDF speichern** öffnet den Speicherort. Unter **Stil ändern** lassen sich Schrift, Variation, Tinte und Papier anpassen. Seitenhinweise vor der Ausgabe beachten. Ältere Dokumente bleiben unter **Zuletzt bearbeitet** verfügbar.

Zum Testen ohne eigene Daten die synthetische [ausgefüllte Vorlage](verification/Demo.pdf) importieren, danach die [getippte Beispiel-PDF](verification/Ebenen-Eingabe.pdf) öffnen. Bei dieser Datei enthalten Seiten 1 und 3 umwandelbaren Text.

## Hausaufgaben lösen

**Hausaufgaben lösen** öffnet die PDF-Auswahl. Eine Textebene wird direkt gelesen. Mit `-PHW_OCR=true` prüft das gebündelte lateinische ML-Kit-Modell zusätzlich das Seitenbild und liest Scans. Bei fehlender Schrift bleibt das eingelesene Blatt während der Einrichtung erhalten. Vor **PDF speichern** die Rechenwege und bei Scans besonders die erkannten Angaben unter **Details anzeigen** prüfen.

Der lokale Prototyp unterstützt nummerierte Aufgaben mit Grundrechenarten, einfachen linearen Gleichungen mit ganzzahliger Lösung, Bruchsummen und -differenzen, ganzzahligen Quadratwurzeln, ausgewählten Potenzen und linearen Wertetabellen. Für einfache Preis- und Wegaufgaben auf Deutsch und Englisch klassifiziert ein kleines Naive-Bayes-Modell die Frage. Es gibt kein allgemeines Sprachmodell. Unklare Aufgaben, Diagramme und unbekannte Aufgabentypen bleiben offen. Die Eingaben gehen an keinen KI-Dienst.

[Aufgabenblatt](test_files/Hausaufgaben/aufgaben.pdf) · [Scan mit fehlendem Preis](test_files/Hausaufgaben/scan.pdf) · [Lösungsblatt aus Android](test_files/Hausaufgaben/hausaufgaben_loesung_test.pdf)

## Eigene Mitschrift ohne KI verwenden

Die Schriftformen stammen aus der Tinte. Für freie Seiten wie die [synthetische Mitschrift](verification/Mitschrift-Demo.pdf) die erkannten Zeilen prüfen, den Ausschnitt bei Bedarf eingrenzen und die Beschriftung bestätigen, korrigieren oder die Zeile ausschließen. Bei passender Zeilenzahl liefert eine vorhandene Textebene Vorschläge. Der optionale Build mit `-PHW_OCR=true` kann dafür auch das eingebettete lateinische ML-Kit-Modell lokal einsetzen. Der Standard-Build funktioniert ohne dieses Modell. Beide Varianten erzeugen die Handschrift ohne generative KI.

Pro Wort sind bis zu 24 lateinische Buchstaben möglich. Satzzeichen aus dem Ausschnitt entfernen. Überlappungen, helle Tinte und unruhige Hintergründe können die Aufteilung verhindern. Ganze Wörter und Verbindungen lassen sich trotzdem als geprüfte Formen speichern. Nur plausibel abgrenzbare und bestätigte Einzelzeichen zählen für das Profil. Bei verbundener Schrift helfen weitere Seiten mit getrennten Buchstaben oder die Vorlage.

## Schriftvarianten

Für Fließtext zählen acht verschiedene brauchbare Buchstaben. Für reine Rechnungen reichen insgesamt acht Ziffern und mathematische Zeichen mit mindestens zwei mathematischen Zeichen. Die App prüft den lesbaren Text jeder umwandelbaren Seite. Wörter und Zeilen mit Buchstaben ohne erkennbare Rechnung erfordern ein Textprofil. Mehrere „s“ liefern Varianten, zählen aber als ein Zeichen. Wiederholte Exporte verwenden denselben Dokument-Seed, bis die Varianten neu gemischt werden.

Ein persönliches „a“ und abtrennbare Punkte aus „ö“ oder „ü“ können ein „ä“ ergeben. Weitere Buchstaben werden ab 14 echten Buchstaben mit mindestens acht Kleinbuchstaben und zwei verschiedenen Kleinbuchstaben-Vokalen aus angepassten Caveat-Grundformen ergänzt. Großbuchstaben brauchen zusätzlich drei echte Großbuchstaben. Die App kennzeichnet Schätzungen und verwirft sie für später importierte echte Zeichen. Fehlende mathematische Symbole bleiben Lücken, für die die Vorschau eine Ersatzschrift zur Bestätigung anbietet.

## PDF mit Originalpositionen

**Originalformat** übernimmt bei unterstützten Seiten die Positionen, Grundlinien, Größen und Drehungen des Computertexts und erhält die Originalgrafiken. Bei Platzmangel die Schrift verkleinern. Die App listet unveränderte Seiten vor dem Speichern auf. Für Exponenten und Indizes ist dieses Format vorzuziehen.

**Neues Papier** ordnet lesbaren Text neu an. A4 und Letter, Ränder, Schriftgröße, Seitenzahlen sowie blankes, liniertes, kariertes und gepunktetes Papier stehen zur Wahl. Grafiken entfallen. Ausgeschlossene Seiten müssen bestätigt werden. Die Spaltenerkennung ist eine Heuristik. Tabellen, gemischte Spalten und Formeln prüfen. Einfache, einzeln stehende, ausdrücklich markierte Ausdrücke wie `\[x^{2}+\frac{1}{2}\]` können mit vollständig belegten Zeichen als Formel gesetzt werden. Andere Inhalte bleiben in ihrer gelesenen Textform.

Reine Bild-PDFs eignen sich nur als Schriftprobe. Für die Ausgabe ist eine PDF mit verwertbarem Computertext nötig. Komplexe Schriftkodierungen, verdeckte Inhalte und Pfadbeschneidung können eine sichere Umwandlung verhindern. Bei Problemen aus der Ursprungsanwendung als einfache Text-PDF exportieren.

## Konto und Anmeldung

Ein bestätigtes Supabase-Konto ist für die gesamte App einschließlich Beispielen, Vorlagen, Bibliothek und PDF-Export erforderlich. Zur Anmeldung und nach einem Kaltstart braucht die App eine Verbindung zum Kontodienst. Ohne Konfiguration bleibt der Zugang gesperrt. Abmelden schließt die Bibliothek. Unter Android 15 ist die Gerätebibliothek nach einem Kontowechsel wieder sichtbar. Apple 16 trennt sie pro Konto und überträgt ausschließlich ausdrücklich bestätigte Schriftprofile.

Android verwendet die Gradle-Einstellungen `SUPABASE_URL` und `SUPABASE_PUBLISHABLE_KEY` der freigegebenen Instanz. `HW_AUTH=false` deaktiviert den Kontodienst und lässt das Studio gesperrt. [Kontokonfiguration und lokale Tests](supabase/README.md) · [Xcode-Einstellungen](ios/README.md)

## Lokal bauen

Unter Windows mit Temurin 21, installiertem SDK 36 und lokalem SDK-Pfad in android/local.properties. Der erste Gradle-Lauf kann Abhängigkeiten herunterladen. Die Mindestversion ist API 26. Der RC wurde auf dem API-37-Emulator und in einer getrennten Testinstallation auf dem Galaxy A51 geprüft.

```powershell
Set-Location C:\handwriting\android
.\gradlew.bat testDebugUnitTest assembleDebug
.\gradlew.bat connectedDebugAndroidTest
.\gradlew.bat lintDebug bundleRelease
```

Für den RC mit lokaler Erkennung bei allen Gradle-Aufrufen `-PHW_OCR=true` ergänzen. Die Instrumentierung ausschließlich auf einem entbehrlichen Test-AVD ohne weitere verbundene Geräte ausführen. Gradle installiert und entfernt die Debug-App dafür. Die frühere Werkzeugnavigation führt ebenfalls in den neuen Ablauf. Der neue Ablauf steckt in MainActivity und presentation/studio. Der Paketname bleibt com.handscript.app, mit .debug für Debug. Das Standard-Release entfernt Internet-, Netzwerkstatus-, Kamera- und Billing-Rechte im Manifest. Keine Schlüssel im Repository.

## Daten und Grenzen

* Der Android-Dateidialog oder ACTION_SEND liefert eine content-URI. PdfInput prüft MIME soweit angegeben, die Signatur und Seitenzahl. Obergrenzen sind 32 MiB, 50 Textseiten, 50.000 UTF-16-Codeeinheiten, 150 Ausgabeseiten und maximal sechs Vorlagenseiten pro Import. Innerhalb einer Datei müssen Version und Seitencodes zusammenpassen. Jede Seite darf nur einmal vorkommen. Bei Abbruch oder Prozessende während des Einlesens beginnt der Import erneut. Eine bereits verarbeitete PDF wartet während der Schrifteinrichtung im privaten Speicher. Nach 24 Stunden wird eine wartende Kopie beim nächsten Start verworfen. Ungespeicherte Prüfausschnitte sind flüchtig.
* CompactSheet (V2) und Sheet (V1) erzeugen A4, Feldpositionen und Referenzlinien in Punkten. Register prüft vier Ecken, Seitencode, Verhältnis und vier Vierteldrehungen. Kleine Beschnitte und Skalierungen mit sichtbaren Marken sind vorgesehen. Perspektivische Fotos, farbiges Papier und beliebige Formulare sind offen. Die Rasteranalyse verwendet Kacheln mit 216 dpi, Helligkeitsvergleich und achtfach verbundene Komponenten. Die Prüfung ist heuristisch.
* PdfWorker liest optional InkList in PDF-Koordinaten. Pfade innerhalb eines Felds werden bei plausiblen Grenzen übernommen. Fehlende Zeitwerte haben den Platzhalter 0, das Druckprofil bleibt leer. Die aus Bilddaten gewonnenen Formen sind transparente PNG-Masken. Handschriftliche Buchstaben werden über feste IDs zugeordnet. Die optionale OCR liefert nur Zuordnungsvorschläge für eigene Seiten.
* Für den freien Textimport liefert Android ab API 35 [PDF-Textinhalte](https://developer.android.com/develop/ui/views/layout/pdf/pdf-viewer). Auf früheren Versionen nutzt die App PDFTextStripper mit Positionssortierung. [PdfBox-Android 2.0.27.0](https://github.com/TomRoush/PdfBox-Android/releases/tag/v2.0.27.0) ist ein älterer [Apache-2.0-Port](https://github.com/TomRoush/PdfBox-Android/blob/master/LICENSE.txt). Der Parser läuft im separaten isolierten Dienst mit lesendem Dateideskriptor, limitiertem Rückgabepaket und 20 s Wartezeit. Der optionale JP2-Decoder wird nicht benötigt. Android rendert die Seiten im App-Prozess. Vor Veröffentlichung [Upstream-Sicherheit](https://pdfbox.apache.org/security.html), Port-Wartung, Android-Patchstand, Drittanbieterhinweise und Alternativen erneut prüfen. Ein Time-out begrenzt die Wartezeit des Clients. Für nicht vertrauenswürdige PDFs bleibt eine vollständige Prozessisolation des Renderers offen.
* HandwritingProfileStore migriert gültige v1-JSON-Dateien aus files/handwriting/profiles. Room 1 → 2 ergänzt ProfileHead. Unveränderliche Revisionen mit Strichen und Base64-PNGs liegen in versions. Eine neue Datei wird synchronisiert und umbenannt, danach publiziert eine Room-Transaktion den Kopf. Beim nächsten Start bleiben aktuelle und von Dokumenten referenzierte Revisionen erhalten. Profil löschen entfernt auch frühere Revisionen. Zugehörige Dokumente brauchen dann eine neue Schriftwahl. Kein Cloud-Backup. Die App verwendet privaten Speicher ohne eigene zusätzliche Verschlüsselung.
* DocumentContent hält Ursprungstext, Revision, Seed, Gestaltung und Fallback. Paper.kt erzeugt gemeinsame Zeichenpositionen. PaperPainter rendert das gleiche Layout am Bildschirm und in PdfDocument. Die Variantenwahl hängt vom Seed, dem Absatz oder der PDF-Seite und der Zeichenposition ab. Bei aktiver Variation erhalten auch wiederholte Absätze eine eigene Folge. Der gespeicherte Wert naturalness beträgt standardmäßig 0,8 für neue Dokumente und 0 für alte. Die Formelseite ist Beta. Sehr breite Formeln und komplexes Shaping sind offen.
* Bereinigte Seiten und unveränderte Ausnahmeseiten liegen in `files/layers/<Dokument-ID>.pdf` mit einem Limit von 32 MiB. Der Entwurf enthält die ID und den Status jeder Seite. Löschen des Dokuments entfernt die Kopie. Beim Start entfernt die App verwaiste Dateien. Die Zusatzfelder in Dokument- und Profil-JSON haben kompatible Vorgaben. Das Room-Schema bleibt unverändert.
* Exporte entstehen vollständig im privaten Cache vor dem Speicher-Dialog. Die letzte Kopie lässt sich nicht bei jedem externen Dateianbieter atomar durchführen. Geteilte PDFs erhalten temporäre Leserechte. Die App räumt alte Exporte nach 24 Stunden beim nächsten Start auf. Ein Zielanbieter kann synchronisieren, wenn die Person ihn auswählt.

## Nachweise

Im Projektstamm erzeugt `python verification/layer_fixtures.py` mit PyMuPDF die Ebenen-Eingabe und synthetische Android-Assets. `verification/Ebenen-Abnahme.pdf` wurde mit dem überarbeiteten Editor über den Android-Dateidialog gespeichert. `Ebenen-Ausgabe.pdf` ist die frühere Referenz. [Sprung zum Überlauf](verification/Abnahme-Sprung.png) · [Vorschau](verification/Abnahme-Vorschau.png) · [Zweiter Viewer](verification/Abnahme-Viewer.png). `python verification/check.py` vergleicht Seitenmaße, Drehung, Ausschnitt, Bildinhalte und Positionen, Vektoren, Tabellenbereiche, Textentfernung und die gerenderten unveränderten Seiten. Der Test liest gespeicherte Beispiele und die letzten Gradle-Berichte. Vorher den Standard-Build samt Tests ausführen.

Die [technische Abnahme](HANDWRITING_FORTSCHRITT.md) dokumentiert den neuen Durchlauf. `verification/acceptance_fixtures.py` erzeugt synthetische Android-Testdaten. Der [Vergleich](verification/Schriftvergleich.pdf) zeigt den gleichen Satz mit fester Form, wechselnden Proben und natürlicher Variation. Die sechs Android-Originale und Messwerte liegen in [Vergleich](verification/Vergleich). `verification/collect_acceptance.py` liest sie nach manueller Instrumentierung aus dem Debug-Cache. Der reguläre Gradle-Test deinstalliert die Test-App nach dem Lauf. `verification/build_record.py` prüft die gerade gebaute Debug-APK und die zusammengeführten Manifeste. Die vier Ergebnisse stehen in [build-matrix.json](verification/build-matrix.json).

Für einen separat über `adb shell am instrument -w` protokollierten Lauf akzeptiert der Prüfer `python verification/check.py --device-log PFAD`. Die aktuelle Galerie enthält zusätzlich die Android-Exporte `Originalformat-Blau.pdf` und `Neues-Papier.pdf`. Der Prüfer vergleicht Seiten, Bilder, Vektoren, Abdeckung, Tintenfarbe und Papierlinien mit den erwarteten Werten.

Die Beispiel-PDFs in verification sind synthetisch. Demo.pdf füllt die beiden V2-Seiten mit Caveat und Systemschrift. CompactTest erzeugt die neuen Vorlagen und Varianten.pdf. Mathe-Beispiel.pdf wurde über den Android-Dateidialog exportiert. synthetic.pdf setzt die sechs Startzeichen in einer Systemschrift, typed.pdf enthält zwei kurze getippte Seiten. result.pdf wurde aus den extrahierten Masken gesetzt. manual-export.pdf und typed-export.pdf stammen aus dem Android-Dateidialog. Die synthetische Schrift prüft die technische Zuordnung und sagt nichts über Wiedererkennbarkeit aus.

OfflineFlowTest erzeugt die Quelldateien im privaten Debug-Cache unter exports. Für eine Regeneration auf dem Test-AVD APK und Test-APK manuell installieren, die Klasse über am instrument ausführen, die PDFs per adb exec-out run-as auslesen und mit Python und PyMuPDF im Projektstamm `python verification/fixtures.py` ausführen. Die Test-Assets enthalten die beschnittene, gedrehte, annotierte und passwortgeschützte Variante.
