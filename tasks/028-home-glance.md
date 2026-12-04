# Task 028: Glance cards on home

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [026](026-home-pager.md)  
**Size:** small (one session, one commit)

## Goal

Small glass cards under the clock: next alarm and battery.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Next alarm: `AlarmManager.nextAlarmClock` (hide when null); tap opens alarms.
2. Battery: sticky `ACTION_BATTERY_CHANGED` → percent and charging state; tap opens `Intent.ACTION_POWER_USAGE_SUMMARY`.
3. Cards use `Modifier.glass`, `NgRadius.Card`, two lines max. No fake data: hide a card when its data is missing.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 028: <summary>`, push, report, stop.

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
