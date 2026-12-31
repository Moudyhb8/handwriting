"""Verify password storage and account management in Auth02 only. No account data is printed."""
from pathlib import Path
import re
import secrets
import sys
from uuid import UUID

sys.path.insert(0, str(Path(__file__).resolve().parents[2] /
                       "PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/scripts"))
from lab import EDGE, ORIGIN, ensure, own, settings, sql
from lab_accounts import auth, fail, login, pkce, request
from lab_faults import TEST, worker


def pass_check(ok, label):
    ensure(ok, label)
    print("PASS", label, flush=True)


def check_storage(first, second):
    # Both accounts received the same random password. Ask PostgreSQL for booleans
    # only. Neither plaintext nor a digest is passed in the query or returned.
    result = sql(f"""
        select count(*) = 2
          and count(encrypted_password) = 2
          and bool_and(encrypted_password ~ '^[$]2[aby][$][0-9]{{2}}[$][./A-Za-z0-9]{{53}}$')
          and count(distinct substring(encrypted_password from 8 for 22)) = 2
        from auth.users where id in ('{first}', '{second}');
    """)
    pass_check(result == "t", "Supabase Auth stored two bcrypt records with distinct salts")
    pass_check(sql("""
        select not has_column_privilege('authenticated', 'auth.users', 'encrypted_password', 'select')
           and not has_column_privilege('anon', 'auth.users', 'encrypted_password', 'select');
    """) == "t", "Neither application role may read the password column")


def access(session):
    return session["access_token"]


def refresh(session, expected=(200,)):
    return auth("token?grant_type=refresh_token", {"refresh_token": session["refresh_token"]},
                expected=expected)


def check_revoked(session):
    refresh(session, expected=fail)
    for table in ("profiles", "account_settings"):
        ensure(request(ORIGIN + "/rest/v1/" + table, token=access(session)) == [])


def check_profiles(session, other, first, second):
    token = access(session)
    auth("user", {"data": {"display_name": "Lab 14", "language": "en", "plan": "pro"}},
         method="PUT", token=token)
    for table, key, field, target in [
        ("profiles", "id", "display_name", "Lab 14"),
        ("account_settings", "user_id", "language", "en"),
    ]:
        url = ORIGIN + "/rest/v1/" + table
        request(url, expected=(401, 403))
        for owner, foreign, uid in [(session, other, first), (other, session, second)]:
            row = url + "?" + key + "=eq." + uid
            ensure(request(row, token=access(foreign)) == [])
            ensure(request(row, {field: "de"}, method="PATCH", token=access(foreign)) == [])
            request(row, method="DELETE", token=access(owner), expected=(403,))
            visible = request(url, token=access(owner))
            ensure(len(visible) == 1 and visible[0][key] == uid)
            if uid == first:
                ensure(visible[0][field] == target)
    pass_check(sql(f"select (public.play_entitlement('{first}', 'license-test')->>'plan')='free'") == "t",
               "Profile and language synchronized, cross-account reads/writes denied, plan unchanged")


def check_password_policy(email, password, session, uid):
    # This GoTrue worker is temporary. It shares the local Auth02 DB, not the
    # running service's configuration. The regular entrypoint remains unchanged.
    with worker(GOTRUE_SECURITY_UPDATE_PASSWORD_REQUIRE_CURRENT_PASSWORD="true",
                GOTRUE_SECURITY_UPDATE_PASSWORD_REQUIRE_REAUTHENTICATION="true"):
        changed = secrets.token_urlsafe(32)
        for check in ({}, {"current_password": secrets.token_urlsafe(32)}):
            request(TEST + "/user", {"password": changed, **check}, method="PUT",
                    token=access(session), expected=(400, 422))
        request(TEST + "/user", {"password": changed, "current_password": password},
                method="PUT", token=access(session))
        login(email, password, denied=True)
        pass_check(login(email, changed)["user"]["id"] == uid,
                   "Strict GoTrue policy denied missing/wrong current_password and accepted a valid change")
        # check_profiles changed the preference from German to English.
        recovery = pkce(email, changed, "en", "recovery")
        request(EDGE + "/functions/v1/delete-account", {}, token=access(recovery), expected=(403,))
        reset = secrets.token_urlsafe(32)
        request(TEST + "/user", {"password": reset}, method="PUT", token=access(recovery))
        login(email, changed, denied=True)
        fresh = login(email, reset)
        pass_check(fresh["user"]["id"] == uid,
                   "Recovery with PKCE allowed a reset without the old password and could not delete")
        return fresh, reset


def exercise(emails):
    password = secrets.token_urlsafe(32)
    first_mail, second_mail = emails
    auth("signup", {"email": first_mail, "password": password[:7]}, expected=(400, 422))
    pass_check(sql(f"select not exists (select 1 from auth.users where email='{first_mail}')") == "t",
               "Seven-character password rejected without creating an account")
    a = pkce(first_mail, password, "de")
    b = pkce(second_mail, password, "en")
    for session in (a, b):
        ensure("encrypted_password" not in session["user"])
        ensure("encrypted_password" not in auth("user", token=access(session)))
    first, second = [str(UUID(x["user"]["id"])) for x in (a, b)]
    check_storage(first, second)
    check_profiles(a, b, first, second)

    active = login(first_mail, password)
    auth("logout?scope=others", {}, token=access(active), expected=(200, 204))
    check_revoked(a)
    rotated = refresh(active)
    pass_check(rotated["user"]["id"] == first and rotated["refresh_token"] != active["refresh_token"],
               "Logout of other sessions revoked access to both tables, current refresh rotated")

    changed = secrets.token_urlsafe(32)
    auth("user", {"password": changed, "current_password": password}, method="PUT", token=access(rotated))
    login(first_mail, password, denied=True)
    fresh = login(first_mail, changed)
    pass_check(fresh["user"]["id"] == first,
               "PUT with current_password accepted, new password accepted, previous password rejected")
    fresh, changed = check_password_policy(first_mail, changed, fresh, first)
    endpoint = EDGE + "/functions/v1/delete-account"
    request(endpoint, {}, expected=(401,))
    request(endpoint, {}, token=access(a), expected=(401, 403))
    for session, uid, other_id, mail, secret in [
        (fresh, first, second, first_mail, changed),
        (login(second_mail, password), second, first, second_mail, password),
    ]:
        ensure(session["user"]["id"] == uid)
        ensure(request(endpoint, {"id": other_id}, token=access(session)) == {"deleted": True})
        login(mail, secret, denied=True)
        check_revoked(session)
        ensure(sql(f"""
            select not exists (select 1 from auth.users where id='{uid}')
               and not exists (select 1 from auth.sessions where user_id='{uid}')
               and not exists (select 1 from auth.refresh_tokens where user_id='{uid}')
               and not exists (select 1 from auth.identities where user_id='{uid}')
               and not exists (select 1 from public.profiles where id='{uid}')
               and not exists (select 1 from public.account_settings where user_id='{uid}');
        """) == "t")
        if uid == first:
            ensure(auth("user", token=access(b))["id"] == second)
    print("PASS Only current accounts deleted, identities, sessions, refresh tokens, profiles and settings removed")


def run():
    # Use only the labelled, isolated services. Never seed or reset an existing fixture registry.
    key = settings()["SERVICE_ROLE_KEY"]
    config = dict(item.split("=", 1) for item in own("auth")["Config"]["Env"] if "=" in item)
    ensure(config.get("GOTRUE_SMTP_HOST") == "mail" and config.get("GOTRUE_SMTP_PORT") == "1025")
    ensure(config.get("GOTRUE_MAILER_AUTOCONFIRM") == "false")
    ensure(int(config["GOTRUE_PASSWORD_MIN_LENGTH"]) >= 8)
    own("mail")
    emails = ["auth02-accounts14-" + secrets.token_hex(16) + "@example.com" for _ in range(2)]
    for email in emails:
        ensure(re.fullmatch(r"auth02-accounts14-[a-f0-9]{32}@example[.]com", email))
        ensure(sql(f"select not exists (select 1 from auth.users where email='{email}')") == "t")
    try:
        exercise(emails)
    finally:
        # A failed run can leave an unconfirmed disposable identity. Never match by a prefix.
        for email in emails:
            remaining = sql(f"select id from auth.users where email='{email}'")
            if remaining:
                path = "admin/users/" + str(UUID(remaining))
                account = auth(path, token=key)
                ensure(account["id"] == remaining and account["email"] == email)
                auth(path, method="DELETE", token=key, expected=(200, 204))
    print("PASS No test identities left from this run. No external email or model calls.")


if __name__ == "__main__":
    try:
        run()
    except Exception as error:
        # Never display raw provider errors, account data, SQL, links or tokens.
        import traceback
        location = [frame.lineno for frame in traceback.extract_tb(error.__traceback__)
                    if frame.filename == __file__]
        raise SystemExit(f"FAIL {type(error).__name__} at account_lifecycle.py line {location[-1]}") from None
