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
    return {"root","file","database","sharedpref","external","device_root","device_file",
            "device_database","device_sharedpref"} <= domains and not parent.findall("include")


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
    check("Legacy backup excludes all nine storage domains",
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
    check("Export share grants read access only", "FLAG_GRANT_READ_URI_PERMISSION" in kt("StudioModel")
          and "FLAG_GRANT_WRITE_URI_PERMISSION" not in kt("StudioModel"))
    check("External sources, picker targets and all share items validated",
          has(kt("ExternalFiles"), 'substringAfterLast', 'uri.scheme == "content"', 'provider.isNotBlank()',
              '!provider.equals("$packageName.fileprovider"', "it is Uri && isExternalDocument(it)",
              "sources.size in 1..max") and kt("Studio").count("context.sharedDocuments(")==2
          and kt("StudioModel").count("require(app.isExternalDocument(uri))")==2
          and "require(context.isExternalDocument(source))" in kt("WorksheetImages"))
    check("Input snapshot bounds, stale cleanup, scoped release",
          has(kt("WorksheetImages"),"MAX_PAGES = 6", "MAX_BYTES = 16L", "require(total <= MAX_BYTES)",
              'source.authority!=context.packageName+".fileprovider"', 'path.first()!="worksheets"',
              'sheet_[0-9]+[.]pdf', 'revokeUriPermission')
          and has(kt("StudioModel"),"discardWorksheet(uri)","clearAbandonedFiles(app.cacheDir)")
          and has(kt("TemporaryFiles"),"it.lastModified() < cutoff", "pattern.matches(it.name)",
                  "it.isFile","86_400_000L"))
    check("Cancelled image, PDF and picker handoffs release unclaimed copies",
          has(kt("TemporaryFiles"),"pending = it", "accept(result)","pending?.let(discard)")
          and kt("WorksheetPicker").count("deliverTemporary(")==2 and "deliverTemporary(" in kt("StudioModel"))
    check("Profile import bounded, private stored revisions and validated identifiers",
          has(kt("TraceProfile"), "1_048_576", "1..512","budget>=0","validLabel(label)")
          and has(kt("HandwritingProfileStore"),"context.filesDir", "require(valid.matches(id))",
                  "require(valid.matches(profileId))","tmp.delete()"))
    check("PDF worker checks encryption, pages, parse budget and deadline",
          has(kt("PdfWorker"),"!doc.isEncrypted", "doc.numberOfPages in 1..50", "remaining >= 0",
              "withTimeoutOrNull(20000)"))
    check("Session uses Keystore and binds data to origin",
          has(kt("SessionVault"), "AndroidKeyStore", "AES/GCM/NoPadding", "updateAAD(origin", "MODE_PRIVATE"))
    auth = kt("AuthRepository")
    restore = auth.split("suspend fun restoreSession()", 1)[1].split("suspend fun forRequest", 1)[0]
    retire = auth.split("fun validRecord()", 1)[1].split("suspend fun complete", 1)[0]
    finish = auth.split("fun finishLink(", 1)[1].split("suspend fun changePassword", 1)[0]
    check("No redirects, bounded Auth body, expired verifier retired",
          has(auth,"followRedirects(false)","followSslRedirects(false)","source.request(MAX_AUTH_BYTES + 1)") and
          has(restore,"val record = try { validRecord()", "val stored = record.session",
              "val pending = record.pending", "finishLink(record, pending)") and
          has(retire, "now() - link.created in 0L..3600L", "StoredAuth(record.session)", "vault.write(cleaned)"))
    check("Interrupted callback verifies identity and expiry before promoting a session",
          has(finish, "candidate.expiresAtEpochSec <= now()", "!matches(pending, candidate)",
              "verify(candidate)", "!matches(pending, checked)", "save(checked)") and
          finish.index("verify(candidate)") < finish.index("!matches(pending, checked)") < finish.index("save(checked)"))
    check("Deletion confirmed before local session retirement",
          auth.index('call("delete-account"') < auth.index('require(reply["deleted"] == JsonPrimitive(true))')
          < auth.rindex("save()") and has(kt("Account"),"Delete permanently","Endgültig löschen"))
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
    check("AI disclosure, uncertainty, rejection and manual confirmation",
          has(kt("LunaUI"),"if(!r.usable)", "c.reading.usable", "r.uncertain","Confirm label","Send now")
          and "!candidate.reading.usable" in flow and has(kt("Profiles"), "Unterschriften","signatures")
          and has(kt("Editor"),"KI-Antworten", "ReportButton(vm,it)"))
    check("Cloud notices linked in both languages",
          has(kt("Welcome"),'tr("luna-de.txt","luna-en.txt")','PrivacyNotice()')
          and all(has(read(MAIN/f"assets/luna-{lang}.txt"),"Supabase","OpenAI","ML Kit","24",label)
                  for lang,label in (("de","Konto löschen"),("en","Delete account"))))
    migrations = ROOT/"supabase/migrations"
    sql = read(migrations/"20261226010000_luna.sql").lower()
    check("Usage, runs and reports reference parent with cascading delete", all(
        re.search(r'create table public\.'+table+r'\s*\([^;]*references '+target+r'\(id\) on delete cascade',sql)
        for table,target in (("ai_usage","auth.users"),("ai_runs","auth.users"),("ai_reports","public.ai_runs"))))
    check("Migration enables RLS for all AI tables", all(
        "alter table public."+table+" enable row level security" in sql
        for table in ("ai_usage","ai_runs","ai_reports","ai_budget","ai_daily_cost")))
    all_sql = "\n".join(read(p).lower() for p in sorted(migrations.glob("*.sql")))
    tables = set(re.findall(r"create table public\.(\w+)\s*\(",all_sql))
    check("RLS enabled for every declared public table",len(tables)>=11 and all(
        "alter table public."+table+" enable row level security" in all_sql
        and "alter table public."+table+" disable row level security" not in all_sql for table in tables))
    check("Auth, profile, reservation and optional Play record cascade chains",
          all(re.search(r'create table public\.'+table+r'\s*\([^;]*references '+target+r'\(\w+\) on delete cascade',all_sql)
              for table,target in (("profiles","auth.users"),("account_settings","auth.users"),
              ("play_accounts","auth.users"),("play_checks","public.play_accounts"),
              ("play_bindings","public.play_accounts"),("play_delivery","public.play_bindings"))))
    check("Request hash scoped to account, Android random request IDs",
          has(all_sql,"ai_runs(owner,request_hash)","reserve_ai_once") and
          has(kt("RemoteAiSolver"),'header("Idempotency-Key", UUID.randomUUID().toString())',
              'src.request(250001)'))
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
