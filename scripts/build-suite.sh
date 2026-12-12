#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Pourya FA
# Builds the launcher, every suite app and any packs, and copies their APKs
# into dist/<version>/ using the build-apk.sh naming:
#   nagisumi-<name>-<version>-<abi>-<debug|release>.apk
# The launcher is published as "home" (docs/ARCHITECTURE.md section 6).
# Usage: scripts/build-suite.sh [--debug] [version]
# Version defaults to the launcher's versionName. Release builds need
# keystore/keystore.properties; without it, use --debug.
# Debug outputs go to dist/<version>-debug/ so release uploads cannot include them.
# Afterwards run make-catalog.py on the output directory printed below.
set -euo pipefail
cd "$(dirname "$0")/.."

build_type=release
version=""
for arg in "$@"; do
  case "$arg" in
    --debug) build_type=debug ;;
    --*)
      printf 'Unknown option: %s\n' "$arg" >&2
      exit 2
      ;;
    *)
      if [[ -n "$version" ]]; then
        printf '%s\n' 'Only one version may be specified.' >&2
        exit 2
      fi
      version="$arg"
      ;;
  esac
done

if [[ "$build_type" == release && ! -f keystore/keystore.properties ]]; then
  printf '%s\n' \
    'No keystore/keystore.properties: release APKs would be unsigned.' \
    'Add the keystore, or build with --debug.' >&2
  exit 1
fi

# Keep directories intact. Gradle paths themselves contain colons.
modules=(launcher)
for dir in apps/* packs/*; do
  [[ -f "$dir/build.gradle.kts" ]] || continue
  modules+=("$dir")
done

if [[ -z "$version" ]]; then
  version=$(
    sed -n 's/^[[:space:]]*versionName = "\([^"]*\)".*/\1/p' \
      launcher/build.gradle.kts | head -n 1
  )
  if [[ -z "$version" ]]; then
    printf '%s\n' 'Could not read versionName from launcher/build.gradle.kts' >&2
    exit 1
  fi
fi

if [[ ! "$version" =~ ^[A-Za-z0-9][A-Za-z0-9._+-]*$ ]]; then
  printf 'Invalid version: %s\n' "$version" >&2
  exit 2
fi

task_suffix=assembleRelease
[[ "$build_type" == debug ]] && task_suffix=assembleDebug
tasks=()
for dir in "${modules[@]}"; do
  tasks+=(":${dir//\//:}:$task_suffix")
done
./gradlew --console=plain "${tasks[@]}"

out="dist/$version"
[[ "$build_type" != debug ]] || out+="-debug"
mkdir -p "$out"
for dir in "${modules[@]}"; do
  base=$(basename "$dir")
  name="$base"
  [[ "$dir" != launcher ]] || name=home
  abis=(arm64-v8a armeabi-v7a universal)
  # Resource packs have no native libraries or ABI splits.
  [[ "$dir" != packs/* ]] || abis=(universal)
  for abi in "${abis[@]}"; do
    filename="$base-$abi-$build_type.apk"
    [[ "$dir" != packs/* ]] || filename="$base-$build_type.apk"
    source="$dir/build/outputs/apk/$build_type/$filename"
    if [[ ! -f "$source" ]]; then
      printf 'APK missing: %s (unsigned?)\n' "$source" >&2
      exit 1
    fi
    output="$out/nagisumi-$name-$version-$abi-$build_type.apk"
    cp -f -- "$source" "$output"
    printf 'Copied: %s\n' "$output"
  done
done
printf 'Done. Next: python3 scripts/make-catalog.py %s\n' "$out"
