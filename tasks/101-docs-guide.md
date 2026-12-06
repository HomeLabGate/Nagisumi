# Task 101: README screenshots and user guide

**Phase:** Phase 8: Release and polish  
**Depends on:** [100](100-performance-pass.md)  
**Size:** small (one session, one commit)

## Goal

User-facing docs for v0.1.0.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/README.md`
- `../Scrollback/docs/guide/README.md`

## Steps

1. README: hero, feature table with icons (like Scrollback), download section, screenshots table (paths `docs/assets/screens/*.webp`, owner adds images).
2. `docs/guide/`: getting started, launcher basics, suite apps, voice typing, rewrite, icon packs and wallpapers, privacy, FAQ.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 101: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Docs exist; links valid (`grep -o '](docs/[^)]*)' README.md` files exist).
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
