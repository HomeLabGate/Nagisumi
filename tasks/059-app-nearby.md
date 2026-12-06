# Task 059: Nearby app: LocalSend-compatible sharing

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [058](058-app-files-tools.md)  
**Size:** small (one session, one commit)

## Goal

Nearby app `app.nagisumi.nearby`.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/nearby/`
- `../Scrollback/app/src/main/java/app/scrollback/feature/nearby/NearbyScreen.kt`
- `../Scrollback/docs/DEVELOPMENT.md (Nearby share section)`

## Steps

1. Create `apps/nearby/build.gradle.kts` (android-application + kotlin-compose), namespace and applicationId `app.nagisumi.nearby`, debug suffix `.debug`, versionCode 1, versionName "0.0.1", ABI splits like the launcher. Dependencies: `:core:design`, `:core:common`, `:core:crash`, `:core:contracts`, nanohttpd, okhttp.
2. `include(":apps:nearby")`.
3. `MainActivity` + `NearbyApp : Application` + `AppContainer` (manual DI) + a Navigation Compose shell using `GlassScreen` and `LargeTitle("Nearby")`.
4. Theme `Theme.Nagisumi` (copy the launcher's XML theme into this module's res, or better move it into `:core:design` res if not done yet, and reuse).
5. Placeholder adaptive icon (vector: white glyph on black, see docs/ASSETS.md idea for this app).
6. About screen reusing `OpenSourceLicensesScreen` from `:core:design`.
7. Manifest intent filters: `SEND` and `SEND_MULTIPLE` for `*/*`.
8. Install the crash reporter in `onCreate`.
9. Port `nearby/*` (Client, Discovery, Identity, NearbyManager, NearbyService, Protocol, Server) and `NearbyScreen.kt` with tests. Add NanoHTTPD to THIRD_PARTY_NOTICES.md.
10. Tick this task in `tasks/PROGRESS.md`, commit as `task 059: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:nearby:assembleDebug :apps:nearby:testDebugUnitTest
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Send a file to the LocalSend desktop app and receive one back.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
