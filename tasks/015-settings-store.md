# Task 015: Launcher settings model and DataStore

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [011](011-launcher-core-module.md), [013](013-app-repository.md)  
**Size:** small (one session, one commit)

## Goal

Persist launcher settings: dock, hidden apps, renamed labels, grid columns, drawer options.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher-core/src/main/kotlin/app/nagisumi/launcher/core/`

## Steps

1. In `launcher-core`, add `LauncherSettings` data class: `dock: List<AppKey?>` (size 4-5), `hidden: Set<AppKey>`, `renamed: Map<AppKey,String>`, `drawerColumns: Int` (4 or 5, default 4), `openKeyboardOnDrawer: Boolean` (false), `dockSize` (4), `schemaVersion = 1`. Add a pure `LauncherSettingsCodec` using kotlinx-serialization-json (add `kotlinx-serialization-json` library and the `org.jetbrains.kotlin.plugin.serialization` plugin alias `kotlin-serialization` to the catalog, version = kotlin; latest stable serialization-json 1.x)
2. In `launcher`, add `data/SettingsRepository.kt` backed by Preferences DataStore storing the encoded string; expose `settings: StateFlow<LauncherSettings>` and suspend `update { }`.
3. Tests in launcher-core: codec round trip, unknown keys ignored, invalid input returns defaults.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 015: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Tests pass; launcher builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher-core:test :launcher:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
