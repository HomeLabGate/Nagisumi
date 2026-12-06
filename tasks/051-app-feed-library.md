# Task 051: Feed app: Library (likes, playlists, history, search)

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [050](050-app-feed.md)  
**Size:** small (one session, one commit)

## Goal

Port the Library tab.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/library/LibraryScreen.kt`
- `../Scrollback/app/src/main/java/app/scrollback/feature/library/PlaylistDetailScreen.kt`

## Steps

1. Port both screens; add a FloatingGlassNav with tabs Feed | Library | Settings.
2. Port related tests.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 051: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:feed:assembleDebug :apps:feed:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
