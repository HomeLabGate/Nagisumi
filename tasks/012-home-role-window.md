# Task 012: HOME role and wallpaper window

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [006](006-launcher-app-shell.md)  
**Size:** small (one session, one commit)

## Goal

Make the launcher a real home app: HOME intent, wallpaper visible behind, back does nothing.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher/src/main/AndroidManifest.xml`
- `launcher/src/main/res/values/themes.xml`

## Steps

1. Add to MainActivity's intent filter: `android.intent.category.HOME` and `DEFAULT`; `launchMode="singleTask"`, `stateNotNeeded="true"`, `resumeWhilePausing="true"`, `screenOrientation` unspecified, `excludeFromRecents="true"`, `clearTaskOnLaunch="true"`.
2. Theme: `android:windowShowWallpaper=true`, transparent window background, transparent system bars, light status bar icons off (white icons).
3. Handle back: `OnBackPressedCallback` that consumes back on the home page (later closes drawer).
4. Home composable background: draw the vertical scrim from DESIGN.md section 4 over the transparent window (no black fill) so the wallpaper shows.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 012: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Builds.
- [ ] Pressing Home on the phone offers Nagisumi as a home app (owner check).
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Put these in your final report; only the owner can do them:

- Install, press Home, choose Nagisumi 'Just once': wallpaper visible with dark scrim, back does nothing.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
