# Task 036: `:core:servers` part 3: Subsonic and Jellyfin

**Phase:** Phase 2: Shared libraries from Scrollback  
**Depends on:** [035](035-servers-webdav.md)  
**Size:** small (one session, one commit)

## Goal

Port the Subsonic and Jellyfin clients (music and video).

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/remote/music/`
- `../Scrollback/app/src/main/java/app/scrollback/remote/jellyfin/`

## Steps

1. Create `core/servers/build.gradle.kts` (android-library, namespace `app.nagisumi.core.servers`, minSdk 33, compileSdk 37, Java 17; add compose only if UI files are ported) and `include(":core:servers")`.
2. Port these Scrollback files into package `app.nagisumi.core.servers` (keep sub-packages): `remote/music/Subsonic.kt`, `remote/music/Jellyfin.kt`, `remote/jellyfin/JellyfinVideoApi.kt`, `remote/jellyfin/JellyfinVideo.kt`, `remote/jellyfin/JellyfinErrors.kt`, `accounts/MusicServers.kt (rest of it)`.
3. Rename `Sb*` tokens to `Ng*`, replace `app.scrollback` imports, keep behaviour. Add only the dependencies these files need (from the version catalog).
4. Port the matching unit tests from `../Scrollback/app/src/test/` (search by class name with `rg -l`).
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 036: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; ported tests pass (MockWebServer ones included).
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
