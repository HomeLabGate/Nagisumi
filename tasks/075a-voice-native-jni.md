# Task 075a: tinyasr JNI bindings for whole recordings

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [075](075-voice-native-build.md)  
**Size:** small (one session, one commit)  

## Goal

Add load, free, languages, big-core pinning and whole-recording transcription to the JNI bridge, plus the pure Kotlin that joins the words.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/native/jni/dewtype_asr.c`
- `../Dewtype/app/src/main/java/app/dewtype/engine/TinyAsrNative.kt`, `OnDeviceTranscriber.kt`
- `../Dewtype/app/src/test/java/app/dewtype/AsrTextTest.kt`, `TinyAsrHostSmokeTest.kt`
- `../Dewtype/native/tinyasr/include/tinyasr.h`

## Steps

1. Port the remaining JNI functions into `nagisumi_asr.c` (`nativeLoad`, `nativeFree`, `nativeLanguages`, `nativePinBigCores`, `nativeTranscribe`) renaming the JNI symbols to `Java_app_nagisumi_voice_asr_TinyAsrNative_*`. Keep the `// Portions from Dewtype` and tinyasr notices in the file header.
2. Extend `TinyAsrNative.kt` with the matching `external` functions (same signatures as Dewtype's).
3. Port `AsrText` (`join`, `parse`; `wavToFloats` already lives in `:voice:audio`) to `app.nagisumi.voice.asr` and its test `AsrTextTest` (pure JVM).
4. Port `TinyAsrHostSmokeTest` as an **opt-in** test: it runs only when `-Dnagisumi.asr.hostLibDir`, `-Dnagisumi.asr.models` and `-Dnagisumi.asr.wav` are given (Assume), so the normal test run skips it. Port `native/host-smoke.sh` as `scripts/asr-host-smoke.sh` (needs Rust; not run in CI).
5. If the toolchain is installed, run the smoke script once with a model from `~/.cache` or a temp dir (download the pack with `curl` from the URL in `ModelPacks`, verify the SHA-256, never commit it) and a short 16 kHz WAV you generate with `ffmpeg`/`sox` if available; otherwise skip and say so.
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 075a: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Tests pass; with the toolchain the native library builds with all five JNI functions.
- [ ] Every new Kotlin/KTS file has the SPDX header (plus the `Portions from ... (GPL-3.0-or-later), see NOTICE` line when it holds ported code); no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:asr:testDebugUnitTest -Pnagisumi.skipNative=true
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
