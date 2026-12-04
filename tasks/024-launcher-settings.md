# Task 024: Launcher settings screen

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [023](023-default-home-onboarding.md), [021](021-hidden-rename.md)  
**Size:** small (one session, one commit)

## Goal

A One UI style settings screen for the launcher.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/settings/SettingsScreen.kt`

## Steps

1. `ui/settings/SettingsScreen.kt`: GlassScreen + LargeTitle 'Settings' + CollapsingTopBar.
2. Sections: Home screen (default home status + button), Drawer (columns 4/5 with SegmentedToggle, open keyboard switch), Dock (size 4/5), Apps (Hidden apps), About (version, licences placeholder).
3. Open from: pinch gesture, a gear in the drawer search row, and long-press on empty home space (small glass menu: Settings, Wallpaper (placeholder), Widgets (placeholder)).
4. Simple navigation: Navigation Compose with routes `home`, `settings`, `settings/hidden`.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 024: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Builds; settings changes apply live.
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
