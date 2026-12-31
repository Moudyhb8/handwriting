# Prüfungen des Kontenstands

Alle Android-Kommandos sind auf Auth02, Seriennummer emulator-5592, Flugmodus, Nutzer 0 und die eigene Testkennung beschränkt. Nur synthetische Daten verwenden. Das Kommando empty, die Meldungsprüfung, der Netztest und die Bedienflächenprüfung leeren ausschließlich diese Testinstallation. Der Netztest benötigt die unveränderte TLS-Weiterleitung am Anfang und stellt sie in einem finally-Block wieder her. Die Messung stellt die unveränderte Dichte wieder her.

[Ergebnisse](../../reports/V07_KONTEN.md) · [Manueller Start](../../../release/accounts-10/INSTALLATION.md) · [Gerätelauf](../../test-results/accounts/device.txt)

Die Laborumgebung auf diesem Rechner enthält das TLS-Paar und die vorbereiteten Container. Für die automatisierten Abläufe die normale Brücke im bestehenden Labor durch den Testmodus ersetzen. Er liest ausschließlich das lokale Postfach. Der manuelle Start allein aktiviert die Testroute nicht.

~~~powershell
Set-Location C:\handwriting
$env:AUTH02_HOME='C:\hw-auth02'
$env:HW_AUTH02_LAB=Join-Path $env:AUTH02_HOME 'lab'
$env:ANDROID_AVD_HOME=Join-Path $env:AUTH02_HOME 'avd'
$env:ANDROID_SERIAL='emulator-5592'
$toolsDir=Join-Path $PWD 'PROJECT_MANAGEMENT\AUTH_NIGHT_SHIFT\scripts'
$dev=Join-Path $PWD 'PROJECT_MANAGEMENT\verification\accounts'
python -B "$toolsDir\bridge.py" stop
Start-Process -FilePath python -ArgumentList "-B ""$toolsDir\bridge.py"" test" -WindowStyle Hidden
~~~

Die Prüf-APK separat im Hauptprojekt bauen. Die öffentliche Laboradresse und die Attrappe der lokalen Clientkennung sind ausschließlich für diese Variante vorgesehen.

~~~powershell
Set-Location C:\handwriting\android
.\gradlew.bat --offline --no-daemon --max-workers=2 -PHW_LUNA=true -PHW_AUTH=true -I ../PROJECT_MANAGEMENT/verification/accounts/accounts.gradle -PSUPABASE_URL=https://localhost:56343 -PSUPABASE_ANON_KEY=sb_publishable_loopback :app:assembleDebug :app:assembleDebugAndroidTest
Set-Location C:\handwriting
python -B "$dev\device.py" install empty de AuthTest PrivacyStorageTest PreviewAccountsTest PreviewIsolationTest
python -B "$dev\device.py" NoteSuggestionsTest NotesTest IndependentNotesTest#unsampledBinsDifferFromRealWhiteSpace IndependentNotesTest#joinedMiddleKeepsTrueOffsets OfflineFlowTest#lateStorageFailure OfflineFlowTest#rejectedImports OfflineFlowTest#typed PreviewJourneyTest#suggestedLetterNeedsConfirmation
python -B "$dev\device.py" ContinuationWorksheetTest#renderExtendedSubjects
python -B "$dev\collect_subjects.py"
~~~

Vor dem nächsten empty alle benötigten Test-PDFs aus dem Cache der Testinstallation sichern. Die bestätigten Exemplare liegen unter [Vergleiche](../../comparisons/accounts/). Für die eigentlichen Kontowege muss das Gerät über die lokale TLS-Verbindung verfügen.

~~~powershell
foreach ($lang in 'de','en') {
    python -B "$dev\device.py" empty $lang PreviewJourneyTest#registration PreviewJourneyTest#settings PreviewJourneyTest#resetAndDelete PreviewJourneyTest#missingConfirmationAndSessionSettings offline PreviewJourneyTest#offline connect capture
    if ($LASTEXITCODE -ne 0) { throw 'Check the failed case. Restore the TLS reverse mapping if offline.' }
    python -B "$dev\device.py" empty $lang PreviewJourneyTest#guest capture
}
python -B "$dev\device.py" empty de PreviewRestartTest#begin PreviewRestartTest#resend PreviewRestartTest#coldConfirmation PreviewRestartTest#coldRecovery PreviewRestartTest#finish
python -B "$dev\reports.py" de en
python -B "$dev\stall.py"
python -B "$dev\touch.py"
python -B "$dev\welcome.py"
python -B "$dev\gallery.py"
python -B "$dev\verify_preview.py"
python -B "$dev\device_privacy.py"
python -B "$dev\corpus.py"
~~~

Der Paketprüfer bezieht sich auf die übergebene APK. Ein späterer Neubau kann eine andere Prüfsumme haben. Die Messungen in notes.py verwenden nur die lokal vorhandenen und per Hash geprüften Bilder. Bestehende Referenzmessungen werden nicht überschrieben. Nach dem Laborlauf die Dienste mit Labor.ps1 stop beenden.

### Zusätzliche Prüfungen

Vor dem Leeren einer Geräteinstallation sammelt collect_subjects.py die zwei synthetischen Testblätter einschließlich der handschriftlichen Ausgabe. Für die Bedienflächen der PDF-Ansicht im leeren Labor zunächst PreviewUpdateTest#before ausführen. Die nächste APK über die bisherige installieren. editor.py öffnet die beiden Testentwürfe mit 420 dpi, prüft die unterste Pixelreihe der Stilaktionen und stellt die originale Gerätedichte wieder her. Anschließend PreviewJourneyTest#removeReportFixture ausführen.

Mit der laufenden Laborumgebung prüft mailpit_verify.py aus AUTH_NIGHT_SHIFT/scripts zunächst die sechs normalen Mailvarianten. Erst nach lab_faults.py stehen die separat aktivierten Benachrichtigungen für mailpit_verify.py --all zur Verfügung. Beim Ausschalten leert sich der flüchtige Posteingang.
