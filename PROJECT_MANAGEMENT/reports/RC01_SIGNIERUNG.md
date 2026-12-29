# RC1 Cloud · Upload-Signierung und Abnahme

**Stand 29.12.2026. Gesperrt.** Der Kontoinhaber hat bestätigt, dass die Play-Einrichtung noch fehlt. Der [optimierte Testlauf](RC01_PROBELAUF.md) verwendet com.handscript.app, Version 1.0.0 und den lokalen Code 6. Sein Bundle ist unsigniert. Das Zertifikat der Test-APK kann den Abgleich mit einem bestätigten Upload-Zertifikat nicht ersetzen.

## Lokaler Befund

In den projektbezogenen Android-Gradle-Skripten waren keine Verknüpfungen über signingConfigs, signingConfig oder die üblichen Keystore- und Aliasfelder vorhanden. Die geprüften Umgebungsfeldnamen für ein Upload-Ziel und einen Alias waren nicht gesetzt. Es wurden nur die Feldnamen bzw. das Vorhandensein geprüft. Benutzerdateien mit Gradle-Einstellungen, Schlüsselspeicher und Passwortwerte wurden nicht gelesen. Das schließt eine getrennte Schlüsselverwaltung außerhalb des Projekts nicht aus.

Die [älteren Signieranweisungen](../../release/play-1.0.0-5/RELEASE.md) beziehen sich auf das damalige Bundle mit Code 5 und festem Eingangshash. Die gegenwärtige Planung ist im [Play-Abgleich](../release/PLAY_ABGLEICH.md) und in der [Release-Checkliste](../09_RELEASE_CHECKLIST.md) dokumentiert. Es gibt keine belegte Zustimmung zum Signieren oder zum Upload. Keine Schlüssel wurden angelegt.

## Zuständigkeiten vor Beginn

1. Der Kontoinhaber richtet den vorgesehenen Play-Eintrag ein und bestätigt Paketkennung, App-Signierungsverfahren, Upload-Zertifikat und den höchsten bereits belegten Versionscode über alle Tracks. Der öffentliche SHA-256-Fingerabdruck muss ausdrücklich zum **Upload-Zertifikat** gehören. Bei einem neuen Eintrag ohne bisherigen Upload ist die Erstzuordnung des Upload-Schlüssels eine gesonderte Entscheidung. Ohne bestätigte Zuordnung endet der Ablauf hier.
2. Die Release-Verantwortlichen bestätigen den nächsten freien Code und den Versionsnamen. Die lokale Prüfung verlangt einen Code oberhalb aller bisher belegten Codes und oberhalb der lokalen Vergleichsversion 6. Das ist eine Projektvorgabe für diese Übergabe. Das Werkzeug fragt keine Kontodaten ab und kann die tatsächliche Verfügbarkeit des Codes nicht feststellen.
3. Die Entwicklung erzeugt erst nach den fachlichen und technischen Freigaben einen frischen Release-Kandidaten. QA nimmt den SHA-256 der unveränderten unsignierten Ausgabe aus dem freigegebenen Buildprotokoll und den SHA-256 eines separat geprüften eigenständig startbaren bundletool-JARs aus vertrauenswürdiger Quelle. Diese Referenzen müssen vor dem Prüflauf feststehen. Der vorhandene Gradle-Bibliotheksaufruf des Probelaufs belegt kein solches eigenständiges JAR.
4. Eine autorisierte Person bestätigt den lokalen Signierweg, die Schlüsselzuständigkeit und einen neuen leeren Ausgabeordner. Die Originaldatei bleibt unverändert. Alte Releases und der Probelauf sind keine Eingaben. Privates Schlüsselmaterial, Anmeldeinformationen und Passwörter bleiben außerhalb von Befehlsargumenten, Projekt und Protokollen.

## Lokale Prüfung

[UploadCheck.java](../release/signing/UploadCheck.java) läuft als Java-Quelldatei mit einem lokalen JDK. Nur der folgende Selbsttest wurde ausgeführt.

```powershell
java PROJECT_MANAGEMENT/release/signing/UploadCheck.java self-test
```

**27 von 27 synthetischen Kontrollen bestanden.** Getestet wurden künstliche XML-Daten, Prüfsummen, Dateilisten und Signiererkennungen im Arbeitsspeicher. Abgedeckt sind unter anderem falscher Paketname, Versionskonflikte, Testkennzeichen, abweichende oder vertauschte Hashes, falsche, fehlende und mehrere Unterzeichner, geänderte Nutzdateien und vorhandener Zielpfad. Es gab keinen echten Signatur-, Zertifikats-, Netzwerk-, Gradle-, bundletool- oder Play-Lauf im Rahmen dieser Prüfung.

### Erst nach bestätigter Einrichtung und gesonderter Freigabe

Die folgenden Schritte sind vorbereitet und noch nicht an einem echten Kandidaten ausgeführt. Die Variablen stehen für vorab bestätigte öffentliche Metadaten und lokale Dateipfade. Sie enthalten keine Zugangsdaten.

```powershell
$check = 'PROJECT_MANAGEMENT/release/signing/UploadCheck.java'
$inputs = @(
    $HighestUsedCode, $ApprovedCode, $ApprovedVersion,
    $ApprovedUnsignedSha256, $PlayUploadCertificateSha256, $TrustedBundletoolSha256,
    $TrustedBundletoolJar, $UnsignedBundle, $NewSignedCopy
)
java $check before @inputs
if ($LASTEXITCODE -ne 0) { throw 'Eingangsprüfung fehlgeschlagen' }
```

Der Modus before prüft den noch freien Zielpfad, den Hash des Eingangs und des Werkzeugs, die bundletool-Validierung und das aus dem Bundle ausgelesene Basismodul-Manifest. Paket, Version, Testkennzeichen, Backup- und Klartextflags müssen passen. Bereits signierte Quellen werden abgelehnt. Die Eingabe des Zertifikatsfingerabdrucks wird hier nur formal geprüft.

Die autorisierte Schlüsselverwaltung vergleicht vor der eigentlichen Signierung den öffentlichen Fingerabdruck des ausgewählten Schlüssels mit dem bestätigten Upload-Zertifikat. Anschließend wird die freigegebene Quelle separat im AAB/JAR-Verfahren signiert. Dabei ein neues Ausgabeziel exklusiv anlegen und Überschreiben untersagen. Die Vorprüfung allein reserviert keine Datei. Zwischenzeitlich entstandene Zieldateien sind ein Abbruchgrund. Das Prüfwerkzeug hat keine Funktion zum Signieren und fragt niemals nach einem Schlüssel.

```powershell
java $check after @inputs
if ($LASTEXITCODE -ne 0) { throw 'Signierte Kopie nicht abgenommen' }
```

Der Modus after prüft die Originaldatei erneut und führt bundletool auch für die signierte Kopie aus. Java liest alle Einträge bis zum Ende mit eingeschalteter JAR-Prüfung. Jede Nutzdatei muss genau einen Signierer mit gültigem Zertifikatszeitraum und dem vorgegebenen SHA-256 des Blattzertifikats haben. Die Prüfung vergleicht alle Nutzdateinamen und ihre unkomprimierten Inhalte anhand von SHA-256. Ausgenommen sind Verzeichnisse und definierte JAR-Signaturdateien einschließlich des JAR-Manifests. Das Android-Manifest zählt als Nutzdatei. Bei Erfolg wird der Hash der signierten Kopie ausgegeben.

Nur ein Exitcode 0 ist ein positiver Prüfstatus des jeweiligen Schritts. Die Prüfung ersetzt weder die Bestätigung der angegebenen Referenzwerte noch eine Kontrolle der Zertifikatsverwaltung oder des Play-Status. Bei Abweichungen die Kopie sperren, den Ursprung klären und mit neuem Ziel wiederholen. Keine bestehenden Artefakte löschen oder automatisch neu signieren.

## Offene Abnahme

- RC01-007 sowie RELEASE-006 und RELEASE-007 hängen von der Schlüsselzuordnung und vom Play-Eintrag ab.
- RC01-010 und RC01-011 sowie RELEASE-005 benötigen die freigegebene Version und den freien Code für genau dieses Paket.
- RC01-008, RC01-022, RC01-024 und RELEASE-008 benötigen den realen Kandidaten, die Vor- und Nachprüfung sowie die dokumentierte SHA-256 der signierten Ausgabe.
- Danach [Paketinventar](../release/preflight/README.md), Installation aus diesem Bundle, Upgradeversuch, Prüfprotokoll und Zertifikatsabgleich wiederholen. Ein erfolgreicher lokaler Lauf erteilt keine Upload- oder Veröffentlichungsfreigabe.
