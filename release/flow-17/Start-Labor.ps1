[CmdletBinding()]
param([ValidateSet("Demo","Manuell","Pruefen","Starttest")][string]$Modus="Demo",
      [string]$Labor="C:\hw-auth02", [switch]$MitPdfTests)
$ErrorActionPreference="Stop"
if ($MitPdfTests -and $Modus -ne "Starttest") {throw "PDF-Tests nur im isolierten Starttest ausfuehren."}
$root=(Resolve-Path -LiteralPath "$PSScriptRoot\..\..").Path
Set-Location -LiteralPath $root
$env:AUTH02_HOME=(Resolve-Path -LiteralPath $Labor).Path
$env:HW_AUTH02_LAB=Join-Path $env:AUTH02_HOME "lab"
$env:ANDROID_AVD_HOME=Join-Path $env:AUTH02_HOME "avd"
$env:ANDROID_SERIAL="emulator-5592"
$sdk=Join-Path $env:LOCALAPPDATA "Android\Sdk"
$adb=Join-Path $sdk "platform-tools\adb.exe"
$emulator=Join-Path $sdk "emulator\emulator.exe"
$checks=Get-Content -LiteralPath "$PSScriptRoot\SHA256SUMS.txt"
foreach ($item in @("HANDWRITING-17.apk","Test-17.apk")) {
    $sha=(Get-FileHash -LiteralPath (Join-Path $PSScriptRoot $item) -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($checks -notcontains "$sha  $item") { throw "Paket stimmt nicht mit der Pruefsumme ueberein." }
}
if (-not $env:HW_DENO) {
    $env:HW_DENO=(Get-Command deno.exe -ErrorAction SilentlyContinue).Source
    if (-not $env:HW_DENO) {
        $env:HW_DENO=(Get-ChildItem "$env:LOCALAPPDATA\npm-cache\_npx" -Recurse -Filter deno.exe |
            Where-Object { $_.FullName -match '\\node_modules\\(deno|@deno\\[^\\]+)\\deno.exe$' } |
            Select-Object -First 1).FullName
    }
}
foreach ($file in @($env:HW_DENO,$adb,$emulator,"$env:AUTH02_HOME\mobile\temporary.key",
    "$env:AUTH02_HOME\mobile\res\raw\loopback.pem","$root\supabase\tests\flow17_device.py")) {
    if (-not $file -or -not (Test-Path -LiteralPath $file -PathType Leaf)) { throw "Lokales Labor unvollstaendig." }
}
& python -B -c "import os,ssl,sys,time; sys.path.insert(0,os.path.join(os.environ['HW_AUTH02_LAB'],'libs')); import jwt; assert ssl.cert_time_to_seconds(ssl._ssl._test_decode_cert(sys.argv[1])['notAfter'])>time.time()" "$env:AUTH02_HOME\mobile\res\raw\loopback.pem"
if ($LASTEXITCODE -ne 0) { throw "Python, PyJWT oder das lokale Zertifikat pruefen." }
& docker version --format '{{.Server.Version}}' | Out-Null
if ($LASTEXITCODE -ne 0) {throw "Docker Desktop starten."}
if ($Modus -eq "Pruefen") { Write-Output "APK-Pruefsummen und lokale Werkzeuge geprueft."; return }
if ((& $adb devices) -match '^emulator-5592\s') {throw "Port 5592 schon belegt. Kein Zugriff auf laufende Installationen."}
$options="-avd Auth02 -port 5592 -read-only -no-snapshot -no-boot-anim -no-audio -gpu software -no-metrics"
if ($Modus -eq "Starttest") {
    $avd=Start-Process -FilePath $emulator -WindowStyle Hidden -ArgumentList "$options -no-window" -PassThru
} else {
    # The user selected an interactive walkthrough and needs the emulator window.
    $avd=Start-Process -FilePath $emulator -WindowStyle Normal -ArgumentList $options -PassThru
}
function Invoke-LaborAdb {
    $reply=& $adb -s emulator-5592 @args
    if ($LASTEXITCODE -ne 0) { throw "ADB-Verbindung fehlgeschlagen." }
    return $reply
}
$ours=$false
try {
    for ($n=0; $n -lt 150; $n++) {
        if ((& $adb devices) -match '^emulator-5592\s+device') {
            if ((Invoke-LaborAdb emu avd name | Select-Object -First 1).Trim() -ne "Auth02") { throw "Unbekanntes Testgeraet." }
            $matching=Get-CimInstance Win32_Process -Filter "Name='emulator.exe'" | Where-Object {
                $_.ProcessId -eq $avd.Id -and $_.CommandLine -match '-read-only' -and $_.CommandLine -match '-no-snapshot'
            }
            if (-not $matching) { throw "Schreibschutz nicht nachweisbar." }
            $ours=$true
            if ((Invoke-LaborAdb shell getprop sys.boot_completed) -eq "1") {break}
        }
        Start-Sleep -Seconds 1
    }
    if (-not $ours -or $n -eq 150) {throw "Auth02 startet nicht."}
    Invoke-LaborAdb shell cmd connectivity airplane-mode enable | Out-Null
    Start-Sleep -Seconds 3
    $modes=switch ($Modus) {
        "Starttest" {"--manual"; "--demo"}
        "Demo" {"--demo"}
        "Manuell" {"--manual"}
    }
    foreach ($mode in $modes) {
        $parameters=@($mode)
        if ($Modus -eq "Starttest") { $parameters+="--check-start" }
        & python -B "$root\supabase\tests\flow17_device.py" @parameters
        if ($LASTEXITCODE -ne 0) { throw "Labor beendet. Pruefprotokoll kontrollieren." }
    }
    if ($MitPdfTests) {
        & python -B "$root\PROJECT_MANAGEMENT\verification\accounts\flow17_measure.py"
        if ($LASTEXITCODE -ne 0) { throw "PDF-Messung nicht bestanden." }
    }
} finally {
    if ($ours -and -not $avd.HasExited -and ((& $adb -s emulator-5592 emu avd name | Select-Object -First 1) -eq "Auth02")) {
        & $adb -s emulator-5592 emu kill | Out-Null
    }
}
