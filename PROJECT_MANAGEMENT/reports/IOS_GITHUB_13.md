# V06-064 · GitHub Actions für iOS lokal vorbereitet

[Paket für Windows](../../release/ios-github-13/Handwriting-GitHub.zip) · [Anleitung](../../release/ios-github-13/ANLEITUNG.md) · [Prüfsumme](../../release/ios-github-13/SHA256.txt) · [Lokale Tests](../test-results/Apple_13/GitHub-Lokal.txt)

## Auftrag und Umfang

Am 31.12.2026 wurde ausschließlich die lokale Vorbereitung freigegeben. Es gab keinen Push, keine Repository-Erstellung, keinen Build in GitHub Actions und keine Übertragung an Appetize. Der bestehende GitHub-Stand blieb unverändert. Der Workflow ist ausschließlich über [workflow_dispatch](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow) startbar. Es wurden weder Cloud-Minuten noch API-Budget für einen Build verwendet.

Das Paket setzt auf dem unveränderten Archiv der [lokalen Version 13](IOS_13.md) auf. Ergänzt wurden der manuelle Workflow, Simulatorpaketierung und Ergebnisauswertung, lokale Prüfungen, Dokumentation und stabilere UI-Tests. Die parallel bearbeitete Kontofunktion V07-047 gehört nicht zum Offline-Paket. Die laufende Entwicklung im Arbeitsverzeichnis bleibt getrennt.

## Vorgesehener Lauf nach eigener Freigabe

Der [Workflow](../../.github/workflows/ios.yml) verwendet einen [macOS-Standardrunner](https://docs.github.com/en/actions/reference/runners/github-hosted-runners) und auf vollständige Commit-IDs festgelegte GitHub-Aktionen. Der Quellzugriff ist auf Lesen begrenzt. Es gibt keine automatische Veröffentlichung oder Anmeldung bei einem weiteren Dienst. Die Aufbewahrung der Build-Dateien ist auf sieben Tage eingestellt. Das Zeitlimit von 30 Minuten ist keine Kostenobergrenze.

1. Das Release-Ziel für den ARM64-Simulator bauen und das ZIP mit Handwriting.app, Plattform, beiden Gerätefamilien und Ressourcen prüfen. Quellen, Testbundles, PDFs und Signierdateien im App-Paket führen zu einem Fehler.
2. Falls gewählt, zusätzlich einen unsignierten Gerätebuild und je 30 Tests auf iPhone und iPad ausführen. Die Geräte werden anhand der vorhandenen kompatiblen Simulatoren ausgewählt.
3. Die beiden Ergebnisbündel auswerten. Nur die Bilder, der PDF-Vergleich, die Testzahlen und eine offline lesbare Galerie werden als Testbericht bereitgestellt. Ausgefallene Tests, fehlende Geräte oder unvollständige Anhänge melden einen Fehler. Die Galerie zeigt Testaufnahmen. Ein interaktiver Browser-Simulator ist ein separater Dienst.

## Lokale Abnahme

Das ZIP wurde in ein leeres temporäres Verzeichnis entpackt und alle 60 Dateien wurden byteweise verglichen. actionlint 1.7.12 akzeptiert den Workflow. Zehn lokale Tests bestanden auch aus dem entpackten Paket. Sie decken den manuellen Start, die Auswahl verfügbarer Simulatoren, die Paketprüfung, die Ausgabe der HTML-Galerie, unvollständige und fehlerhafte Ergebnisse und die beiden Shell-Einstiege ab. Die Prüfung verwendet synthetische Ergebnisse und Ersatzbefehle für die Apple-Werkzeuge. Ein Fehler im iPhone-Lauf lässt den iPad-Versuch weiterlaufen und bleibt als Fehler erhalten.

Ein vollständiger Apple-Build, die 30 XCTest-Fälle je Simulator sowie ein echtes Gerät bleiben unter V06-063 offen. Bis zu einer ausdrücklichen Änderung des Auftrags nur lokal arbeiten.
