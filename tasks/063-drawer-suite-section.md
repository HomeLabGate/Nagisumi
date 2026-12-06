# Task 063: Suite apps in dock defaults and drawer

**Phase:** Phase 4: Launcher integration and optional packages  
**Depends on:** [062](062-default-app-resolver.md)  
**Size:** small (one session, one commit)

## Goal

Use the resolver for dock defaults and show a 'Nagisumi' group at the top of the drawer.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. First-run dock: Phone, Messages, then Nagisumi Files / Music if installed (else browser and camera).
2. Drawer: a small 'Nagisumi apps' row (installed suite apps) above A-Z, toggle in Settings → Drawer (default on).
3. Search results for 'files', 'music', etc. rank the resolved default app first (exact role keyword match).
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 063: <summary>`, push, then continue with the next task (AGENTS.md section 1).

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
