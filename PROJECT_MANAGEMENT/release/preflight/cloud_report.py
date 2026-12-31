"""Audit only the isolated unsigned cloud rehearsal and its universal test APK."""
from pathlib import Path
from zipfile import ZipFile
from collections import Counter
import argparse
import os
import re
import subprocess
from preflight import ROOT, PACKAGE, require, archive, digest

parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--update', action='store_true', help='Verify the local upgrade rehearsal from 6 to 7.')
parser.add_argument('--preview',action='store_true',help='Check the separate local preview code 8')
args=parser.parse_args()
upgrade=args.update
preview=args.preview
require(not (upgrade and preview), 'choose one build')
code=8 if preview else 7 if upgrade else 6
out = ROOT / 'android/app/build' / ('cloud-preview' if preview else 'cloud-update' if upgrade else 'cloud-preflight')
bundle = out / 'outputs/bundle/release/app-release.aab'
apk = out / 'universal-test.apk'
mapping = out / 'outputs/mapping/release/mapping.txt'
sdk = Path(os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
           or Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk") / "build-tools/36.0.0"

def check(*args):
    run = subprocess.run(args, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    require(run.returncode == 0, "external package check failed")
    return run.stdout.decode('utf8', errors='replace').replace('\r\n','\n')

with ZipFile(out/'test-only.apks') as apks:
    require(apks.getinfo('universal.apk').file_size < 128 * 1024**2, 'unexpected APK size')
    apk.write_bytes(apks.read('universal.apk'))

with ZipFile(bundle) as z:
    require(not any(re.fullmatch(r'META-INF/[^/]+\.(?:SF|RSA|DSA|EC)', n, re.I)
                    for n in z.namelist()), 'unexpected bundle signature')
    files = {i.filename.split('/')[-1]: z.read(i) for i in z.infolist()
             if i.filename.startswith('base/dex/') and i.filename.endswith('.dex')}
    require(files and any(b'rxdujzuesgdrbpaaztwu.supabase.co' in data for data in files.values()),
            'wrong or missing cloud origin')
    require(z.read('BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map') == mapping.read_bytes(),
            'mapping from different bundle')
with ZipFile(apk) as z:
    require({n: z.read(n) for n in z.namelist() if n.endswith('.dex')} == files, 'different DEX')
native = archive(bundle, True)
require(native == archive(apk, False), 'different native payload')
def certificate(file):
    results=check('java','-jar',sdk/'lib/apksigner.jar','verify','--print-certs',file)
    fingerprints=re.findall(r"^Signer #\d+ certificate SHA-256 digest: ([0-9a-f]{64})$", results, re.M)
    require(len(fingerprints)==1, 'expected one verified signing certificate')
    return fingerprints[0]
signer=certificate(apk)
if upgrade or preview:
    previous=out.parent/('cloud-update' if preview else 'cloud-preflight')/'universal-test.apk'
    require(digest(previous) in (ROOT/'PROJECT_MANAGEMENT/test-results'/('cloud-update.txt' if preview else 'cloud-local.txt')).read_text('utf8'),
            'previous test APK mismatch')
    require(certificate(previous)==signer,'different test signing certificates')
check(sdk/'zipalign.exe','-c','-P','16','4',apk)
badging = check(sdk/'aapt2.exe','dump','badging',apk)
for expected in [f"package: name='{PACKAGE}' versionCode='{code}' versionName='1.0.0'",
                 "minSdkVersion:'26'", "targetSdkVersion:'36'"]:
    require(expected in badging, 'version or package mismatch')
require('application-debuggable' not in badging, 'debuggable APK')
permissions = sorted(re.findall(r"^uses-permission: name='([^']+)'",badging,re.M))
require(set(permissions) == {'android.permission.INTERNET', 'android.permission.ACCESS_NETWORK_STATE',
                           PACKAGE + '.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'},'unexpected permissions')
removed=(mapping.parent/'usage.txt').read_text('utf8')
kept=mapping.read_text('utf8')
for idx in (1,2):
    target='org.bouncycastle.est.jcajce.JcaJceUtils$'+str(idx)
    require(target in removed.splitlines() and target not in kept,'review EST class retention')
for target in ['com.handscript.app.document.sample.WorksheetImages','com.handscript.app.ai.remote.RemoteAiSolver']:
    require(target in kept,'unexpected R8 input')
lines=[f'Offline rehearsal 1.0.0 ({code}), min 26 target 36, '+PACKAGE,
       'Unsigned AAB. APK test signature verified, zipalign -P 16 passed. No Play signing.',
       'APK permissions '+', '.join(permissions),
       'R8 mapping matches the one embedded in the bundle. EST JcaJceUtils$1 and $2 removed.',
       f'{len(files)} DEX files identical. Project origin present. Native payloads identical.',
       'ELF and archive checks '+str(dict(Counter(n.split("/")[1] for n in native))),
       'No live requests, no purchase, no 16 KiB runtime claim.']
if preview: lines.append('Same verified test signing certificate for 7 and 8.')
if upgrade: lines.append('Same verified test signing certificate for 6 and 7.')
for item in (bundle, apk, mapping):
    lines.append(f'{item.name} {item.stat().st_size} bytes SHA256 {digest(item)}')
output='\n'.join(lines)+'\n'
print(output)
report='continuation/cloud-preview.txt' if preview else 'cloud-update.txt' if upgrade else 'cloud-local.txt'
(ROOT/'PROJECT_MANAGEMENT/test-results'/report).write_text(output,encoding='utf8')
