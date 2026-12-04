# Task 076: Zipformer streaming and Whisper configs

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [075](075-voice-sherpa-engine.md)  
**Size:** small (one session, one commit)

## Goal

Add the other candidate models to the sherpa engine so they can be compared.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Add `OnlineRecognizer` path for streaming Zipformer (true partials) and `OfflineRecognizer` Whisper tiny.en config; engine chosen by catalog `files` roles.
2. `EngineFactory.create(modelId)`.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 076: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Builds; tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:asr:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
