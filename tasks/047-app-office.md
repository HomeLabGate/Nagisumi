# Task 047: Office app: scaffold and parsers

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [046](046-app-notes-feature.md)  
**Size:** small (one session, one commit)

## Goal

Office viewer app `app.nagisumi.office` with the OOXML/CSV parsers.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/office/Office.kt`
- `../Scrollback/app/src/main/java/app/scrollback/office/OfficeIo.kt`

## Steps

1. Create `apps/office/build.gradle.kts` (android-application + kotlin-compose), namespace and applicationId `app.nagisumi.office`, debug suffix `.debug`, versionCode 1, versionName "0.0.1", ABI splits like the launcher. Dependencies: `:core:design`, `:core:common`, `:core:crash`, `:core:contracts`.
2. `include(":apps:office")`.
3. `MainActivity` + `OfficeApp : Application` + `AppContainer` (manual DI) + a Navigation Compose shell using `GlassScreen` and `LargeTitle("Office")`.
4. Theme `Theme.Nagisumi` (copy the launcher's XML theme into this module's res, or better move it into `:core:design` res if not done yet, and reuse).
5. Placeholder adaptive icon (vector: white glyph on black, see docs/ASSETS.md idea for this app).
6. About screen reusing `OpenSourceLicensesScreen` from `:core:design`.
7. Manifest intent filters: VIEW for `application/pdf`, docx/xlsx/pptx MIME types, `text/csv`.
8. Install the crash reporter in `onCreate`.
9. Port `office/Office.kt` and `office/OfficeIo.kt` and their unit tests (fixtures included; check `scripts/make-office-fixtures.py` in Scrollback if fixtures are generated).
10. Tick this task in `tasks/PROGRESS.md`, commit as `task 047: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; parser tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:office:assembleDebug :apps:office:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
