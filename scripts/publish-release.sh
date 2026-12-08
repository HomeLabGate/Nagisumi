#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Pourya FA
# Publishes a GitHub Release for an existing pushed tag, attaching every
# file in dist/<version>/ (APKs, catalog.json, SHA256SUMS).
# The OWNER runs this, never the agent.
# Usage: scripts/publish-release.sh vX.Y.Z [notes-file]
# Build first: scripts/build-suite.sh, then
#              python3 scripts/make-catalog.py dist/<version>
set -euo pipefail
cd "$(dirname "$0")/.."

tag="${1:-}"
notes="${2:-}"
if [[ ! "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  printf 'Usage: scripts/publish-release.sh vX.Y.Z [notes-file]\n' >&2
  exit 2
fi
ver="${tag#v}"
dist="dist/$ver"
for required in catalog.json SHA256SUMS; do
  if [[ ! -f "$dist/$required" ]]; then
    printf 'Missing %s/%s: run build-suite.sh and make-catalog.py first.\n' \
      "$dist" "$required" >&2
    exit 1
  fi
done

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
if [[ -z "$notes" ]]; then
  notes="$tmp/notes.md"
  git tag -l --format='%(contents)' "$tag" > "$notes"
  if [[ ! -s "$notes" ]]; then
    printf 'No release notes: pass a notes file or annotate tag %s.\n' "$tag" >&2
    exit 1
  fi
fi
scripts/check-private.sh "$notes"

assets=()
for file in "$dist"/*.apk "$dist/catalog.json" "$dist/SHA256SUMS"; do
  assets+=("$file")
done
gh release view "$tag" >/dev/null 2>&1 ||
  gh release create "$tag" --title "Nagisumi $ver" \
    --notes-file "$notes" --verify-tag
# Asset uploads one by one. The local HTTP proxy resets large uploads, so
# try a direct connection first and fall back to the proxy (as Scrollback).
for file in "${assets[@]}"; do
  env -u HTTPS_PROXY -u https_proxy -u HTTP_PROXY -u http_proxy \
    -u ALL_PROXY -u all_proxy \
    timeout 600 gh release upload "$tag" "$file" --clobber ||
    gh release upload "$tag" "$file" --clobber
done
gh release view "$tag" --json assets --jq '.assets[] | "\(.name) \(.size)"'
