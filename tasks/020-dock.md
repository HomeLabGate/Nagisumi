# Task 020: Dock with default apps

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [019](019-app-long-press-menu.md)  
**Size:** small (one session, one commit)

## Goal

Render the dock from settings; fill sensible defaults on first run.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher/src/main/java/app/nagisumi/home/ui/home/HomeScreen.kt`

## Steps

1. Dock shows `settings.dock` icons (no labels), tap launches, long-press opens AppMenu with 'Remove from dock'.
2. First run (dock all null): resolve defaults by intent: dialer (`ACTION_DIAL`), SMS (`ACTION_SENDTO smsto:`), browser (`ACTION_VIEW https://`), camera (`MediaStore.ACTION_IMAGE_CAPTURE` → launcher activity of that package). Put this resolver in `data/DefaultAppResolver.kt` (later extended for suite apps).
3. Empty slot shows a faint plus; tapping it opens the drawer in 'pick for dock' mode.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 020: <summary>`, push, report, stop.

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
