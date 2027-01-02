# Test only on a fresh, read-only Auth02 copy. No USB target or account access.
[CmdletBinding()]
param([string]$Lab = "C:\hw-auth02", [switch]$Layout, [switch]$WaitBuild, [switch]$Journey)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot\..\..\..").Path
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$adb = "$sdk\platform-tools\adb.exe"
$env:ANDROID_AVD_HOME = (Resolve-Path "$Lab\avd").Path
$target = "emulator-5592"
if ((& $adb devices) -match "^$target\s") { throw "Port 5592 already in use" }
function Invoke-IsolatedAdb {
    $result = & $adb -s $target @args
    if ($LASTEXITCODE) { throw "Emulator command failed ($($args[0]))" }
    return $result
}
$owned = $false
$avd = Start-Process -FilePath "$sdk\emulator\emulator.exe" -WindowStyle Hidden -PassThru -ArgumentList "-avd Auth02 -port 5592 -read-only -no-snapshot -no-boot-anim -no-audio -gpu software -no-metrics -no-window"
try {
    for ($i=0; $i -lt 180; $i++) {
        if ($avd.HasExited) { throw "AVD exited early" }
        if ((& $adb devices) -match "^$target\s+device") {
            $proc = Get-CimInstance Win32_Process -Filter "Name='emulator.exe'" | Where-Object {
                $_.ProcessId -eq $avd.Id -and $_.CommandLine -match '-read-only' -and $_.CommandLine -match '-no-snapshot'
            }
            if (!$proc -or (Invoke-IsolatedAdb emu avd name | Select-Object -First 1) -ne "Auth02") { throw "AVD mismatch" }
            $owned = $true
            if ((Invoke-IsolatedAdb shell getprop sys.boot_completed) -eq "1") { break }
        }
        Start-Sleep -Seconds 1
    }
    if (!$owned -or $i -eq 180) { throw "AVD timeout" }
    Invoke-IsolatedAdb shell cmd connectivity airplane-mode enable | Out-Null
    Invoke-IsolatedAdb shell svc wifi disable | Out-Null
    Invoke-IsolatedAdb shell wm dismiss-keyguard | Out-Null
    if ((Invoke-IsolatedAdb shell settings get global airplane_mode_on) -ne "1") { throw "Airplane mode required" }
    Start-Sleep -Seconds 2
    if ($WaitBuild) {
        $log = "$root\android\app\build\design18-lab.log"
        for ($i=0; $i -lt 100; $i++) {
            if (Select-String -Quiet -Path $log -Pattern 'BUILD FAILED') { throw "Build failed" }
            if (Select-String -Quiet -Path $log -Pattern 'BUILD SUCCESSFUL') { break }
            Start-Sleep -Seconds 2
        }
        if ($i -eq 100) { throw "Build timeout" }
    }
    $options = @()
    if ($Layout) { $options += "--layout" }
    python -B "$PSScriptRoot\design18.py" @options
    if ($LASTEXITCODE) {throw "Design checks failed"}
    if ($Journey) {
        $env:AUTH02_HOME = $Lab
        $env:HW_AUTH02_LAB = "$Lab\lab"
        $env:ANDROID_SERIAL = $target
        Invoke-IsolatedAdb shell wm size reset | Out-Null
        Start-Sleep -Seconds 2
        $log = "$root\android\app\build\design18-journey.log"
        python -B "$root\supabase\tests\flow17_device.py" --design18 *> $log
        if ($LASTEXITCODE) {throw "Local journey failed"}
        "PASS local account journey"
    }
} finally {
    if ($owned -and !$avd.HasExited -and (Invoke-IsolatedAdb emu avd name | Select-Object -First 1) -eq "Auth02") {
        Invoke-IsolatedAdb emu kill | Out-Null
    }
}
