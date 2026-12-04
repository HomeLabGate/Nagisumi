# Task 014: Home layout: clock, date and dock frame

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [013](013-app-repository.md)  
**Size:** small (one session, one commit)

## Goal

Build the home page look: large clock and date top-left, empty glass dock at the bottom.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/DESIGN.md (section 4)`
- `core/design/src/main/java/app/nagisumi/core/design/components/Glass.kt`

## Steps

1. Add `ui/home/HomeScreen.kt` (stateless) + `HomeViewModel`.
2. Clock: `NgType.clockLarge`, updates every minute via `Intent.ACTION_TIME_TICK` receiver flow; 12/24 h from system `DateFormat.is24HourFormat`. Date line: `EEEE, d MMMM` in the default locale, secondary text colour. Tap clock → opens the system alarms (`AlarmClock.ACTION_SHOW_ALARMS`).
3. Dock: a `chromeGlass` pill 16 dp above the navigation bar inset, 4 empty circular slots (filled in task 019).
4. Respect `WindowInsets.safeDrawing`. Remove the app-count debug text.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 014: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Builds; a Compose preview of HomeScreen exists.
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
