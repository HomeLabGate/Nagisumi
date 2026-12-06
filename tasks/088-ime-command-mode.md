# Task 088: Rewrite selected text by voice (command mode)

**Phase:** Phase 6: Speak & Rewrite (Telegram-inspired)  
**Depends on:** [087](087-ime-rewrite-chips.md)  
**Size:** small (one session, one commit)

## Goal

Select text, speak an instruction, the selection is rewritten.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/text/DictationPipeline.kt`

## Steps

1. If `getSelectedText(0)` is non-empty when recording starts, treat the transcript as an instruction: `RewriteStyle.CUSTOM` with `instruction`; replace the selection; Undo available.
2. Panel shows 'Editing selection' while active.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 088: <summary>`, push, then continue with the next task (AGENTS.md section 1).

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
