# Übergabe an die Hauptentwicklung

**Die Änderungen sind bereits im Arbeitsverzeichnis `C:\handwriting`.** Kein zusätzlicher Patch nötig. Der Zweig ist `ai_mode`, Ausgangscommit `570713d253f691ec8add3321a80247ca2775c898`. Nichts wurde gestagt, committed oder gepusht. Ein Diff gegen HEAD umfasst auch frühere lokale Arbeit.

## Wie die Übernahme geprüft wurde

1. Die eigene Arbeitskopie `C:\hw-auth02` wurde aus dem vorhandenen lokalen Stand angelegt. Der vorherige Zustand jeder später bearbeiteten Bestandsdatei ist dort unter `before` erhalten. Das Laborverzeichnis enthält auch vertrauliche temporäre Testkonfiguration und gehört nicht ins Repository.
2. Je Android- und Supabase-Pfad wurde der Istwert im Hauptprojekt mit dem Startwert verglichen. Neue Dateien durften keinen anderen vorhandenen Inhalt verdrängen. Nach dem Kopieren wurde der Hash der Zieldatei erneut mit der Arbeitskopie abgeglichen. Der erste Abgleich umfasste 37 Dateien. Der zusätzliche Dateiauswahltest brachte den Bestand auf 38. Kein ungelöster Konflikt.
3. [Die Liste](AGENT_SCOPE.md) und [das Manifest](reports/integration.json) grenzen die Übernahme vom übrigen Arbeitsbaum ab. Für neue Dateien ist `before` leer. Der zweite Bereich ist dieser Berichtsordner, der dritte [release/auth-preview](../../release/auth-preview/INSTALLATION.md). Die APK liegt auf dem Datenträger und wird von den Git-Regeln für Build-Dateien ignoriert.
4. Die integrierte Fassung kann im Projektstamm erneut geprüft werden. Der erste Befehl vergleicht auch die 19 neuen Dateien. Der Git-Befehl betrachtet bereits versionierte Dateien.

~~~powershell
Set-Location C:\handwriting
$d = 'PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT'
python -B "$d/scripts/verify_delivery.py"
python -B "$d/scripts/verify_preview.py"
$files = (Get-Content "$d/reports/integration.json" -Raw -Encoding UTF8 | ConvertFrom-Json).PSObject.Properties.Name
git diff --check -- $files
~~~

Bei späterer Abweichung die gemeldeten Pfade prüfen und aktuelle Änderungen erhalten. Das Manifest beschreibt den Übergabezeitpunkt. Nach Folgearbeiten sind andere Hashes möglich. Die Kopie aus dem Labor darf das Hauptprojekt dann nicht pauschal ersetzen.

## Kopplungen beim nächsten Release

- Die Kontooberfläche, MainActivity, SessionVault und AuthRepository gehören zusammen. Die optionale Google-Variante benötigt die [separate Konfiguration](GOOGLE_LOGIN_SETUP.md). Im normalen Build ist sie ausgeschaltet. Die Tests unter authPreviewTest werden nur durch das eigene Gradle-Startskript geladen.
- Die Änderungen für die [Kontoeinstellungen und den Sitzungsnachweis](DATABASE_SETUP.md) sind neue Migrationen. Ohne die neuen Datenbankfunktionen kann die geänderte Löschfunktion keine sichere Freigabe erteilen. Reihenfolge und Rückfall stehen im [Produktionsplan](PRODUCTION_DEPLOYMENT.md). Der [frühere V07-Stand](../reports/V07_DEPLOYMENT.md) bleibt als zeitlicher Bezug erhalten.
- Der Test mit Code 8 auf 9 verwendete zwei zusammenpassende Laborpakete. Der Produktversionscode 6 und früher bereitgestellte Pakete blieben unverändert. Kein Update über eine vorhandene fremde Vorschau installieren.
- Für die zentrale Pflege die [Zuordnung im Aufgabenboard](AUTH_TASK_BOARD.md) übernehmen. Kein automatischer Wechsel einer Gesamtphase auf VERIFIED. Änderungen an gemeinsam bearbeiteten Fortschrittsdateien wurden vermieden.
