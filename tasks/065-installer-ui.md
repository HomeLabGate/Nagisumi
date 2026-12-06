# Task 065: Settings → Apps: suite catalog screen

**Phase:** Phase 4: Launcher integration and optional packages  
**Depends on:** [064](064-suite-release-script.md)  
**Size:** small (one session, one commit)

## Goal

Show available suite apps with install state, version and size.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `core/update/src/main/java/app/nagisumi/core/update/`

## Steps

1. Screen `ui/apps/SuiteAppsScreen.kt` + ViewModel: fetch catalog via `ReleaseClient` (tap-to-refresh, no background polling); list each app with icon placeholder, summary, size for this ABI, state: Not installed / Installed vX / Update available.
2. Offline or 404: friendly error with 'Try again'. Optional token field hidden under 'Advanced' (stored with the Keystore credential store from `:core:servers`) for the private-repo phase.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 065: <summary>`, push, then continue with the next task (AGENTS.md section 1).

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
