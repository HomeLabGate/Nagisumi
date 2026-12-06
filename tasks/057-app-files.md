# Task 057: Files app: scaffold and file manager

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [056](056-app-player-watch.md)  
**Size:** small (one session, one commit)

## Goal

Files app `app.nagisumi.files`.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/files/`

## Steps

1. Create `apps/files/build.gradle.kts` (android-application + kotlin-compose), namespace and applicationId `app.nagisumi.files`, debug suffix `.debug`, versionCode 1, versionName "0.0.1", ABI splits like the launcher. Dependencies: `:core:design`, `:core:common`, `:core:crash`, `:core:contracts`, `:core:files`, `:core:servers`, coil-compose.
2. `include(":apps:files")`.
3. `MainActivity` + `FilesApp : Application` + `AppContainer` (manual DI) + a Navigation Compose shell using `GlassScreen` and `LargeTitle("Files")`.
4. Theme `Theme.Nagisumi` (copy the launcher's XML theme into this module's res, or better move it into `:core:design` res if not done yet, and reuse).
5. Placeholder adaptive icon (vector: white glyph on black, see docs/ASSETS.md idea for this app).
6. About screen reusing `OpenSourceLicensesScreen` from `:core:design`.
7. Manifest intent filters: none besides MAIN/LAUNCHER (no GET_CONTENT or OPEN_DOCUMENT handling yet).
8. Install the crash reporter in `onCreate`.
9. Port `FilesHomeScreen`, `FileBrowserScreen`, `CategoryScreen`, `TrashScreen`, `FileUi`, `FileRoute`. Keep the optional `MANAGE_EXTERNAL_STORAGE` explanation flow from Scrollback.
10. Opening a file uses `Intent.ACTION_VIEW` (so Nagisumi Player/Office/Notes/Gallery are offered when installed).
11. Tick this task in `tasks/PROGRESS.md`, commit as `task 057: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:files:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
