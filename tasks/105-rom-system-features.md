# Task 105: System-only features plan

**Phase:** Phase 9: Path to a custom ROM (research and scaffolding)  
**Depends on:** [104](104-rom-vendor-skeleton.md)  
**Size:** small (one session, one commit)

## Goal

List launcher features that need system privileges and how they would be gated.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Add `docs/ROM.md#system-features`: double-tap to lock (`PowerManager.goToSleep` with `DEVICE_POWER`), preset default apps via role overlays, recents integration (`config_recentsComponentName`), silent suite updates, notification listener for a now-playing card. In code, add a `SystemCapabilities` object in launcher-core (pure flags) and a check in the launcher that enables 'Double-tap to lock' only when the permission is granted (no-op on stock).
2. Unit test for `SystemCapabilities` defaults (all off on stock).
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 105: <summary>`, push, then continue with the next task (AGENTS.md section 1).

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
