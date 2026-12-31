# V10 · Qualitätssicherung am 30.12.2026

[14 Einzelbewertungen](../verification/continuation/v10.json) · [Lint-Prüfung](V10_LINT.md) · [59 Einzelbefunde](../test-results/continuation/v10-lint.tsv) · [Frühere Leistungsmessungen](V10_QUALITAET.md)

Zwei der 14 offenen TESTING-Karten sind in ihrem geprüften Umfang nachgewiesen. V10-052 betrifft die gleichzeitigen Datenbankanfragen. V10-053 betrifft falsche, lokal nachrechenbare KI-Ergebnisse. Zwölf Karten bleiben in TESTING. Die separate Freiwilligenstudie V10-002 und die Gerätemessung V10-066 bleiben von diesem Abgleich unberührt.

## Build und Instrumentierung

Der [zentrale Lauf](../test-results/continuation/acceptance-final.txt) beendete Debug- und Release-Unit-Tests und Release-Lint erfolgreich. Die JUnit-XML-Dateien unter android/app/build/test-results ergaben 280 Debug- und 271 Release-Fälle ohne Fehler und ohne ausgelassene Tests. Der [Android-Lauf](../test-results/continuation/android-audit.txt) bestand mit 50 Tests in 61,069 Sekunden. Unter hoher Emulatorlast erreichten anschließend drei Positionstests das [Zeitlimit](../test-results/continuation/android-timeouts.txt). Ohne Lockerung der Grenze bestanden bei der [vollständigen Wiederholung](../test-results/continuation/android-final.txt) alle 50 Fälle in 70,22 Sekunden. Darunter sind sieben [Prüfungen des privaten Speichers](../../android/app/src/androidTest/java/com/handscript/app/PrivacyStorageTest.kt) und sieben [Bildimporttests](../../android/app/src/androidTest/java/com/handscript/app/WorksheetImagesTest.kt). Die drei [V3/V5-Läufe](V03_V05_FORTSETZUNG.md) sind getrennt protokolliert.

Die beiden Tests in [StudioAccessibilityTest](../../android/app/src/androidTest/java/com/handscript/app/StudioAccessibilityTest.kt) belegen am Profilziel die Schaltflächenrolle, eine Beschreibung, eine Mindestgröße von 48 dp und die Klickaktion. Für ausgewählte Vorder- und Hintergrundfarben ist ein Kontrast von mindestens 4,5 zu 1 nachgewiesen. Eine vollständige Nutzung mit TalkBack oder Tastatur ist offen. Die [unabhängige Handschriftprobe](../comparisons/continuation/heldout/metrics.json) mit 46 Feldern lieferte eine eindeutige richtige Zuordnung und keine eindeutige Fehlzuordnung. 45 Felder blieben offen. Die Quote reicht für eine allgemeine Abnahme der Handschrift unter schwierigen Bedingungen nicht aus.

Lint meldet null Fehler und 52 Warnungen. Die gesonderte [R8-Probe](../test-results/continuation/cloud-preview.txt) für den Versionscode 8 dokumentiert 30.805.022 Byte beim unsignierten AAB und 51.302.038 Byte bei der universellen Test-APK. Das sind Werte für die dort protokollierten Prüfsummen. Eine aktuelle Freigabe mit Upload-Schlüssel oder eine Gerätemessung zum Akkuverbrauch ergibt sich daraus nicht.

## Modellantworten und Fehlerverhalten

**Keine kostenpflichtige Anfrage und kein externer Dienst.** Die [Deno-Prüfungen](../test-results/continuation/v10-transport.txt) umfassen 106 neue Handlerfälle, 51 lokale Play-Adapterfälle und 50 bestehende Fehlerfälle. Alle 207 bestanden. Überschneidungen mit der vollständigen Backend-Suite werden nicht als zusätzliche neue Testfälle gezählt.

- Der [Transporttest](../verification/continuation/v10_transport.test.ts) erzeugt je 50 deutsche und englische Rechenaufgaben aus fünf Mustern. Die Antworten sind synthetisch. Geprüft werden Sprachkennung, Nummer, Teilaufgabe, Quellseite, Einheit, Rechenweg, einmaliger Anbietertransport und einmaliger Abschluss. Damit bleiben V10-005 und V10-006 für je 50 echte Modellantworten offen.
- Ein lokaler Stream liefert 31 Bytes pro Teilschritt mit einer geplanten Verzögerung von 12 ms. Beide Sprachfälle wurden korrekt vollständig gelesen. Zwei Abbrüche nach Teilübertragung ergaben HTTP 502 ohne Teilergebnis, mit genau einem Abschlussversuch. Der [V7-Test](V07_DEPLOYMENT.md) belegt ergänzend echte Zeitgeber bei hängenden Streams. Ein gedrosseltes Mobilnetz einschließlich Abbruch und Wiederaufnahme am Gerät bleibt ungeprüft.
- Ein falsches numerisches Ergebnis mit gültiger Struktur erfüllt in beiden Sprachen die serverseitige Schema-Prüfung. Deshalb ruft der separate [Java-Prüffall](../verification/continuation/WrongAnswer.java) den tatsächlichen HybridWorksheetSolver.check der bereits kompilierten Android-Klassen direkt auf. Beide Varianten erkannten je 50 richtige deutsche und 50 richtige englische Ergebnisse. Bei jedem um eins verfälschten Ergebnis wurden die leere Lösung und ein Prüfhinweis bestätigt. Die mitgelieferte falsche Verifizierungsbehauptung wurde verworfen. [Protokoll der beiden Varianten](../test-results/continuation/v10-answers.txt). Ein freier falscher Text bleibt mangels lokalem Gegenbeweis sichtbar und hat keinen Verifizierungsstatus. Der Handler und der Java-Test sind zwei getrennte Versuche. Eine allgemeine fachliche Korrektur von Freitext ist offen.
- Der [Parallelversuch mit PostgreSQL](V07_DEPLOYMENT.md) prüfte 16 tatsächlich wartende Sitzungen, eine Reservierung, 15 Dubletten, genau eine Verbuchung und zwei Slots für konkurrierende Konten. Der [Android-Arbeitsstart](../../android/app/src/main/java/com/handscript/app/presentation/studio/StudioModel.kt) enthält eine atomare Sperre. Ein Mehrfachtipp während eines echten Kontovorgangs wurde damit nicht simuliert.
- Der [Play-Adapter](../../supabase/tests/play_subscription.test.ts) behandelt abgebrochene ausstehende Käufe, Widerrufe, bezahlte Restlaufzeit und Ablauf exakt an der Frist. Die Prüfungen verwenden simulierte Antworten und gewähren keinen echten Zugriff. Die Abnahme mit der Play-Kaufoberfläche und einem Lizenztest bleibt offen. [Produktgrenzen](V08_PRODUKTE.md).

## Reproduktion ohne Build

Der Lint-Abgleich benötigt Python ab 3.11, die vorhandene XML-Ausgabe, lokale Bibliotheksdateien und den Git-Stand 570713d. Der Java-Prüffall benötigt den bereits verwendeten JDK-21-Compiler, beide kompilierten Kotlin-Varianten und die lokal aufgelösten Gradle-Abhängigkeiten. Deno läuft ausschließlich mit vorhandenem Cache und ohne Netzberechtigung.

```powershell
python -B PROJECT_MANAGEMENT/verification/lint_review.py --update-report
python -B PROJECT_MANAGEMENT/verification/continuation/v10_lint.py
python -B PROJECT_MANAGEMENT/verification/continuation/v10_answers.py
deno test --cached-only --no-lock PROJECT_MANAGEMENT/verification/continuation/v10_transport.test.ts supabase/tests/play_subscription.test.ts supabase/tests/failures_v10.test.ts
```

Der [Einzelabgleich](../verification/continuation/v10_lint.py) erzeugt mit `--write` die TSV neu. Im normalen Lauf vergleicht er den gespeicherten Stand und bricht bei unklaren Änderungen ab. Wenn die Lint-Anzahl erneut sinkt, die Abweichungen vor einer Aktualisierung einzeln bewerten.
