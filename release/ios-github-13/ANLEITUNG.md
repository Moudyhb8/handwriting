# Handwriting auf GitHub für iPhone und iPad bauen

**Dieses Paket ist eine lokale Vorbereitung.** Es enthält das Xcode-Projekt, die Tests und einen manuell startbaren Workflow. Es wurde kein GitHub-Lauf ausgeführt. Die Apple-App ist noch nicht kompiliert.

## Inhalt unter Windows prüfen

Entpacke `Handwriting-GitHub.zip` vollständig in einen leeren Ordner. Dort liegen `.github/workflows/ios.yml`, `ios/Handwriting.xcodeproj`, die Quellen und die Anleitung. Die PDF-Dateien im Testziel enthalten die vorbereiteten Vergleichsbeispiele. Android-Projekt, persönliche Dokumente und Signierschlüssel gehören nicht zum Paket.

Für die lokale Prüfung mit Python ab Version 3.10 und Git für Windows im entpackten Ordner in PowerShell ausführen.

```powershell
python -B ios/Scripts/test_ci.py
```

Der Test verwendet synthetische Eingaben. Er prüft unter anderem die Simulatorauswahl, die Paketstruktur und die Windows-Galerie. Auf dem Mac kann das Projekt auch ohne GitHub direkt in Xcode geöffnet werden. Die Anleitung dazu liegt im entpackten Ordner unter ios/README.md.

## Wenn du den Upload später freigibst

1. Verwende ein eigenes **privates** GitHub-Repository. Das bestehende Handwriting-Repository ist öffentlich. Prüfe vorab die [enthaltenen GitHub-Minuten und Kosten für macOS](https://docs.github.com/en/actions/reference/runners/github-hosted-runners).
2. Übernimm den entpackten Inhalt einschließlich des Ordners `.github` in den Standardbranch. Die Workflow-Datei muss direkt unter `.github/workflows/ios.yml` liegen. Das Hochladen des ZIP allein richtet den Workflow nicht ein.
3. Öffne auf GitHub **Actions → Handwriting iOS → Run workflow**. Lass die Tests für den ersten Lauf aktiviert. Für spätere reine Simulator-Builds kannst du das Häkchen entfernen. [GitHub beschreibt den manuellen Start hier](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow).
4. Öffne den abgeschlossenen Lauf und prüfe das Ergebnis. Die [Downloads unter Artifacts](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/download-workflow-artifacts) bleiben bis zu sieben Tage verfügbar. Der Job hat ein Zeitlimit von 30 Minuten. Das Zeitlimit ist keine Kostensperre.

Ein Push allein löst keinen Build aus. Der Workflow benötigt keine Apple-ID, persönlichen Zugriffstoken oder Signierzertifikate. Er verwendet den macOS-Standardrunner mit Apple-Prozessor und liest die iOS-Projektdateien. Er veröffentlicht keine Version im App Store und sendet nichts an Appetize.

## Was ein erfolgreicher Lauf liefert

| Download | Verwendung |
|---|---|
| `Handwriting-Simulator.zip` | ARM64-Release für den iOS-Simulator mit `Handwriting.app` direkt im ZIP. Dieses Paket ist für Simulatoren bestimmt. Ein echtes iPhone erfordert eine separat signierte App. |
| `Handwriting-iOS-Tests` | Bei aktivierten Tests die ZIP-Datei entpacken und `index.html` in Windows öffnen. Dort erscheinen die Aufnahmen und die Vergleichs-PDFs beider Geräte. Die Zahlen stehen auch in `Ergebnisse.json`. |

Der Workflow prüft die Plattform, beide Gerätefamilien und die Dateien der App. Mit der Testoption baut er zusätzlich das iOS-Geräteziel ohne Signierung und führt je 30 Tests auf einem iPhone- und einem iPad-Simulator aus. Ein fehlgeschlagener Test lässt den Lauf fehlschlagen. Falls bereits verwertbare Vergleichsdateien vorliegen, bleiben sie für die Fehlersuche verfügbar. Ein vorhandener App-Download allein belegt noch keinen erfolgreichen Testlauf.

## Die App später interaktiv ausprobieren

Die Galerie zeigt Aufnahmen. GitHub Actions stellt keinen fernsteuerbaren iPhone-Bildschirm bereit. Wenn du später einen externen Dienst verwenden möchtest, akzeptiert [Appetize](https://docs.appetize.io/platform/app-management/uploading-apps/ios) ein fertig gebautes `Handwriting-Simulator.zip`. Das wäre ein separater Upload. Prüfe zuvor Tarif und [Zugriffsrechte für den Freigabelink](https://docs.appetize.io/platform/sharing-apps). Verwende dort nur Testdaten.
