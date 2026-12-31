"""Optional read-only Supabase config comparison. Only fixed non-secret fields leave memory."""
import argparse
import json
from pathlib import Path
import subprocess
import sys
import tempfile

sys.path.insert(0, str(Path(__file__).resolve().parents[2] /
                       "PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/scripts"))
from mail_settings import REF, routes


FIELDS = {
    "auth.minimum_password_length": int,
    "auth.enable_signup": bool,
    "auth.enable_anonymous_sign_ins": bool,
    "auth.email.enable_signup": bool,
    "auth.email.enable_confirmations": bool,
    "auth.email.double_confirm_changes": bool,
    "auth.email.secure_password_change": bool,
}


def compare(cli, flag):
    # Distinct local reference values let us observe both true and false responses
    # without inferring an unchanged value from an absent or unmanaged setting.
    with tempfile.TemporaryDirectory() as work:
        folder = Path(work) / "supabase"
        folder.mkdir()
        (folder / "config.toml").write_text(f"""
project_id = "handwriting-read"
[auth]
minimum_password_length = {23 if flag else 24}
enable_signup = {str(flag).lower()}
enable_anonymous_sign_ins = {str(flag).lower()}
additional_redirect_urls = ["https://mail.invalid/callback"]
[auth.email]
enable_signup = {str(flag).lower()}
enable_confirmations = {str(flag).lower()}
double_confirm_changes = {str(flag).lower()}
secure_password_change = {str(flag).lower()}
""", encoding="utf-8")
        result = subprocess.run(
            [cli, "config", "diff", "--project-ref", REF, "--workdir", work, "--output-format", "json"],
            cwd=work, capture_output=True, timeout=60, check=True,
        )
        observed = {}
        for item in json.loads(result.stdout)["changes"]:
            if item.get("masked"):
                continue
            name, value = ".".join(item["path"]), item.get("remote")
            if name in FIELDS and type(value) is FIELDS[name]:
                observed[name] = value
            if name == "auth.additional_redirect_urls":
                observed.update(routes(value))
        return observed


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cli", required=True, help="Path to the authorized Supabase CLI")
    args = parser.parse_args()
    values = dict.fromkeys(FIELDS)
    for flag in (True, False):
        for key, value in compare(args.cli, flag).items():
            if values.get(key) is not None and values[key] != value:
                raise RuntimeError("Configuration changed during read")
            values[key] = value
    print(json.dumps({"method": "Supabase CLI config diff, read only", **values}, indent=2))


if __name__ == "__main__":
    try:
        main()
    except Exception:
        raise SystemExit("Read-only comparison unavailable. Verify local CLI access.") from None
