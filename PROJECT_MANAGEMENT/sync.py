"""Refresh derived roadmap views after editing tasks.json or PROJECT_STATE.json."""
from collections import Counter
from datetime import datetime
import json
from pathlib import Path
import subprocess

base = Path(__file__).resolve().parent
def read(name):
    return json.loads((base/name).read_text(encoding="utf-8"))
def write(name, text):
    dest = base/name
    temp = dest.with_suffix(dest.suffix+".tmp")
    temp.write_text(text.rstrip()+"\n", encoding="utf-8")
    temp.replace(dest)

tasks, state = read("tasks.json"), read("PROJECT_STATE.json")
ids = [t["id"] for t in tasks]
assert len(ids) == len(set(ids)) and state["current_task"] in ids
allowed = "TODO IN_PROGRESS IMPLEMENTED TESTING VERIFIED BLOCKED NEEDS_USER DEFERRED".split()
assert all(t["status"] in allowed and (t["status"] != "VERIFIED" or t["evidence"]) for t in tasks)
phase_list = list(dict.fromkeys(t["phase"] for t in tasks))
board = ["# Task Board", "", "Jeder Eintrag zählt gleich. Der Anteil misst abgenommene Aufgabenkarten, keinen Zeitaufwand. Anforderungen und Prüfkriterien stehen auf den Phasenkarten.", ""]
verified = sum(t["status"]=="VERIFIED" for t in tasks)
board.append(f"**{verified} von {len(tasks)} Karten verifiziert.**\n")
for phase in phase_list:
    group = [t for t in tasks if t["phase"]==phase]
    statuses = Counter(t["status"] for t in group)
    board.append(f"- [{phase}](phases/{phase}.md) · "+", ".join(f"{n} {s}" for s,n in statuses.items()))
    doc = ["# "+phase, "", "[Vollständiger Auftrag](../01_MASTER_ROADMAP.md) · [Task Board](../04_TASK_BOARD.md)", ""]
    for t in group:
        doc += ["## "+t["id"]+" · "+t["description"], "",f'{t["priority"]} · {t["status"]} · Teststatus: {t["test"]}', "",
                "Ziel: "+t["goal"], "","Komponenten: "+t["components"]+"  ","Abhängigkeiten: "+t["depends"], "",
                "Abnahme: "+t["acceptance"], "", "Nachweis: "+(t["evidence"] or "ausstehend")+"  ",
                "Offen: "+t["issues"]+"  ", "Nächster Schritt: "+t["next"], ""]
    write("phases/"+phase+".md","\n".join(doc))
write("04_TASK_BOARD.md","\n".join(board))
state["branch"] = subprocess.check_output(["git","branch","--show-current"],cwd=base,text=True).strip()
state["last_known_commit"] = subprocess.check_output(["git","rev-parse","HEAD"],cwd=base,text=True).strip()
status = subprocess.check_output(["git","status","--short"],cwd=base.parent,text=True).splitlines()
state["modified_files"] = [s[3:] for s in status]
state["working_tree_summary"] = f"{len(status)} Einträge in git status --short. Details in modified_files."
state["last_updated"] = datetime.now().astimezone().isoformat(timespec="seconds")
state["progress"] = {"verified":verified,"total":len(tasks)}
write("PROJECT_STATE.json",json.dumps(state,indent=2,ensure_ascii=False))
write("02_CURRENT_STATUS.md",f'# Stand\n\n{state["last_updated"]} · {state["branch"]} · {state["last_known_commit"][:10]}\n\n{state["current_phase"]} · {state["current_task"]} · {state["status"]}\n\n{state["current_subtask"]}\n\n{verified}/{len(tasks)} Karten verifiziert.\n\nLetzter Nachweis: {state["last_verified_task"]}.')
write("03_NEXT_ACTION.md",f'# Nächste Aktion\n\n{state["next_action"]}\n\n{state["next_command"]}')
write("14_SESSION_HANDOVER.md",f'# Übergabe\n\n{state["current_task"]} in [dieser Phase](phases/{state["current_phase"]}.md). {state["current_subtask"]}\n\nZuletzt abgeschlossen: {state["last_completed_task"]}. Verifiziert: {state["last_verified_task"]}.\n\nErfolgreich: {state["last_successful_command"]}. Letzter Fehler: {state["last_failed_command"]}.\n\nTests: '+ ' · '.join(state["last_test_results"])+ '\n\nOffen: '+ ' · '.join(state["open_problems"])+ '\n\nExtern: '+ ' · '.join(state["pending_user_actions"])+f'. Restbudget für Test 03: {state["remaining_authorized_budget_usd"]} USD.\n\n{state["working_tree_summary"]} [Dateiliste und Commit](PROJECT_STATE.json).\n\nWeiter: {state["next_action"]}\n\n{state["next_command"]}')

