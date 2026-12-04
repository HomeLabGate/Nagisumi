# Task 016: App drawer sheet

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [014](014-home-layout.md), [015](015-settings-store.md)  
**Size:** small (one session, one commit)

## Goal

Swipe up on home opens a full-height glass drawer with the app grid; tap launches.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/DESIGN.md (section 4, Drawer)`
- `launcher/src/main/java/app/nagisumi/home/data/AppRepository.kt`

## Steps

1. Add `ui/drawer/DrawerSheet.kt`: an anchored-draggable sheet (Compose `AnchoredDraggableState`, anchors Closed/Open) driven by vertical drag on the home page; spring from `NgMotion`; tick haptic when it snaps open.
2. Grid: `LazyVerticalGrid(columns = settings.drawerColumns)`, cell = 56 dp icon + one-line label (`NgType.label`), hidden apps excluded, renamed labels applied.
3. Tap: `LauncherApps.startMainActivity(component, user, sourceBounds, null)`; close the drawer after launch.
4. Back and swipe-down-at-top close the drawer. Save open/closed with `rememberSaveable`.
5. Sheet surface: `NgRadius.Sheet` top corners, `NgColors.Surface` at 96% alpha (real blur comes in task 'wallpaper-blur').
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 016: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Builds; drawer opens/closes smoothly and launches apps (owner check).
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Put these in your final report; only the owner can do them:

- Swipe up: drawer follows the finger and springs; tap an app opens it; back closes.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
