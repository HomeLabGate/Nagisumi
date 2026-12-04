# Task 025: Blur behind the drawer

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [016](016-app-drawer.md)  
**Size:** small (one session, one commit)

## Goal

Make the drawer feel like glass over the wallpaper.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher/src/main/java/app/nagisumi/home/ui/drawer/DrawerSheet.kt`

## Steps

1. When the drawer opens, animate `window.attributes.blurBehindRadius` (API 31+, `FLAG_BLUR_BEHIND`) from 0 to 40 px with the drawer fraction, only if `windowManager.isCrossWindowBlurEnabled`; listen to `addCrossWindowBlurEnabledListener`.
2. If blur is unavailable, raise the scrim alpha to 0.85 instead.
3. Also scale the home content to 0.94 and fade it while the drawer opens (spring).
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 025: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Put these in your final report; only the owner can do them:

- Check blur on the A54 (One UI supports cross-window blur unless battery saver is on).

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
