# Stand 17 lokal nachprüfen

Die Befehle gelten für PowerShell in C:\handwriting mit dem eingerichteten isolierten Auth02-Labor. Den Testlauf einzeln ausführen. Docker Desktop muss laufen. Alle Containerabbilder, der Android-SDK und die Paket-Caches sind lokal vorhanden. Keinen Produktivschlüssel eintragen. Das Labor erzeugt seine Testidentitäten selbst. Bei einem Fehler den betroffenen Lauf abbrechen. Die lokalen Rohprotokolle nicht weitergeben.

## Labor und Android

~~~powershell
.\release\flow-17\Start-Labor.ps1 -Modus Pruefen
$env:AUTH02_HOME='C:\hw-auth02'
$env:HW_AUTH02_LAB='C:\hw-auth02\lab'
$env:ANDROID_AVD_HOME='C:\hw-auth02\avd'
$env:ANDROID_SERIAL='emulator-5592'
$sdk="$env:LOCALAPPDATA\Android\Sdk"
$localPublicPlaceholder=(Select-String -Path PROJECT_MANAGEMENT/verification/accounts/accounts.gradle -Pattern 'SUPABASE_ANON_KEY"\) == "([a-z_]+)"').Matches.Groups[1].Value
if (-not $localPublicPlaceholder) { throw 'Laborplatzhalter fehlt' }
Push-Location android
try {
    .\gradlew.bat --offline --max-workers=2 --console=plain :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintRelease :app:assembleRelease :app:bundleRelease
    if ($LASTEXITCODE) {throw 'Build oder Tests fehlgeschlagen'}
    .\gradlew.bat --offline --max-workers=2 --console=plain -PHW_LUNA=true -PHW_AUTH=true -I ../PROJECT_MANAGEMENT/verification/accounts/accounts.gradle -PSUPABASE_URL=https://localhost:56343 "-PSUPABASE_ANON_KEY=$localPublicPlaceholder" :app:assembleDebug :app:assembleDebugAndroidTest
    if ($LASTEXITCODE) {throw 'Laborbuild fehlgeschlagen'}
} finally { Pop-Location }
~~~

Der Debug-Build liegt getrennt unter android/app/build/accounts. Der Parameter aus [accounts.gradle](accounts.gradle) ist nur ein öffentlicher Testplatzhalter. Nur die beiden isolierten Paketnamen mit dem Suffix .authpreview und .authpreview.test im Testemulator installieren. Die beiliegenden Pakete im Release-Ordner sind eingefroren. Ein Neubau verändert sie nicht.

Der Fehler beim ersten Vorlagenimport ließ sich ohne Netzaufruf auf die gemeinsame Zeichencodierung eingrenzen. Der Zusatztest benötigt nach dem Laborbuild den laufenden schreibgeschützten Auth02-Emulator im Flugmodus. Der Helfer prüft den Paketnamen und die Prüfsumme nach der Installation.

~~~powershell
python -B PROJECT_MANAGEMENT/verification/accounts/device.py install PreviewJourneyTest#templateEncoding
~~~

## Server, Apple-Kern und Werkzeuge

In einer frischen Shell zunächst die obigen Laborvariablen setzen. Für die ersten beiden Aufrufe HW_DENO ungesetzt lassen. Dort ist das Löschen über den Testadministrator nur Teil der Aufräumphase. Der Speichertest prüft die tatsächliche Funktion mit erneuter Anmeldung und lokaler Storage-API.

~~~powershell
python -B supabase/tests/flow17.py
python -B supabase/tests/flow17.py --swift
$env:HW_DENO=(Get-ChildItem "$env:LOCALAPPDATA/npm-cache/_npx" -Recurse -Filter deno.exe | Select-Object -First 1).FullName
$env:NO_COLOR="1"
& $env:HW_DENO check --cached-only --no-lock supabase/functions/account-file/index.ts supabase/tests/lab_edge.ts
& $env:HW_DENO test --cached-only --no-lock --no-prompt (Get-ChildItem supabase/tests/*.test.ts | ForEach-Object FullName)
python -B supabase/tests/flow_storage.py --swift
docker run --pull never --rm --network none --mount "type=bind,source=C:\handwriting\ios,target=/ios,readonly" -w /ios swift:6.0.3-noble bash Scripts/test-core.sh
python -B supabase/templates/render.py --check
python -B ios/Scripts/test_ci.py
python -B PROJECT_MANAGEMENT/test_sync.py
python -B PROJECT_MANAGEMENT/release/pilot/test_evaluate.py
~~~

Die [Anleitung für macOS](../../../release/flow-17/ANLEITUNG.md) beschreibt den noch offenen Xcode-Lauf. Der Apple-Kerntest verwendet Linux.

## Instrumentierung

Voraussetzung ist genau der schreibgeschützte Auth02-Emulator mit Port 5592, ohne Snapshot und mit Flugmodus. Die beiden automatischen Läufe verwenden die zuvor erstellten Debug-APKs. Die Startprüfungen verwenden die ausgelieferten Test-APKs. Zwischen den Läufen wird der temporäre Server jeweils vollständig abgebaut. Die Instrumentierung leert ausschließlich die Labordaten der isolierten Vorschau-App. Kein persönliches Gerät anschließen oder umadressieren.

~~~powershell
python -B supabase/tests/flow17_device.py --dialog --swift --files --pdf --full --conflict --template --tablet
python -B supabase/tests/flow17_device.py --dialog --swift --files --pdf --full --conflict --template
python -B supabase/tests/flow17_device.py --demo --check-start
python -B supabase/tests/flow17_device.py --manual --check-start
python -B PROJECT_MANAGEMENT/verification/accounts/compare_flow.py
python -B PROJECT_MANAGEMENT/verification/accounts/flow17_pages.py
python -B PROJECT_MANAGEMENT/verification/accounts/flow17_inventory.py
~~~

Die Vorlagenprüfung verwendet die synthetischen Testformen aus writeDemoSheet. Der Zusatz --template ersetzt den vorbereiteten Kleinstbestand durch die reguläre Vorlagenprüfung. Der Test mit der einzelnen leeren und anschließend ausgefüllten Vorlage kann mit python -B supabase/tests/flow17_device.py --dialog --template auch ohne Swift-Gegenstelle gestartet werden. Er setzt dieselben Schutzmaßnahmen voraus.

Für einen unbeaufsichtigten Starttest des gesamten PowerShell-Helfers bei freiem Platz und ohne bereits laufenden Emulator den Aufruf `.\release\flow-17\Start-Labor.ps1 -Modus Starttest` verwenden. Der Modus prüft beide Einstiege ohne sichtbares Fenster. Der zweite Server startet erst nach dem Abbau des ersten.

Für die zusätzliche Messung mit den vorhandenen fünf- und 24-seitigen PDF-Testfällen in einer separaten Sitzung `.\release\flow-17\Start-Labor.ps1 -Modus Starttest -MitPdfTests` verwenden. Der Prozessspeicher wird in Stichproben gemessen. Die 24-Seiten-Messung betrifft die erste in einen Bildpuffer gerenderte Seite. Die Darstellung auf einem physischen Bildschirm ist separat zu messen.

Für die interaktive Demo bei freiem Emulatorplatz die [Startanleitung](../../../release/flow-17/ANLEITUNG.md) verwenden. Der Helfer setzt die Umgebung und startet den Emulator selbst. Die beiden Modi Demo und Manuell beenden sich erst nach der Eingabetaste. Beim Beenden werden das temporäre Backend und der eigene Testemulator geschlossen.

## Lokale Ergebnisansicht

Die [Galerie](../../test-results/Flow17/index.html) öffnet direkt im Browser. Sie enthält nur Verweise auf die Dateien dieses Projekts. Für die automatisierte Prüfung sind das vorhandene Python-Modul Playwright und Edge beziehungsweise ein vorhandener Chromium-Browser nötig. Der Test läuft ohne Netzwerk in einem isolierten Browserkontext.

~~~powershell
python -B PROJECT_MANAGEMENT/verification/accounts/flow17_pages.py
python -B PROJECT_MANAGEMENT/verification/accounts/flow17_gallery.py
~~~

## APK-Signaturen

Die beiden folgenden Prüfungen öffnen die APKs ausschließlich lesend. Bei den Paketkennungen muss die Vorschau-App mit .authpreview und ihr zugehöriger Test mit .authpreview.test enden.

~~~powershell
foreach ($apk in @("HANDWRITING-17.apk","Test-17.apk")) {
    & "$sdk/build-tools/36.0.0/apksigner.bat" verify "release/flow-17/$apk"
    if ($LASTEXITCODE) { throw 'Signatur nicht bestätigt' }
    & "$sdk/build-tools/36.0.0/aapt.exe" dump badging "release/flow-17/$apk" 2>$null | Select-Object -First 1
}
~~~

## Nachweise

[Vergleich der PDF-Dateien](compare_flow.py) benötigt PyMuPDF und erzeugt die zwei Bildausschnitte. Der [Paketprüfer](flow17_evidence.py) ist an die ursprünglichen, lokalen UTF-16-Rohprotokolle aus PowerShell und die darin nachgewiesenen APK-Prüfsummen gebunden. Er prüft die Originalserie, erstellt gefilterte Ergebnisdateien und baut das Apple-Archiv samt Prüfsummen neu. Nur für diese Serie wurde folgender Befehl ausgeführt.

~~~powershell
python -B PROJECT_MANAGEMENT/verification/accounts/flow17_evidence.py
~~~

Die [gefilterten Ergebnisse](../../test-results/Flow17/) sind über die [Abnahme](../../reports/PRODUCT_FLOW_ABNAHME.md) einzeln erreichbar. Projektansichten nach Änderungen an tasks.json oder PROJECT_STATE.json mit dem folgenden Befehl aktualisieren.

~~~powershell
python -B PROJECT_MANAGEMENT/sync.py
git -c core.safecrlf=false diff --check
~~~
