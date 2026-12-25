import hashlib
import json
import os
import shutil
import subprocess
import time
import zipfile
from datetime import datetime, timezone

REPO_ROOT = r"C:\Users\muthu\.gemini\antigravity\scratch\PulseMusic"
RELEASE_DIR = r"C:\Users\muthu\.gemini\antigravity\scratch\pulsemusic-release-v4.2.15"
FDROID_DIR = r"C:\Users\muthu\.gemini\antigravity\scratch\fdroid-repo"
LANDING_DIR = r"C:\Users\muthu\.gemini\antigravity\scratch\pulsemusic-landing"

VERSION = "4.2.15"
VERSION_CODE = 135
TAG = f"v{VERSION}"

TITLE = f"Pulse Music v{VERSION} - Instant Windows Startup (<1s), Low-RAM Engine, Crystal-Clear Audio DSP, YouTube/Spotify Login & Fullscreen Canvas"

CHANGELOG = [
    "Instant Windows Startup & Low RAM: Removed startup blocking probes and Windows layered transparency overhead, added SMTC immediate metadata so Windows never displays 'Unknown' player, and tuned G1GC heap/image/OkHttp caches for lightweight memory usage",
    "Crystal-Clear Normal & 8D Audio DSP: Eliminated clipping and crackling with safe extrastereo coefficients, -2.85 dB pre-attenuation, soft limiter (alimiter), auto negative EQ preamp, 0.8s WASAPI float buffering, and muteAudio isolation on Canvas video handles",
    "Smooth Fullscreen Canvas Video Playback: Rendered animated canvas loops in Fullscreen Player with 720p target sizing and ~30fps frame pacing for fluid, low-CPU playback",
    "YouTube Login & Spotify Content Restoration: Fixed YouTube Music account menu Origin header and channelHandle parsing plus cookie parsing/timeout recovery, and repaired Spotify Rspack chunk discovery and embed playlist fallback so logged-in and public playlists always load",
]

BODY = f"""# {TITLE}

Official multi-platform release and global OTA update for **Windows (x64)**, **Android**, **Orion Store**, **F-Droid**, **Obtainium**, and **Web**.

---

### Instant Windows Startup, Low RAM & Windows SMTC Identity
- Removed blocking VM probes and unnecessary desktop probes during launch, disabled layered per-pixel transparency overhead on Windows, and staggered background feed refreshes so the window opens cleanly in under 1 second.
- Tuned JVM G1GC parameters (`-Xms16m -Xmx256m`, `G1PeriodicGCInvokesConcurrent`), Coil memory/disk caches, OkHttp pool sizes, and libmpv demuxer buffers for lightweight CPU and RAM usage.
- Initialized Windows SMTC (`SystemMediaTransportControls`) metadata immediately on player setup so Windows volume/media flyouts display **Pulse Music** instead of `Unknown`.

### Crackling-Free Normal, Studio EQ & 8D Spatial Audio
- Eliminated distortion and buffer underruns across Normal, Cinematic, and 8D audio modes via safe `extrastereo`, `-2.85 dB` pre-attenuation headroom, `alimiter` peak protection, automatic negative EQ preamp compensation, and `0.8 s` Windows WASAPI float audio buffering.

### Smooth Fullscreen Canvas Video
- Enabled live Canvas video loops in the desktop **Fullscreen Player** backed by muted secondary libmpv handles (`aid=no`, `ao=null`) capped to 720p and paced at ~30 fps.

### YouTube Music Login & Spotify Playlist Content Fixes
- Restored desktop YouTube Music login (`Origin` header, nullable `channelHandle`, cookie sanitizer improvements, and fallback channel resolution) and fixed Spotify Rspack bundle discovery plus `/embed/playlist/{{id}}` fallback so Spotify playlists and library shelves load reliably.
"""

REPOS = [
    "muthumanikandanb2005-ux/PulseMusic",
    "muthumanikandanb2005-ux/Pulse-Music",
]


def sha256_file(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def run(cmd: list[str], cwd: str = REPO_ROOT, check: bool = True) -> subprocess.CompletedProcess:
    print(f"> {' '.join(cmd)} (cwd={cwd})")
    res = subprocess.run(cmd, cwd=cwd, text=True)
    if check and res.returncode != 0:
        raise RuntimeError(f"Command failed ({res.returncode}): {' '.join(cmd)}")
    return res


def stage_assets() -> list[dict]:
    os.makedirs(RELEASE_DIR, exist_ok=True)
    apk_dir = os.path.join(REPO_ROOT, "androidApp", "build", "outputs", "apk", "release")
    exe_src = os.path.join(REPO_ROOT, "dist", "PulseMusic-Windows-x64-Setup.exe")

    sources = {
        "PulseMusic-Universal.apk": (os.path.join(apk_dir, "androidApp-universal-release.apk"), "application/vnd.android.package-archive"),
        "PulseMusic-arm64-v8a.apk": (os.path.join(apk_dir, "androidApp-arm64-v8a-release.apk"), "application/vnd.android.package-archive"),
        "PulseMusic-armeabi-v7a.apk": (os.path.join(apk_dir, "androidApp-armeabi-v7a-release.apk"), "application/vnd.android.package-archive"),
        "PulseMusic-x86_64.apk": (os.path.join(apk_dir, "androidApp-x86_64-release.apk"), "application/vnd.android.package-archive"),
        "PulseMusic-Windows-x64-Setup.exe": (exe_src, "application/vnd.microsoft.portable-executable"),
    }

    for dst_name, (src_path, _) in sources.items():
        if not os.path.exists(src_path):
            raise FileNotFoundError(f"Missing release artifact: {src_path}")
        dst_path = os.path.join(RELEASE_DIR, dst_name)
        shutil.copy2(src_path, dst_path)

    zip_name = "PulseMusic-Windows-x64-Setup.zip"
    zip_path = os.path.join(RELEASE_DIR, zip_name)
    exe_staged = os.path.join(RELEASE_DIR, "PulseMusic-Windows-x64-Setup.exe")
    with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as zf:
        zf.write(exe_staged, arcname="PulseMusic-Windows-x64-Setup.exe")

    asset_order = [
        ("PulseMusic-Universal.apk", "application/vnd.android.package-archive"),
        ("PulseMusic-arm64-v8a.apk", "application/vnd.android.package-archive"),
        ("PulseMusic-armeabi-v7a.apk", "application/vnd.android.package-archive"),
        ("PulseMusic-x86_64.apk", "application/vnd.android.package-archive"),
        ("PulseMusic-Windows-x64-Setup.exe", "application/vnd.microsoft.portable-executable"),
        ("PulseMusic-Windows-x64-Setup.zip", "application/zip"),
    ]

    assets_meta = []
    checksum_lines = []
    for name, mime in asset_order:
        full_path = os.path.join(RELEASE_DIR, name)
        digest = sha256_file(full_path)
        size = os.path.getsize(full_path)
        checksum_lines.append(f"{digest}  {name}")
        assets_meta.append({
            "name": name,
            "browser_download_url": f"https://github.com/muthumanikandanb2005-ux/PulseMusic/releases/download/{TAG}/{name}",
            "content_type": mime,
            "size": size,
            "sha256": digest,
        })

    with open(os.path.join(RELEASE_DIR, "SHA256SUMS.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(checksum_lines) + "\n")

    return assets_meta


def write_version_manifests(assets_meta: list[dict], published_at: str) -> None:
    manifest_assets = [
        {
            "name": a["name"],
            "browser_download_url": a["browser_download_url"],
            "content_type": a["content_type"],
            "size": a["size"],
        }
        for a in assets_meta
    ]
    data = {
        "version": VERSION,
        "versionCode": VERSION_CODE,
        "downloadUrl": f"https://github.com/muthumanikandanb2005-ux/PulseMusic/releases/download/{TAG}/PulseMusic-Universal.apk",
        "download_url": f"https://github.com/muthumanikandanb2005-ux/PulseMusic/releases/download/{TAG}/PulseMusic-Universal.apk",
        "mirrorDownloadUrl": f"https://github.com/muthumanikandanb2005-ux/Pulse-Music/releases/download/{TAG}/PulseMusic-Universal.apk",
        "mirror_download_url": f"https://github.com/muthumanikandanb2005-ux/Pulse-Music/releases/download/{TAG}/PulseMusic-Universal.apk",
        "url": f"https://api.github.com/repos/muthumanikandanb2005-ux/PulseMusic/releases/tags/{TAG}",
        "mirror_url": f"https://api.github.com/repos/muthumanikandanb2005-ux/Pulse-Music/releases/tags/{TAG}",
        "html_url": f"https://github.com/muthumanikandanb2005-ux/PulseMusic/releases/tag/{TAG}",
        "mirror_html_url": f"https://github.com/muthumanikandanb2005-ux/Pulse-Music/releases/tag/{TAG}",
        "tag_name": TAG,
        "name": TITLE,
        "draft": False,
        "prerelease": False,
        "published_at": published_at,
        "body": BODY,
        "changelog": CHANGELOG,
        "assets": manifest_assets,
        "windowsDownloadUrl": f"https://github.com/muthumanikandanb2005-ux/PulseMusic/releases/download/{TAG}/PulseMusic-Windows-x64-Setup.exe",
        "windows_download_url": f"https://github.com/muthumanikandanb2005-ux/PulseMusic/releases/download/{TAG}/PulseMusic-Windows-x64-Setup.exe",
    }

    for target in (
        os.path.join(REPO_ROOT, "version.json"),
        os.path.join(FDROID_DIR, "version.json"),
        os.path.join(LANDING_DIR, "version.json"),
    ):
        with open(target, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2, ensure_ascii=False)
            f.write("\n")


def update_fdroid_index(assets_meta: list[dict]) -> None:
    repo_dir = os.path.join(FDROID_DIR, "repo")
    abi_map = [
        ("x86_64", "PulseMusic-x86_64.apk"),
        ("armeabi-v7a", "PulseMusic-armeabi-v7a.apk"),
        ("arm64-v8a", "PulseMusic-arm64-v8a.apk"),
        ("Universal", "PulseMusic-Universal.apk"),
    ]
    now_ms = int(time.time() * 1000)
    new_entries = []
    meta_by_name = {a["name"]: a for a in assets_meta}

    for idx, (abi_label, staged_name) in enumerate(abi_map):
        fdroid_apk_name = f"PulseMusic-{TAG}-{abi_label}.apk"
        shutil.copy2(os.path.join(RELEASE_DIR, staged_name), os.path.join(repo_dir, fdroid_apk_name))
        meta = meta_by_name[staged_name]
        new_entries.append({
            "added": now_ms + (len(abi_map) - idx) * 50,
            "apkName": fdroid_apk_name,
            "hash": meta["sha256"],
            "hashType": "sha256",
            "minSdkVersion": 26,
            "packageName": "com.pulse.music",
            "size": meta["size"],
            "targetSdkVersion": 34,
            "versionCode": VERSION_CODE,
            "versionName": VERSION,
        })

    index_path = os.path.join(repo_dir, "index-v1.json")
    with open(index_path, "r", encoding="utf-8") as f:
        index_data = json.load(f)

    index_data["repo"]["timestamp"] = now_ms
    for app in index_data.get("apps", []):
        if app.get("packageName") == "com.pulse.music":
            app["suggestedVersionCode"] = VERSION_CODE
            app["suggestedVersionName"] = VERSION
            app["lastUpdated"] = now_ms

    existing_pkgs = [
        p for p in index_data.get("packages", {}).get("com.pulse.music", [])
        if p.get("versionCode") != VERSION_CODE
    ]
    index_data["packages"]["com.pulse.music"] = new_entries + existing_pkgs

    with open(index_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(index_data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def main() -> None:
    published_at = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    assets_meta = stage_assets()
    write_version_manifests(assets_meta, published_at)
    update_fdroid_index(assets_meta)
    notes_path = os.path.join(RELEASE_DIR, "RELEASE_NOTES.md")
    with open(notes_path, "w", encoding="utf-8", newline="\n") as f:
        f.write(BODY)

    print("Staged release artifacts and updated manifests successfully:")
    for a in assets_meta:
        print(f" - {a['name']}: {a['size']} bytes sha256={a['sha256']}")


if __name__ == "__main__":
    main()
