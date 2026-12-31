"""Read-only project check. Print only allow-listed booleans and numeric limits."""
from pathlib import Path
import argparse
import http.client
import json
import os
import subprocess
import tempfile

REF = "rxdujzuesgdrbpaaztwu"
BASE = Path(__file__).resolve().parents[1]
ROUTES = ("confirm", "reset", "email")


def routes(values):
    if isinstance(values, str):
        values = [value.strip() for value in values.split(",")]
    if not isinstance(values, list):
        return {}
    return {"redirect_" + path: "com.handscript.app.auth://callback/" + path in values for path in ROUTES}


def from_cli(cli):
    # The standalone CLI compares a minimal local TOML without writing remote data to disk.
    with tempfile.TemporaryDirectory(dir=BASE, prefix="mail-read-") as tmp:
        folder = Path(tmp) / "supabase"
        folder.mkdir()
        (folder / "config.toml").write_text(
            'project_id = "auth02-read"\n[auth.email.smtp]\nenabled = false\nhost = "mail.invalid"\nport = 587\n',
            encoding="utf8")
        result = subprocess.run([cli, "config", "diff", "--project-ref", REF, "--workdir", tmp,
                                 "--output-format", "json"], capture_output=True, timeout=60, cwd=tmp)
        if result.returncode:
            raise RuntimeError()
        data = json.loads(result.stdout)
    fields = {"method": "CLI config diff", "smtp_host_set": None}
    for obj in data["changes"]:
        p = ".".join(obj["path"])
        remote = obj.get("remote")
        if p == 'auth.additional_redirect_urls':
            fields.update(routes(remote))
        if p == 'auth.email.enable_confirmations' and isinstance(remote, bool):
            fields["confirmations"] = remote
        if p == 'auth.site_url' and isinstance(remote, str):
            fields["site_localhost_3000"] = remote == 'http://localhost:3000'
        if p == 'auth.email.smtp.host' and not obj.get("masked"):
            fields["smtp_host_set"] = bool(remote)
    if any('smtp' in str(item) and 'host' in str(item) for item in data["unmanaged"]):
        fields['smtp_host_set'] = None
        fields['smtp_host_unmanaged'] = True
    return fields


def from_api():
    # A pre-authorized environment only. Fixed host, verified TLS, no redirection.
    key = os.environ.get('SUPABASE_ACCESS_TOKEN')
    if not key:
        raise RuntimeError()
    client = http.client.HTTPSConnection('api.supabase.com', timeout=20)
    try:
        client.request('GET', f'/v1/projects/{REF}/config/auth', headers={"Authorization": "Bearer " + key})
        response = client.getresponse()
        if response.status != 200:
            raise RuntimeError()
        settings = json.loads(response.read(1024 * 1024))
    finally:
        client.close()
    fields = {"method": "Management API GET", "smtp_host_set": None}
    if "smtp_host" in settings:
        fields["smtp_host_set"] = bool(settings["smtp_host"])
    for name in ('smtp_port', 'smtp_max_frequency', 'rate_limit_email_sent'):
        if str(settings.get(name)).isdigit():
            fields[name] = int(settings[name])
    if type(settings.get('mailer_autoconfirm')) is bool:
        fields["confirmations"] = not settings['mailer_autoconfirm']
    if type(settings.get('mailer_secure_email_change_enabled')) is bool:
        fields['double_confirm'] = settings['mailer_secure_email_change_enabled']
    fields.update(routes(settings.get('uri_allow_list')))
    return fields


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    group = parser.add_mutually_exclusive_group(required=True)
    group.add_argument('--cli', help='Path to authorized Supabase CLI')
    group.add_argument('--api', action='store_true', help='Only with an approved existing API session')
    args = parser.parse_args()
    try:
        result = from_api() if args.api else from_cli(args.cli)
    except Exception:
        raise SystemExit('Auth metadata unavailable. No remote write. Check read permission and client version.') from None
    print(json.dumps(result, indent=2))
