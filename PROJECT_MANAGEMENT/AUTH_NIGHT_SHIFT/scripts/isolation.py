"""Only the private Auth02 database. Compare identity sets in memory, never export their contents."""
from device import device, install, run, record
import lab
def snapshot():
    return lab.sql("""
        select id from auth.users order by id;
        select id from public.profiles order by id;
        select user_id from public.account_settings order by user_id;
    """)
device()
install("test")
before=snapshot()
run("PreviewIsolationTest")
lab.ensure(before==snapshot(),"Owner sets changed after Android delete")
record("PASS database identities, profiles and settings identical before and after the two app deletions")
