# Only for the intended Google Play upload key. JDK reads passwords interactively.
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$Keystore,
    [Parameter(Mandatory)][string]$AliasName,
    [Parameter(Mandatory)][string]$UploadSha256,
    [Parameter(Mandatory)][string]$Bundletool
)
$ErrorActionPreference = 'Stop'
$source = Join-Path $PSScriptRoot 'HANDWRITING-1.0.0-4-unsigned.aab'
$target = Join-Path $PSScriptRoot 'HANDWRITING-1.0.0-4-signed.aab'
if (Test-Path -LiteralPath $target) { throw 'Signed output already exists. Keep it separate.' }
$expected = ($UploadSha256 -replace '[:\s]','').ToUpperInvariant()
if ($expected -notmatch '^[A-F0-9]{64}$') { throw 'Invalid upload certificate fingerprint' }
$testCert = (Select-String -Path (Join-Path $PSScriptRoot 'reports\test-apk.txt') -Pattern 'certificate SHA-256 digest: ([0-9a-f]{64})').Matches[0].Groups[1].Value
if ($expected -eq $testCert -or $AliasName -eq 'androiddebugkey') { throw 'Test signing keys are not upload keys.' }
if (!(Test-Path -LiteralPath $Keystore -PathType Leaf) -or !(Test-Path -LiteralPath $Bundletool -PathType Leaf)) { throw 'File missing' }
$hash = (Get-FileHash -LiteralPath $source -Algorithm SHA256).Hash
if ($hash -ne '2439d9eef83725b45ec2e8ba9516ea953bff7414880d3275d35e355ad0beaeb9') { throw 'Source bundle differs from the tested build' }
$der = [IO.Path]::GetTempFileName()
try {
    & keytool -exportcert -keystore $Keystore -alias $AliasName -file $der
    if ($LASTEXITCODE -ne 0 -or (Get-FileHash -LiteralPath $der -Algorithm SHA256).Hash -ne $expected) {
        throw 'Upload certificate does not match. Nothing signed.'
    }
} finally { Remove-Item -LiteralPath $der -Force }
& jarsigner -keystore $Keystore -signedjar $target $source $AliasName
if ($LASTEXITCODE -ne 0) { throw 'Signing failed' }
$report = & jarsigner '-J-Duser.language=en' '-J-Duser.country=US' -verify -verbose -certs $target
if ($LASTEXITCODE -ne 0 -or !($report -match 'jar verified\.') -or ($report -match 'unsigned entries|treated as unsigned|has expired|not yet valid')) {
    throw 'Signature verification failed. Do not upload.'
}
$certs = & keytool '-J-Duser.language=en' -printcert -jarfile $target
$fingerprints = @($certs | Select-String 'SHA256:\s*([0-9A-Fa-f:]+)')
if ($LASTEXITCODE -ne 0 -or $fingerprints.Count -lt 1 -or
    ($fingerprints[0].Matches[0].Groups[1].Value -replace ':','') -ne $expected) {
    throw 'Unexpected signer. Do not upload.'
}
& java -jar $Bundletool validate "--bundle=$target"
if ($LASTEXITCODE -ne 0) { throw 'Bundle validation failed. Do not upload.' }
Get-FileHash -LiteralPath $target -Algorithm SHA256
