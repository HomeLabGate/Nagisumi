# Task 062: Default app resolver prefers suite apps

**Phase:** Phase 4: Launcher integration and optional packages  
**Depends on:** [061](061-suite-device-checklist.md)  
**Size:** small (one session, one commit)

## Goal

Resolve each role (files, music, gallery, player, notes, office, feed, nearby) to the Nagisumi app if installed, else the best system app.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher/src/main/java/app/nagisumi/home/data/DefaultAppResolver.kt`
- `docs/ARCHITECTURE.md (section 5)`

## Steps

1. launcher-core: pure `RolePreference.choose(role, installed: Set<String>, systemCandidates: List<String>, userChoice: String?)` → user choice > suite app (release id, then debug id) > first system candidate; tests.
2. launcher: extend `DefaultAppResolver` to query `PackageManager` for installed suite IDs and system candidates per role intent (e.g. music = `Intent.ACTION_VIEW` audio/*; files = `Intent.ACTION_VIEW` with `DocumentsContract` root or the system Files app).
3. Settings → Default apps: list roles with the current choice; tap to pick another installed handler.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 062: <summary>`, push, then continue with the next task (AGENTS.md section 1).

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
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
