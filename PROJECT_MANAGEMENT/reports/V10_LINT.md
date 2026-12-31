# Release-Lint · Ursachen und Prüfbedarf

<!-- lint-start -->
## Letzter ausgewerteter XML-Stand

**0 Fehler, 53 Warnungen.** P1 umfasst 3 Hinweise, P2 umfasst 0 und P3 umfasst 50. Alle 50 Einträge mit Quellzeile stimmen mit dem Arbeitsbaum überein.

| Priorität | Regel | Aktuell |
|---|---|---:|
| P1 | TrustAllX509TrustManager | 3 |
| P2 | MutableCollectionMutableState | 0 |
| P2 | UsableSpace | 0 |
| P3 | GradleDependency | 12 |
| P3 | ObsoleteSdkInt | 0 |
| P3 | UnusedAttribute | 1 |
| P3 | UnusedResources | 0 |
| P3 | UseKtx | 37 |

XML-Prüfsumme (SHA-256) `1f6cb171ca2c44d371029d7ae41d05c89ad19f02047d06ad496ee62ae099d3fc`. Ein entfallener Hinweis belegt allein keine erfolgreiche Geräteabnahme.
<!-- lint-end -->

Der [Abgleich des Kontenstands](../test-results/accounts/lint.json) ordnet die drei TLS-Hinweise der transitiven Bibliothek bcpkix-jdk15to18 1.72 zu. Der Prüfer fand keine direkten EST-Verweise in PDFBox und keine auffällige TLS-Konfiguration im untersuchten App-Quelltext. Vor Auslieferung die Klassen im endgültigen optimierten Paket abgleichen. Für den Kontenbuild wurde kein Play-Bundle gebaut.

Die Speicherprüfung im PDF-Import erfolgt vor der Anlage der temporären Datei. Ein späteres ENOSPC wird als Speichermangel gemeldet. Die Geräteprüfung simulierte ENOSPC und EIO getrennt und prüfte die Entfernung der temporären Datei. Die zwei früheren Speicherhinweise sind entfallen. Gegenüber dem 52er-Stand enthält der aktuelle Stand drei weitere KTX-Empfehlungen.

## Historische Befunde vor Kontenbuild 10

## Bewertung für die Freigabe

[Alle 59 Meldungen mit Einzelbewertung](../test-results/continuation/lint-klassifikation.csv) · 51 technische Verbesserungen einschließlich sieben erledigter Meldungen, drei begründet akzeptierte Hinweise, drei externe Bibliothekshinweise, zwei relevante Warnungen zur Speicherprüfung. Im geprüften optimierten Paket blieb kein als kritisch bewerteter Befund. Diese Einordnung gilt für die untersuchte Fassung. Die P1-Verweise betreffen Klassen, deren Entfernung mit R8 belegt wurde.

## Auswertung am 30.12.2026

Der [Einzelnachweis](../test-results/continuation/v10-lint.tsv) enthält sämtliche 59 früheren Befunde. Die ersten 52 Einträge stammen aus dem aktuellen XML, sieben weitere dokumentieren die erledigten Meldungen. Der [Abgleich](../verification/continuation/v10_lint.py) vergleicht die Kategorien mit dem Bericht im früheren Git-Stand 570713d und prüft die tatsächlichen Ressourcenänderungen. Die frühere XML-Datei liegt nicht als Zweitkopie vor. Die Nummern in der Tabelle folgen dem aktuellen XML. Die beiden Speicherhinweise und die beiden identischen Client-Hinweise sind jeweils getrennt gezählt.

- **P1** umfasst drei Meldungen zur transitiven Abhängigkeit bcpkix-jdk15to18-1.72.jar. Zwei betreffen die Clientprüfung, eine die Serverprüfung. Der [optimierte Testlauf](../test-results/continuation/cloud-preview.txt) für Versionscode 8 belegt die Entfernung der beiden EST-Klassen und den Abgleich des Mappings mit dem eingebetteten Mapping. Der lokale Lint-Prüfer fand keine direkten EST-Verweise in PDFBox und keine eigene TLS-Konfiguration der geprüften App-Quellen. Der Beleg gilt für das protokollierte optimierte Artefakt. Vor Freigabe am tatsächlichen Kandidaten und nach jedem Bibliothekswechsel wiederholen. Keine Lint-Unterdrückung.
- **P2** umfasst zweimal dieselbe Stelle in [Import.kt](../../android/app/src/main/java/com/handscript/app/document/sample/Import.kt), Zeile 31, Spalte 89. Die Vorprüfung vergleicht frei gemeldeten Platz auf der Cache-Partition mit 48 MiB. Bei einer maximalen Importkopie von 32 MiB wären rechnerisch 16 MiB übrig, wenn sonst nichts schreibt. Diese Prüfung reserviert keinen Platz. Bei schon vollem Speicher kann die Erzeugung der temporären Datei vor der Prüfung scheitern. Gleichzeitig schreibende Prozesse und spätere Zwischendateien können die Reserve aufbrauchen. Die Alternative aus der XML-Meldung bezieht freigebbaren Cache ein. Eine bloße Abfrage würde ebenfalls keine Kapazität für den anschließenden Kopiervorgang sichern. Die zurückhaltende Ablehnung ist nachvollziehbar, solange die App keinen zusätzlichen Platz anfordert. Ein echter Schreibfehler bleibt separat zu testen. Das Anliegen bleibt offen.
- **P3** umfasst 47 Einträge. 34 KTX-Vorschläge betreffen API-Schreibweisen. Insbesondere die zwei geprüften commit-Rückgabewerte im Sitzungsspeicher sind zu erhalten. Zwölf Versionsvorschläge einschließlich einer Instrumentierungsabhängigkeit erfordern ein eigenes Kompatibilitäts- und Migrationsfenster. Der Eintrag für localeConfig ist für die Android-Sprachwahl ab API 33 beabsichtigt.
- **Sieben Befunde entfallen.** Sechs ungenutzte Namen wurden jeweils in beiden Sprachdateien entfernt. Der eine Ordnerhinweis entfiel durch Verschieben beider adaptiver Startsymbole nach mipmap-anydpi. Das Prüfskript bestätigt identische XML-Zeilen. Die [erste Zwischenfassung](../test-results/continuation/final-android.txt) scheiterte beim Verknüpfen der beiden Symbole. Der [anschließende Android-Build](../test-results/continuation/android-refreshed.txt) und [Release-Lint](../test-results/continuation/acceptance-final.txt) bestanden.

Die [Android-Suite](../test-results/continuation/android-audit.txt) umfasst alle sieben WorksheetImagesTest- und sieben PrivacyStorageTest-Fälle. Kontrolliert wurden knapper Platz vor Kamera und Kopie, ein abgelehntes Zwischen-PDF, Aufräumen, Beibehaltung der ausgewählten Bilder, Freigabegrenzen und die getrennte Ablage von Sitzungen. Die speziell für PDF-Import vorhandene Nullplatz-Injektion in OfflineFlowTest.rejectedImports ist aus dem bloßen Klassennamen des Einzellaufs nicht eindeutig belegt. Für die spätere Geräteprüfung den ausgehenden Speicher zwischen Erzeugung und Kopieren simulieren und die sichtbare Fehlermeldung samt temporären Dateien prüfen.

## Ausgangslauf vor den Korrekturen

29.12.2026 · ai_mode · Auswertung des vorhandenen Release-Laufs. **0 Fehler, 60 Warnungen in acht Kategorien.** Drei Hinweise betreffen dieselbe externe TLS-Bibliothek und brauchen eine Prüfung am optimierten Kandidaten. Drei weitere Hinweise betreffen Speichermangel und die Zustandsverwaltung beim Teilen. Die übrigen 54 sind Aktualisierungs-, Ressourcen- und Kotlin-Hinweise. Die Prioritäten dienen der Arbeitsplanung und sind keine Android-Schweregrade oder Freigabe.

## Reproduktion

Vom Repository-Stamm mit Python 3.11 oder neuer ausführen. [lint_review.py](../verification/lint_review.py) liest die vorhandene XML-Datei, referenzierte lokale Abhängigkeiten und vorhandene Standardausgaben. Es startet keinen Build und nimmt keine Netzwerkverbindung auf.

```powershell
python -B PROJECT_MANAGEMENT/verification/lint_review.py
python -B PROJECT_MANAGEMENT/verification/lint_review.py --update-report
```

Der zweite Befehl aktualisiert nur den markierten Abschnitt am Anfang. Fehlende oder verschobene Quellzeilen, nicht eingeordnete Lint-Regeln und geänderte TLS-Abhängigkeiten verhindern diese Aktualisierung. Die manuelle Analyse unten bezieht sich auf den ursprünglichen Lauf.

Der ausgewertete Lauf liegt in `android/app/build/reports/lint-results-release.xml` mit SHA-256 `6bf38629589c2d67dd279892628996f82a36c8c272e634d5a85f7c706ff5b98a`. Die [lokale Zusammenfassung](../test-results/release-manifest.txt) kann bei erneuter Prüfung einen neueren Stand zeigen. Generierte Builddateien und Gradle-Abhängigkeiten sind lokale Voraussetzungen. Nach erneutem Lint die Werte mit dem neuen XML abgleichen.

Das Skript fand 60 Warnungen und bestätigte bei allen 56 Einträgen mit Quellzeile die jeweilige Textstelle. Die übrigen vier Einträge betreffen einen Ressourcenordner und drei JAR-Hinweise. Zusätzliche Kontrollen im Arbeitsspeicher bestätigten, dass das Skript eine unbekannte Regel und eine geänderte Quellzeile markiert. Geprüft wurden auch die Summen pro Priorität, alle KTX-Gruppen, die zwei gleichlautenden Speicherhinweise und die drei Trust-Manager-Meldungen. Ein Exitcode 0 bezeichnet eine vollständig gelesene Auswertung. Es bleiben Warnungen.

| Priorität | Lint-Regel | Anzahl | Ursache und Arbeitsentscheidung |
|---|---|---:|---|
| P1 | TrustAllX509TrustManager | 3 | Zwei leere Client- und eine leere Serverprüfung im selben Abhängigkeitsarchiv. Vor Freigabe die Erreichbarkeit im optimierten Build klären. |
| P2 | UsableSpace | 2 | Dieselbe Stelle in Import.kt, Zeile 30, Spalte 89, wird zweimal gezählt. Freien Speicher vor großen Bildimporten und Fehleranzeige prüfen. |
| P2 | MutableCollectionMutableState | 1 | Eine veränderliche URI-Liste steckt in Compose-Zustand. Nur vollständige Ersetzungen verwenden und Wiederherstellung testen. |
| P3 | GradleDependency | 12 | Aktualisierungsvorschläge zu acht Bibliotheksgruppen einschließlich einer Testabhängigkeit. Verträglichkeit getrennt prüfen. |
| P3 | UseKtx | 34 | Vorschläge für kürzere Kotlin-Aufrufe. Rückgabewerte und Ausgabe des Renderers erhalten. |
| P3 | UnusedResources | 6 | Frühere Texte und Navigationslabels. Beide Sprachdateien gemeinsam überprüfen. |
| P3 | UnusedAttribute | 1 | localeConfig richtet sich an API 33 und neuer. Ältere Geräte haben einen eigenen Sprachpfad. |
| P3 | ObsoleteSdkInt | 1 | Der Launcher-Ordner v26 entspricht bereits der Mindestversion. |

## P1 · Welche TLS-Klassen betroffen sind

Die [Gradle-Datei](../../android/app/build.gradle.kts) bindet PDFBox Android 2.0.27.0 ein. Das im lokalen Gradle-Cache vorhandene POM dieser Version nennt bcpkix-jdk15to18 1.72. Alle drei Meldungen zeigen auf dieses JAR. Seine SHA-256 lautet `d9b97477b72499bcee02f5a906510810257ff36a94bf69fbca0b1e65e7ffdb6e`. Die Klassendateien mit dem entsprechenden Methodennamen sind `org.bouncycastle.est.jcajce.JcaJceUtils$1` und `JcaJceUtils$2`. Das XML nennt keine verlässliche Zuordnung jeder einzelnen Warnung zu einer Klasse.

- Die direkte Referenzsuche im classes.jar des PDFBox-AAR fand keinen Verweis auf das EST-Paket. Die Kotlin- und Java-Quellen der aktiven App-Verzeichnisse enthalten keinen eigenen TrustManager, keine eigene Hostnamenprüfung und keine direkte Bouncy-Castle-Referenz.
- [AppModule.kt](../../android/app/src/main/java/com/handscript/app/di/AppModule.kt) liefert den regulären OkHttp-Client aus [RemoteAiSolver.kt](../../android/app/src/main/java/com/handscript/app/ai/remote/RemoteAiSolver.kt). Die KI- und [Auth-Pfade](../../android/app/src/main/java/com/handscript/app/auth/AuthRepository.kt) schalten Weiterleitungen aus. Der Auth-Ursprung muss mit HTTPS beginnen. Eine indirekte Nutzung innerhalb anderer Bibliotheken lässt sich mit einer Namenssuche nicht ausschließen.
- Das AAB im gewöhnlichen Ausgabeverzeichnis stimmte beim Abgleich bytegenau per SHA-256 mit dem archivierten unsignierten Bundle 1.0.0 (5) überein. Das vorhandene Standard-Mapping und usage.txt waren älter als dieser Lintlauf. Beide Kandidaten tauchten im alten usage.txt und nicht im alten Mapping auf. Diese Artefakte liefern keinen aktuellen Cloud-Nachweis. Der getrennte Prüfpfad cloud-preflight ist nicht Gegenstand dieser Auswertung.

**Abnahmeschritt.** Zu genau demselben optimierten Bundle das R8-Mapping, die entfernten Klassen und die verpackten DEX-Dateien abgleichen, einschließlich möglicher Umbenennung oder Optimierung. Bei verbleibenden Klassen die Aufrufer und die TLS-Konfiguration der verwendeten Clients prüfen. Bei erreichbarer unsicherer Nutzung die Abhängigkeit aktualisieren oder die Funktion gezielt entfernen. Danach Anmeldung, KI-Transport im freigegebenen Testziel, PDF-Import und PDF-Export erneut prüfen. Keine pauschale Unterdrückung und kein ungezielter Ausschluss der gesamten Bibliothek.

## P2 · Speicher und geteilte Bilder vor der Korrektur

[Import.kt](../../android/app/src/main/java/com/handscript/app/document/sample/Import.kt) verwendet File.usableSpace und verweigert den PDF-Import unter 48 MiB verfügbarem Platz. Die eingelesene PDF ist auf 32 MiB begrenzt. [OfflineFlowTest.rejectedImports](../../android/app/src/androidTest/java/com/handscript/app/OfflineFlowTest.kt) enthält eine Prüfung mit simuliertem Nullwert. [StudioModel](../../android/app/src/main/java/com/handscript/app/presentation/studio/StudioModel.kt) unterscheidet den Fehler InsufficientSpace. Die beiden Lint-Hinweise verweisen auf eine einzige Vorprüfung.

[WorksheetImages](../../android/app/src/main/java/com/handscript/app/document/sample/WorksheetImages.kt) kopiert Bilder vor diesem PDF-Import. Sechs Bilder zu jeweils höchstens 16 MiB können zusammen bis zu 96 MiB belegen. Hinzu kommen die erzeugte PDF und zeitweise weitere Kopien. [WorksheetPicker](../../android/app/src/main/java/com/handscript/app/presentation/studio/WorksheetPicker.kt) zeigt bei allgemeinen Fehlern „Bild nicht lesbar“. Für die Abnahme den Speicher vor dem Kopieren und Erzeugen prüfen, auf dem tatsächlichen Cache-Volume gegebenenfalls StorageManager.getAllocatableBytes berücksichtigen, einen Schreibfehler bei zu wenig Platz verständlich melden und Restdateien nach Abbruch kontrollieren. Die App darf keine fremden Dateien dafür entfernen.

[Studio.kt](../../android/app/src/main/java/com/handscript/app/presentation/studio/Studio.kt) hält sharedImages als ArrayList im speicherbaren Compose-Zustand. Im untersuchten Stand ersetzen die Zuweisungen die ganze Liste und WorksheetPicker liest eine List. Eine entgangene Aktualisierung wurde hier nicht beobachtet. Den Zustand als schreibgeschützte List deklarieren, Änderungen ausschließlich durch neue Listen vornehmen und Wiederherstellung nach Rotation, Abbruch und Prozessende mit einem und mehreren geteilten Bildern prüfen.

### Anschließende Korrekturen im Quelltext

Studio.kt hält den gespeicherten Zustand jetzt über `List<Uri>` und ersetzt die gesamte Liste. WorksheetImages prüft über StatFs vor dem Anlegen jeder Bildkopie und Kameradatei die 48 MiB Arbeitsreserve zuzüglich des maximalen Bildumfangs. Bei der PDF-Erstellung prüft es die Reserve anhand der enthaltenen JPEG-Größen und einer zusätzlichen Pauschale. WorksheetPicker zeigt für InsufficientSpace eigene deutsch- und englischsprachige Hinweise. Ein Speichertest auf einem isolierten Gerät bleibt wertvoll, weil ein paralleler Schreibvorgang die freie Kapazität nach der Vorprüfung reduzieren kann. Der bisherige PDF-Import nutzt weiterhin File.usableSpace. Entsprechende Lint-Meldungen sind trotz der neuen Vorprüfungen möglich.

## P3 · Wartung

- Die zwölf Aktualisierungsvorschläge betreffen Core KTX, drei Lifecycle-Komponenten, Activity Compose, Navigation Compose, Hilt Navigation Compose, drei Room-Komponenten, DataStore Preferences und AndroidX Test JUnit. Room-Laufzeit, KTX und Compiler gemeinsam planen. Datenbankmigration und Upgrade bestehender Dokumente prüfen. Die Meldungen sind keine aktuelle Sicherheits- oder Versionsprüfung.
- KTX entfällt auf createBitmap 10, Canvas.withTranslation 7, Bitmap.get 6, SharedPreferences.edit 5, Canvas.withSave 3, Bitmap.scale 2 und String.toUri 1. In [SessionVault.kt](../../android/app/src/main/java/com/handscript/app/auth/SessionVault.kt) kontrollieren Zeilen 47 und 54 den booleschen Rückgabewert von commit(). Ein Austausch, der diese Fehlererkennung entfernt, wäre eine Regression. Nach Grafikänderungen Vorschau und PDF erneut vergleichen.
- Die sechs Ressourcen tagline, transparency_notice, nav_home, nav_documents, nav_handwriting und nav_settings liegen in [values](../../android/app/src/main/res/values/strings.xml) und [values-de](../../android/app/src/main/res/values-de/strings.xml). Die lokale Suche fand keine expliziten Referenzen in XML oder Kotlin. Vor Entfernung dynamische Zugriffe und die tatsächlich sichtbaren Transparenzhinweise prüfen.
- Das [Manifest](../../android/app/src/main/AndroidManifest.xml) bindet die [Locale-Liste](../../android/app/src/main/res/xml/locales.xml) für Deutsch und Englisch ein. [AppLanguage.kt](../../android/app/src/main/java/com/handscript/app/i18n/AppLanguage.kt) verzweigt bei API 33 und verwendet auf älteren Geräten die lokale Wahl. Das Attribut erhalten. Die beiden Startsymbole können bei minSdk 26 nach Prüfung der Ressourcenauswahl aus mipmap-anydpi-v26 nach mipmap-anydpi verschoben werden. Das Verhalten auf Telefon und Tablet erneut ansehen.

## Ergänzung zum getrennten R8-Build

Der [optimierte Testlauf](RC01_PROBELAUF.md) verwendet einen eigenen Ausgabepfad. Das Mapping aus diesem Durchgang stimmt byteweise mit der eingebetteten Zuordnung im Bundle überein. Beide EST-Klassen JcaJceUtils$1 und JcaJceUtils$2 sind in der Liste der von R8 entfernten Klassen aufgeführt. Das [Prüfskript](../release/preflight/cloud_report.py) kontrolliert zusätzlich, dass beide Klassen im zugehörigen Mapping fehlen. Die drei Warnungen beziehen sich damit in diesem Lauf auf eine Abhängigkeit vor der Optimierung. Bei neuen Versionen wiederholen. Die zwei UsableSpace-Hinweise in PdfInput bleiben getrennt von der neuen Prüfung des Fotoimports bestehen.
