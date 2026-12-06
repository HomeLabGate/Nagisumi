# Task 034: `:core:servers` part 1: accounts, credentials, HTTP

**Phase:** Phase 2: Shared libraries from Scrollback  
**Depends on:** [033](033-core-crash.md)  
**Size:** small (one session, one commit)

## Goal

Start the servers library: accounts model, Keystore credential store, OkHttp, redirects, probe.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/accounts/`
- `../Scrollback/app/src/main/java/app/scrollback/remote/Http.kt`
- `../Scrollback/app/src/main/java/app/scrollback/remote/Redirects.kt`
- `../Scrollback/app/src/main/java/app/scrollback/remote/ServerProbe.kt`
- `../Scrollback/app/src/main/java/app/scrollback/remote/LocalNetwork.kt`
- `../Scrollback/docs/DEVELOPMENT.md (Server connections section)`

## Steps

1. Create `core/servers/build.gradle.kts` (android-library, namespace `app.nagisumi.core.servers`, minSdk 33, compileSdk 37, Java 17; add compose only if UI files are ported) and `include(":core:servers")`.
2. Port these Scrollback files into package `app.nagisumi.core.servers` (keep sub-packages): `accounts/Accounts.kt`, `accounts/ServerManager.kt`, `accounts/MusicServers.kt (only the model types if it pulls music code; else defer)`, `remote/Http.kt`, `remote/Redirects.kt`, `remote/ServerProbe.kt`, `remote/LocalNetwork.kt`, `the CredentialStore (find it with `rg -n 'class CredentialStore' ../Scrollback`)`.
3. Rename `Sb*` tokens to `Ng*`, replace `app.scrollback` imports, keep behaviour. Add only the dependencies these files need (from the version catalog).
4. Port the matching unit tests from `../Scrollback/app/src/test/` (search by class name with `rg -l`).
5. Skip anything that needs WebDAV/Subsonic/Jellyfin/SFTP; those come in the next tasks. Leave a `TODO(task NNN)` only where a type is referenced and stub it minimally.
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 034: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] `:core:servers` builds and ported tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:servers:assembleDebug :core:servers:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
