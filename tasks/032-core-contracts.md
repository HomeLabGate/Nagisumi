# Task 032: `:core:contracts` suite IDs, deep links and catalog model

**Phase:** Phase 2: Shared libraries from Scrollback  
**Depends on:** [031e](031e-drawer-search-no-autofocus.md)  
**Size:** small (one session, one commit)

## Goal

Define the shared contract between the launcher and suite apps.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/ARCHITECTURE.md (sections 3, 4, 6)`

## Steps

1. Create `core/contracts` (android-library, namespace `app.nagisumi.core.contracts`, no compose) and include it. Use kotlinx-serialization-json.
2. `SuiteApp` enum: FEED, GALLERY, MUSIC, PLAYER, FILES, NOTES, OFFICE, NEARBY, ICONS, WALLPAPERS with `applicationId`, `debugId`, `displayNameRes` (strings in this module), `role`.
3. `DeepLinks`: builder/parser for `nagisumi://<app>/<route>?<params>`.
4. `SuiteCatalog` @Serializable models matching ARCHITECTURE section 6 (`schemaVersion`, apps, assets per ABI, sha256, certSha256, sizes) + `SuiteCatalog.parse(json): Outcome<SuiteCatalog>` rejecting unknown schemaVersion > 1.
5. Constant `SUITE_PERMISSION = "app.nagisumi.permission.SUITE"`.
6. Tests: catalog parse (valid, missing field, newer schema), deep link round trip.
7. Tick this task in `tasks/PROGRESS.md`, commit as `task 032: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:contracts:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
