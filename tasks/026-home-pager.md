# Task 026: Home pages with page dots

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [024](024-launcher-settings.md)  
**Size:** small (one session, one commit)

## Goal

Horizontal pager: page 0 Home, page 1 Widgets (empty state for now).

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Wrap home in `HorizontalPager(pageCount = 2)`; page dots as small pills above the dock; current page saved.
2. Page 1: `EmptyState` 'No widgets yet' + button 'Add widget' (wired in next task).
3. Vertical drawer drag must still work on both pages (resolve gesture conflict: horizontal pager, vertical drawer).
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 026: <summary>`, push, report, stop.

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
