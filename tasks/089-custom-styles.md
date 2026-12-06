# Task 089: Custom rewrite styles

**Phase:** Phase 6: Speak & Rewrite (Telegram-inspired)  
**Depends on:** [088](088-ime-command-mode.md)  
**Size:** small (one session, one commit)

## Goal

Users add their own styles (name + instruction) shown as chips.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Settings → Voice → Rewrite styles: list, add, edit, delete, reorder (max 6). Stored in DataStore. Chips show custom styles after the built-ins.
2. Settings → Voice → Rewrite model: choose/download/delete LLM models.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 089: <summary>`, push, then continue with the next task (AGENTS.md section 1).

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
