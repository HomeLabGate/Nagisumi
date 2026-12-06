# Task 061: Suite apps device checklist

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [060](060-suite-deeplinks-audit.md)  
**Size:** small (one session, one commit)

## Goal

Manual test list for all suite apps.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Create `docs/testing/suite-apps.md`: per app 5-10 checks (install alone, works without launcher, intents from other apps, background behaviour, rotation, servers). Link from README.
2. Tick this task in `tasks/PROGRESS.md`, commit as `task 061: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] File exists covering all 8 apps.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
test -f docs/testing/suite-apps.md
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Run the checklist on the A54.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
