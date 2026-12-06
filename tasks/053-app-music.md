# Task 053: Music app: scaffold and library screens

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [052](052-app-feed-privacy.md)  
**Size:** small (one session, one commit)

## Goal

Music app `app.nagisumi.music` with songs/artists/albums/folders/playlists.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/music/MusicScreens.kt`
- `../Scrollback/app/src/main/java/app/scrollback/feature/music/Player.kt`

## Steps

1. Create `apps/music/build.gradle.kts` (android-application + kotlin-compose), namespace and applicationId `app.nagisumi.music`, debug suffix `.debug`, versionCode 1, versionName "0.0.1", ABI splits like the launcher. Dependencies: `:core:design`, `:core:common`, `:core:crash`, `:core:contracts`, `:core:media`, `:core:playback`, `:core:servers`, coil-compose.
2. `include(":apps:music")`.
3. `MainActivity` + `MusicApp : Application` + `AppContainer` (manual DI) + a Navigation Compose shell using `GlassScreen` and `LargeTitle("Music")`.
4. Theme `Theme.Nagisumi` (copy the launcher's XML theme into this module's res, or better move it into `:core:design` res if not done yet, and reuse).
5. Placeholder adaptive icon (vector: white glyph on black, see docs/ASSETS.md idea for this app).
6. About screen reusing `OpenSourceLicensesScreen` from `:core:design`.
7. Manifest intent filters: VIEW for `audio/*`.
8. Install the crash reporter in `onCreate`.
9. Port `MusicScreens.kt` and `Player.kt`; mini player from `:core:playback` floats above the nav.
10. Tick this task in `tasks/PROGRESS.md`, commit as `task 053: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:music:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Play local songs, background playback with lock-screen controls.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
