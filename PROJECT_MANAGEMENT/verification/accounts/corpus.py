"""Recheck the shipped APK on 100 synthetic PDFs and independently recompute the expected results."""
import re,hashlib,statistics,math,json
from device import guard,adb,record,dest,pkg,check,root
guard()
digest=hashlib.sha256((root/'release/accounts-10/HANDWRITING-Konten-10.apk').read_bytes()).hexdigest()
location=adb('shell','pm','path',pkg).splitlines()[0].removeprefix('package:')
check(adb('shell','sha256sum',location).split()[0]==digest)
result=adb('shell','am','instrument','-w','-e','corpus','100','-e','class',
           'com.handscript.app.OfflineCorpusTest#digitalWorksheets',pkg+'.test/androidx.test.runner.AndroidJUnitRunner')
rows=re.findall(r'(?m)^HW-CORPUS (\d+,(?:de|en),[a-f0-9]{64},-?\d+,OK,(?:\d+,){4}\d+)\s*$',result)
check('OK (1 test)' in result and len(rows)==100)
seen=set()
timing=[]
for index,row in enumerate(rows,1):
    number,language,sha,expected,status,parse,prepare,export,nbytes,pss=row.split(',')
    check(number==str(index) and language==('en' if index%2==0 else 'de') and sha not in seen)
    seen.add(sha)
    a,b=index+10,index*7%13+2
    answer=[a+b,a-b,a*b,(a*b)//b,a+b+b][index%5]
    check(answer==int(expected) and int(nbytes)>0)
    timing.append((int(parse),int(prepare),int(export),int(pss)))
(dest/'corpus.csv').write_text('number,language,input_sha256,answer,status,import_ms,preview_ms,export_ms,bytes,pss_kib\n'+'\n'.join(rows)+'\n','utf8')
stats=dict(apk=digest,pdfs=len(rows),languages=dict(de=50,en=50),maxPssKiB=max(r[3] for r in timing))
for name,values in [('import',[r[0] for r in timing]),('preview',[r[1] for r in timing]),
                    ('export',[r[2] for r in timing]),('total',[sum(r[:3]) for r in timing])]:
    stats[name+'Ms']={'median':statistics.median(values),'p95':sorted(values)[math.ceil(.95*len(values))-1]}
(dest/'corpus.json').write_text(json.dumps(stats,indent=2)+'\n','utf8')
record('OfflineCorpusTest#digitalWorksheets OK (1 test) 100 synthetic PDF inputs and 100 re-opened exports')
