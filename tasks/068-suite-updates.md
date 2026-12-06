# Task 068: Update check for installed suite apps

**Phase:** Phase 4: Launcher integration and optional packages  
**Depends on:** [067](067-onboarding-choose-apps.md)  
**Size:** small (one session, one commit)

## Goal

Tap-only update check for the launcher itself and installed suite apps.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/settings/UpdatesSection.kt`

## Steps

1. Settings → Updates: 'Check for updates' compares catalog versionCodes with installed ones; 'Update all' queues them. Launcher self-update included (same verify path).
2. No background polling or scheduled jobs.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 068: <summary>`, push, then continue with the next task (AGENTS.md section 1).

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
