#!/bin/bash
# Called by the app target. Do not echo build settings, credentials or URLs.
set -eu
fail() { printf '%s\n' "error: $1" >&2; exit 1; }
endpoint="${HW_SUPABASE_URL:-}"
key="${HW_SUPABASE_PUBLISHABLE_KEY:-}"
policy="${HW_ACCOUNT_PRIVACY_URL:-}"
source="$SRCROOT/Handwriting/Resources/PrivacyInfo.xcprivacy"
if [[ "${PLATFORM_NAME:-}" == iphoneos && "$CONFIGURATION" == Release && ( -z "$endpoint" || -z "$key" ) ]]; then
    fail "Device releases require a configured account service and a public privacy policy."
fi
if [[ -n "$endpoint" || -n "$key" ]]; then
    [[ "$endpoint" =~ ^https://[a-zA-Z0-9.-]+(:[0-9]+)?/?$ ]] || fail "Set HW_SUPABASE_URL to the HTTPS project origin."
    [[ "$key" =~ ^sb_publishable_[a-zA-Z0-9_-]{9,241}$ ]] || fail "Only a Supabase publishable key is allowed in the app."
    if [[ "$CONFIGURATION" == Release || -n "$policy" ]]; then
        [[ "$policy" =~ ^https://[a-zA-Z0-9.-]+/[^[:space:]?#]*$ ]] || fail "Set HW_ACCOUNT_PRIVACY_URL to a public HTTPS privacy page."
    fi
    source="$SRCROOT/Handwriting/Resources/Accounts/PrivacyInfo.xcprivacy"
fi
mkdir -p "$(dirname "$SCRIPT_OUTPUT_FILE_0")"
cp "$source" "$SCRIPT_OUTPUT_FILE_0"
