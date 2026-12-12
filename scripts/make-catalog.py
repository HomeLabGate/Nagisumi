#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Pourya FA
"""Generate catalog.json and SHA256SUMS for a dist/<version>/ directory.

Reads the APKs copied there by scripts/build-suite.sh, each module's
applicationId/versionCode/versionName from its build.gradle.kts, and the
signing certificate SHA-256 via `apksigner verify --print-certs`.
The catalog matches the SuiteCatalog model in :core:contracts
(docs/ARCHITECTURE.md section 6, schemaVersion 1). The launcher ("home")
is listed in SHA256SUMS but not in the catalog: it is the installer,
not an optional package.

Usage: python3 scripts/make-catalog.py [dist/<version>]
       python3 scripts/make-catalog.py --self-test
"""
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile

# Published name -> (display name, summary). Keep in step with SuiteApp.
APP_INFO = {
    "feed": ("Feed", "Full-screen video feed from local folders and servers"),
    "gallery": ("Gallery", "Photos and videos on this device and your servers"),
    "music": ("Music", "On-device and server music"),
    "player": ("Player", "Video player with Jellyfin movies and shows"),
    "files": ("Files", "File manager with archives and network storage"),
    "notes": ("Notes", "Plain text and Markdown notes in local folders"),
    "office": ("Office", "Documents, spreadsheets and PDFs"),
    "nearby": ("Nearby", "LocalSend-compatible file sharing"),
    "icons": ("Icons", "Nagisumi icon pack"),
    "wallpapers": ("Wallpapers", "Nagisumi wallpaper pack"),
}

APK_RE = re.compile(
    r"^nagisumi-(?P<name>[^-]+)-(?P<version>.+)-"
    r"(?P<abi>arm64-v8a|armeabi-v7a|universal)-(?P<type>debug|release)\.apk$"
)
ABI_ORDER = {"arm64-v8a": 0, "armeabi-v7a": 1, "universal": 2}


class CatalogError(Exception):
    pass


def parse_gradle_module(path):
    """Read applicationId, versionCode and versionName from build.gradle.kts."""
    text = open(path, encoding="utf-8").read()

    def grab(pattern, what):
        match = re.search(pattern, text)
        if not match:
            raise CatalogError(f"could not read {what} from {path}")
        return match.group(1)

    def suffix(key):
        match = re.search(rf'{key}\s*=\s*"([^"]+)"', text)
        return match.group(1) if match else ""

    return {
        "applicationId": grab(r'applicationId\s*=\s*"([^"]+)"', "applicationId"),
        "debugIdSuffix": suffix("applicationIdSuffix"),
        "debugVersionSuffix": suffix("versionNameSuffix"),
        "versionCode": int(grab(r"versionCode\s*=\s*(\d+)", "versionCode")),
        "versionName": grab(r'versionName\s*=\s*"([^"]+)"', "versionName"),
    }


def module_dir(root, name):
    """Published name -> module directory, or None when unknown."""
    if name == "home":
        return os.path.join(root, "launcher")
    for parent in ("apps", "packs"):
        candidate = os.path.join(root, parent, name)
        if os.path.isfile(os.path.join(candidate, "build.gradle.kts")):
            return candidate
    return None


def find_apksigner():
    override = os.environ.get("APKSIGNER")
    if override:
        return override
    found = shutil.which("apksigner")
    if found:
        return found
    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if sdk:
        tools = os.path.join(sdk, "build-tools")
        if os.path.isdir(tools):
            for version in sorted(os.listdir(tools), reverse=True):
                candidate = os.path.join(tools, version, "apksigner")
                if os.path.isfile(candidate):
                    return candidate
    return None


def cert_sha256(apk_path, apksigner=None):
    """Signing certificate SHA-256 (lowercase hex) of an APK via apksigner."""
    apksigner = apksigner or find_apksigner()
    if not apksigner:
        raise CatalogError(
            "apksigner not found: install the Android SDK build-tools, put "
            "apksigner on PATH, or set APKSIGNER=/path/to/apksigner. "
            "The catalog needs each app's signing certificate SHA-256."
        )
    result = subprocess.run(
        [apksigner, "verify", "--print-certs", apk_path],
        capture_output=True, text=True,
    )
    if result.returncode != 0:
        raise CatalogError(
            f"apksigner verify failed for {apk_path}:\n{result.stderr.strip()}"
        )
    match = re.search(
        r"certificate SHA-256 digest:\s*([0-9a-fA-F:]+)", result.stdout
    )
    if not match:
        raise CatalogError(f"no certificate SHA-256 in apksigner output for {apk_path}")
    return match.group(1).replace(":", "").lower()


def sha256_file(path):
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(256 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def build_catalog(root, dist_dir, cert_fn=cert_sha256):
    """Return (catalog dict, {filename: sha256}) for a dist directory."""
    if not os.path.isdir(dist_dir):
        raise CatalogError(f"dist directory not found: {dist_dir} "
                           "(run scripts/build-suite.sh first)")
    launcher = parse_gradle_module(
        os.path.join(root, "launcher", "build.gradle.kts"))

    # name -> {type -> [asset, ...]}, plus hashes for SHA256SUMS.
    grouped = {}
    sums = {}
    for filename in sorted(os.listdir(dist_dir)):
        if not filename.endswith(".apk"):
            continue
        match = APK_RE.match(filename)
        if not match:
            raise CatalogError(f"unrecognised APK name in {dist_dir}: {filename}")
        path = os.path.join(dist_dir, filename)
        digest = sha256_file(path)
        sums[filename] = digest
        asset = {
            "abi": match.group("abi"),
            "file": filename,
            "sizeBytes": os.path.getsize(path),
            "sha256": digest,
        }
        grouped.setdefault(match.group("name"), {}) \
            .setdefault(match.group("type"), []).append(asset)

    if not grouped:
        raise CatalogError(f"no APKs in {dist_dir} (run scripts/build-suite.sh first)")

    apps = []
    for name in sorted(grouped):
        if name == "home":
            continue  # the launcher installs the catalog; it is not in it
        directory = module_dir(root, name)
        if directory is None:
            raise CatalogError(f"no module found for published app '{name}'")
        module = parse_gradle_module(os.path.join(directory, "build.gradle.kts"))
        by_type = grouped[name]
        # A release catalog must not point at debug APKs when both are present.
        debug = "release" not in by_type
        assets = by_type["debug" if debug else "release"]
        assets = sorted(assets, key=lambda a: ABI_ORDER[a["abi"]])
        certs = {cert_fn(os.path.join(dist_dir, a["file"])) for a in assets}
        if len(certs) != 1:
            raise CatalogError(f"{name}: assets are signed with different certificates")
        display, summary = APP_INFO.get(name, (name.title(), ""))
        apps.append({
            "id": module["applicationId"] + (module["debugIdSuffix"] if debug else ""),
            "name": display,
            "summary": summary,
            "versionCode": module["versionCode"],
            "versionName": module["versionName"] + (
                module["debugVersionSuffix"] if debug else ""
            ),
            "minLauncherVersion": launcher["versionCode"],
            "assets": assets,
            "certSha256": certs.pop(),
        })

    catalog = {"schemaVersion": 1, "apps": apps}
    return catalog, sums


def write_outputs(root, dist_dir, cert_fn=cert_sha256):
    catalog, sums = build_catalog(root, dist_dir, cert_fn)
    catalog_path = os.path.join(dist_dir, "catalog.json")
    with open(catalog_path, "w", encoding="utf-8") as handle:
        json.dump(catalog, handle, indent=2)
        handle.write("\n")
    sums["catalog.json"] = sha256_file(catalog_path)
    with open(os.path.join(dist_dir, "SHA256SUMS"), "w", encoding="utf-8") as handle:
        for filename in sorted(sums):
            handle.write(f"{sums[filename]}  {filename}\n")
    return catalog


def self_test():
    fake_cert = "ab" * 32
    with tempfile.TemporaryDirectory() as tmp:
        root = os.path.join(tmp, "repo")
        dist = os.path.join(tmp, "dist", "0.0.1")

        def write(path, content):
            os.makedirs(os.path.dirname(path), exist_ok=True)
            mode = "wb" if isinstance(content, bytes) else "w"
            with open(path, mode) as handle:
                handle.write(content)

        def gradle(app_id, code):
            return (
                "android {\n    defaultConfig {\n"
                f'        applicationId = "{app_id}"\n'
                f"        versionCode = {code}\n"
                '        versionName = "0.0.1"\n    }\n'
                '    buildTypes { debug { applicationIdSuffix = ".debug"\n'
                '        versionNameSuffix = "-debug" } }\n}\n'
            )

        write(os.path.join(root, "launcher", "build.gradle.kts"),
              gradle("app.nagisumi.home", 7))
        write(os.path.join(root, "apps", "music", "build.gradle.kts"),
              gradle("app.nagisumi.music", 12))
        write(os.path.join(root, "apps", "files", "build.gradle.kts"),
              gradle("app.nagisumi.files", 3))

        payloads = {
            "nagisumi-home-0.0.1-arm64-v8a-release.apk": b"home-arm",
            "nagisumi-home-0.0.1-universal-release.apk": b"home-uni",
            "nagisumi-music-0.0.1-arm64-v8a-release.apk": b"music-arm",
            "nagisumi-music-0.0.1-universal-release.apk": b"music-uni!",
            "nagisumi-music-0.0.1-arm64-v8a-debug.apk": b"music-debug",
            "nagisumi-files-0.0.1-armeabi-v7a-debug.apk": b"files-arm32",
        }
        for filename, payload in payloads.items():
            write(os.path.join(dist, filename), payload)

        catalog = write_outputs(root, dist, cert_fn=lambda path: fake_cert)
        assert catalog["schemaVersion"] == 1
        apps = {app["id"]: app for app in catalog["apps"]}
        assert set(apps) == {"app.nagisumi.music", "app.nagisumi.files.debug"}, apps
        music = apps["app.nagisumi.music"]
        assert music["name"] == "Music" and music["versionCode"] == 12
        assert music["minLauncherVersion"] == 7
        assert music["certSha256"] == fake_cert
        # Release assets win over debug; ABI order is arm64, arm32, universal.
        assert [a["abi"] for a in music["assets"]] == ["arm64-v8a", "universal"]
        arm = music["assets"][0]
        assert arm["sizeBytes"] == len(b"music-arm")
        assert arm["sha256"] == hashlib.sha256(b"music-arm").hexdigest()
        files = apps["app.nagisumi.files.debug"]
        assert files["versionName"] == "0.0.1-debug"
        assert music["versionName"] == "0.0.1"
        assert [a["abi"] for a in files["assets"]] == ["armeabi-v7a"]

        on_disk = json.load(open(os.path.join(dist, "catalog.json")))
        assert on_disk == catalog
        sums = {}
        for line in open(os.path.join(dist, "SHA256SUMS")):
            digest, filename = line.split()
            sums[filename] = digest
        assert set(sums) == set(payloads) | {"catalog.json"}, sums
        assert sums["nagisumi-home-0.0.1-arm64-v8a-release.apk"] == \
            hashlib.sha256(b"home-arm").hexdigest()

        # Missing apksigner is a clear error, not a silent empty cert.
        old_path, old_sdk = os.environ.get("PATH"), os.environ.get("ANDROID_HOME")
        os.environ["PATH"] = tmp
        os.environ.pop("ANDROID_HOME", None)
        os.environ.pop("ANDROID_SDK_ROOT", None)
        os.environ.pop("APKSIGNER", None)
        try:
            try:
                cert_sha256(os.path.join(dist, "nagisumi-music-0.0.1-arm64-v8a-release.apk"))
            except CatalogError as error:
                assert "apksigner not found" in str(error)
            else:
                raise AssertionError("expected CatalogError without apksigner")
        finally:
            os.environ["PATH"] = old_path or ""
            if old_sdk:
                os.environ["ANDROID_HOME"] = old_sdk

    print("make-catalog self-test: ok")


def main(argv):
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    args = [a for a in argv[1:] if not a.startswith("--")]
    if "--self-test" in argv:
        self_test()
        return 0
    if len(args) > 1:
        print(__doc__, file=sys.stderr)
        return 2
    if args:
        dist_dir = args[0]
    else:
        launcher = parse_gradle_module(
            os.path.join(root, "launcher", "build.gradle.kts"))
        dist_dir = os.path.join(root, "dist", launcher["versionName"])
    try:
        catalog = write_outputs(root, dist_dir)
    except CatalogError as error:
        print(f"make-catalog: {error}", file=sys.stderr)
        return 1
    print(f"Wrote {os.path.join(dist_dir, 'catalog.json')} "
          f"({len(catalog['apps'])} apps) and SHA256SUMS")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
