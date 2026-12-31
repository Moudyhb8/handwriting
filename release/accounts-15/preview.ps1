# Windows helper for the dedicated Auth02 lab. Never operates on a physical device.
[CmdletBinding()]
param([ValidateSet("start","stop","check","connect")][string]$Action="check",
      [string]$LabHome="C:\hw-auth02")
$ErrorActionPreference="Stop"
$env:AUTH02_HOME=(Resolve-Path -LiteralPath $LabHome).Path
$env:HW_AUTH02_LAB=Join-Path $env:AUTH02_HOME "lab"
$env:ANDROID_AVD_HOME=Join-Path $env:AUTH02_HOME "avd"
$sdk=Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$adb=Join-Path $sdk 'platform-tools\adb.exe'
$root=(Resolve-Path -LiteralPath "$PSScriptRoot\..\..").Path
$toolsDir=Join-Path $root 'PROJECT_MANAGEMENT\AUTH_NIGHT_SHIFT\scripts'
$apk=Join-Path $root 'release\accounts-15\HANDWRITING-Konten-15.apk'
$serial='emulator-5592'
function Invoke-Auth02Python {
    & python -B @args
    if($LASTEXITCODE -ne 0){throw 'Auth02 command failed'}
}
function Test-Auth02Socket([int]$Port) {
    $tcp=[System.Net.Sockets.TcpClient]::new()
    try { $tcp.Connect("127.0.0.1",$Port); return $true }
    catch { return $false }
    finally { $tcp.Dispose() }
}
function Test-Auth02Device {
    $list=& $adb devices
    if(-not ($list -match "^$serial\s+device")){return $false}
    $name=& $adb -s $serial emu avd name
    if($name[0].Trim() -ne 'Auth02'){throw 'Port 5592 is occupied by a different AVD'}
    return $true
}
function Connect-Auth02Device {
    if(-not (Test-Auth02Device)){throw 'Launch the Auth02 AVD on port 5592 first'}
    $temporary = Get-CimInstance Win32_Process -Filter "Name='emulator.exe'" | Where-Object {
        $_.CommandLine -match '(?:^|\s)-read-only(?:\s|$)' -and
        $_.CommandLine -match '(?:^|\s)-avd\s+"?Auth02"?(?:\s|$)' -and
        $_.CommandLine -match '(?:^|\s)-port\s+5592(?:\s|$)'
    }
    if(-not $temporary) { throw 'Launch Auth02 with -read-only -no-snapshot on port 5592 to protect its existing data.' }
    if ((& $adb -s $serial shell settings get global airplane_mode_on).Trim() -ne '1' -or
        (& $adb -s $serial shell ip route)) { throw 'Auth02 must be offline before connecting the mailbox' }
    foreach($port in 56343,56321,56324) {
        & $adb -s $serial reverse "tcp:$port" "tcp:$port" | Out-Null
        if($LASTEXITCODE -ne 0){throw 'adb reverse failed'}
    }
    $expected=(Get-Content -LiteralPath (Join-Path (Split-Path $apk) 'SHA256SUMS.txt') |
        Where-Object {$_ -match '  HANDWRITING-Konten-15\.apk$'} | Select-Object -First 1)
    if(-not $expected -or (Get-FileHash -LiteralPath $apk).Hash -ne $expected.Split(' ')[0]){throw 'APK digest mismatch'}
    & $adb -s $serial install -r -t $apk
    if($LASTEXITCODE -ne 0){throw 'APK install failed'}
    & $adb -s $serial shell am start -n 'com.handscript.app.authpreview/com.handscript.app.MainActivity' | Out-Null
}
if ($Action -eq 'stop') {
    if(Test-Auth02Device) {
        $mappings = & $adb -s $serial reverse --list
        foreach($port in 56343,56321,56324) {
            if ($mappings -match "tcp:$port tcp:$port") { & $adb -s $serial reverse --remove "tcp:$port" }
        }
    }
    if(Test-Auth02Socket 56343){ Invoke-Auth02Python "$toolsDir\bridge.py" stop }
    $worker=Get-CimInstance Win32_Process -Filter "Name='deno.exe'" |
        Where-Object {$_.CommandLine -match [regex]::Escape("$root\supabase\tests\lab_edge.ts") -and $_.CommandLine -match '127\.0\.0\.1:56331'}
    foreach($instance in $worker){ Stop-Process -Id $instance.ProcessId }
    Invoke-Auth02Python "$toolsDir\lab.py" stop
    return
}
if ($Action -eq 'start') {
    if(-not (Test-Path -LiteralPath "$env:AUTH02_HOME\mobile\temporary.key")) { throw 'Rebuild the preview and the local certificate pair first.' }
    if(-not $env:HW_DENO){
        $env:HW_DENO=(Get-Command deno.exe -ErrorAction SilentlyContinue).Source
        if(-not $env:HW_DENO) {
            $env:HW_DENO=(Get-ChildItem "$env:LOCALAPPDATA\npm-cache\_npx" -Recurse -Filter deno.exe -ErrorAction SilentlyContinue |
                Where-Object {$_.FullName -like '*\node_modules\deno\deno.exe'} | Select-Object -First 1).FullName
        }
    }
    if(-not $env:HW_DENO) { throw 'Set HW_DENO to a trusted local deno.exe' }
    Invoke-Auth02Python "$toolsDir\lab.py" resume
    if(-not (Test-Auth02Socket 56331)){
        Start-Process -FilePath python -WindowStyle Hidden -ArgumentList "-B ""$toolsDir\lab.py"" edge"
    }
    if(-not (Test-Auth02Socket 56343)){
        Start-Process -FilePath python -WindowStyle Hidden -ArgumentList "-B ""$toolsDir\bridge.py"" serve"
    }
    for($i=0;$i -lt 30;$i++) {
        if((Test-Auth02Socket 56343) -and (Test-Auth02Socket 56331)){break}
        Start-Sleep -Seconds 1
    }
}
if($Action -eq "connect"){ if(-not (Test-Auth02Socket 56343)){throw 'Start Auth02 services first'}; Connect-Auth02Device; return }
Invoke-Auth02Python "$toolsDir\lab.py" check
if(-not ((Test-Auth02Socket 56343) -and (Test-Auth02Socket 56331))){throw 'TLS or Deno unavailable'}

Write-Output 'Auth02 services are listening on localhost. Use connect after starting Auth02 on port 5592.'


