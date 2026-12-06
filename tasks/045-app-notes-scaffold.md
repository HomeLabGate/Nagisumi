# Task 045: Notes app scaffold

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [044](044-core-update.md)  
**Size:** small (one session, one commit)

## Goal

First standalone suite app shell: `app.nagisumi.notes`.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/ARCHITECTURE.md (sections 2-4)`
- `launcher/build.gradle.kts`

## Steps

1. Create `apps/notes/build.gradle.kts` (android-application + kotlin-compose), namespace and applicationId `app.nagisumi.notes`, debug suffix `.debug`, versionCode 1, versionName "0.0.1", ABI splits like the launcher. Dependencies: `:core:design`, `:core:common`, `:core:crash`, `:core:contracts`.
2. `include(":apps:notes")`.
3. `MainActivity` + `NotesApp : Application` + `AppContainer` (manual DI) + a Navigation Compose shell using `GlassScreen` and `LargeTitle("Notes")`.
4. Theme `Theme.Nagisumi` (copy the launcher's XML theme into this module's res, or better move it into `:core:design` res if not done yet, and reuse).
5. Placeholder adaptive icon (vector: white glyph on black, see docs/ASSETS.md idea for this app).
6. About screen reusing `OpenSourceLicensesScreen` from `:core:design`.
7. Manifest intent filters: VIEW and EDIT for `text/markdown` and `text/plain`.
8. Install the crash reporter in `onCreate`.
9. Tick this task in `tasks/PROGRESS.md`, commit as `task 045: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] `:apps:notes:assembleDebug` builds an installable APK.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:notes:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
