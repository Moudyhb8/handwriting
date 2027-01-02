# Handwriting für iPhone und iPad

Dieses Xcode-Projekt enthält die deutsch- und englischsprachige Apple-Fassung von Handwriting (lokaler Arbeitsstand 18, Version 1.0.4). Es verwendet SwiftUI, PDFKit, Core Graphics und Vision. Alle Abhängigkeiten kommen mit dem Apple-SDK. iOS und iPadOS 17 sind als Mindestversion eingestellt.

**Stand der Prüfung** · 51 portable Swift-Tests und zwölf lokale Prüfungen der Buildskripte bestanden. Der Apple-Build, die Simulator-Tests und die Prüfung auf einem echten Gerät sind noch offen. Das Paket enthält den Quellcode. Für eine installierbare App muss Xcode ihn bauen und signieren.

## Handschrift hinterlegen

Nach der Einführung führt die große blaue Fläche **Handschrift hinterlegen** direkt zur Wahl zwischen Vorlage und eigener Mitschrift. Eine angefangene Probe lässt sich über **Handschrift fertigstellen** ergänzen. Nach dem Speichern der fertigen Schrift erscheint oben **Meine Handschrift**. Wer vor der Einrichtung bereits **Aufgaben lösen** oder **PDF umwandeln** gewählt hat, setzt den gewählten Weg fort. Eine separat eingerichtete Schrift führt zurück zur Startseite.

Die Hauptfläche ist mindestens 176 Punkte hoch und wächst mit der Systemschrift. Bei großer Schrift oder sehr wenig Platz macht die Illustration dem Text Platz. Für den Mac sind zusätzliche Prüfungen bei 292, 350 und 810 Punkten Inhaltsbreite sowie ein Test für die Erreichbarkeit des Datenschutzhinweises mit großer Systemschrift vorbereitet. Die Gestaltung orientiert sich an Apples Empfehlungen für [Schaltflächen](https://developer.apple.com/design/human-interface-guidelines/buttons) und [skalierbare Schrift](https://developer.apple.com/design/human-interface-guidelines/typography).

## Persönliche Bibliothek für iPhone und iPad

Nach Bestätigung der Sitzung lädt die App den Kontostand mit aktiver Schrift und Dokumenten. Änderungen an bestätigten Schriften und geeigneten Textdokumenten auf neuem Papier werden über hw_flow gespeichert. Verwende auf dem zweiten Gerät dasselbe Konto. Dieser Weg ist mit Swift unter Linux und dem Android-Emulator geprüft. Die vollständige iPhone- und iPad-Abnahme steht aus. Die alte Bibliothek aus Build 16 bleibt getrennt. Alte Sicherungen werden noch nicht automatisch übernommen.

Jedes Konto hat auf diesem Gerät eigene Dokumente und Schriftprofile. Bei Daten aus einer früheren gemeinsamen Bibliothek erscheint die Option **Frühere Gerätedaten übernehmen**. Prüfe, dass es deine eigenen Daten und die richtige Konto-Adresse sind. Nach Bestätigung und Geräteauthentifizierung ist die frühere Bibliothek diesem Konto zugeordnet, auch wenn ein abgebrochener Import wiederholt werden muss. Die App erhält die ursprünglichen Dateien und lädt dabei nichts hoch. Frühere Installationen bleiben unverändert.

[Prüfanleitung, synthetisches Profil und englische App Review Notes](APP_REVIEW.md)

## Verbindliche Anmeldung mit Supabase

Vor dem Öffnen der Bibliothek, dem Import und jeder PDF-Ausgabe ist ein bestätigtes Konto erforderlich. Ohne Konfiguration bleibt nur der Sperrbildschirm mit Datenschutzhinweis erreichbar. Nach einem Kaltstart prüft die App eine vorhandene Sitzung online. Bei Verbindungsverlust während der Nutzung verdeckt die App bei erkanntem Ausfall die Bibliothek und sperrt Produktaktionen. Abmeldung und Kontolöschung sperren auch schon begonnene Exporte.

Um Konten zu testen, verwende eine genehmigte Testinstanz mit aktivierter E-Mail-Bestätigung, Bestätigung beider Adressen beim Wechsel und dem eingerichteten Löschdienst. Für Stand 18 sind im isolierten Backend alle zwölf Migrationen in Zeitreihenfolge und die aktuellen Edge Functions nötig. Die App führt keine Migrationen aus. Die Schemas hw_ink und hw_flow bleiben privat. Die lokale Simulation lässt keine externen Modellaufrufe zu. Einen Apple-Testzugang nur auf eine genehmigte isolierte Umgebung mit kontrollierten Testantworten richten.

Wähle in Xcode **Handwriting → TARGETS → Handwriting → Build Settings → + → Add User-Defined Setting**. Setze für die gewünschte Konfiguration die folgenden drei Werte. Zugangsdaten und private Schlüssel gehören weder ins Projekt noch in das App-Paket.

| Name | Wert |
|---|---|
| `HW_SUPABASE_URL` | HTTPS-Projektadresse ohne Pfad, aus den Supabase-Projekteinstellungen |
| `HW_SUPABASE_PUBLISHABLE_KEY` | Öffentlicher Publishable Key aus **Settings → API Keys**. Die App akzeptiert ausschließlich die öffentliche Variante mit dem Präfix `sb_publishable_`. |
| `HW_ACCOUNT_PRIVACY_URL` | Erreichbare HTTPS-Seite mit den freigegebenen Datenschutzhinweisen. Für einen Release mit Konten erforderlich. |

Die Build-Phase [prepare-account.sh](Scripts/prepare-account.sh) prüft diese Kombination und wählt das passende Datenschutzmanifest. Beim gesperrten Build ohne Kontodienst bleiben die Angaben zur Datenerhebung leer. Bei konfiguriertem Kontodienst führt das Manifest die mit dem Konto verbundenen Daten E-Mail-Adresse, optionaler Name, Benutzer-ID und sonstige Nutzerinhalte für App-Funktionen. Ein Geräte-Build in der Release-Konfiguration benötigt den Kontodienst und die Datenschutz-URL. Vor der Abgabe den endgültigen Betrieb mit den Angaben in App Store Connect abgleichen.

Die App verwendet für den Rückweg die tatsächliche Bundle-ID mit dem Zusatz `.auth`. Bei der voreingestellten Kennung müssen unter **Supabase → Authentication → URL Configuration → Redirect URLs** die drei einzelnen Adressen `com.handscript.app.auth://callback/confirm`, `com.handscript.app.auth://callback/reset` und `com.handscript.app.auth://callback/email` freigegeben sein. Die Übernahme eines Links setzt die passende Anfrage auf demselben Gerät voraus. Vor der öffentlichen Nutzung verifizierte HTTPS-Links auf der freigegebenen Domain einrichten und testen.

Unter **Online-Konto** kannst du dich registrieren, anmelden, ein neues Passwort anfordern, den Anzeigenamen oder die E-Mail-Adresse ändern, andere Geräte abmelden und dein Konto löschen. Zum Löschen musst du dein aktuelles Passwort eingeben und anschließend bestätigen. **Vor dem Löschen wichtige PDFs exportieren.** Mit dem Konto werden seine Online-Sicherungen gelöscht. Die lokalen Bibliotheken bleiben auf den Geräten und sind danach dauerhaft gesperrt, auch bei einer Neuregistrierung mit derselben Adresse. Zum Entfernen lokaler Daten die jeweiligen Dokumente und Profile vorab auf den Geräten löschen.

## GitHub Actions unter Windows

Die lokale Konfiguration liegt in `.github/workflows/ios.yml` im Projektstamm. Ohne Kontokonfiguration bleibt die Simulator-App gesperrt. Ein GitHub-Upload ist nicht freigegeben. Das lokale Projekt ist für Xcode vorgesehen. Erst ein späterer manueller Start auf GitHub würde die App für den Simulator bauen und den Testbericht mit Bildschirmaufnahmen und PDF-Vergleich erstellen. Die lokale Vorprüfung läuft im Projektstamm über `python -B ios/Scripts/test_ci.py` mit Git für Windows und Python ab 3.10. Sie benötigt keinen Netzwerkzugriff.

## Auf dem Mac starten

1. Falls du ein ZIP verwendest, entpacke es vollständig. Öffne `ios/Handwriting.xcodeproj` in [Xcode](https://developer.apple.com/support/xcode/).
2. Wähle oben das Schema **Handwriting** und einen iPhone- oder iPad-Simulator mit mindestens OS 17.
3. Richte für die Nutzung die oben beschriebenen Einstellungen ein und drücke **⌘R**. Für den Simulator brauchst du keine persönlichen Signierdaten.
4. Für ein Gerät wähle im Projekt das App-Ziel **Handwriting** und unter **Signing & Capabilities** dein Team. Die vorläufige Kennung lautet `com.handscript.app`. Verwende eine eigene freie Kennung, falls sie in deinem Team nicht verfügbar ist.
5. [Verbinde das Gerät und wähle es in Xcode als Ziel](https://developer.apple.com/documentation/xcode/running-your-app-in-simulator-or-on-a-device). Aktiviere bei Aufforderung den Entwicklermodus. Mit **⌘R** installiert und startet Xcode die App.

## Erster Durchlauf

1. E-Mail und Passwort im Testsystem bestätigen. Im neuen Konto über die Einführung eine der zwei Hauptaktionen wählen.
2. Schrift mit der Vorlage oder einer eigenen Mitschrift anlegen. Nur synthetische Muster verwenden. Ein bereits bestätigtes Kontoprofil muss sich ohne erneute Probe auf dem zweiten Gerät öffnen.
3. **Aufgaben lösen** mit einer einzigen ausgewählten Testseite prüfen. Die Zustimmung zur Verarbeitung ist getrennt von der Kontospeicherung. Über **Lösung anpassen** zuerst eine Frage stellen, dann einen Vorschlag vergleichen, übernehmen und rückgängig machen.
4. Über **PDF umwandeln** eine getippte Testdatei importieren, Stil ändern und über die Dateien-App ausgeben. Scans und Originalebenen sind noch nicht vollständig zwischen Geräten übertragbar.
5. Mit derselben Identität auf dem zweiten Gerät frühere Revisionen kontrollieren. Danach mit einer anderen Identität die Trennung testen.

## Vergleich mit Android

Die Android-Testdateien liegen unter `HandwritingTests/Fixtures`. Sie gehören ausschließlich zum Testziel. Kopiere sie für einen manuellen Versuch in den Simulator oder auf ein Testgerät.

1. Importiere **B-Start.pdf** als ausgefüllte Vorlage. Ergänze dasselbe Profil mit **C-Ergaenzen.pdf**. Die beiden Dateien enthalten zusammen acht unterschiedliche Buchstaben.
2. Wähle **positions.pdf** als getippte PDF. Prüfe die Höhe des „ä“ in „erwärmt“, die zwei Spalten sowie die zweite, querformatige Seite.
3. Speichere die PDF, öffne sie in Dateien und vergleiche die Seiten. Prüfe zusätzlich neues Papier, eine andere Tintenfarbe, große Systemschrift und Dunkelmodus.

## Tests

Mit **⌘U** führt Xcode die Tests des gewählten Simulators aus. Ein kompletter lokaler Durchlauf auf einem Mac mit installiertem iPhone- und iPad-Simulator ist auch im Terminal möglich.

```bash
bash Scripts/test-apple.sh
```

Der Befehl baut zunächst das iOS-Ziel ohne Signatur und startet danach die Tests beider Gerätefamilien. Die Ergebnisdateien unter `build/` enthalten bei erfolgreichem Lauf die PDF **Wasserkreislauf-iOS.pdf** und Bildschirmaufnahmen der UI-Tests. Die UI-Tests prüfen die Sperre ohne hinterlegten Dienst in beiden Sprachen und beim erneuten Öffnen. Tests der PDF-Ausgabe verwenden eigene temporäre Bibliotheken und eine im Testziel bestätigte Sitzung. Ein echter Anmeldelauf im Simulator und auf dem Gerät steht aus. Für die portable Teilprüfung unter Linux mit Swift 6 eignet sich `bash Scripts/test-core.sh`.

## Unterschiede und Grenzen

- Bestätigte Schriftformen und portable Dokumente werden im Konto gespeichert. Die ausgewählten Aufgabenseiten sowie Fragen werden nur nach separat bestätigtem Versand verarbeitet. Die Bibliothek ist vom Geräte-Backup ausgenommen. Sichere wichtige PDFs vor dem Löschen der App. Für Exporte auf neuem Papier ist der private Dateidienst eingebunden. Der Swift-Test liest echte Android-PDFs und speichert eine weitere Version. Auf Apple-Geräten müssen CryptoKit, Transfer und Dateien-Dialog noch geprüft werden.
- Die Preview und der Export benutzen dieselben PDF-Daten. Für das Originalformat wird der Hintergrund gerastert, der erkannte Text abgedeckt und die Handschrift als Vektorgrafik darüber gezeichnet. Prüfe besonders gedrehte Beschriftungen, Text auf Bildern und enge Tabellen. Interaktive Elemente und eingebettete Dateien werden nicht übernommen.
- Der PDF-Editor verarbeitet bis zu 40 MB, 150 Seiten und 50.000 UTF-16-Einheiten, zusätzlich gelten Grenzen für Seitenfläche und Stiftpunkte. Bildscans ohne markierbaren Text können über die Aufgabenansicht gelesen werden. Notiz-PDFs sind auf sechs Seiten begrenzt.
- Vorlagen, Apple-Pencil-Eingabe und Vision-Erkennung brauchen die Prüfung auf realen Geräten. Android und Apple verwenden verschiedene PDF- und Texterkennungssysteme. Eine identische Ausgabe für jede Datei ist noch nicht nachgewiesen.
- Die Apple-Fassung enthält einen Zugang zur geschützten Aufgabenfunktion. Echte Käufe wurden nicht geprüft. Für die Nutzung ist eine Internetverbindung erforderlich. Vor Einreichung den Gerätewechsel mit einem echten Prüfzugang abnehmen und die Bedeutung der Kontofunktionen nach [App Review 5.1.1(v)](https://developer.apple.com/app-store/review/guidelines/#data-collection-and-storage) prüfen. Es sind keine Zugangsdaten, Zertifikate oder Store-Freigaben hinterlegt.

Die Begrüßung verwendet Caveat. Die Lizenz liegt unter `Handwriting/Resources/OFL-Caveat.txt`.
