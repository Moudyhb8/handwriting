$ErrorActionPreference = "Stop"
$jdk = Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory | Where-Object { $_.Name -like "jdk-21*" } | Select-Object -First 1
if (-not $jdk) { throw "Temurin JDK 21 not found" }
$env:JAVA_HOME = $jdk.FullName
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
Set-Location "$PSScriptRoot\..\android"
.\gradlew.bat assembleDebug testDebugUnitTest --stacktrace
