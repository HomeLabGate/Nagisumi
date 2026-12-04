# Task 021: Hidden apps screen and rename dialog

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [019](019-app-long-press-menu.md)  
**Size:** small (one session, one commit)

## Goal

Let the user rename apps and manage hidden apps.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `core/design/src/main/java/app/nagisumi/core/design/components/Chrome.kt`

## Steps

1. Rename dialog: glass dialog with prefilled text field, original name hint, Cancel / Reset / Save; saves into `renamed`.
2. Hidden apps screen (`ui/settings/HiddenAppsScreen.kt`): GlassScreen + LargeTitle 'Hidden apps', list with Unhide action; reachable from the long-press menu ('Hidden apps…') and later from Settings.
3. Search never shows hidden apps.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 021: <summary>`, push, report, stop.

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
