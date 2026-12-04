# Task 017: Search in the drawer

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [016](016-app-drawer.md)  
**Size:** small (one session, one commit)

## Goal

A search pill at the top of the drawer filters apps with the ranker; Enter launches the top hit.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher-core/src/main/kotlin/app/nagisumi/launcher/core/SearchRanker.kt`

## Steps

1. Add a `GlassPill` text field at the top of the drawer; when `openKeyboardOnDrawer` is true focus it on open.
2. Non-empty query: replace the grid with ranked results (top hit highlighted with `ChromeHighlight`).
3. IME action Go/Enter launches the top hit. If there are no results, show one row 'Search the web for “…”' that fires `Intent.ACTION_WEB_SEARCH` (fallback `ACTION_VIEW` of a search URL is NOT added; only the intent).
4. Clear button resets. Query survives rotation.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 017: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Builds; a JVM test is not needed (ranker already tested).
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
