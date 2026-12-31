"""Verify the documented local preview only. Does not launch anything on a device."""
from pathlib import Path
import collections,csv,hashlib,json,re,subprocess,sys
import pymupdf as pdf
from verify_preview import APK,ROOT,verify

pm=ROOT/'PROJECT_MANAGEMENT'
qa=pm/'test-results/accounts'
folder=pm/'comparisons/accounts'

def read(path):return path.read_text('utf-8-sig')
def data(path):return json.loads(read(qa/path))
def check():
    verify()
    fingerprint=hashlib.sha256(APK.read_bytes()).hexdigest()
    assert fingerprint in read(qa/'apk.txt')
    receipt=data('device-privacy.json')
    assert receipt['apk']==fingerprint and not any(receipt['counts'].values())
    tests=data('results.json')
    for variant,expected in [('testDebugUnitTest',282),('testReleaseUnitTest',273)]:
        assert tests[variant]==dict(tests=expected,failures=0,errors=0,skipped=0)
    assert tests['lint'].get('Error',0)==0 and tests['lint']['Warning']==53
    assert '36 static checks, 0 failed' in read(qa/'privacy.txt')
    assert read(qa/'browser.txt').count('10 pages, contact, language and local links OK')==2
    assert sum(not row['remote'] for row in data('migrations.json'))==7
    assert all(f['version']==1 for f in data('functions.json')) and len(data('functions.json'))==2
    s=read(qa/'device.txt').split('com.handscript.app.authpreview SHA256 '+fingerprint+' installed')[-1].split('Mail template repeat after restarting Mailpit')[0]
    assert 'FAILED' not in s
    assert s.count('Delta local simulated runs, reports, matching category (1, 1, 1)')==2
    assert s.count('Local run and matching report removed by test account deletion')==2
    assert 'Stall test fixture removed' in s and 'no extra run or report' in s
    for test in ('registration','settings','resetAndDelete','missingConfirmationAndSessionSettings','offline','guest','reportFromSolution'):
        assert s.count('PreviewJourneyTest#'+test+' OK')==2
    for test in ('AuthTest','PreviewRestartTest#coldConfirmation','PreviewRestartTest#coldRecovery','StudioAccessibilityTest',
                 'OfflineFlowTest#typed','OfflineFlowTest#lateStorageFailure','PreviewJourneyTest#suggestedLetterNeedsConfirmation',
                 'ContinuationWorksheetTest#renderExtendedSubjects','PreviewJourneyTest#stalledHandshakeAndRetry'):
        assert test+' OK' in s
    assert data('corpus.json')['apk']==fingerprint
    assert data('corpus.json')['languages']=={'de':50,'en':50}
    assert len(read(qa/'corpus.csv').splitlines())==101
    assert "OfflineCorpusTest#digitalWorksheets OK" in s
    editor=list(csv.DictReader(read(qa/'editor-touch.csv').splitlines()))
    assert len(editor)==8 and all(min(int(r['width_px']),int(r['height_px']))>=126 for r in editor)
    assert 'OK 16 concurrent pruners' in read(qa/'sql.txt')
    assert read(qa/'mailpit-app.txt').count("OK subject")==6
    assert read(qa/'mailpit.txt').count("OK subject")==10
    assert read(qa/'gallery-check.txt').count("decoded 44 original screenshots")==2
    count=sum(map(int,re.findall(r'OK \((\d+) test',s)))
    print('Android invocations including language repetitions:',count)
    for lang in ('de','en'):
        base=folder/('extras-'+lang)
        text=read(base.with_suffix('.txt'))
        assert re.findall(r'(?m)^([0-9]+)\.',text)==list('123456789')
        assert read(folder/('extras-'+lang+'-check.txt')).splitlines()==(
            ['16 Sauerstoffatome','12','Die Summe ist ungerade.','','49','15 Vögel','13 Jahre','fahren','new'] if lang=='de'
            else ['18 oxygen atoms','10','The sum is even.','','61','17 birds','12 years','läuft','happy'])
        with pdf.open(base.with_suffix('.pdf')) as doc:
            assert len(doc)==1
            page=doc[0].get_pixmap(colorspace=pdf.csGRAY)
            assert min(page.samples)<120 and max(page.samples)>230
    rows=list(csv.DictReader(read(qa/'account-touch.csv').splitlines()))
    hits=collections.defaultdict(float)
    for row in rows:
        key=(row['density'],row['label'])
        hits[key]=max(hits[key],min(float(row['width_dp']),float(row['height_dp'])))
    assert min(hits.values())>=48
    print('Distinct enabled targets per density, best visible size:',len(hits),min(hits.values()),'dp minimum')
    gallery=pm/'screenshots/ACCOUNTS'
    names=re.findall(r'<img [^>]+src="([^"]+)"',read(gallery/'index.html'))
    assert len(set(names))==44 and all((gallery/name).is_file() for name in names)
    print('Gallery, paired solutions, device privacy, local transport, server snapshot and JVM results OK.')
if __name__=='__main__':check()
