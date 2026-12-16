# HANDWRITING

Native Android-App für persönliche Schriftprofile und A4-Dokumente. Die lokale Ausgabe setzt Zeichen aus eigenen Proben neu zusammen. Sie ist digital erzeugt. Bitte keine Unterschriften eingeben oder nachbilden.

[Rundgang mit 28 Screenshots](Bilder_APP/index.html) · [Technik und KI-Recherche](TECHNOLOGIE.md) · [Beispiel mit Mathe](verification/Mathe-Beispiel.pdf) · [Buchstabenvarianten](verification/Varianten.pdf)

## Erste Schritte

1. **Loslegen** öffnet die freiwillige lokale Namenseingabe. Ohne Anmeldung geht es direkt zur Startseite. Unter **Schreibvorlagen → Schnellstart → Vorlage laden** das [Startblatt](verification/Handwriting-Start.pdf) speichern und in Goodnotes öffnen. Nur die benötigten Felder ausfüllen. Das „s“ möglichst dreimal schreiben. Dunkle Tinte verwenden, Eckmarken und Seitencode frei lassen. Die Zeile unten dient dem visuellen Vergleich. Alternativ gibt es [zwei Seiten mit Großbuchstaben](verification/Handwriting-Komplett.pdf) und ein [eigenes Matheblatt](verification/Handwriting-Mathe.pdf). Die [alten V1-Seiten](verification/template-v1.pdf) bleiben lesbar.
2. PDF aus Goodnotes exportieren. In HANDWRITING unter **Schrift einrichten** importieren oder über das Android-Teilen-Menü an die App senden. Bei fehlender Tinte die flache Exportoption testen. Leere Felder bleiben offen. Zum Zuschneiden auf den Ausschnitt tippen. Vor dem Speichern die Vorschau prüfen. Falls bereits ein Profil vorhanden ist, lassen sich bis zu fünf verschiedene Proben je Zeichen ergänzen.
3. **Neues Dokument** öffnen oder **PDF öffnen → Text neu umbrechen** wählen. Absätze, Reihenfolge und Trennungen korrigieren. Mit **√ Mathe** ein Zeichen am Cursor einfügen. Unter **Stil** Schrift, natürliche Variation, Papier, Rand und Größe wählen. Der Dokumentname ist Bibliotheksmetadatum. Eine sichtbare Überschrift gehört in den Text.
4. Unter **Vorschau** fehlende Zeichen nachtragen oder die Standardschrift ausdrücklich zulassen. Dann **PDF speichern** oder **Teilen**. Der bearbeitbare Text bleibt in der App. Exportierte Dateien und Kopien bei Empfängern separat löschen.

### Erst einmal ausprobieren

Für den Probesatz **so sieht es aus** brauchst du nur die acht verschiedenen Buchstaben a, e, h, i, o, s, t und u. Schreibe das s auf Wunsch zusätzlich in die beiden Variantenfelder. Für einen Test ohne eigene Schriftprobe kannst du [Demo.pdf](verification/Demo.pdf) importieren. Sie enthält eine künstliche Beispielschrift. Der [zweite PDF-Viewer](verification/Android-PDF-Viewer.png) zeigt das exportierte Mathebeispiel.

## PDF mit Originalpositionen

[Beispiel-Eingabe](verification/Layout-Eingabe.pdf) · [Handschriftliche Ausgabe](verification/Layout-Ausgabe.pdf) · [Bilder 21–28](Bilder_APP/index.html#pdf-layout)

1. Auf der Startseite **PDF öffnen** wählen und eine PDF mit markierbarem Text auswählen. Alternativ die PDF über Android mit Handwriting teilen.
2. **Originalpositionen** antippen. Unter **Layout** zeigen die Pfeile jede eingelesene Seite. Die Miniatur setzt die erkannten Zeichen zum Prüfen in Standardschrift. Die Werte darunter zeigen die Seitenmaße und die kleinste und größte Schriftgröße in PDF-Punkten.
3. Unter **Stil** das eigene Profil wählen und unter **Vorschau** das Ergebnis prüfen. Wenn Zeichen fehlen, nachtragen oder die Ersatzschrift zulassen. Über **PDF speichern** oder **Teilen** alle Seiten ausgeben.
4. Über **Text prüfen** lässt sich der extrahierte Text auswählen. **Bearbeitbare Kopie** erhält den aktuellen Entwurf und öffnet ein neues Dokument mit frei fließendem Text. Bei mehreren Spalten die Reihenfolge der Kopie prüfen.

Der Modus erhält die sichtbaren Seitenmaße, Grundlinien, Zeichenpositionen, Schreibrichtungen und Punktgrößen. Eine handgeschriebene Form hat eigene Konturen. Die App richtet sie an der Versalhöhe der Quelle aus und begrenzt ihre Breite auf den verfügbaren Platz. Beim Umwandeln von Ligaturen teilen sich mehrere Buchstaben den Platz der ursprünglichen Glyphe. Bei fehlender Versalhöhe verwendet die App 72 % des Schriftgrads. Farbe, Originalschriftart, Bilder, grafische Linien, Tabellenrahmen, Formulare und Anmerkungen werden nicht mitkopiert. Reine Bild-PDFs brauchen vorher eine Textebene. Seiten ohne lesbaren Text bleiben in gemischten PDFs leer.

PositionReader erfasst die Positionen über PDFBox im isolierten Dienst auf allen unterstützten Android-Versionen. TextLayout speichert Text und Geometrie komprimiert im Dokument. Grenzen sind 50 Seiten, 50.000 UTF-16-Codeeinheiten, 50 bis 3.000 Punkte je Seitenkante und 550.000 Bytes für den komprimierten Datensatz. Bei komplexen oder ungewöhnlich großen Dateien ist der freie Textmodus eine Alternative. Fehlende Unicode-Zuordnungen, versteckte Inhalte, Beschneidung durch Pfade, extreme Scherung und komplexe Schriftsysteme können zu Abweichungen führen.

## Lokal bauen

Unter Windows mit Temurin 21, installiertem SDK 35 und lokalem SDK-Pfad in android/local.properties. Der erste Gradle-Lauf kann Abhängigkeiten herunterladen. Die Nutzung des Schriftkerns braucht kein Konto. Die Mindestversion ist API 26. Bisherige Android-Tests liefen auf einem Emulator mit API 37.

```powershell
Set-Location C:\handwriting\android
.\gradlew.bat testDebugUnitTest assembleDebug
.\gradlew.bat connectedDebugAndroidTest
.\gradlew.bat lintDebug bundleRelease
```

Die Instrumentierung auf einem entbehrlichen Test-AVD ausführen. Gradle installiert und entfernt die Debug-App dafür. Die alte Werkzeugoberfläche ist im Debug-Build getrennt zugänglich. Der neue Ablauf steckt in MainActivity und presentation/studio. Der Paketname bleibt com.handscript.app, mit .debug für Debug. Release entfernt Internet-, Netzwerkstatus-, Kamera- und Billing-Rechte im Manifest. Keine Schlüssel im Repository.

## Daten und Grenzen

* Der Android-Dateidialog oder ACTION_SEND liefert eine content-URI. PdfInput prüft MIME soweit angegeben, die Signatur und Seitenzahl. Obergrenzen sind 32 MiB, 50 Textseiten, 50.000 UTF-16-Codeeinheiten, 150 Ausgabeseiten und maximal sechs Vorlagenseiten pro Import. Innerhalb einer Datei müssen Version und Seitencodes zusammenpassen. Jede Seite darf nur einmal vorkommen. Bei Abbruch oder Prozessende beginnt der Import erneut. Ungespeicherte Prüfausschnitte sind flüchtig.
* CompactSheet (V2) und Sheet (V1) erzeugen A4, Feldpositionen und Referenzlinien in Punkten. Register prüft vier Ecken, Seitencode, Verhältnis und vier Vierteldrehungen. Kleine Beschnitte und Skalierungen mit sichtbaren Marken sind vorgesehen. Perspektivische Fotos, farbiges Papier und beliebige Formulare sind offen. Die Rasteranalyse verwendet Kacheln mit 216 dpi, Helligkeitsvergleich und achtfach verbundene Komponenten. Die Prüfung ist heuristisch.
* PdfWorker liest optional InkList in PDF-Koordinaten. Pfade innerhalb eines Felds werden bei plausiblen Grenzen übernommen. Fehlende Zeitwerte haben den Platzhalter 0, das Druckprofil bleibt leer. Die aus Bilddaten gewonnenen Formen sind transparente PNG-Masken. Handschriftliche Buchstaben werden über feste IDs zugeordnet. OCR ist nicht aktiv.
* Für den freien Textimport liefert Android ab API 35 [PDF-Textinhalte](https://developer.android.com/develop/ui/views/layout/pdf/pdf-viewer). Auf früheren Versionen nutzt die App PDFTextStripper mit Positionssortierung. [PdfBox-Android 2.0.27.0](https://github.com/TomRoush/PdfBox-Android/releases/tag/v2.0.27.0) ist ein älterer [Apache-2.0-Port](https://github.com/TomRoush/PdfBox-Android/blob/master/LICENSE.txt). Der Parser läuft im separaten isolierten Dienst mit lesendem Dateideskriptor, limitiertem Rückgabepaket und 20 s Wartezeit. Der optionale JP2-Decoder wird nicht benötigt. Android rendert die Seiten im App-Prozess. Vor Veröffentlichung [Upstream-Sicherheit](https://pdfbox.apache.org/security.html), Port-Wartung, Android-Patchstand, Drittanbieterhinweise und Alternativen erneut prüfen. Ein Time-out begrenzt die Wartezeit des Clients. Für nicht vertrauenswürdige PDFs bleibt eine vollständige Prozessisolation des Renderers offen.
* HandwritingProfileStore migriert gültige v1-JSON-Dateien aus files/handwriting/profiles. Room 1 → 2 ergänzt ProfileHead. Unveränderliche Revisionen mit Strichen und Base64-PNGs liegen in versions. Eine neue Datei wird synchronisiert und umbenannt, danach publiziert eine Room-Transaktion den Kopf. Beim nächsten Start bleiben aktuelle und von Dokumenten referenzierte Revisionen erhalten. Profil löschen entfernt auch frühere Revisionen. Zugehörige Dokumente brauchen dann eine neue Schriftwahl. Kein Cloud-Backup. Die App verwendet privaten Speicher ohne eigene zusätzliche Verschlüsselung.
* DocumentContent hält Ursprungstext, Revision, Seed, Gestaltung und Fallback. Paper.kt erzeugt gemeinsame Zeichenpositionen. PaperPainter rendert das gleiche Layout am Bildschirm und in PdfDocument. Die Variantenwahl hängt von Seed, Absatzinhalt und Position ab. Bei aktiver Variation erhalten auch wiederholte Absätze eine eigene Folge. Der gespeicherte Wert naturalness beträgt standardmäßig 0,8 für neue Dokumente und 0 für alte. Die Formelseite ist Beta. Sehr breite Formeln und komplexes Shaping sind offen.
* Exporte entstehen vollständig im privaten Cache vor dem Speicher-Dialog. Die letzte Kopie lässt sich nicht bei jedem externen Dateianbieter atomar durchführen. Geteilte PDFs erhalten temporäre Leserechte. Die App räumt alte Exporte nach 24 Stunden beim nächsten Start auf. Ein Zielanbieter kann synchronisieren, wenn die Person ihn auswählt.

## Nachweise

Die Dateien Layout-Eingabe.pdf und Layout-Ausgabe.pdf verwenden zwei unterschiedliche Papierformate. Das Android-Beispiel wurde mit dem synthetischen Profil aus Demo.pdf über den Systemdialog gespeichert. Mit PyMuPDF erzeugt `python verification/layout_fixtures.py` die Eingabe und die Testdateien für gedrehte und beschnittene Seiten. `python verification/check.py` vergleicht die Größen und Ursprünge aller 653 Zeichen anhand der Transformationen der ausgegebenen Masken. Die Messung gilt für diese Testdateien. Ein optisch identischer Umriss oder eine Garantie für andere PDF-Ersteller lässt sich daraus nicht ableiten.


[Fortschritt und offene Abnahmen](HANDWRITING_FORTSCHRITT.md) · [Pilot und Veröffentlichung](PILOT.md)

Die Beispiel-PDFs in verification sind synthetisch. Demo.pdf füllt die beiden V2-Seiten mit Caveat und Systemschrift. CompactTest erzeugt die neuen Vorlagen und Varianten.pdf. Mathe-Beispiel.pdf wurde über den Android-Dateidialog exportiert. synthetic.pdf setzt die sechs Startzeichen in einer Systemschrift, typed.pdf enthält zwei kurze getippte Seiten. result.pdf wurde aus den extrahierten Masken gesetzt. manual-export.pdf und typed-export.pdf stammen aus dem Android-Dateidialog. Die synthetische Schrift prüft die technische Zuordnung und sagt nichts über Wiedererkennbarkeit aus.

OfflineFlowTest erzeugt die Quelldateien im privaten Debug-Cache unter exports. Für eine Regeneration auf dem Test-AVD APK und Test-APK manuell installieren, die Klasse über am instrument ausführen, die PDFs per adb exec-out run-as auslesen und mit Python und PyMuPDF im Projektstamm `python verification/fixtures.py` ausführen. Die Test-Assets enthalten die beschnittene, gedrehte, annotierte und passwortgeschützte Variante.
