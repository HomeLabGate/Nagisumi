# Task 081: Mic in launcher search

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [080](080-voice-settings.md)  
**Size:** small (one session, one commit)

## Goal

The drawer search pill gets a mic that dictates the query.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Mic button in the search pill → in-app dictation with the same `TinyAsrSpeechEngine` (no IME needed) → fills the query live. Hidden when no voice pack is installed (tap shows 'Download a voice pack' → Settings → Voice).
2. Tick this task in `tasks/PROGRESS.md`, commit as `task 081: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
