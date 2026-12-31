"""Offline checks for packaging, simulator selection and the result viewer.

Uses isolated input, never connects to GitHub and never runs Xcode.
"""
from contextlib import redirect_stdout
import io
import json
import os
from pathlib import Path
import plistlib
import re
import shutil
import subprocess
import tempfile
import unittest
from unittest.mock import patch
from zipfile import ZipFile

import ci_results

IOS = Path(__file__).resolve().parents[1]
PLATFORM = "com.apple.CoreSimulator.SimRuntime.iOS-"
DEVICES = {
    PLATFORM + "16-4": [{"name": "iPhone X", "udid": "too-old"}],
    PLATFORM + "18-0": [{"name": "iPad Air", "udid": "tablet"}],
    PLATFORM + "26-5": [
        {"name": "iPhone SE", "udid": "first"},
        {"name": "iPhone 17", "udid": "phone"},
        {"name": "iPad Pro", "udid": "disabled", "isAvailable": False},
    ],
    "com.apple.CoreSimulator.SimRuntime.tvOS-26-5": [{"name": "iPhone", "udid": "wrong-platform"}],
}


def app_fixture(destination, platform="iPhoneSimulator", extra=None):
    info = {"CFBundleExecutable": "Handwriting", "CFBundlePackageType": "APPL",
            "CFBundleSupportedPlatforms": [platform], "UIDeviceFamily": [1, 2]}
    with ZipFile(destination, "w") as archive:
        archive.writestr("Handwriting.app/Info.plist", plistlib.dumps(info))
        for filename in ("Handwriting", "Assets.car", "caveat.ttf", "PrivacyInfo.xcprivacy"):
            archive.writestr("Handwriting.app/" + filename, b"fixture")
        archive.write(IOS / "Handwriting/Resources/HandTraces.json", "Handwriting.app/HandTraces.json")
        if extra:
            archive.writestr(extra, b"unexpected")


class LocalChecks(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.output = self.root / "reports"
        self.archive = self.root / "fixture.zip"
        self.stats = {"totalTestCount": ci_results.MIN_TESTS, "passedTests": ci_results.MIN_TESTS, "failedTests": 0, "skippedTests": 0}
        self.with_pdf = True
        self.summary = self.root / "step.md"
        env = patch.dict(os.environ, {"GITHUB_STEP_SUMMARY": str(self.summary)})
        env.start()
        self.addCleanup(env.stop)
        for family in ci_results.FAMILIES:
            (self.root / (family + ".xcresult")).mkdir()

    def test_manual_workflow(self):
        workflow = IOS.parent / ".github/workflows/ios.yml"
        text = workflow.read_text(encoding="utf-8")
        triggers = text.split("\non:\n", 1)[1].split("\npermissions:", 1)[0]
        self.assertEqual(re.findall(r"^  ([a-z_]+):", triggers, re.M), ["workflow_dispatch"])
        self.assertIn("permissions:\n  contents: read", text)
        self.assertIn("persist-credentials: false", text)
        self.assertNotIn("secrets.", text)
        self.assertNotIn("appetize", text.lower())
        actions = re.findall(r"uses: ([^\s]+)", text)
        self.assertEqual(len(actions), 3)
        for action in actions:
            self.assertRegex(action, r"^actions/(checkout|upload-artifact)@[a-f0-9]{40}$")
        self.assertIn("ios/build/github/Handwriting-Simulator.zip", text)
        self.assertIn("ios/build/github/reports/", text)

    def test_select_latest_available(self):
        self.assertEqual(ci_results.simulator_targets(DEVICES), [("iPhone", "phone"), ("iPad", "tablet")])
        self.assertEqual(ci_results.simulator_targets({}), [])

    def test_only_simulator_packages(self):
        app_fixture(self.archive)
        with redirect_stdout(io.StringIO()):
            ci_results.verify_app(self.archive)
        app_fixture(self.archive, platform="iPhoneOS")
        with self.assertRaises(ValueError):
            ci_results.verify_app(self.archive)

    def test_reject_sources_test_data_and_unsafe_paths(self):
        for extra in ("Handwriting.app/PlugIns/Test.xctest/file", "Handwriting.app/test.pdf", "Handwriting.app/Review-16.json",
                      "Handwriting.app/key.p12", "Other.app/file", "Handwriting.app/../file"):
            with self.subTest(extra=extra):
                app_fixture(self.archive, extra=extra)
                with self.assertRaises(ValueError):
                    ci_results.verify_app(self.archive)

    def fake_xcresult(self, *args):
        if args[:3] == ("get", "test-results", "summary"):
            return json.dumps(self.stats).encode()
        self.assertEqual(args[:2], ("export", "attachments"))
        target = Path(args[args.index("--output-path") + 1])
        target.mkdir()
        (target / "manifest.json").write_text("private fixture", encoding="utf-8")
        (target / "runner.log").write_text("private fixture", encoding="utf-8")
        if self.with_pdf:
            (target / "doc").write_bytes(b"%PDF-1.6")
        for i in range(4):
            (target / str(i)).write_bytes(b"\x89PNG\r\n\x1a\n")
        return b""

    def run_report(self):
        with redirect_stdout(io.StringIO()):
            return ci_results.report(self.root, self.output, run=self.fake_xcresult)

    def test_gallery_and_attachments(self):
        self.assertTrue(self.run_report())
        page = (self.output / "index.html").read_text(encoding="utf-8")
        self.assertEqual(page.count("<img "), 8)
        self.assertEqual(page.count('Wasserkreislauf-iOS.pdf"'), 2)
        for url in re.findall(r'(?:href|src)="([^"]+)"', page):
            self.assertTrue((self.output / url).is_file())
        self.assertEqual(self.summary.read_text(encoding="utf-8").count(f"{ci_results.MIN_TESTS} von {ci_results.MIN_TESTS}"), 2)
        for family in ci_results.FAMILIES:
            self.assertEqual(len(list((self.output / family).iterdir())), 5)

    def test_missing_device_still_exports_existing_result(self):
        (self.root / "iPad.xcresult").rmdir()
        self.assertFalse(self.run_report())
        self.assertTrue((self.output / "iPhone/Wasserkreislauf-iOS.pdf").exists())

    def test_missing_pdf_rejected(self):
        self.with_pdf = False
        self.assertFalse(self.run_report())

    def test_missing_skipped_or_failed_tests_rejected(self):
        for key in ("skippedTests", "failedTests", "passedTests", "totalTestCount"):
            self.stats[key] = 1
            self.assertFalse(self.run_report())
            self.stats[key] = 0 if key.endswith("Tests") and key != "passedTests" else ci_results.MIN_TESTS

    def test_xcode_inventory(self):
        tests = [p for name in ("HandwritingTests", "HandwritingUITests") for p in (IOS / name).glob("*.swift")]
        count = sum(len(re.findall(r"\bfunc test\w+\(", p.read_text(encoding="utf-8"))) for p in tests)
        self.assertEqual(count, ci_results.MIN_TESTS)
        project = (IOS / "Handwriting.xcodeproj/project.pbxproj").read_text(encoding="utf-8")
        for path in tests + list((IOS / "Handwriting").rglob("*.swift")):
            self.assertIn(path.relative_to(IOS).as_posix(), project)

    def test_account_build_policy(self):
        bash = Path(os.environ.get("ProgramFiles", "C:/Program Files")) / "Git/bin/bash.exe"
        if os.name != "nt":
            bash = Path(shutil.which("bash") or "/bin/bash")
        if not bash.is_file():
            self.skipTest("Git Bash or bash required")
        origin = "https://example.invalid"
        key = "sb_publishable_loopback_test"
        policy = origin + "/privacy"
        manifest = self.root / "app" / "PrivacyInfo.xcprivacy"
        for endpoint, public, url, expected in [
                ("", "", "", 0), (origin, key, policy, 4), ("http://example.invalid", key, policy, None),
                (origin, "", policy, None), (origin, "private", policy, None),
                (origin, key, "", None), (origin, key, "http://example.invalid/privacy", None)]:
            env = dict(os.environ, SRCROOT=IOS.as_posix(), CONFIGURATION="Release", PLATFORM_NAME="iphonesimulator",
                       SCRIPT_OUTPUT_FILE_0=manifest.as_posix(), HW_SUPABASE_URL=endpoint,
                       HW_SUPABASE_PUBLISHABLE_KEY=public, HW_ACCOUNT_PRIVACY_URL=url)
            result = subprocess.run([bash, "Scripts/prepare-account.sh"], env=env, cwd=IOS, capture_output=True)
            if expected is None:
                self.assertNotEqual(result.returncode, 0)
                self.assertNotIn(key.encode(), result.stderr)
                continue
            self.assertEqual(result.returncode, 0)
            data = plistlib.loads(manifest.read_bytes())
            types = data["NSPrivacyCollectedDataTypes"]
            self.assertEqual(len(types), expected)
            self.assertFalse(data["NSPrivacyTracking"])
            if expected:
                self.assertEqual({item["NSPrivacyCollectedDataType"] for item in types},
                                 {"NSPrivacyCollectedDataType" + t for t in ("Name", "EmailAddress", "UserID", "OtherUserContent")})
                self.assertTrue(all(item["NSPrivacyCollectedDataTypeLinked"] and
                                    not item["NSPrivacyCollectedDataTypeTracking"] and
                                    item["NSPrivacyCollectedDataTypePurposes"] == ["NSPrivacyCollectedDataTypePurposeAppFunctionality"]
                                    for item in types))

    def test_device_release_requires_account_service(self):
        bash = Path(os.environ.get("ProgramFiles", "C:/Program Files")) / "Git/bin/bash.exe"
        if os.name != "nt":
            bash = Path(shutil.which("bash") or "/bin/bash")
        if not bash.is_file():
            self.skipTest("Git Bash or bash required")
        manifest = self.root / "device" / "PrivacyInfo.xcprivacy"
        env = dict(os.environ, SRCROOT=IOS.as_posix(), CONFIGURATION="Release", PLATFORM_NAME="iphoneos",
                   SCRIPT_OUTPUT_FILE_0=manifest.as_posix(), HW_SUPABASE_URL="", HW_SUPABASE_PUBLISHABLE_KEY="",
                   HW_ACCOUNT_PRIVACY_URL="")
        def build():
            return subprocess.run([bash, "Scripts/prepare-account.sh"], env=env, cwd=IOS, capture_output=True)
        self.assertNotEqual(build().returncode, 0)
        self.assertFalse(manifest.exists())
        env.update(HW_SUPABASE_URL="https://example.invalid", HW_SUPABASE_PUBLISHABLE_KEY="sb_publishable_loopback_test")
        self.assertNotEqual(build().returncode, 0)
        env.update(HW_ACCOUNT_PRIVACY_URL="https://example.invalid/privacy")
        self.assertEqual(build().returncode, 0)
        self.assertEqual(manifest.read_bytes(), (IOS / "Handwriting/Resources/Accounts/PrivacyInfo.xcprivacy").read_bytes())

    def test_entry_points_without_apple_sdk(self):
        bash = Path(os.environ.get("ProgramFiles", "C:/Program Files")) / "Git/bin/bash.exe"
        if os.name != "nt":
            bash = Path(shutil.which("bash") or "/bin/bash")
        if not bash.is_file():
            self.skipTest("Git Bash or bash required")
        scripts = self.root / "Scripts"
        scripts.mkdir()
        for filename in ("ci_results.py", "test-apple.sh", "build-simulator.sh"):
            shutil.copyfile(IOS / "Scripts" / filename, scripts / filename)
        app_fixture(self.archive)
        (self.root / "devices.json").write_text(json.dumps({"devices": DEVICES}), encoding="utf-8")
        # Replace Apple-only commands in this temporary process. Each simulator
        # invocation is recorded so a failed iPhone test cannot skip the iPad.
        (self.root / "runner.sh").write_text(r'''set -eu
function python3 { "$PY_EXECUTABLE" "$@"; }
function xcrun {
    if [[ "$1" == simctl ]]; then cat devices.json; fi
}
function xcodebuild {
    echo "$*" >> calls.txt
    if [[ "$*" == *"id=phone"* && "$FAIL_FIRST" == 1 ]]; then return 1; fi
}
function plutil { :; }
function ditto { cp fixture.zip "$6"; }
function shasum { :; }
export -f python3 xcrun xcodebuild plutil ditto shasum
bash Scripts/build-simulator.sh
bash Scripts/test-apple.sh
''', encoding="utf-8", newline="\n")
        import sys
        for fail in ("0", "1"):
            env = dict(os.environ, PY_EXECUTABLE=Path(sys.executable).as_posix(), FAIL_FIRST=fail,
                       HW_TEST_OUTPUT="build/github/tests")
            run = subprocess.run([str(bash), "runner.sh"], capture_output=True, cwd=self.root, env=env, text=True)
            self.assertEqual(run.returncode, int(fail), run.stderr)
            calls = (self.root / "calls.txt").read_text(encoding="utf-8")
            self.assertIn("-configuration Release -destination generic/platform=iOS Simulator", calls)
            self.assertIn("generic/platform=iOS ", calls)
            self.assertIn("id=phone", calls)
            self.assertIn("id=tablet", calls)
            self.assertNotIn("id=disabled", calls)
            self.assertTrue((self.root / "build/github/Handwriting-Simulator.zip").exists())
            (self.root / "calls.txt").unlink()


if __name__ == "__main__":
    unittest.main(verbosity=2)
