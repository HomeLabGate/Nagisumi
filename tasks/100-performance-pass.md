# Task 100: Performance pass

**Phase:** Phase 8: Release and polish  
**Depends on:** [099](099-accessibility-pass.md)  
**Size:** small (one session, one commit)

## Goal

Smooth 120 Hz-ready launcher on the A54.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Enable StrictMode (thread + VM) in debug builds of the launcher; fix every main-thread disk/network violation.
2. Add a baseline profile module or a hand-written `baseline-prof.txt` for home/drawer paths.
3. Icon loading: prefetch the first two drawer screens after home is drawn.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 100: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; no StrictMode violations in a smoke run (owner check).
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleRelease
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Use 'Profile HWUI rendering' bars while opening the drawer; report jank.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
