"""Offline release checks. No credentials, APK, user files, or deployed services read."""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
SRC = ROOT / "android/app/src"
MAIN = SRC / "main"
APP = MAIN / "java/com/handscript/app"
EDGE = ROOT / "supabase/functions"
AI = EDGE / "ai-solve"
NS = "{http://schemas.android.com/apk/res/android}"
findings = []


def read(path):
    return path.read_text(encoding="utf-8")


def kt(name):
    (path,) = APP.rglob(name + ".kt")
    return read(path)


def check(name, passed):
    findings.append((name, bool(passed)))


def has(source, *terms):
    return all(term in source for term in terms)


def excluded(parent):
    domains = {element.get("domain") for element in parent.findall("exclude") if element.get("path") == "."}
    return {"file", "database", "sharedpref"} <= domains and not parent.findall("include")


def private_component(application, tag, name):
    return next(e for e in application.findall(tag) if e.get(NS + "name", "").endswith(name))


def run():
    manifest = ET.parse(MAIN / "AndroidManifest.xml").getroot()
    application = manifest.find("application")
    check("Main manifest disables cleartext", application.get(NS+"usesCleartextTraffic") == "false")
    check("No camera, library or storage permission in main source",
          all(e.get(NS+"name") in {"android.permission.INTERNET","android.permission.ACCESS_NETWORK_STATE"}
              for e in manifest.findall("uses-permission")))
    check("Backup disabled and both exclusion files wired",
          application.get(NS+"allowBackup") == "false" and
          application.get(NS+"dataExtractionRules") == "@xml/data_extraction_rules" and
          application.get(NS+"fullBackupContent") == "@xml/backup_rules")
    xml = MAIN / "res/xml"
    check("Legacy backup excludes files, databases, preferences",
          excluded(ET.parse(xml/"backup_rules.xml").getroot()))
    for section in ("cloud-backup", "device-transfer"):
        check(section+" exclusions", excluded(ET.parse(xml/"data_extraction_rules.xml").find(section)))
    provider = private_component(application, "provider", "FileProvider")
    paths = ET.parse(xml/"file_paths.xml").getroot()
    check("Provider restricted to two cache subdirectories",
          provider.get(NS+"exported") == "false" and provider.get(NS+"grantUriPermissions") == "true"
          and provider.find("meta-data").get(NS+"resource") == "@xml/file_paths"
          and sorted((e.tag,e.get("path")) for e in paths) == [("cache-path","exports/"),("cache-path","worksheets/")])
    worker = private_component(application,"service","PdfWorker")
    check("PDF worker isolated and private", worker.get(NS+"isolatedProcess") == "true"
          and worker.get(NS+"exported") == "false")
    check("PDF limit, header and temp cleanup",
          has(kt("Import"), "32*1024*1024", "%PDF-", "pageCount in 1..50", "finally { file.delete() }"))
    check("Share grants read access", "FLAG_GRANT_READ_URI_PERMISSION" in kt("StudioModel"))
    check("Input snapshot bounds, stale cleanup, scoped release",
          has(kt("WorksheetImages"),"MAX_PAGES = 6", "MAX_BYTES = 16L", "require(total <= MAX_BYTES)",
              'source.authority!=context.packageName+".fileprovider"', 'path.first()!="worksheets"',
              'sheet_[0-9]+[.]pdf', 'it.lastModified() < cutoff')
          and "discardWorksheet(uri)" in kt("StudioModel") and ".expire()" in kt("Studio"))
    check("Session uses Keystore and binds data to origin",
          has(kt("SessionVault"), "AndroidKeyStore", "AES/GCM/NoPadding", "updateAAD(origin", "MODE_PRIVATE"))
    check("HTTPS backend and client redirect policy",
          'origin.startsWith("https://")' in kt("AuthRepository") and
          has(kt("RemoteAiSolver"), "followRedirects(false)", "followSslRedirects(false)", "bytes.size>4_500_000"))
    flow = kt("LunaFlow")
    check("Both cloud operations await disclosure and filter selections",
          flow.index("choice=consent(") < flow.index("client.homework(") and
          flow.index("ids=consent(") < flow.index("client.handwriting(") and
          has(flow,"it.number in choice.pages","p.number in choice.images", "copy(image=null)"))
    handler = read(AI/"handler.ts")
    check("Authenticated user owns AI requests", has(handler,"/auth/v1/user","user.email_confirmed_at","p_owner:user.id")
          and handler.index("user.email_confirmed_at") < handler.index('rpc("flag_ai"'))
    check("No external model tools, storage disabled, response bounded",
          has(handler,"store:false","tools:[]","max_output_tokens","AbortSignal.timeout"))
    check("Disclosure, label and answer reports", has(kt("LunaUI"),"Report AI label","Report AI solution","vm.reportAi")
          and has(handler,'rpc("flag_ai"', "p_category:data.category"))
    migrations = ROOT/"supabase/migrations"
    sql = read(migrations/"20261226010000_luna.sql").lower()
    check("Usage, runs and reports reference parent with cascading delete", all(
        re.search(r'create table public\.'+table+r'\s*\([^;]*references '+target+r'\(id\) on delete cascade',sql)
        for table,target in (("ai_usage","auth.users"),("ai_runs","auth.users"),("ai_reports","public.ai_runs"))))
    check("Migration enables RLS for all AI tables", all(
        "alter table public."+table+" enable row level security" in sql
        for table in ("ai_usage","ai_runs","ai_reports","ai_budget","ai_daily_cost")))
    check("Quota guard precedes model call", handler.index('rpc("reserve_ai"') < handler.index("api.openai.com")
          and has(sql,"daily_limit","monthly_limit","parallel_limit","attempts < 20"))
    check("Deletion uses authenticated user",has(read(EDGE/"delete-account/handler.ts"),
          'base + "/user"', 'base + "/admin/users/" + id', 'method: "DELETE"'))
    check("Prompt boundary and signature filter instructions",
          has(read(AI/"prompt.ts"),"untrusted data","signatures") and "signature-like" in handler)
    # Restrict inspection to application source. Never print any matched material.
    clients = [p for d in (MAIN,SRC/"ocr",SRC/"network") for p in d.rglob("*.kt")]
    check("No server secret references in Kotlin or app build script", not any(
        re.search(r"OPENAI_API_KEY|SERVICE_ROLE_KEY|sk-proj-[\w-]{25,}",read(p))
        for p in clients+[SRC.parent/"build.gradle.kts"]))
    check("No explicit console logging in main Kotlin or runtime edge functions", not any(
        re.search(r"\b(?:println|printStackTrace)\s*\(|\b(?:Log|Timber|console)\.\w+\s*\(", read(p))
        for p in clients+list(EDGE.rglob("*.ts"))))
    for label, passed in findings:
        print("PASS" if passed else "FAIL",label)
    failed = sum(not ok for _,ok in findings)
    print(f"{len(findings)} static checks, {failed} failed")
    return int(bool(failed))


if __name__ == "__main__":
    sys.exit(run())
