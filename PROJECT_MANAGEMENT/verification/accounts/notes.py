from device import guard,adb,pm,pkg,check,record
from pathlib import Path
import csv,sys,json,subprocess,base64,hashlib,os,re
from PIL import Image
root=pm.parent
guard()
phase,target=sys.argv[1:]
check(phase in ('before','trial','after') and target in ('H096','H024','H025'))
check(not (target=='H025' and phase!='after'))
dest=pm/'test-results/accounts'/phase/target
check(not (dest/'metrics.json').exists())
dest.mkdir(parents=True,exist_ok=True)
def separate():
    meta={r['id']:r for r in csv.DictReader((root/'HANDWRITING_DATA/Quellen.csv').open(encoding='utf-8-sig'),delimiter=';')}
    assert meta['H023']['sha256']!=meta[target]['sha256']
    images={}
    for id in ['H023',target]:
        path=root/'HANDWRITING_DATA'/meta[id]['bild']
        assert hashlib.sha256(path.read_bytes()).hexdigest().lower()==meta[id]['sha256'].lower()
        images[id]=Image.open(path).convert('L')
    rows=[]
    for line in ((pm/'verification/continuation/split.tsv').read_text('utf8').splitlines()+ (Path(__file__).with_name('more.tsv').read_text('utf8').splitlines() if target=='H025' else [])):
        id,t,b,word,xs=line.split('\t')
        if id not in images:continue
        edges=list(map(int,xs.split()))
        assert len(edges)==len(word)+1
        for label,x,x1 in zip(word,edges,edges[1:]):
            tile=images[id].crop((x,int(t),x1,int(b)))
            ink=bytes(min(255,3*(150-v)) if v<99 else 0 for v in tile.tobytes())
            rows.append(f'{id}\t{label}\t{tile.width}\t{tile.height}\t'+base64.b64encode(ink).decode())
    return '\n'.join(rows).encode()

inputfile='split-notes.tsv'
private=['run-as',pkg]
paths=[inputfile,'split-report.csv','split-time.txt']
check(not set(paths).intersection(adb('shell',*private,'ls','cache').splitlines()))
def get(name):return adb('exec-out',*private,'cat','cache/'+name,bytes_out=True)
data=separate()
try:
 exe=os.environ['LOCALAPPDATA']+'/Android/Sdk/platform-tools/adb.exe'
 subprocess.run([exe,'-s','emulator-5592','shell','-T',*private,'sh','-c',"'base64 -d > cache/"+inputfile+"'"],input=base64.b64encode(data),check=True,capture_output=True)
 check(get(inputfile)==data)
 res=adb('shell','am','instrument','-w','-e','recognition','local','-e','class','com.handscript.app.IndependentNotesTest#splitPages',pkg+'.test/androidx.test.runner.AndroidJUnitRunner')
 check('OK (1 test)' in res)
 for name in paths[1:]:(dest/name).write_bytes(get(name))
finally:
 for name in paths:
    if name in adb('shell',*private,'ls','cache').splitlines():
        adb('shell',*private,'unlink','cache/'+name)
rows=list(csv.DictReader((dest/'split-report.csv').open(encoding='utf8')))
N=len(rows)
def count(k):return sum(r[k]=='true' for r in rows)
def ratio(a,b):return round(a/b,4) if b else None
ok=count('correct')
fail=count('wrong')
metrics=dict(reference='H023',evaluation=target,n=N,correct=ok,wrong=fail,precision=ratio(ok,ok+fail),recall=ratio(ok,count('available')),
    top1=ratio(count('top1'),N),top3=ratio(count('top3'),N),unknown=ratio(count('unknown'),N),
    false_fraction=ratio(fail,N),manual_confirmations=N,suggestions_correct=count('shown'),
    keypresses_if_correct_choice_used=N-count('shown'),available=count('available'))
metrics.update({k:int(v) for k,v in re.findall(r'(\w+)=(\d+)',(dest/'split-time.txt').read_text())})
metrics['coverage']=ratio(metrics['shared_labels'],metrics['evaluation_labels'])
(dest/'metrics.json').write_text(json.dumps(metrics,indent=2)+'\n','utf8')
record(phase+" "+target+" "+str(metrics))
