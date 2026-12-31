"""Local, opt-in measurement on Handwriting01 user 10 only. Source images stay on disk."""
from pathlib import Path
import base64,csv,hashlib,io,json,os,re,subprocess,sys
from PIL import Image
pm=Path(__file__).resolve().parents[2]
root=pm.parent
if __name__!='__main__' or sys.flags.optimize or sys.argv[1:] not in (['baseline'],['revised'],['heldout']):
    raise SystemExit('Pass baseline or revised for the isolated guest')
dest=pm/'comparisons/continuation'/sys.argv[1]
if sys.argv[1] == 'baseline' and dest.exists() and any(dest.iterdir()):
    raise SystemExit('Existing baseline preserved. Use a separate checkout for a new comparison.')
dest.mkdir(parents=True,exist_ok=True)
exe=os.environ['LOCALAPPDATA']+'/Android/Sdk/platform-tools/adb.exe'
def adb(*a):return subprocess.check_output([exe,'-s','emulator-5578',*a])
def shell(*a):return adb('shell',*a).decode('utf8',errors='replace').strip()
assert adb('emu','avd','name').decode().splitlines()[0]=='Handwriting01'
assert shell('am','get-current-user')=='10' and shell('settings','get','global','airplane_mode_on')=='1'
pkg='com.handscript.app.debug'
private=['run-as',pkg,'--user','10']
def get(name):return adb('exec-out',*private,'cat','cache/'+name)
target='H024' if sys.argv[1]=='heldout' else 'H096'
def separate():
    meta={r['id']:r for r in csv.DictReader((root/'HANDWRITING_DATA/Quellen.csv').open(encoding='utf-8-sig'),delimiter=';')}
    assert meta['H023']['sha256']!=meta[target]['sha256']
    images={}
    for id in ['H023',target]:
        path=root/'HANDWRITING_DATA'/meta[id]['bild']
        assert hashlib.sha256(path.read_bytes()).hexdigest().lower()==meta[id]['sha256'].lower()
        images[id]=Image.open(path).convert('L')
    rows=[]
    for line in Path(__file__).with_name('split.tsv').read_text('utf8').splitlines():
        id,t,b,word,xs=line.split('\t')
        if id not in images:continue
        edges=list(map(int,xs.split()))
        assert len(edges)==len(word)+1
        for label,x,x1 in zip(word,edges,edges[1:]):
            tile=images[id].crop((x,int(t),x1,int(b)))
            ink=bytes(min(255,3*(150-v)) if v<99 else 0 for v in tile.tobytes())
            rows.append(f'{id}\t{label}\t{tile.width}\t{tile.height}\t'+base64.b64encode(ink).decode())
    return '\n'.join(rows).encode()
staged={'split-notes.tsv':separate(),'review-boxes.tsv':(root/'test_files/V3/Proben.tsv').read_bytes(),
        'review-notes.pdf':(root/'test_files/test_1_schrift.pdf').read_bytes()}
names=['split-report.csv','split-time.txt','review-counts.txt','comparison.tsv']+['comparison-'+s+'.'+e for s in ('forms','math') for e in ('pdf','png')]
assert not set([*names,*staged]).intersection(shell(*private,'ls','cache').splitlines()),'Review previous run first'
try:
 for name,data in staged.items():
    subprocess.run([exe,'-s','emulator-5578','shell','-T',*private,'sh','-c',"'base64 -d > cache/"+name+"'"],input=base64.b64encode(data),check=True,capture_output=True)
    assert get(name)==data
 result=shell('am','instrument','--user','10','-w','-e','recognition','local','-e','class',
    'com.handscript.app.NoteRecognitionTest,com.handscript.app.IndependentNotesTest',pkg+'.test/androidx.test.runner.AndroidJUnitRunner').replace('\r','')
 if 'OK (4 tests)' not in result:raise RuntimeError(result[:1250])
 (dest/'tests.txt').write_text(result+'\n','utf8')
 for name in names:(dest/name).write_bytes(get(name))
finally:
 for name in [*staged,*names]:
    if name in shell(*private,'ls','cache').splitlines():shell(*private,'unlink','cache/'+name)
 print('Guest cache restored.')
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
print(metrics,(dest/'review-counts.txt').read_text())
