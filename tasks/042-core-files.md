# Task 042: `:core:files` file backends

**Phase:** Phase 2: Shared libraries from Scrollback  
**Depends on:** [041](041-media-core-utils.md)  
**Size:** small (one session, one commit)

## Goal

Port the file manager backend layer.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/files/`
- `../Scrollback/docs/DEVELOPMENT.md (File manager internals)`

## Steps

1. Create `core/files/build.gradle.kts` (android-library, namespace `app.nagisumi.core.files`, minSdk 33, compileSdk 37, Java 17; add compose only if UI files are ported) and `include(":core:files")`.
2. Port these Scrollback files into package `app.nagisumi.core.files` (keep sub-packages): `files/FileBackend.kt`, `files/FileNode.kt`, `files/FileRepository.kt`, `files/FileSort.kt`, `files/FileNames.kt`, `files/FileCopier.kt`, `files/Trash.kt`, `files/Archives.kt`.
3. Rename `Sb*` tokens to `Ng*`, replace `app.scrollback` imports, keep behaviour. Add only the dependencies these files need (from the version catalog).
4. Port the matching unit tests from `../Scrollback/app/src/test/` (search by class name with `rg -l`).
5. Add Apache Commons Compress and XZ to THIRD_PARTY_NOTICES.md.
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 042: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; ported tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:files:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
