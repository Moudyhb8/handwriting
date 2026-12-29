"""Exercise roadmap recovery in an isolated Git repository using the real cards."""
from pathlib import Path
import json
import runpy
import shutil
import subprocess
import tempfile
import unittest
from unittest.mock import patch


class RecoveryTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.pm = self.root / "PROJECT_MANAGEMENT"
        (self.pm / "phases").mkdir(parents=True)
        for name in ("sync.py", "PROJECT_STATE.json", "tasks.json"):
            shutil.copyfile(Path(__file__).with_name(name), self.pm / name)
        self.git("init", "--quiet")
        self.git("config", "core.hooksPath", str(self.root / "empty-hooks"))
        self.git("config", "core.autocrlf", "false")
        self.commit()

    def git(self, *args):
        return subprocess.check_output(["git", *args], cwd=self.root, encoding="utf-8").strip("\n")

    def commit(self):
        self.git("add", ".")
        self.git("-c", "user.name=Fixture", "-c", "user.email=fixture@example.invalid",
                 "commit", "--no-gpg-sign", "-qm", "Fixture")

    def sync(self):
        return runpy.run_path(str(self.pm / "sync.py"))

    def read(self, name):
        return json.loads((self.pm / name).read_text("utf-8"))

    def test_resume_from_clean_and_dirty_tree(self):
        self.sync()
        self.commit()
        self.assertEqual("", self.git("status", "--short"))
        tasks = self.read("tasks.json")
        for dirty in (False, True):
            if dirty:
                (self.root / "Prüfung.txt").write_text("ok", "utf-8")
            self.sync()
            state = self.read("PROJECT_STATE.json")
            lines = self.git("-c", "core.quotePath=false", "status", "--short", "-uall").splitlines()
            self.assertEqual([line[3:] for line in lines], state["modified_files"])
            self.assertEqual(self.git("rev-parse", "HEAD"), state["last_known_commit"])
            self.assertEqual(sum(t["status"] == "VERIFIED" for t in tasks), state["progress"]["verified"])
            self.assertEqual(len(tasks), state["progress"]["total"])
            self.assertEqual({t["phase"] for t in tasks}, {p.stem for p in (self.pm / "phases").glob("*.md")})
            self.assertEqual([t["id"] for t in tasks if t["status"] in ("BLOCKED","NEEDS_USER")],
                             state["blocked_tasks"])
            for name in ("03_NEXT_ACTION.md", "14_SESSION_HANDOVER.md"):
                self.assertIn(state["next_command"], (self.pm / name).read_text("utf-8"))

    def test_invalid_state_does_not_replace_views(self):
        self.sync()
        old = (self.pm / "14_SESSION_HANDOVER.md").read_bytes()
        for field in ("duplicate", "phase", "evidence", "status"):
            tasks = self.read("tasks.json")
            if field == "duplicate":
                tasks.append(tasks[0])
            elif field == "phase":
                for task in tasks:
                    task["phase"] = "mismatch"
            elif field == "evidence":
                next(t for t in tasks if t["status"] == "VERIFIED")["evidence"] = ""
            else:
                tasks[0]["status"] = "unknown"
            (self.pm / "tasks.json").write_text(json.dumps(tasks), "utf-8")
            with self.assertRaises(ValueError):
                self.sync()
            self.assertEqual(old, (self.pm / "14_SESSION_HANDOVER.md").read_bytes())
            shutil.copyfile(Path(__file__).with_name("tasks.json"), self.pm / "tasks.json")

    def test_interrupted_replace_leaves_complete_last_state(self):
        write = self.sync()["write"]
        path = self.pm / "PROJECT_STATE.json"
        old = path.read_bytes()
        with patch.object(Path, "replace", side_effect=PermissionError()):
            with self.assertRaises(PermissionError):
                write(path.name, "{}")
        self.assertEqual(old, path.read_bytes())
        self.assertFalse(list(self.pm.rglob("*.tmp")))


if __name__ == "__main__":
    unittest.main(verbosity=2)
