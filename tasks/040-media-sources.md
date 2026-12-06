# Task 040: `:core:media` part 2: MediaSource and library repository

**Phase:** Phase 2: Shared libraries from Scrollback  
**Depends on:** [039](039-media-db.md)  
**Size:** small (one session, one commit)

## Goal

Port the MediaSource abstraction and the library repository.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/data/source/`
- `../Scrollback/app/src/main/java/app/scrollback/data/repo/LibraryRepository.kt`

## Steps

1. Create `core/media/build.gradle.kts` (android-library, namespace `app.nagisumi.core.media`, minSdk 33, compileSdk 37, Java 17; add compose only if UI files are ported) and `include(":core:media")`.
2. Port these Scrollback files into package `app.nagisumi.core.media` (keep sub-packages): `data/source/MediaSource.kt`, `data/source/MediaSourceRegistry.kt`, `data/source/RawMediaSource.kt`, `data/source/SafMediaSource.kt`, `data/source/WebDavMediaSource.kt`, `data/repo/LibraryRepository.kt`.
3. Rename `Sb*` tokens to `Ng*`, replace `app.scrollback` imports, keep behaviour. Add only the dependencies these files need (from the version catalog).
4. Port the matching unit tests from `../Scrollback/app/src/test/` (search by class name with `rg -l`).
5. Depend on `:core:servers` for WebDAV.
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 040: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:media:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
