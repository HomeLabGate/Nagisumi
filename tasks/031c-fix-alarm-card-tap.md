# Task 031c: FIX next-alarm card tap: Permission Denial from Samsung's alarm activity

**Phase:** Phase 1 fixes (from the owner's A54 phone checks, 2026-12-06)  
**Depends on:** [030](030-about-licenses.md)  
**Size:** small (one session, one commit)  

## Goal

Tapping the next-alarm card fails with `Permission Denial: starting AlarmCTSHandleActivity requires com.android.alarm.permission.SET_ALARM`. Declare the permission and fall back to the clock app when the start is refused.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher/src/main/kotlin/app/nagisumi/home/ui/home/HomeRoot.kt` (`onAlarmClick = onClockClick`, ~line 158) and where `onClockClick` is implemented
- `launcher/src/main/kotlin/app/nagisumi/home/system/Glance.kt`

## Steps

1. Add `<uses-permission android:name="com.android.alarm.permission.SET_ALARM" />` to the launcher manifest.
2. Give the alarm card its own handler: show the alarm via `AlarmClock.ACTION_SHOW_ALARMS`; wrap `startActivity` in try/catch for `SecurityException` and `ActivityNotFoundException`, and on failure launch the default clock app (`AppRepository`/`DefaultAppResolver` clock lookup, or `AlarmClock.ACTION_SHOW_ALARMS` resolved package) with a normal launch intent; if that fails too, do nothing visible (no crash, a log via `SafeLog`).
3. Extract the fallback decision into a small pure function if it is easy to test (attempt order given which steps throw) and unit-test it.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 031c: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Tapping the alarm card never crashes or logs a Permission Denial; the clock app opens.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:testDebugUnitTest :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Set an alarm so the card shows, tap the card: the alarms list (or the clock app) opens.
- Tap the big clock: the clock app still opens.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
- Do not change the phone's default HOME app and do not use adb: the owner runs the phone rechecks
