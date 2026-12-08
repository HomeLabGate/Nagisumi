#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Pourya FA
# Portions from Dewtype (GPL-3.0-or-later), see NOTICE
# Re-vendors tinyasr at a given commit: scripts/update-tinyasr.sh <commit>
# Afterwards update SOURCE_COMMIT and every SHA-256 / size in
# voice/models/src/main/kotlin/app/nagisumi/voice/models/ModelPacks.kt.
set -euo pipefail
commit="${1:?usage: update-tinyasr.sh <commit>}"
here="$(cd "$(dirname "$0")/.." && pwd)"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
git clone --quiet --filter=blob:none --no-checkout \
  https://github.com/dkaraush/tinyasr.git "$tmp/tinyasr"
git -C "$tmp/tinyasr" checkout --quiet "$commit" -- Cargo.toml LICENSE README.md include src
rm -rf "$here/native/tinyasr/src" "$here/native/tinyasr/include"
cp -r "$tmp/tinyasr/"{Cargo.toml,LICENSE,README.md,include,src} "$here/native/tinyasr/"
(cd "$here/native/tinyasr" && cargo generate-lockfile --offline)
echo "Vendored tinyasr $commit. Now update ModelPacks.kt (SOURCE_COMMIT, sizes, SHA-256)."
