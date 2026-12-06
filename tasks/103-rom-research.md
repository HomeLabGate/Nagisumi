# Task 103: ROM research document

**Phase:** Phase 9: Path to a custom ROM (research and scaffolding)  
**Depends on:** [102](102-release-checklist.md)  
**Size:** small (one session, one commit)

## Goal

Write down how a Nagisumi ROM could be built and what it costs.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/ARCHITECTURE.md (section 10)`
- `docs/OPEN_QUESTIONS.md (Q6, Q9)`

## Steps

1. Create `docs/ROM.md`: options (GSI on a Treble base, LineageOS-based device tree if one exists for the Galaxy A54 / a54x Exynos 1380, other devices with official LineageOS), Samsung bootloader unlock and Knox consequences, build machine needs (disk, RAM, time), what becomes possible as system/priv-app (double-tap lock, default roles preset, notification access, silent installs, own Settings and SystemUI theming), risks. Use web research and cite links. No personal details.
2. Tick this task in `tasks/PROGRESS.md`, commit as `task 103: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Doc exists with sources.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
