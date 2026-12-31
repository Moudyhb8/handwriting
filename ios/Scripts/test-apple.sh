#!/usr/bin/env bash
# Creates one result bundle per simulator, including the PDF comparison and UI screenshots.
set -euo pipefail
cd "$(dirname "$0")/.."
if ! command -v xcodebuild >/dev/null || ! xcrun --sdk iphonesimulator --show-sdk-path >/dev/null; then
    echo "Installiere Xcode mit einem iOS-Simulator und wähle Xcode als aktives Entwicklerwerkzeug." >&2
    exit 1
fi
plutil -lint Handwriting.xcodeproj/project.pbxproj Handwriting/Info.plist Handwriting/Resources/PrivacyInfo.xcprivacy Handwriting/Resources/Accounts/PrivacyInfo.xcprivacy Handwriting/Resources/*.lproj/InfoPlist.strings
project=( -project Handwriting.xcodeproj -scheme Handwriting -configuration Debug )
out="${HW_TEST_OUTPUT:-build/$(date +%Y%m%d-%H%M%S)}"
mkdir -p "$out"
xcodebuild "${project[@]}" -destination 'generic/platform=iOS' -derivedDataPath "$out/device" CODE_SIGNING_ALLOWED=NO build
xcrun simctl list devices available -j > "$out/devices.json"
python3 Scripts/ci_results.py targets "$out/devices.json" > "$out/targets.txt"
if [[ ! -s "$out/targets.txt" ]]; then
    echo "Bitte einen iPhone- oder iPad-Simulator ab iOS 17 in Xcode anlegen." >&2
    exit 1
fi
failed=0
while read -r family device; do
    echo "Simulator: $family"
    xcodebuild "${project[@]}" -destination "platform=iOS Simulator,id=$device" -destination-timeout 120 \
        -derivedDataPath "$out/simulator" -resultBundlePath "$out/$family.xcresult" \
        -parallel-testing-enabled NO -maximum-concurrent-test-simulator-destinations 1 test </dev/null || failed=1
done < "$out/targets.txt"
echo "$out"
if [[ $(wc -l < "$out/targets.txt") -lt 2 ]]; then
    echo "Die zweite Gerätefamilie fehlt. Lege iPhone und iPad im Simulator an." >&2
    failed=1
fi
exit "$failed"
