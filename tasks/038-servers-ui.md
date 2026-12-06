# Task 038: `:core:servers` part 5: servers screens

**Phase:** Phase 2: Shared libraries from Scrollback  
**Depends on:** [037](037-servers-remote-fs.md)  
**Size:** small (one session, one commit)

## Goal

Port the servers management UI so every app can add and test servers.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/servers/ServersScreen.kt`
- `../Scrollback/app/src/main/java/app/scrollback/feature/servers/ConnectionUi.kt`
- `../Scrollback/app/src/main/java/app/scrollback/ui/components/LocalNetworkPrompt.kt`

## Steps

1. Create `core/servers/build.gradle.kts` (android-library, namespace `app.nagisumi.core.servers.ui`, minSdk 33, compileSdk 37, Java 17; add compose only if UI files are ported) and `include(":core:servers")`.
2. Port these Scrollback files into package `app.nagisumi.core.servers.ui` (keep sub-packages): `feature/servers/ServersScreen.kt`, `feature/servers/ConnectionUi.kt`, `ui/components/LocalNetworkPrompt.kt`.
3. Rename `Sb*` tokens to `Ng*`, replace `app.scrollback` imports, keep behaviour. Add only the dependencies these files need (from the version catalog).
4. Port the matching unit tests from `../Scrollback/app/src/test/` (search by class name with `rg -l`).
5. Enable compose in `:core:servers` and depend on `:core:design`. Make the screen take callbacks instead of app navigation.
6. Leave `NextcloudBrowseScreen` for the Files app task.
7. Tick this task in `tasks/PROGRESS.md`, commit as `task 038: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; previews render.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:servers:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
