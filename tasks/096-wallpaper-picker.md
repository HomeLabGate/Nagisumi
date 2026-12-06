# Task 096: Wallpaper picker in the launcher

**Phase:** Phase 7: Icons, wallpapers and theming  
**Depends on:** [094](094-pack-icons-module.md)  
**Size:** small (one session, one commit)

## Goal

Pick and apply Nagisumi wallpapers.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Long-press home → Wallpaper: glass sheet with thumbnails from (a) 3 bundled wallpapers in the launcher, (b) the wallpaper pack if installed, (c) 'More…' → system picker (`Intent.ACTION_SET_WALLPAPER`).
2. Apply with `WallpaperManager.setStream` to Home / Lock / Both (`SET_WALLPAPER`), preview first with the home scrim.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 096: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
