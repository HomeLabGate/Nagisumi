# Task 027: App widgets on the widgets page

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [026](026-home-pager.md)  
**Size:** small (one session, one commit)

## Goal

Host Android app widgets in a vertical column on page 1.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Add `widgets/WidgetHost.kt`: `AppWidgetHost(context, HOST_ID=1024)`, start/stop listening with the activity lifecycle.
2. Add widget: allocate id → `bindAppWidgetIdIfAllowed`, else launch `AppWidgetManager.ACTION_APPWIDGET_BIND`; if the provider has a configure activity, launch it; then store the id list in settings (`widgets: List<Int>`).
3. Picker: a glass sheet listing `AppWidgetManager.installedProviders` grouped by app with preview images (`loadPreviewImage`) and labels.
4. Render each widget with `AndroidView { host.createView(...) }`, width match parent, height from `minHeight`.
5. Long-press a widget → Remove (deletes id).
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 027: <summary>`, push, report, stop.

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

- Add the Samsung clock and a calendar widget; they render and survive a reboot.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
