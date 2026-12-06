# Task 075: Vendor tinyasr and build the native library

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [074](074-voice-models.md)  
**Size:** small (one session, one commit)  

## Goal

Check or install the Rust and NDK toolchain, vendor tinyasr unchanged, and build `libnagisumi_asr.so` for the phone with a skip switch for machines without Rust.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/native/README.md`, `native/jni/CMakeLists.txt`, `native/update-tinyasr.sh`
- `../Dewtype/app/build.gradle.kts` (the `ndkVersion`, `externalNativeBuild`, `skipNative` parts)
- `../Dewtype/docs/THIRD_PARTY.md` (tinyasr section)

## Steps

1. Toolchain check: `cargo --version`, `rustup target list --installed`, and `ls $ANDROID_HOME/ndk $ANDROID_HOME/cmake`. On the owner's machine (2026-12-06) Rust, the NDK and CMake are **not installed**. If something is missing, try the user-space installs: the official rustup installer (`curl --proto '=https' --tlsv1.2 -sSf https://sh.rustup.rs | sh -s -- -y --profile minimal`), then `rustup target add aarch64-linux-android x86_64-linux-android`, then `$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager "ndk;27.2.12479018" "cmake;3.22.1"` (accept licences). Never use sudo. If an install fails or is refused, do not fight it: continue with the skip switch below and write an **Owner action** line in `docs/OPEN_QUESTIONS.md` (Q15) naming what is missing.
2. Copy `../Dewtype/native/tinyasr/` to `native/tinyasr/` unchanged (source, `include/`, `LICENSE`, `Cargo.toml`, `Cargo.lock`; commit `fd5849b9`). Add `scripts/update-tinyasr.sh` adapted from Dewtype's. Add `native/tinyasr/target/` to `.gitignore`.
3. In `:voice:asr` add `src/main/cpp/CMakeLists.txt` adapted from Dewtype's (library name `nagisumi_asr`, ABIs arm64-v8a and x86_64 only since minSdk is 33; keep the 16 KB page-size link option) and a first `nagisumi_asr.c` containing only `nativeVersion` (JNI class `app.nagisumi.voice.asr.TinyAsrNative`). Wire `externalNativeBuild` and `ndkVersion = "27.2.12479018"` in the module; the Gradle property `-Pnagisumi.skipNative=true` removes the native build.
4. `TinyAsrNative.kt` (object with the lazy `loadError`/`isAvailable` pattern from Dewtype, `nativeVersion()`), plus a test that with the native library absent `isAvailable` is false and `loadError` is non-null (JVM unit test).
5. Add the tinyasr rows to `THIRD_PARTY_NOTICES.md` and `launcher/src/main/assets/licenses/third-party.md` only if they are missing (they were added with the licence update; keep the two files identical).
6. README Build section: how to install Rust/NDK and how to use `-Pnagisumi.skipNative=true`.
7. Tick this task in `tasks/PROGRESS.md`, commit as `task 075: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] `:voice:asr:assembleDebug` works with the native build when the toolchain exists, and always with `-Pnagisumi.skipNative=true`. State which one you ran in the PROGRESS verification level (`build only (native)` or `build only (native skipped)`).
- [ ] Every new Kotlin/KTS file has the SPDX header (plus the `Portions from ... (GPL-3.0-or-later), see NOTICE` line when it holds ported code); no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:asr:testDebugUnitTest -Pnagisumi.skipNative=true
./gradlew --console=plain :voice:asr:assembleDebug   # only if the toolchain is installed
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
