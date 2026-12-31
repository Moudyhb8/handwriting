"""Selected offline checks on the synthetic test user. No account or real AI tests."""
import csv
import os
import subprocess
import sys
from pathlib import Path

pm = Path(__file__).resolve().parents[2]
if __name__ != '__main__' or sys.flags.optimize or len(sys.argv)!=2 or sys.argv[1] not in ('local','digital','structured'):
    raise SystemExit('Choose local, digital or structured on Handwriting01 user 10 only.')

exe=os.environ['LOCALAPPDATA']+'/Android/Sdk/platform-tools/adb.exe'
def adb(*a):return subprocess.check_output([exe,'-s','emulator-5578',*a])
def shell(*a):return adb('shell',*a).decode('utf8',errors='replace').strip()

pkg = 'com.handscript.app.debug'
assert adb('emu','avd','name').decode().splitlines()[0]=='Handwriting01'
assert shell('am','get-current-user')=='10' and shell('settings','get','global','airplane_mode_on')=='1'
assert 'package:'+pkg in shell('pm','list','packages','--user','10',pkg).splitlines()
local = [
    'PrivacyStorageTest','IndependentNotesTest#joinedMiddleKeepsTrueOffsets','LocalCorrectionDialogTest',
    'NoteSuggestionsTest',
    'StudioAccessibilityTest',
    'InkTapTest',
    'OfflineFlowTest#editableInk',
    'AuthTest',
    'LibraryDeviceTest',
    'WorksheetImagesTest',
    'PositionTest',
    'CompactTest#focusedWorkbookKeepsSlotIdentity',
    'ProfilePdfTest',
    'NotesTest',
    'CompactTest#v2RoundTrip',
]
mode = sys.argv[1]
args, target, logfile, expected = {
    'local': ([],local,'android-final.txt',50),
    'digital': (['-e','corpus','100'],['OfflineCorpusTest#digitalWorksheets'],'corpus-final.txt',1),
    'structured': (['-e','structured','yes'],['OfflineCorpusTest#structuredSheets'],'android-structured.txt',1),
}[mode]
selected = ','.join('com.handscript.app.'+test for test in target)
out=shell('am','instrument','--user','10','-w', *args, '-e','class',selected,
          pkg+'.test/androidx.test.runner.AndroidJUnitRunner').replace('\r','')
if f"OK ({expected} test{'s' if expected != 1 else ''})" not in out:
    print('Unexpected result. Existing reports preserved.', out[-300:])
    raise SystemExit(1)
results = pm/'test-results/continuation'
if mode=='digital':
    rows=[line.split('HW-CORPUS ')[-1].split(',') for line in out.splitlines() if 'HW-CORPUS ' in line]
    before=[line.split('HW-CORPUS ')[-1].split(',') for line in (pm/'test-results/corpus-before.txt').read_text('utf8').splitlines() if 'HW-CORPUS ' in line]
    assert len(rows)==len(before)==len({r[2] for r in rows})==100
    assert all(len(r)==10 and r[4]=='OK' and r[:4]==b[:4] for r,b in zip(rows,before))
    with (results/'corpus-final.csv').open('w',newline='',encoding='utf8') as file:
        writer=csv.writer(file,lineterminator='\n')
        writer.writerow("index,language,sha256,expected,status,import_ms,solve_layout_ms,export_ms,pdf_bytes,pss_kib".split(','))
        writer.writerows(rows)
if mode=='structured':
    data={}
    for language in ('de','en'):
        for suffix in ('','-answers'):
            name=f'structured-{language}{suffix}.pdf'
            raw=adb('exec-out','run-as',pkg,'--user','10','cat','cache/exports/'+name)
            assert raw.startswith(b'%PDF')
            data[name]=raw
    for name,raw in data.items():
        (pm/'comparisons/continuation'/name).write_bytes(raw)
(results/logfile).write_text(out+'\n','utf8')
print(mode, out.splitlines()[-1])
