# Test only on a fresh, read-only Auth02 copy. No USB target or account access.
[CmdletBinding()]
param([string]$Lab = "C:\hw-auth02")
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot\..\..\..").Path
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$adb = "$sdk\platform-tools\adb.exe"
$env:ANDROID_AVD_HOME = (Resolve-Path "$Lab\avd").Path
$target = "emulator-5594"
$primary = "com.handscript.app.ui11"
$duplicate = "com.handscript.app.debug"
$build = "$root\android\app\build\phone17"
$old = (Resolve-Path "$root\release\writing-13\HANDWRITING-13.apk").Path
$debugApk = (Resolve-Path "$root\release\phone-17\previous\HANDWRITING-Debug-5.apk").Path
$update = (Resolve-Path "$build\outputs\apk\release\app-release.apk").Path
if ((& $adb devices) -match "^$target\s") { throw "Port 5594 already in use" }
function Invoke-IsolatedAdb {
    $result = & $adb -s $target @args
    if ($LASTEXITCODE) { throw "Emulator command failed ($($args[0]))" }
    return $result
}
function Get-TestInstallIdentity {
    $info = Invoke-IsolatedAdb shell dumpsys package $primary
    return ($info | Where-Object { $_ -match '^\s*(firstInstallTime|ceDataInode|userId|appId)=' }) -join '|'
}
function Test-PhoneLauncher {
    $entries = @(Invoke-IsolatedAdb shell cmd package query-activities --components --user 0 -a android.intent.action.MAIN -c android.intent.category.LAUNCHER |
        Where-Object { $_ -match '^com\.handscript\.app[^/]*/' })
    if ($entries.Count -ne 1 -or $entries[0] -ne "$primary/com.handscript.app.MainActivity") {
        throw "Unexpected launcher count or component"
    }
}
$owned = $false
$avd = Start-Process -FilePath "$sdk\emulator\emulator.exe" -WindowStyle Hidden -PassThru -ArgumentList "-avd Auth02 -port 5594 -read-only -no-snapshot -no-boot-anim -no-audio -gpu software -no-metrics -no-window"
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
    if ((Invoke-IsolatedAdb shell pm list packages -u) -match '^package:com\.handscript\.app(\.ui11|\.debug)?$') {
        throw "Test requires empty app data"
    }
    "Auth02 API $(Invoke-IsolatedAdb shell getprop ro.build.version.sdk), read-only and offline"
    Invoke-IsolatedAdb install --no-streaming $old | Out-Null
    Invoke-IsolatedAdb install --no-streaming $debugApk | Out-Null
    Invoke-IsolatedAdb shell run-as $duplicate mkdir -p files | Out-Null
    Invoke-IsolatedAdb shell run-as $duplicate touch files/hw17proof | Out-Null
    $identity = Get-TestInstallIdentity
    if ($identity -notmatch 'firstInstallTime=') { throw "Missing install record" }
    Invoke-IsolatedAdb shell am start -W -n "$primary/com.handscript.app.MainActivity" | Out-Null
    Start-Sleep -Seconds 3
    Invoke-IsolatedAdb install -r --no-streaming $update | Out-Null
    if ($identity -ne (Get-TestInstallIdentity) -or !( (Invoke-IsolatedAdb shell dumpsys package $primary) -match 'versionCode=17 ' )) { throw "Update failed" }
    "13 to 17 in place, install identity preserved"
    $start = Invoke-IsolatedAdb shell am start -W -n "$primary/com.handscript.app.MainActivity"
    if (!($start -match 'Status: ok')) { throw "Startup failed" }
    for ($i=0; $i -lt 4; $i++) {
        Start-Sleep -Seconds 2
        $result = & $adb -s $target shell uiautomator dump /data/local/tmp/phone17.xml
        if ($result -match 'dumped to:') {
            $ui = (Invoke-IsolatedAdb shell cat /data/local/tmp/phone17.xml) -join ''
            if ($ui -match 'need an internet connection|brauchst eine Internetverbindung') { break }
        }
    }
    if ($i -eq 4) {
        Invoke-IsolatedAdb shell dumpsys window | Select-String 'mCurrentFocus=|mFocusedApp=' | Select-Object -First 2
        Invoke-IsolatedAdb logcat -b crash -d -t 25 | Select-String 'FATAL|Caused by:|AndroidRuntime: [a-z]+\.|Process:' | Select-Object -First 7
        if ($ui) {
            [regex]::Matches($ui,'text="[^"]+"') | Select-Object -ExpandProperty Value -First 4
        } else { "No emulator UI dump" }
        throw "Offline gate not found"
    }
    "17 starts and requires connectivity"
    foreach ($path in @("confirm","reset")) {
        $handlers = Invoke-IsolatedAdb shell cmd package query-activities --components --user 0 -a android.intent.action.VIEW -d "com.handscript.app.auth://callback/$path"
        if ($handlers -notcontains "$primary/com.handscript.app.MainActivity") { throw "Missing callback handler" }
    }
    "Release callbacks resolve"
    Invoke-IsolatedAdb shell pm uninstall -k --user 0 $duplicate | Out-Null
    if ((Invoke-IsolatedAdb shell pm list packages --user 0) -contains "package:$duplicate") { throw "Duplicate still installed" }
    Test-PhoneLauncher
    "One app and one launcher"
    Invoke-IsolatedAdb install -r --no-streaming $debugApk | Out-Null
    Invoke-IsolatedAdb shell run-as $duplicate test -f files/hw17proof | Out-Null
    "Private marker survived removal and reinstallation"
} finally {
    if ($owned -and !$avd.HasExited -and (Invoke-IsolatedAdb emu avd name | Select-Object -First 1) -eq "Auth02") {
        Invoke-IsolatedAdb emu kill | Out-Null
    }
}
