"""Synthetic account fixture only. SQL returns aggregate counts from the isolated local DB."""
from pathlib import Path
import os,sys,time
from device import guard,run,record,adb,pkg,pm,shots
sys.path.insert(0,str(pm/'AUTH_NIGHT_SHIFT/scripts'))
import lab

def counts():
    lab.own('db')
    row=lab.sql("""select count(distinct r.id),count(m.run_id),count(m.run_id) filter(where m.category='misleading')
        from public.ai_runs r join auth.users u on u.id=r.owner
        left join public.ai_reports m on r.id=m.run_id
        where u.email like 'auth02-%@example.com'""")
    return tuple(map(int,row.split('|')))

def test(lang):
    guard()
    if lang not in ('de','en') or os.environ.get('HW_AUTH02_LAB') is None:raise ValueError()
    before = counts()
    if 'Success' not in adb('shell','pm','clear',pkg):raise RuntimeError('Empty preview failed')
    adb('shell','cmd','locale','set-app-locales',pkg,'--locales',lang)
    record('Isolated report check '+lang)
    run('PreviewJourneyTest#reportFromSolution')
    middle = counts()
    delta=tuple(new-old for new,old in zip(middle,before))
    record('Delta local simulated runs, reports, matching category '+str(delta))
    if delta != (1,1,1):raise ValueError('Expected exactly one run and report')
    shots()
    run('PreviewJourneyTest#removeReportFixture')
    if counts()!=before:raise ValueError('Report fixture retained after deletion')
    record('Local run and matching report removed by test account deletion')
if __name__=='__main__':
    for lang in sys.argv[1:]:test(lang)
