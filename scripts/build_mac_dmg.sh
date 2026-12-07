#!/usr/bin/env bash
# build_mac_dmg.sh — End-to-end macOS .app + signed/wrapped .dmg builder.
# Runs natively on macOS (Apple Silicon arm64 or Intel x64).
#
# Usage:
#   scripts/build_mac_dmg.sh [arm64|x64]
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$REPO_ROOT"

HOST_ARCH="$(uname -m)"
if [[ $# -ge 1 ]]; then
  TARGET_ARCH="$1"
else
  if [[ "$HOST_ARCH" == "arm64" ]]; then TARGET_ARCH="arm64"; else TARGET_ARCH="x64"; fi
fi

if [[ "$TARGET_ARCH" == "arm64" ]]; then
  MPV_TASK=":composeApp:mpvSetupMacArmCi"
  MPV_SLICE="macos-arm64"
else
  MPV_TASK=":composeApp:mpvSetupMacX64Ci"
  MPV_SLICE="macos-x64"
fi

echo "[mac-dmg] Staging native libmpv slice ($MPV_SLICE)..."
./gradlew "$MPV_TASK" --no-daemon --no-configuration-cache --console=plain

# Keep only the target macOS slice in mpv-natives/ so jpackage produces a single-arch .app
# without cross-arch Mach-O dylib bloat.
STAGING_BACKUP="$(mktemp -d)"
restore_slices() {
  for d in "$STAGING_BACKUP"/*; do
    [[ -d "$d" ]] || continue
    mv "$d" "mpv-natives/$(basename "$d")"
  done
  rm -rf "$STAGING_BACKUP"
}
trap restore_slices EXIT

if [[ -d "mpv-natives" ]]; then
  for d in mpv-natives/*; do
    [[ -d "$d" ]] || continue
    base="$(basename "$d")"
    if [[ "$base" != "$MPV_SLICE" ]]; then
      mv "$d" "$STAGING_BACKUP/$base"
    fi
  done
fi

echo "[mac-dmg] Building :desktopApp:createDistributable for macOS ($TARGET_ARCH)..."
./gradlew :desktopApp:createDistributable -PisFullBuild=true --no-daemon --no-configuration-cache --console=plain

APP_BUNDLE="$REPO_ROOT/desktopApp/build/compose/binaries/main/app/Pulse.app"
[[ -d "$APP_BUNDLE" ]] || { echo "Pulse.app not found at $APP_BUNDLE" >&2; exit 1; }

INFO_PLIST="$APP_BUNDLE/Contents/Info.plist"
if [[ -f "$INFO_PLIST" ]]; then
  /usr/libexec/PlistBuddy -c "Delete :LSMinimumSystemVersion" "$INFO_PLIST" 2>/dev/null || true
  /usr/libexec/PlistBuddy -c "Add :LSMinimumSystemVersion string 15.0" "$INFO_PLIST"
  /usr/libexec/PlistBuddy -c "Delete :NSHighResolutionCapable" "$INFO_PLIST" 2>/dev/null || true
  /usr/libexec/PlistBuddy -c "Add :NSHighResolutionCapable bool true" "$INFO_PLIST"
  /usr/libexec/PlistBuddy -c "Delete :NSSupportsAutomaticGraphicsSwitching" "$INFO_PLIST" 2>/dev/null || true
  /usr/libexec/PlistBuddy -c "Add :NSSupportsAutomaticGraphicsSwitching bool true" "$INFO_PLIST"
  /usr/libexec/PlistBuddy -c "Delete :LSEnvironment" "$INFO_PLIST" 2>/dev/null || true
  /usr/libexec/PlistBuddy -c "Add :LSEnvironment dict" "$INFO_PLIST"
  /usr/libexec/PlistBuddy -c "Add :LSEnvironment:MallocNanoZone string 0" "$INFO_PLIST"
fi

echo "[mac-dmg] Codesigning Pulse.app..."
SIGN_IDENTITY="${APPLE_CODESIGN_IDENTITY:--}"
find "$APP_BUNDLE" -name "._*" -delete || true
codesign --force --deep --sign "$SIGN_IDENTITY" "$APP_BUNDLE"

OUT_DMG="$REPO_ROOT/dist/PulseMusic-macOS-${TARGET_ARCH}.dmg"
if command -v create-dmg >/dev/null 2>&1 && [[ -f "$REPO_ROOT/scripts/wrap-mac-dmg.sh" ]]; then
  chmod +x "$REPO_ROOT/scripts/wrap-mac-dmg.sh"
  "$REPO_ROOT/scripts/wrap-mac-dmg.sh" \
    "$APP_BUNDLE" \
    "$REPO_ROOT/composeApp/icon/dmg-background.png" \
    "$REPO_ROOT/composeApp/icon/circle_app_icon.icns" \
    "$OUT_DMG"
else
  echo "[mac-dmg] create-dmg not found; building standard UDZO .dmg via hdiutil..."
  mkdir -p "$REPO_ROOT/dist"
  rm -f "$OUT_DMG"
  hdiutil create -volname "Pulse Music" -srcfolder "$APP_BUNDLE" -ov -format UDZO "$OUT_DMG"
fi

echo "[mac-dmg] Output: $OUT_DMG"
shasum -a 256 "$OUT_DMG"
