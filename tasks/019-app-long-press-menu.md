# Task 019: Long-press app menu

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [016](016-app-drawer.md)  
**Size:** small (one session, one commit)

## Goal

Long-press an app (drawer or dock) to open a glass context menu with actions and app shortcuts.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/DESIGN.md (section 4, Long-press)`

## Steps

1. Add `ui/menu/AppMenu.kt`: a glass popup anchored to the icon; `confirm()` haptic on open.
2. Actions: App info (`LauncherApps.startAppDetailsActivity`), Uninstall (`Intent.ACTION_DELETE` with package URI; hide for system apps), Hide, Rename (opens dialog from task 'hidden-rename'), Add to dock / Remove from dock.
3. App shortcuts: `LauncherApps.getShortcuts(ShortcutQuery with FLAG_MATCH_DYNAMIC|MANIFEST|PINNED)` when `hasShortcutHostPermission()`; up to 4 rows; tap → `startShortcut`.
4. Hide/Add to dock update `SettingsRepository`. Rename is a stub that logs until task 'hidden-rename'.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 019: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Builds; menu works from the drawer (owner check).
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
