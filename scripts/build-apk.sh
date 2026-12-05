#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Pourya FA
# Builds one app module and copies its versioned APKs into dist/.
# Usage: scripts/build-apk.sh [module] [--install] [--no-release]
set -euo pipefail
cd "$(dirname "$0")/.."

module=launcher
module_set=0
install=0
release=1
for arg in "$@"; do
  case "$arg" in
    --install) install=1 ;;
    --no-release) release=0 ;;
    --*)
      printf 'Unknown option: %s\n' "$arg" >&2
      exit 2
      ;;
    *)
      if (( module_set )); then
        printf '%s\n' 'Only one module may be specified.' >&2
        exit 2
      fi
      module="$arg"
      module_set=1
      ;;
  esac
done

if [[ ! "$module" =~ ^[A-Za-z0-9][A-Za-z0-9_-]*$ ]]; then
  printf 'Invalid module name: %s\n' "$module" >&2
  exit 2
fi
build_file="$module/build.gradle.kts"
if [[ ! -f "$build_file" ]]; then
  printf 'Module build file not found: %s\n' "$build_file" >&2
  exit 1
fi

[[ -f keystore/keystore.properties ]] || release=0
tasks=(":$module:assembleDebug")
if (( release )); then
  tasks+=(":$module:assembleRelease")
fi
./gradlew --console=plain "${tasks[@]}"

version=$(
  sed -n 's/^[[:space:]]*versionName = "\([^"]*\)".*/\1/p' "$build_file" |
    head -n 1
)
if [[ -z "$version" ]]; then
  printf 'Could not read versionName from %s\n' "$build_file" >&2
  exit 1
fi
mkdir -p dist

copy_apks() {
  local build_type="$1"
  local abi source output
  for abi in arm64-v8a armeabi-v7a universal; do
    source="$module/build/outputs/apk/$build_type/$module-$abi-$build_type.apk"
    if [[ ! -f "$source" ]]; then
      printf 'APK missing: %s (unsigned?)\n' "$source" >&2
      exit 1
    fi
    output="dist/nagisumi-$module-$version-$abi-$build_type.apk"
    cp -f -- "$source" "$output"
    printf 'Copied: %s\n' "$output"
  done
}

copy_apks debug
if (( release )); then
  copy_apks release
fi

if (( install )); then
  if adb get-state >/dev/null 2>&1; then
    adb install -r "dist/nagisumi-$module-$version-universal-debug.apk"
  else
    printf '%s\n' "No authorized device found; skipped install."
  fi
fi
