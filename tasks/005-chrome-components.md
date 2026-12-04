# Task 005: Port chrome components and swipe tabs

**Phase:** Phase 0: Foundation  
**Depends on:** [004](004-glass-components.md)  
**Size:** small (one session, one commit)

## Goal

Port navigation and settings components so screens can be built in the Scrollback style.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/ui/components/Chrome.kt`
- `../Scrollback/app/src/main/java/app/scrollback/ui/components/SwipeTabs.kt`
- `../Scrollback/app/src/main/java/app/scrollback/ui/components/Common.kt`

## Steps

1. Port `Chrome.kt` → `components/Chrome.kt`: FloatingGlassNav, LargeTitle, CollapsingTopBar, SectionCard, SettingsRow, RowDivider, GlassPill, EmptyState, `SbSwitch` renamed `NgSwitch`, SegmentedToggle.
2. Port `SwipeTabs.kt` → `components/SwipeTabs.kt`.
3. From `Common.kt` port only generic helpers used by the files above (skip media-specific ones).
4. Add previews for FloatingGlassNav, SettingsRow inside SectionCard, SegmentedToggle.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 005: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Module builds.
- [ ] `grep -rn 'app.scrollback' core/` is empty.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:design:assembleDebug :core:design:testDebugUnitTest
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
