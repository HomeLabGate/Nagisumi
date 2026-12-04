# Task 075: On-device engine with sherpa-onnx (Moonshine)

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [074](074-voice-models.md)  
**Size:** small (one session, one commit)

## Goal

Run English speech recognition on the phone with sherpa-onnx.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/VOICE.md (section 3)`

## Steps

1. Add sherpa-onnx for Android. Prefer a Maven artifact if one exists for the current version; otherwise download the official AAR from the sherpa-onnx GitHub release into `voice/asr/libs/` via a Gradle task or script `scripts/fetch-sherpa.sh` (do not commit the AAR; .gitignore it) and document it in README Build. Add to THIRD_PARTY_NOTICES.md (Apache-2.0).
2. `SherpaSpeechEngine(modelDir)`: Moonshine offline recognizer with simulated streaming (VAD-segmented chunks from `EnergyVad` → decode each segment → emit Partial for the running text, Final at stop).
3. Run inference on a dedicated single-thread dispatcher; `numThreads = 4`.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 075: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Builds; a unit test covers the segmenting logic with fake audio.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:asr:assembleDebug :voice:asr:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
