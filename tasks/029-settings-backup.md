# Task 029: Backup and restore launcher settings

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [024](024-launcher-settings.md)  
**Size:** small (one session, one commit)

## Goal

Export and import launcher settings as a versioned JSON file via the document picker.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher-core/src/main/kotlin/app/nagisumi/launcher/core/LauncherSettings.kt`

## Steps

1. launcher-core: `SettingsBackup.export(settings): String` (JSON with `format: "nagisumi-launcher-settings"`, `schemaVersion`) and `import(text): Outcome<LauncherSettings>` rejecting wrong format, newer schema, or > 256 KB.
2. Settings → Backup: Export (`ACTION_CREATE_DOCUMENT`, `application/json`) and Restore (`ACTION_OPEN_DOCUMENT`). Restore replaces settings only after a successful parse; show a result message.
3. Tests: round trip, wrong format, too big, newer schema.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 029: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Tests pass; builds.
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
