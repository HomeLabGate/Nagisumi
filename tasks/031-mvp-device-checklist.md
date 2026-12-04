# Task 031: Launcher MVP device checklist

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [030](030-about-licenses.md), [029](029-settings-backup.md), [028](028-home-glance.md), [027](027-widgets-host.md), [025](025-wallpaper-blur.md), [018](018-letter-scrubber.md)  
**Size:** small (one session, one commit)

## Goal

Write the manual test list for the launcher MVP. The owner runs it on the A54.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/ROADMAP.md (Phase 1)`

## Steps

1. Create `docs/testing/launcher-mvp.md` with numbered checks: default home role, wallpaper + scrim, drawer gesture/spring/blur, search incl. initials and web fallback, scrubber, long-press menu incl. shortcuts, dock defaults, hidden/rename, swipe-down shade, widgets, glance cards, backup/restore, rotation, font scale 200%, work profile apps, uninstall updates the list, battery saver on (no blur fallback).
2. Each check has expected result and a blank `Result:` line.
3. Add a link from README.md.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 031: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] File exists, every Phase 1 feature has at least one check.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
test -f docs/testing/launcher-mvp.md
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Put these in your final report; only the owner can do them:

- Run the checklist on the A54 and fill in the results; tell the agent about failures before continuing.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
