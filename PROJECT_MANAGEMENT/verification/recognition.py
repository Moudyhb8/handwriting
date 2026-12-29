"""Opt-in local test. Copy only the two approved inputs and collect counters only."""
from pathlib import Path
import base64
import os
import re
import subprocess
import sys

if __name__ != '__main__' or sys.flags.optimize or sys.argv[1:] != ['--approved-test-01']:
    raise SystemExit('For the isolated Android benchmark only. Explicit --approved-test-01 required.')
pm = Path(__file__).resolve().parents[1]
root = pm.parent
exe=os.environ['LOCALAPPDATA']+'/Android/Sdk/platform-tools/adb.exe'
def adb(*a):return subprocess.check_output([exe,'-s','emulator-5578',*a])
def shell(*a):return adb('shell',*a).decode('utf8',errors='replace').strip()

assert adb('emu','avd','name').decode().splitlines()[0]=='Handwriting01'
assert shell('am','get-current-user')=='10' and shell('settings','get','global','airplane_mode_on')=='1'
pkg='com.handscript.app.debug'
def getcache(name,user):
    return adb('exec-out','run-as',pkg,'--user',user,'cat','cache/'+name)
staged={'review-boxes.tsv':root/'test_files/V3/Proben.tsv','review-notes.pdf':root/'test_files/test_1_schrift.pdf'}
generated='review-counts.txt'
private=['run-as',pkg,'--user','10']
assert not set([generated,*staged]).intersection(shell(*private,'ls','cache').splitlines())
try:
 for name,path in staged.items():
    data=path.read_bytes()
    subprocess.run([exe,'-s','emulator-5578','shell','-T',*private,'sh','-c',"'base64 -d > cache/"+name+"'"],input=base64.b64encode(data),check=True,capture_output=True)
    assert getcache(name,'10')==data,(len(data),len(getcache(name,'10')))
 answer=shell('am','instrument','--user','10','-w','-e','recognition','local',
     '-e','class','com.handscript.app.NoteRecognitionTest#heldOutCrops',
     pkg+'.test/androidx.test.runner.AndroidJUnitRunner')
 assert 'OK (1 test)' in answer and 'NoteRecognitionTest:.' in answer
 result=getcache(generated,'10').decode().strip()
 assert re.fullmatch(r'total=86( \w+=\d+){5,12}',result),result[:130]
 values=dict(pair.split('=') for pair in result.split())
 assert int(values['correct'])>=20 and int(values['wrong'])==0, 'recognition regression'
 assert int(values['pairedCorrect'])>=25 and int(values['hiddenWrong'])<=8, 'review regression'
 print(result,flush=True)
 (pm/'test-results/recognition-v2.txt').write_text('Handwriting01 API 37 user 10, NoteRecognitionTest.heldOutCrops\nOK (1 test)\n'+result+'\n','utf8')
finally:
 for name in [*staged,generated]:
    if name in shell(*private,'ls','cache').splitlines():shell(*private,'unlink','cache/'+name)
 assert not set([generated,*staged]).intersection(shell(*private,'ls','cache').splitlines())
