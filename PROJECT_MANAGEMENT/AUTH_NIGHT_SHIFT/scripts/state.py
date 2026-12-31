"""Write non-sensitive milestones atomically. Use short descriptions, never raw process output."""
import datetime, json, pathlib, sys
root=pathlib.Path(__file__).resolve().parents[1]
state=root/'AUTH_STATE.json'
s=json.loads(state.read_text(encoding="utf-8")) if state.exists() else dict(
    completed_tasks=[],verified_tasks=[],modified_files=[],test_results=[],pending_actions=[],
    external_requirements=['SMTP/Domain','Google OAuth','Anbieter und Rechtsprüfung','Cloud-Freigabe'],
    last_error='',integration_status='Arbeitskopie C:/hw-auth02 ab ai_mode 570713d')
phase,task,command,after=sys.argv[1:5]
s.update(current_phase=phase,current_task=task,status='RUNNING',last_command=command,
         next_action=after,next_command='Get-Content PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/NEXT_ACTION.md -Encoding UTF8',
         last_updated=datetime.datetime.now().astimezone().isoformat(timespec='seconds'))
for extra in sys.argv[5:]:
    key,val=extra.split('=',1)
    if isinstance(s.get(key),list): s[key].append(val)
    else: s[key]=val
temp=state.with_suffix('.tmp')
temp.write_text(json.dumps(s,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
temp.replace(state)
for file,title,text in [('NEXT_ACTION','Nächster Schritt',after),('AUTH_STATUS','Stand',task),('SESSION_HANDOVER','Übergabe',task+'\n\n'+after+'\n\nSiehe [Arbeitsstand](AUTH_STATE.json) und [Protokoll](CHANGELOG.md).')]:
    (root/(file+'.md')).write_text(f'# {title}\n\n{s["last_updated"]} · {phase} · {s["status"]}\n\n{text}\n',encoding='utf-8')
with (root/'CHANGELOG.md').open('a',encoding='utf-8') as f:
    f.write(f'\n- {s["last_updated"]} · {phase} · {task} · {command}\n')
