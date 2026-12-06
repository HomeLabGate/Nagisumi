# Task 035: `:core:servers` part 2: WebDAV and Nextcloud

**Phase:** Phase 2: Shared libraries from Scrollback  
**Depends on:** [034](034-servers-http.md)  
**Size:** small (one session, one commit)

## Goal

Port WebDAV client, DAV parser and Nextcloud Login Flow v2.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/remote/webdav/`
- `../Scrollback/app/src/main/java/app/scrollback/remote/nextcloud/Nextcloud.kt`

## Steps

1. Create `core/servers/build.gradle.kts` (android-library, namespace `app.nagisumi.core.servers`, minSdk 33, compileSdk 37, Java 17; add compose only if UI files are ported) and `include(":core:servers")`.
2. Port these Scrollback files into package `app.nagisumi.core.servers` (keep sub-packages): `remote/webdav/WebDavClient.kt`, `remote/webdav/DavParser.kt`, `remote/nextcloud/Nextcloud.kt`.
3. Rename `Sb*` tokens to `Ng*`, replace `app.scrollback` imports, keep behaviour. Add only the dependencies these files need (from the version catalog).
4. Port the matching unit tests from `../Scrollback/app/src/test/` (search by class name with `rg -l`).
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 035: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; ported tests (DavParser etc.) pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:servers:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
