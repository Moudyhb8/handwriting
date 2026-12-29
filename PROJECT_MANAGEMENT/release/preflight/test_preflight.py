"""Synthetic files only. No Android build, credentials or production package needed."""
import base64
import hashlib
from pathlib import Path
import struct
import tempfile
import unittest
from zipfile import ZipFile

import preflight as rc

HOME = Path(__file__).resolve().parent
PNG = base64.b64decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+s9b0AAAAASUVORK5CYII=")
MANIFEST = """<manifest xmlns:android="http://schemas.android.com/apk/res/android"
 package="com.handscript.app" android:versionCode="7" android:versionName="1.0.0">
 <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="36"/>
 <uses-permission android:name="android.permission.INTERNET"/>
 <application android:allowBackup="false" android:usesCleartextTraffic="false"/>
</manifest>"""


def elf(align):
    blob = bytearray(120)
    blob[:6] = b"\x7fELF\x02\x01"
    struct.pack_into("<Q",blob,32,64)
    struct.pack_into("<HH",blob,54,56,1)
    struct.pack_into("<I",blob,64,1)
    struct.pack_into("<Q",blob,112,align)
    return bytes(blob)


def fixture_archive(path, bundle, align=16384, extra=None):
    with ZipFile(path,"w") as archive:
        if bundle:
            archive.writestr("BundleConfig.pb",b"fixture")
        archive.writestr(("base/manifest/" if bundle else "")+"AndroidManifest.xml",MANIFEST)
        archive.writestr(("base/dex/" if bundle else "")+"classes.dex",b"dex\nfixture")
        archive.writestr(("base/" if bundle else "")+"lib/arm64-v8a/libmlkit_google_ocr_pipeline.so",elf(align))
        if extra:
            archive.writestr(*extra)


class PackageTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory(dir=HOME)
        self.addCleanup(temp.cleanup)
        self.folder = Path(temp.name)
        for doc in rc.DOCS:
            (self.folder/doc).write_text("Fixture",encoding="utf-8")
        (self.folder/"manifest.xml").write_text(MANIFEST,encoding="utf-8")
        (self.folder/"mapping.txt").write_text("# compiler: R8\nExample -> a:",encoding="utf-8")
        for lang in rc.LANGUAGES:
            path = self.folder/"screens"/lang
            path.mkdir(parents=True)
            (path/"01-home.png").write_bytes(PNG)
        (self.folder/"screens/index.md").write_text("de/01-home.png en/01-home.png",encoding="utf-8")
        fixture_archive(self.folder/rc.BUNDLE,True)
        fixture_archive(self.folder/rc.APK,False)
        self.hashfile = self.folder/rc.HASHES
        self.refresh()

    def refresh(self):
        self.hashfile.write_text("\n".join(
            hashlib.sha256(path.read_bytes()).hexdigest()+"  "+path.relative_to(self.folder).as_posix()
            for path in self.folder.rglob("*") if path.is_file() and path!=self.hashfile),encoding="utf-8")

    def check(self, **args):
        return rc.verify(self.folder,7,"1.0.0",**args)

    def test_inventory_read_only(self):
        before = self.hashfile.read_bytes()
        files = self.check()
        self.assertEqual(len(files),len(rc.REQUIRED)+2)
        self.assertEqual(before,self.hashfile.read_bytes())

    def test_checksum_preview_does_not_issue_manifest(self):
        self.hashfile.unlink()
        self.assertTrue(self.check(preview=True))
        self.assertFalse(self.hashfile.exists())
        with self.assertRaisesRegex(rc.CheckError,"missing"):
            self.check()

    def test_each_artifact_required(self):
        for name in rc.REQUIRED:
            path = self.folder/name
            data = path.read_bytes()
            path.unlink()
            with self.assertRaisesRegex(rc.CheckError,"missing"):
                self.check()
            path.write_bytes(data)

    def test_unlisted_feedback_never_packaged(self):
        (self.folder/"private-fixture.csv").write_bytes(b"fixture")
        with self.assertRaisesRegex(rc.CheckError,"^unexpected file$"):
            self.check()

    def test_checksum_mismatch_or_missing(self):
        (self.folder/"PILOT.md").write_text("changed",encoding="utf-8")
        with self.assertRaisesRegex(rc.CheckError,"mismatching"):
            self.check()
        self.refresh()
        self.hashfile.write_text(self.hashfile.read_text().splitlines()[0],encoding="utf-8")
        with self.assertRaisesRegex(rc.CheckError,"incomplete"):
            self.check()

    def test_duplicate_and_invalid_checksum(self):
        hashes = self.hashfile.read_text()
        for change in (hashes+"\n"+hashes, "invalid", "0"*64+"  ../unlisted"):
            with self.assertRaises(rc.CheckError):
                rc.compare(change, self.check())

    def test_version_permissions_and_flags(self):
        for a,b in (('versionCode="7"','versionCode="8"'),("com.handscript.app","com.handscript.app.debug"),
                    ("INTERNET","CAMERA"),('allowBackup="false"','allowBackup="true"'),
                    ("36","35"),("<application","<application android:testOnly=\"true\"")):
            with self.assertRaises(rc.CheckError):
                rc.manifest(MANIFEST.replace(a,b).encode(),7,"1.0.0")

    def test_both_languages_required(self):
        (self.folder/"screens/de/01-home.png").unlink()
        with self.assertRaisesRegex(rc.CheckError,"missing de"):
            self.check()

    def test_index_and_language(self):
        (self.folder/"screens/index.md").write_text("de/01-home.png",encoding="utf-8")
        self.refresh()
        with self.assertRaisesRegex(rc.CheckError,"gallery"):
            self.check()

    def test_bad_mapping(self):
        (self.folder/"mapping.txt").write_text("placeholder",encoding="utf-8")
        self.refresh()
        with self.assertRaisesRegex(rc.CheckError,"mapping"):
            self.check()

    def test_misaligned_or_mismatched_library(self):
        for align,message in ((4096,"alignment"),(32768,"different native")):
            fixture_archive(self.folder/rc.APK,False,align)
            self.refresh()
            with self.assertRaisesRegex(rc.CheckError,message):
                self.check()

    def test_unexpected_embedded_files_and_masked_output(self):
        for name,data,reason in (("assets/input.pdf",b"fixture","private"),
                ("../fixture",b"fixture","archive entry"),
                ("assets/text.txt", b"storePassword="+b"fictional-marker","sensitive marker")):
            fixture_archive(self.folder/rc.BUNDLE, True,extra=(name,data))
            self.refresh()
            with self.assertRaisesRegex(rc.CheckError,reason) as error:
                self.check()
            self.assertNotIn("fictional-marker",str(error.exception))


if __name__ == "__main__":
    unittest.main()
