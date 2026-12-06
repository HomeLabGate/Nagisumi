# Task 102: v0.1.0 release checklist

**Phase:** Phase 8: Release and polish  
**Depends on:** [101](101-docs-guide.md)  
**Size:** small (one session, one commit)

## Goal

Prepare the first public release (the owner publishes).

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/RELEASING.md`
- `docs/OPEN_QUESTIONS.md`

## Steps

1. Create `CHANGELOG.md` with v0.1.0 notes and `docs/releases/v0.1.0.md`.
2. Bump versionName to 0.1.0 everywhere (versionCode 10).
3. Add a 'Release checklist' to RELEASING.md: Q2 decided (repo public?), all device checklists done, keystore backed up, build-suite, make-catalog, check-private on notes, publish-release, install from a clean phone via the launcher installer.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 102: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Decide Q2, then run scripts/publish-release.sh v0.1.0 yourself.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
