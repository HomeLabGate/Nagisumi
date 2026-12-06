# Task 095: Final app icons for launcher and suite

**Phase:** Phase 7: Icons, wallpapers and theming  
**Depends on:** [094](094-pack-icons-module.md)  
**Size:** small (one session, one commit)  
**Owner-gated:** yes, see AGENTS.md section 1a

## Goal

Wire real icons for every APK.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/ASSETS.md (section 2)`
- `assets/raw/ (owner's Gemini output, git-ignored)`

## Steps

1. If `assets/raw/app-icons/` has files named `<module>.png|svg` run the import script for each; otherwise this task is owner-gated: mark it `[~]` (waiting for owner icons) as AGENTS.md section 1a says.
2. Check each module's adaptive icon has foreground, background and monochrome.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 095: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] All modules build.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
