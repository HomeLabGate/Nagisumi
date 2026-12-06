# Task 056: Player app: Watch (Jellyfin movies and shows)

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [055](055-app-player.md)  
**Size:** small (one session, one commit)

## Goal

Port Watch into the Player app.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/watch/`
- `../Scrollback/app/src/main/java/app/scrollback/watch/Watch.kt`

## Steps

1. Port `WatchScreens.kt`, `WatchPlayer.kt`, `watch/Watch.kt`; Player gets tabs Local | Watch.
2. Servers settings via `:core:servers` UI.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 056: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:player:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
