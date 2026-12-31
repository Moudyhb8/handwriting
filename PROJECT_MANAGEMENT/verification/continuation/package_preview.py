"""Collect the local, test-signed preview. No signing material, private samples or network operations."""
from pathlib import Path
import csv,shutil,hashlib,zipfile,sys,re
pm=Path(__file__).resolve().parents[2]
qa=pm/'test-results/continuation'
rel=pm.parent/'release/cloud-preview'
def check(b,msg):
    if not b:raise ValueError(msg)
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def copy(src,dst):
    dst.parent.mkdir(parents=True,exist_ok=True)
    shutil.copyfile(src,dst)
def inventory():
    return sorted(f for f in rel.rglob('*') if f.is_file() and f!=rel/'SHA256SUMS.txt')
def validate():
    for path in rel.rglob('*.md'):
        for link in re.findall(r'\]\(([^)#]+)\)',path.read_text('utf8')):
            if not link.startswith(('https://','http://','mailto:')):
                check((path.parent/link).exists(),(path,link))
    for f in ['HANDWRITING-Preview.apk','HANDWRITING-Preview.aab','internal/mapping.txt']:
        check(digest(rel/f) in (qa/'cloud-preview.txt').read_text('utf8'),f)
    for f in inventory():
        check(f.suffix.lower() not in ['.pem','.jks','.keystore','.tmp','.pyc','.env'],str(f))
    listed=(rel/'SHA256SUMS.txt').read_text('utf8').splitlines()
    check(listed==[digest(f)+'  '+f.relative_to(rel).as_posix() for f in inventory()],'file manifest mismatch')
    print(len(listed),'SHA-256 verified including R8 mapping, APK and AAB')
def collect():
    for f in ['Wasserkreislauf.pdf','hausaufgaben_loesung.pdf','Wasser-EN.pdf']:
        copy(qa/f,rel/'Beispiele'/f)
    for f in ['A-Wasser.pdf','B-Start.pdf','C-Ergaenzen.pdf','F-Rechnen.pdf','photo-0.png']:
        copy(qa/'inputs'/f,rel/'Beispiele/Eingaben'/f)
    for f in ['screens.csv','ux.csv','cloud-preview.txt','debug-tests.txt','release-tests.txt','android-final.txt','audit-privacy.txt','check_apk-privacy.txt','fresh.txt','updated.txt','v10-lint.tsv','gallery-check.txt']:
        copy(qa/f,rel/'Pruefung'/f)
    (rel/'SHA256SUMS.txt').write_text(''.join(digest(f)+'  '+f.relative_to(rel).as_posix()+'\n' for f in inventory()),'utf8')
    validate()
def archive():
    # The internal mapping is useful for developer diagnostics only.
    archive=rel.parent/'HANDWRITING-Preview-1.0.0-8.zip'
    public=[p for p in inventory() if p.relative_to(rel).parts[0]!='internal']
    with zipfile.ZipFile(archive,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=5) as z:
        for p in public:z.write(p,p.relative_to(rel).as_posix())
        z.writestr('SHA256SUMS.txt',''.join(digest(f)+'  '+f.relative_to(rel).as_posix()+'\n' for f in public).encode())
    with zipfile.ZipFile(archive) as z:
        check(z.testzip() is None,'damaged archive')
        entries=[line.split('  ',1) for line in z.read('SHA256SUMS.txt').decode().splitlines()]
        check(len(entries)==len(public)==len(z.namelist())-1,'partial archive')
        for h,f in entries:check(h==hashlib.sha256(z.read(f)).hexdigest()==digest(rel/f),f)
    receipt=digest(archive)+'  '+archive.name
    archive.with_suffix('.zip.sha256').write_text(receipt+'\n','utf8')
    print('ZIP',len(public),'entries verified',receipt)
if __name__=='__main__':
    if sys.argv[1:]==['--verify']:validate()
    elif sys.argv[1:]==['--collect']:collect();archive()
    else:raise SystemExit('Specify --verify or --collect')
