# Task 072: `:voice:audio` recorder, VAD and PCM helpers from Dewtype

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [071](071-voice-core.md)  
**Size:** small (one session, one commit)  

## Goal

Port audio capture, energy VAD, silence guard, session limit, WAV encoder, and add the PCM16-to-float helpers the tinyasr engine needs.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/audio/`
- `../Dewtype/app/src/main/java/app/dewtype/engine/OnDeviceTranscriber.kt` (only `AsrText.wavToFloats`)
- `../Dewtype/app/src/test/java/app/dewtype/WavEncoderAndVadTest.kt`, `SilenceGuardTest.kt`, `SessionLimitTest.kt`, `AudioTuningTest.kt`

## Steps

1. Create `voice/audio` (android-library, package `app.nagisumi.voice.audio`) and include it.
2. Port `AudioRecorder` (16 kHz mono PCM16, `VOICE_RECOGNITION` source), `AudioTuning`, `EnergyVad`, `SilenceGuard`, `SessionLimit`, `WavEncoder`. Add the `Portions from Dewtype` line to each.
3. Expose `fun frames(): Flow<ShortArray>` on the recorder: 20 ms frames (320 samples), stops when the collector is cancelled, releases `AudioRecord` in `finally`.
4. Add `Pcm16.toFloats(ShortArray): FloatArray` (divide by 32768f) and `Pcm16.wavToFloats(ByteArray): FloatArray` (the chunk-walking WAV reader from Dewtype's `AsrText.wavToFloats`, pure). Unit-test both.
5. Port the four test files listed above.
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 072: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Tests pass; the recorder is the only class that touches `AudioRecord`.
- [ ] Every new Kotlin/KTS file has the SPDX header (plus the `Portions from ... (GPL-3.0-or-later), see NOTICE` line when it holds ported code); no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:audio:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
