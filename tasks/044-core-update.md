# Task 044: `:core:update` releases, verification and installer

**Phase:** Phase 2: Shared libraries from Scrollback  
**Depends on:** [043](043-core-playback.md)  
**Size:** small (one session, one commit)

## Goal

Generalise Scrollback's updater for many packages and the suite catalog.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/update/Releases.kt`
- `../Scrollback/app/src/main/java/app/scrollback/update/Updater.kt`
- `../Scrollback/app/src/main/java/app/scrollback/feature/settings/UpdatesSection.kt`
- `docs/ARCHITECTURE.md (section 6)`

## Steps

1. Create `core/update/build.gradle.kts` (android-library, namespace `app.nagisumi.core.update`, minSdk 33, compileSdk 37, Java 17; add compose only if UI files are ported) and `include(":core:update")`.
2. Port these Scrollback files into package `app.nagisumi.core.update` (keep sub-packages): `update/Releases.kt`, `update/Updater.kt`.
3. Rename `Sb*` tokens to `Ng*`, replace `app.scrollback` imports, keep behaviour. Add only the dependencies these files need (from the version catalog).
4. Port the matching unit tests from `../Scrollback/app/src/test/` (search by class name with `rg -l`).
5. Generalise: `ReleaseClient(repo = "PouryaFA81/Nagisumi-v2", token: String?)` fetches the latest release and its `catalog.json` asset → `SuiteCatalog` (from `:core:contracts`).
6. `ApkVerifier.verify(file, expectedPackage, expectedSha256, expectedCertSha256): Outcome<Unit>` using `MessageDigest` and `PackageManager.getPackageArchiveInfo(GET_SIGNING_CERTIFICATES)`; the pure SHA part is unit-tested.
7. `SuiteInstaller.install(file): Flow<InstallState>` with a `PackageInstaller` session and a `PendingIntent` status receiver; sets `setRequireUserAction(USER_ACTION_NOT_REQUIRED)` on API 31+.
8. `AbiPicker.pick(assets, Build.SUPPORTED_ABIS)` (pure, tested).
9. Tick this task in `tasks/PROGRESS.md`, commit as `task 044: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; tests for AbiPicker, SHA check and catalog parsing pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:update:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
