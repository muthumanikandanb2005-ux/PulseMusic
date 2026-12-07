#!/usr/bin/env bash
# build_ios_ipa.sh — Builds Pulse Music for iPhone/iPad (.ipa + optional Simulator .zip).
# Must run on macOS with Xcode installed.
#
# Environment variables (optional for signed builds):
#   IOS_TEAM_ID            Apple Developer Team ID; omit to produce an unsigned sideloadable .ipa
#   IOS_EXPORT_METHOD      ad-hoc | release-testing | app-store | development (default: release-testing)
#   BUILD_IOS_SIMULATOR    true | false (default: true)
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
IOS_DIR="$REPO_ROOT/iosApp"
DIST_DIR="$REPO_ROOT/dist"
mkdir -p "$DIST_DIR"

VERSION_NAME="$(grep '^version-name' "$REPO_ROOT/gradle/libs.versions.toml" | head -n1 | sed -E 's/.*"([^"]+)".*/\1/')"
VERSION_CODE="$(grep '^version-code' "$REPO_ROOT/gradle/libs.versions.toml" | head -n1 | sed -E 's/.*"([^"]+)".*/\1/')"
VERSION_NAME="${VERSION_NAME:-4.2.10}"
VERSION_CODE="${VERSION_CODE:-130}"

cd "$IOS_DIR"

if command -v xcodegen >/dev/null 2>&1; then
  echo "[ios-ipa] Generating Xcode project via XcodeGen..."
  xcodegen generate --spec project.yml
fi

echo "[ios-ipa] Building PulseMusic Release archive (v$VERSION_NAME build $VERSION_CODE)..."
ARCHIVE_PATH="$IOS_DIR/build/PulseMusic.xcarchive"
rm -rf "$IOS_DIR/build"

if [[ -n "${IOS_TEAM_ID:-}" ]]; then
  xcodebuild archive \
    -project PulseMusic.xcodeproj \
    -scheme PulseMusic \
    -configuration Release \
    -destination "generic/platform=iOS" \
    -archivePath "$ARCHIVE_PATH" \
    MARKETING_VERSION="$VERSION_NAME" \
    CURRENT_PROJECT_VERSION="$VERSION_CODE" \
    DEVELOPMENT_TEAM="$IOS_TEAM_ID" \
    -allowProvisioningUpdates

  EXPORT_DIR="$IOS_DIR/build/export"
  xcodebuild -exportArchive \
    -archivePath "$ARCHIVE_PATH" \
    -exportPath "$EXPORT_DIR" \
    -exportOptionsPlist "$IOS_DIR/ExportOptions.plist"

  IPA_SRC="$(find "$EXPORT_DIR" -maxdepth 1 -name '*.ipa' | head -n1)"
  OUT_IPA="$DIST_DIR/PulseMusic-v${VERSION_NAME}-iOS-arm64.ipa"
  cp "$IPA_SRC" "$OUT_IPA"
else
  echo "[ios-ipa] No IOS_TEAM_ID supplied; building unsigned sideloadable .ipa..."
  xcodebuild archive \
    -project PulseMusic.xcodeproj \
    -scheme PulseMusic \
    -configuration Release \
    -destination "generic/platform=iOS" \
    -archivePath "$ARCHIVE_PATH" \
    MARKETING_VERSION="$VERSION_NAME" \
    CURRENT_PROJECT_VERSION="$VERSION_CODE" \
    CODE_SIGNING_ALLOWED=NO \
    CODE_SIGNING_REQUIRED=NO \
    CODE_SIGN_IDENTITY=""

  APP_IN_ARCHIVE="$ARCHIVE_PATH/Products/Applications/PulseMusic.app"
  [[ -d "$APP_IN_ARCHIVE" ]] || { echo "PulseMusic.app missing from archive" >&2; exit 1; }

  PAYLOAD_STAGE="$IOS_DIR/build/PayloadStage"
  rm -rf "$PAYLOAD_STAGE"
  mkdir -p "$PAYLOAD_STAGE/Payload"
  cp -R "$APP_IN_ARCHIVE" "$PAYLOAD_STAGE/Payload/PulseMusic.app"
  OUT_IPA="$DIST_DIR/PulseMusic-v${VERSION_NAME}-iOS-arm64-unsigned.ipa"
  rm -f "$OUT_IPA"
  (cd "$PAYLOAD_STAGE" && zip -qry "$OUT_IPA" Payload)
fi

echo "[ios-ipa] Output IPA: $OUT_IPA"
shasum -a 256 "$OUT_IPA"

if [[ "${BUILD_IOS_SIMULATOR:-true}" == "true" ]]; then
  echo "[ios-ipa] Building iOS Simulator arm64 .app..."
  SIM_DERIVED="$IOS_DIR/build/SimDerived"
  xcodebuild build \
    -project PulseMusic.xcodeproj \
    -scheme PulseMusic \
    -configuration Debug \
    -destination "generic/platform=iOS Simulator" \
    -derivedDataPath "$SIM_DERIVED" \
    MARKETING_VERSION="$VERSION_NAME" \
    CURRENT_PROJECT_VERSION="$VERSION_CODE" \
    CODE_SIGNING_ALLOWED=NO

  SIM_APP="$SIM_DERIVED/Build/Products/Debug-iphonesimulator/PulseMusic.app"
  if [[ -d "$SIM_APP" ]]; then
    OUT_SIM="$DIST_DIR/PulseMusic-v${VERSION_NAME}-iOS-Simulator.zip"
    rm -f "$OUT_SIM"
    (cd "$(dirname "$SIM_APP")" && zip -qry "$OUT_SIM" PulseMusic.app)
    echo "[ios-ipa] Output Simulator zip: $OUT_SIM"
    shasum -a 256 "$OUT_SIM"
  fi
fi
