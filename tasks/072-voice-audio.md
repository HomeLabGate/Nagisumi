# Task 072: `:voice:audio` recorder and VAD from Dewtype

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [071](071-voice-core.md)  
**Size:** small (one session, one commit)

## Goal

Port audio capture, energy VAD, silence guard, session limit and WAV encoder.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/audio/`

## Steps

1. Create `voice/audio` (android-library, `app.nagisumi.voice.audio`), include it.
2. Port AudioRecorder (16 kHz mono PCM16, `VOICE_RECOGNITION` source), AudioTuning, EnergyVad, SilenceGuard, SessionLimit, WavEncoder, keeping MIT lines. Expose `Flow<ShortArray>` frames (20 ms) from the recorder for streaming engines.
3. Port `WavEncoderAndVadTest`, `SilenceGuardTest`, `SessionLimitTest`.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 072: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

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
