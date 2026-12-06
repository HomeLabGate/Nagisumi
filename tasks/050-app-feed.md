# Task 050: Feed app: scaffold and feed

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [049](049-app-gallery.md)  
**Size:** small (one session, one commit)

## Goal

Feed app `app.nagisumi.feed`: the TikTok-style Random/Saved feed.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/feed/`
- `../Scrollback/app/src/main/res/layout/feed_player_view.xml`
- `../Scrollback/docs/guide/feeds.md`

## Steps

1. Create `apps/feed/build.gradle.kts` (android-application + kotlin-compose), namespace and applicationId `app.nagisumi.feed`, debug suffix `.debug`, versionCode 1, versionName "0.0.1", ABI splits like the launcher. Dependencies: `:core:design`, `:core:common`, `:core:crash`, `:core:contracts`, `:core:media`, `:core:servers`, media3-exoplayer, media3-ui, coil-compose, coil-video.
2. `include(":apps:feed")`.
3. `MainActivity` + `FeedApp : Application` + `AppContainer` (manual DI) + a Navigation Compose shell using `GlassScreen` and `LargeTitle("Feed")`.
4. Theme `Theme.Nagisumi` (copy the launcher's XML theme into this module's res, or better move it into `:core:design` res if not done yet, and reuse).
5. Placeholder adaptive icon (vector: white glyph on black, see docs/ASSETS.md idea for this app).
6. About screen reusing `OpenSourceLicensesScreen` from `:core:design`.
7. No special intent filters yet.
8. Install the crash reporter in `onCreate`.
9. Port `feature/feed/*` (FeedScreen, FeedPage, FeedSheets, FeedSpec, FolderChooser) and `feed_player_view.xml`. Reuse `FoldersScreen` approach from Gallery (copy into the app for now; a later cleanup may move it to `:core:media`).
10. Tick this task in `tasks/PROGRESS.md`, commit as `task 050: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:feed:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Feed plays videos smoothly on the A54, like, double-tap, hold 2x work.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
