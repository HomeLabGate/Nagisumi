# Task 031d: FIX search results: long-press should open the app menu

**Phase:** Phase 1 fixes (from the owner's A54 phone checks, 2026-12-06)  
**Depends on:** [030](030-about-licenses.md)  
**Size:** small (one session, one commit)  

## Goal

Search result rows only react to a tap. Long-press must open the same app menu as drawer rows (and home dock icons).

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher/src/main/kotlin/app/nagisumi/home/ui/drawer/DrawerSheet.kt` (the result row with `.clickable { onLaunch(app.key, null) }`, ~line 368, and how the normal grid cells call the long-press menu)
- `tasks/019-app-long-press-menu.md`

## Steps

1. Replace `.clickable` on the search result row with `combinedClickable(onClick = launch, onLongClick = <same menu callback the grid cell uses>)` (`@OptIn(ExperimentalFoundationApi::class)`), with a `confirm()` haptic from `:core:design` like the grid cells.
2. Make sure the menu appears anchored sensibly for a list row (reuse the existing menu host; do not duplicate it).
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 031d: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Long-press on a search result opens the app menu; tap still launches.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:testDebugUnitTest :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Search for an app, long-press the result: the menu with shortcuts, hide, rename, app info and uninstall opens; tap still launches the app.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
- Do not change the phone's default HOME app and do not use adb: the owner runs the phone rechecks
