# Task 074: `:voice:models` download manager

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [073](073-voice-asr-api.md)  
**Size:** small (one session, one commit)

## Goal

Download, verify, unpack and delete on-device models.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/VOICE.md (section 3)`

## Steps

1. Create `voice/models` (android-library), include it. Depends on okhttp, commons-compress, xz (bz2 is in commons-compress).
2. `ModelCatalog` JSON in `src/main/assets/models.json`: id, kind (asr/llm), displayName, url, sha256, sizeBytes, archive (`tar.bz2`/`none`), files map (role → relative path). Fill ASR entries for the sherpa-onnx Moonshine tiny/base English 2026-02-27 quantized tarballs and Zipformer English streaming and Whisper tiny.en; look up the exact URLs on the sherpa-onnx GitHub releases page (asr-models tag) and their sizes; put `sha256` = `"TODO"` and make the manager compute and log the hash on first download if TODO (owner then fills it in a later commit).
3. `ModelManager`: download with resume (Range), progress Flow, verify sha256 (skip only when TODO, with a warning state), extract into `filesDir/models/<id>/`, `installed()`, `delete(id)`, free-space check before download.
4. Unit tests for catalog parsing and extraction of a tiny tar.bz2 fixture created in the test.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 074: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:models:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
