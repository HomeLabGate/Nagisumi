# Task 087: Rewrite chips in the voice panel

**Phase:** Phase 6: Speak & Rewrite (Telegram-inspired)  
**Depends on:** [086](086-rewrite-benchmark.md)  
**Size:** small (one session, one commit)

## Goal

After dictation, chips rewrite the just-dictated text; Undo restores it.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/DESIGN.md (Voice panel)`

## Steps

1. After a Final commit, show chips: Fix, Shorter, Formal, Friendly, List (+ custom styles later). Tap → replace the last committed span (track its start/end via `InputConnection.getExtractedText` / `setSelection` + `commitText`) with the engine result; spinner on the chip while running; cancel on new dictation.
2. Engine choice: FIX and LIST use rules instantly; others use the LLM engine if a model is installed, else show 'Download a rewrite model'.
3. Undo restores the original text once.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 087: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; unit test for span tracking logic passes.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:ime:testDebugUnitTest :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Dictate, tap Formal, then Undo, in a messenger.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
