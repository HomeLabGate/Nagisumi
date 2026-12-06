# Task 033: `:core:crash` local crash log

**Phase:** Phase 2: Shared libraries from Scrollback  
**Depends on:** [032](032-core-contracts.md)  
**Size:** small (one session, one commit)

## Goal

Port Scrollback's local-only crash log so every app can record and show crashes.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/core/crash/CrashLogStore.kt`
- `../Scrollback/app/src/main/java/app/scrollback/core/crash/CrashReporter.kt`
- `../Scrollback/app/src/main/java/app/scrollback/feature/settings/CrashLogScreen.kt`

## Steps

1. Create `core/crash/build.gradle.kts` (android-library, namespace `app.nagisumi.core.crash`, minSdk 33, compileSdk 37, Java 17; add compose only if UI files are ported) and `include(":core:crash")`.
2. Port these Scrollback files into package `app.nagisumi.core.crash` (keep sub-packages): `core/crash/CrashLogStore.kt`, `core/crash/CrashReporter.kt`, `feature/settings/CrashLogScreen.kt`.
3. Rename `Sb*` tokens to `Ng*`, replace `app.scrollback` imports, keep behaviour. Add only the dependencies these files need (from the version catalog).
4. Port the matching unit tests from `../Scrollback/app/src/test/` (search by class name with `rg -l`).
5. Install the reporter in the launcher's `NagisumiApp.onCreate` and add Settings → About → Crash log.
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 033: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:crash:assembleDebug :core:crash:testDebugUnitTest :launcher:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
