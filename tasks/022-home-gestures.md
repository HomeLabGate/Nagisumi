# Task 022: Home gestures

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [020](020-dock.md)  
**Size:** small (one session, one commit)

## Goal

Swipe down on home opens the notification shade; pinch opens launcher settings.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher/src/main/java/app/nagisumi/home/ui/home/HomeScreen.kt`

## Steps

1. Swipe down (vertical drag > 48 dp starting below the status bar) → expand notifications: declare `android.permission.EXPAND_STATUS_BAR`; call `StatusBarManager.expandNotificationsPanel` via reflection inside `runCatching` in `system/StatusBar.kt`; on failure do nothing.
2. Pinch-in on home → open launcher settings (temporary: a placeholder screen until task 'launcher-settings').
3. Do not add double-tap to lock (see OPEN_QUESTIONS Q6).
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 022: <summary>`, push, report, stop.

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

- On the A54 (One UI) check the swipe-down opens the shade.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
