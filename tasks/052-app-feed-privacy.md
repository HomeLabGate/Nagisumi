# Task 052: Feed app: PIN lock, hidden items, duplicates

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [051](051-app-feed-library.md)  
**Size:** small (one session, one commit)

## Goal

Port the lock screen, hidden items and the duplicate finder screen.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/lock/LockScreen.kt`
- `../Scrollback/app/src/main/java/app/scrollback/feature/settings/DuplicatesScreen.kt`
- `../Scrollback/docs/guide/pin-and-hidden-items.md`

## Steps

1. Port `LockScreen.kt` (keypad) and `DuplicatesScreen.kt`; wire PIN using `PinHasher` from `:core:media`.
2. Feed settings screen: folders, playback, privacy (PIN), duplicates.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 052: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:feed:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
