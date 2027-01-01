"""Refresh derived roadmap views after editing tasks.json or PROJECT_STATE.json."""
from collections import Counter
from datetime import datetime
import json
from pathlib import Path
import subprocess
from tempfile import NamedTemporaryFile

base = Path(__file__).resolve().parent
def read(name):
    return json.loads((base/name).read_text(encoding="utf-8"))
def write(name, text):
    dest = base/name
    value = text.rstrip()+"\n"
    if dest.exists() and dest.read_text(encoding="utf-8") == value:
        return
    with NamedTemporaryFile("w", dir=dest.parent, delete=False, encoding="utf-8", suffix=".tmp") as handle:
        temp = Path(handle.name)
        handle.write(value)
    try:
        temp.replace(dest)
    finally:
        temp.unlink(missing_ok=True)

tasks, state = read("tasks.json"), read("PROJECT_STATE.json")
ids = [t["id"] for t in tasks]
if len(ids) != len(set(ids)) or state["current_task"] not in ids:
    raise ValueError("Duplicate task ID or unknown current task")
allowed = "TODO IN_PROGRESS IMPLEMENTED TESTING VERIFIED BLOCKED NEEDS_USER DEFERRED".split()
for task in tasks:
    if task["status"] not in allowed or (task["status"] == "VERIFIED" and not task["evidence"].strip()):
        raise ValueError(f'Invalid status or missing evidence for {task["id"]}')
active = next(t for t in tasks if t["id"] == state["current_task"])
if active["phase"] != state["current_phase"] or active["status"] != state["status"]:
    raise ValueError("Active task does not match the saved phase and status")
if not any(t["id"] == state["last_verified_task"] and t["status"] == "VERIFIED" for t in tasks):
    raise ValueError("Last verified task is missing or unverified")
state["blocked_tasks"] = [t["id"] for t in tasks if t["status"] in {"BLOCKED", "NEEDS_USER"}]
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
        if t["status"] in {"IN_PROGRESS","TESTING","NEEDS_USER","BLOCKED"}:
            board.append(f'  - {t["id"]} · {t["description"]} · {t["status"]}')
        doc += ["## "+t["id"]+" · "+t["description"], "",f'{t["priority"]} · {t["status"]} · Teststatus: {t["test"]}', "",
                "Ziel: "+t["goal"], "","Komponenten: "+t["components"]+("<br>" if t["acceptance"].startswith("PRODUCT_FLOW.md") or "release/flow-17/" in t["evidence"] else "  "),"Abhängigkeiten: "+t["depends"], "",
                "Abnahme: "+t["acceptance"], ""]
        if t["evidence"]:
            doc += ["- Nachweis: "+t["evidence"], "- Offen: "+(t["issues"] or "Kein offener Punkt im geprüften Umfang."), "- Nächster Schritt: "+t["next"], ""]
        else:
            doc += ["Nachweis: ausstehend  ", "Offen: "+t["issues"]+"  ", "Nächster Schritt: "+t["next"], ""]
    write("phases/"+phase+".md","\n".join(doc))
write("04_TASK_BOARD.md","\n".join(board))
state["branch"] = subprocess.check_output(["git","branch","--show-current"],cwd=base,text=True).strip()
state["last_known_commit"] = subprocess.check_output(["git","rev-parse","HEAD"],cwd=base,text=True).strip()
state["last_updated"] = datetime.now().astimezone().isoformat(timespec="seconds")
state["progress"] = {"verified":verified,"total":len(tasks)}
write("02_CURRENT_STATUS.md",f'# Stand\n\n{state["last_updated"]} · {state["branch"]} · {state["last_known_commit"][:10]}\n\n{state["current_phase"]} · {state["current_task"]} · {state["status"]}\n\n{state["current_subtask"]}\n\n{verified}/{len(tasks)} Karten verifiziert.\n\nLetzter Nachweis: {state["last_verified_task"]}.')
write("03_NEXT_ACTION.md",f'# Nächste Aktion · {state["next_action"]}\n\n{state["next_command"]}')
# The first write may itself change git status on a clean checkout.
# Refresh the two files that include the dirty-file inventory once more if needed.
def write_handover():
    write("14_SESSION_HANDOVER.md", f"""# Übergabe

{state["last_updated"]} · {state["branch"]} · {state["last_known_commit"][:10]}

{state["current_task"]} in [dieser Phase](phases/{state["current_phase"]}.md). {state["current_subtask"]}

Zuletzt abgeschlossen wurde {state["last_completed_task"]}. Der letzte verifizierte Schritt war {state["last_verified_task"]}.

## Prüfstand

{state["last_successful_command"].rstrip(".")}. {state["last_failed_command"].rstrip(".")}.

{chr(10).join("- " + result for result in state["last_test_results"])}

[Konten 10](reports/V07_KONTEN.md) · [Labor und APK](../release/accounts-10/INSTALLATION.md) · [Gerät](test-results/accounts/device.txt) · [Galerie DE/EN](screenshots/ACCOUNTS/index.html) · [Fachblätter](reports/V05_FACHBLAETTER.md) · [Kontrollseiten](reports/V04_KONTROLLSEITEN.md)

## Historische Referenz der Vorschau 8

[Build](test-results/continuation/acceptance-final.txt) · [Android](test-results/continuation/android-final.txt) · [JVM Debug](test-results/continuation/debug-tests.txt) · [JVM Release](test-results/continuation/release-tests.txt) · [Backend](test-results/continuation/v10-transport.txt) · [Optimierter Testlauf](reports/CONTINUATION_02.md) · [Galerie](screenshots/FULL_APP_AUDIT/index.html)

[Prüfbericht](reports/V10_FORTSETZUNG.md) · [PDF-Vergleich](comparisons/continuation/Schriftvergleich.pdf) · [Play-Vorlagen](reports/V11_VORSCHAU_8.md) · [Release-Abgleich](release/PLAY_ABGLEICH.md)

[Testversion](../release/cloud-preview/INSTALLATION.md) · [274 Einzelbewertungen](test-results/continuation/aufgaben.csv) · [Betreiberaufgaben](MOUDY_TODO.md)

## Offene Punkte

{chr(10).join("- " + item for item in state["open_problems"] + state["pending_user_actions"])}

Früherer Einzelversuch abgeschlossen. Keine neuen Modellkosten. Freigegebener Betrag für diesen Lauf {state["remaining_authorized_budget_usd"]} USD. Der frühere rechnerische Rest ist keine Freigabe. [Kosten und Freigaben](11_COST_ANALYSIS.md) · [Externe Voraussetzungen](10_EXTERNAL_REQUIREMENTS.md)

{state["working_tree_summary"]} [Dateiliste und Commit](PROJECT_STATE.json).

## Nächster Schritt

{state["next_action"]}

```powershell
{state["next_command"]}
```
""")

for _ in range(2):
    status = subprocess.check_output(
        ["git","-c","core.quotePath=false","status","--short","-uall"],
        cwd=base.parent, text=True, encoding="utf-8"
    ).splitlines()
    state["modified_files"] = [s[3:] for s in status]
    state["working_tree_summary"] = f"{len(status)} Einträge in git status --short. Details in modified_files."
    write_handover()
    write("PROJECT_STATE.json",json.dumps(state,indent=2,ensure_ascii=False))
