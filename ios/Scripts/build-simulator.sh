#!/usr/bin/env bash
# Build the app target in Release without the unit/UI test bundles.
set -euo pipefail
cd "$(dirname "$0")/.."
out="build/github"
app="$out/derived/Build/Products/Release-iphonesimulator/Handwriting.app"
archive="$out/Handwriting-Simulator.zip"
mkdir -p "$out"
xcodebuild -version
xcrun --sdk iphonesimulator --show-sdk-version
xcodebuild -project Handwriting.xcodeproj -scheme Handwriting -configuration Release \
    -destination 'generic/platform=iOS Simulator' -derivedDataPath "$out/derived" \
    ARCHS=arm64 ONLY_ACTIVE_ARCH=NO CODE_SIGNING_ALLOWED=NO build
xcrun lipo -verify_arch arm64 "$app/Handwriting"
ditto -c -k --norsrc --keepParent "$app" "$archive"
python3 Scripts/ci_results.py app "$archive"
shasum -a 256 "$archive"
