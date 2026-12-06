# Task 099: Accessibility and reduced motion pass

**Phase:** Phase 8: Release and polish  
**Depends on:** [098](098-release-signing.md)  
**Size:** small (one session, one commit)

## Goal

TalkBack labels, font scale, reduced motion across the launcher.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Every icon button has a string `contentDescription`; drawer/dock items announce app names; menus focus correctly.
2. Check layouts at font scale 2.0 in previews; fix clipping.
3. When `NgMotion.reduced` is true, replace springs/scale with short fades.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 099: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; lint has no new accessibility warnings.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:lintDebug :launcher:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
