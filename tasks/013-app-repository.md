# Task 013: App repository with profiles and live updates

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [011](011-launcher-core-module.md), [012](012-home-role-window.md)  
**Size:** small (one session, one commit)

## Goal

Load all launchable apps from every user profile and keep the list live.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher-core/src/main/kotlin/app/nagisumi/launcher/core/AppEntry.kt`

## Steps

1. In `launcher`, add `data/AppRepository.kt`: uses `LauncherApps.getActivityList(null, user)` for each `UserManager.userProfiles`; maps to `AppEntry` (work profile when user != myUserHandle); exposes `apps: StateFlow<List<AppEntry>>` sorted by `AppOrdering`.
2. Register a `LauncherApps.Callback` (added, removed, changed, available/unavailable) to refresh; unregister in `close()`.
3. Add `data/IconLoader.kt`: loads `LauncherActivityInfo.getBadgedIcon(0)` off the main thread into an in-memory LRU (`LruCache<AppKey, ImageBitmap>`, 300 entries).
4. Add `AppContainer` (manual DI) in `app/nagisumi/home/AppContainer.kt`, created in a `NagisumiApp : Application`.
5. Temporary debug UI: on the home placeholder, show the app count text (removed in task 013).
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 013: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Builds; installing/uninstalling an app updates the count (owner check).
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
