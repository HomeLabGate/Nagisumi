# Task 067: First-run onboarding: choose your apps

**Phase:** Phase 4: Launcher integration and optional packages  
**Depends on:** [066](066-installer-flow.md)  
**Size:** small (one session, one commit)

## Goal

A short glass onboarding: welcome → set as home → choose suite apps → done.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Shown once (flag in settings). Step 'Choose your apps': checkbox list from the catalog, total size, 'Install selected' (uses the queue) and 'Skip'. Nothing pre-checked except none (owner may change).
2. Works offline: the step says the catalog is unavailable and offers Skip.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 067: <summary>`, push, then continue with the next task (AGENTS.md section 1).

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
