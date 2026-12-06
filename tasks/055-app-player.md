# Task 055: Player app: scaffold and libVLC player

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [054](054-app-music-servers.md)  
**Size:** small (one session, one commit)

## Goal

Player app `app.nagisumi.player` with the full movie player.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/fullplayer/`
- `../Scrollback/docs/DEVELOPMENT.md (Scrollback Player section)`

## Steps

1. Create `apps/player/build.gradle.kts` (android-application + kotlin-compose), namespace and applicationId `app.nagisumi.player`, debug suffix `.debug`, versionCode 1, versionName "0.0.1", ABI splits like the launcher. Dependencies: `:core:design`, `:core:common`, `:core:crash`, `:core:contracts`, `:core:media`, `:core:servers`, libvlc.
2. `include(":apps:player")`.
3. `MainActivity` + `PlayerApp : Application` + `AppContainer` (manual DI) + a Navigation Compose shell using `GlassScreen` and `LargeTitle("Player")`.
4. Theme `Theme.Nagisumi` (copy the launcher's XML theme into this module's res, or better move it into `:core:design` res if not done yet, and reuse).
5. Placeholder adaptive icon (vector: white glyph on black, see docs/ASSETS.md idea for this app).
6. About screen reusing `OpenSourceLicensesScreen` from `:core:design`.
7. Manifest intent filters: VIEW for `video/*` (file, content, http, https schemes).
8. Install the crash reporter in `onCreate`.
9. Port all `fullplayer/*` files (FullPlayerActivity, Screen, Service, LoopbackStream, PlayQueue, PlayerMath, PlayerPrefs, VlcEngine) and their tests.
10. Home screen: recent videos + 'Open file'. Add libVLC (LGPL-2.1, dynamically linked) to THIRD_PARTY_NOTICES.md.
11. Tick this task in `tasks/PROGRESS.md`, commit as `task 055: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:player:assembleDebug :apps:player:testDebugUnitTest
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Open an MKV with subtitles from Files; PiP works.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
