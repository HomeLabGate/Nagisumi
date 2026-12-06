# Task 058: Files app: archives, network storage, Convert

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [057](057-app-files.md)  
**Size:** small (one session, one commit)

## Goal

Port the remaining Files tools.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/files/ArchiveUi.kt`
- `../Scrollback/app/src/main/java/app/scrollback/feature/files/RemoteStorageScreen.kt`
- `../Scrollback/app/src/main/java/app/scrollback/feature/servers/NextcloudBrowseScreen.kt`
- `../Scrollback/app/src/main/java/app/scrollback/convert/`
- `../Scrollback/app/src/main/java/app/scrollback/feature/convert/ConvertScreen.kt`

## Steps

1. Port ArchiveUi, RemoteStorageScreen, NextcloudBrowseScreen, `convert/Vert.kt`, `convert/VertService.kt`, ConvertScreen. Files → Tools lists Archives and Convert (Notes and Office are separate apps now: show 'Open Notes' / 'Open Office' buttons that launch them by package, or offer install via `nagisumi://` if missing — just hide if missing for now).
2. Tick this task in `tasks/PROGRESS.md`, commit as `task 058: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:files:assembleDebug :apps:files:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
