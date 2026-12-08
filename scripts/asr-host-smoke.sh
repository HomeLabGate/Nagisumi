#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Pourya FA
# Portions from Dewtype (GPL-3.0-or-later), see NOTICE
# Builds the JNI bridge and tinyasr for this computer (Linux x86_64 or arm64) and runs
# TinyAsrHostSmokeTest against a real pack:
#   scripts/asr-host-smoke.sh <dir with a .tzf pack and silero_vad.onnx> <audio.wav>
# The audio must be 16 kHz mono 16-bit PCM WAV. Needs Rust; not run in CI.
set -euo pipefail
models="${1:?models dir}"; wav="${2:?16 kHz mono wav}"
root="$(cd "$(dirname "$0")/.." && pwd)"
out="$root/native/tinyasr/target/host-jni"
mkdir -p "$out"
(cd "$root/native/tinyasr" && cargo build --release --locked --offline --features c-api)
jdk="${JAVA_HOME:?set JAVA_HOME}"
cc -O2 -shared -fPIC -I"$jdk/include" -I"$jdk/include/linux" -I"$root/native/tinyasr/include" \
  "$root/voice/asr/src/main/cpp/nagisumi_asr.c" "$root/native/tinyasr/target/release/libtinyasr.a" \
  -lm -lpthread -ldl \
  -o "$out/libnagisumi_asr.so"
cd "$root"
./gradlew :voice:asr:testDebugUnitTest --tests 'app.nagisumi.voice.asr.TinyAsrHostSmokeTest' \
  -Pnagisumi.skipNative=true \
  -Dnagisumi.asr.hostLibDir="$out" -Dnagisumi.asr.models="$models" -Dnagisumi.asr.wav="$wav" "${@:3}"
