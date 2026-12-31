"""Inspect only the isolated test device. Retain aggregate counts, never lines."""
import json,re,hashlib
from device import guard,adb,record,dest,pkg,root,check

def main():
    guard()
    apk=root/'release/accounts-10/HANDWRITING-Konten-10.apk'
    installed=adb('shell','pm','path',pkg).splitlines()[0].removeprefix('package:')
    digest=hashlib.sha256(apk.read_bytes()).hexdigest()
    check(digest==adb('shell','sha256sum',installed).split()[0])
    buffer=adb('logcat','-d',bytes_out=True)
    check(len(buffer)>0)
    patterns={
        "session":rb'Bearer [\w.-]{32,}',
        "jwt":rb'eyJ[\w-]{20,}\.eyJ[\w-]{30,}\.[\w-]{16,}',
        "callback":rb'callback/(?:confirm|reset|email)\?code=[a-zA-Z0-9-]{12,}',
        "sensitiveFields":rb'"(?:access_token|refresh_token|code_verifier|password)"\s*:\s*"[^"]{8,}"',
        "syntheticMail":rb'auth02-[a-z\d-]+(?:@|%40)example[.]com'
    }
    counts={key:len(re.findall(pattern,buffer,re.I)) for key,pattern in patterns.items()}
    (dest/'device-privacy.json').write_text(json.dumps(dict(apk=digest,bytesChecked=len(buffer),counts=counts),indent=2)+'\n','utf8')
    record('Auth02 installed digest verified, logcat counts '+str(counts))
    check(not any(counts.values()))
if __name__=='__main__':main()
