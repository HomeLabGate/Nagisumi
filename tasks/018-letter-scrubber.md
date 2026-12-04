# Task 018: Letter scrubber with haptics

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [017](017-drawer-search.md)  
**Size:** small (one session, one commit)

## Goal

A thin vertical A-Z scrubber on the right edge of the drawer grid jumps to letter sections.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher/src/main/java/app/nagisumi/home/ui/drawer/DrawerSheet.kt`

## Steps

1. In launcher-core add `LetterIndex.build(apps): List<Pair<Char, Int>>` (first letter uppercased, digits/other grouped under '#') with tests.
2. UI: 20 dp wide column of letters (only those present), drag/tap selects a letter → `gridState.scrollToItem(index)` and a `tick()` haptic on each letter change; a floating glass bubble shows the current letter.
3. Hidden while searching.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 018: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Tests pass; builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher-core:test :launcher:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
