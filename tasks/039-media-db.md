# Task 039: `:core:media` part 1: Room database and prefs

**Phase:** Phase 2: Shared libraries from Scrollback  
**Depends on:** [038](038-servers-ui.md)  
**Size:** small (one session, one commit)

## Goal

Port the media index database (entities, DAOs, schemas) and media settings store.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/data/db/`
- `../Scrollback/app/src/main/java/app/scrollback/data/prefs/`
- `../Scrollback/app/schemas/`

## Steps

1. Create `core/media/build.gradle.kts` (android-library, namespace `app.nagisumi.core.media`, minSdk 33, compileSdk 37, Java 17; add compose only if UI files are ported) and `include(":core:media")`.
2. Port these Scrollback files into package `app.nagisumi.core.media` (keep sub-packages): `data/db/AppDatabase.kt (rename to MediaDatabase)`, `data/db/Daos.kt`, `data/db/Entities.kt`, `data/prefs/FeedStateStore.kt`, `data/prefs/SettingsStore.kt (only media/feed related keys; leave app-specific ones for the apps)`.
3. Rename `Sb*` tokens to `Ng*`, replace `app.scrollback` imports, keep behaviour. Add only the dependencies these files need (from the version catalog).
4. Port the matching unit tests from `../Scrollback/app/src/test/` (search by class name with `rg -l`).
5. Apply KSP + Room; export schemas to `core/media/schemas`. Start at version 1 (fresh database; do NOT copy Scrollback's migrations).
6. Note: each suite app will have its own copy of the database file (per-app storage); that is expected.
7. Tick this task in `tasks/PROGRESS.md`, commit as `task 039: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; Room schema JSON generated; tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:media:assembleDebug :core:media:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
