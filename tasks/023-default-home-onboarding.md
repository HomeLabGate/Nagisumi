# Task 023: Set-as-default onboarding card

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [022](022-home-gestures.md)  
**Size:** small (one session, one commit)

## Goal

If Nagisumi is not the default home, show a glass card on home offering to set it.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Check `RoleManager.isRoleHeld(ROLE_HOME)`; when false show a dismissible card above the dock: 'Make Nagisumi your home screen' + button.
2. Button → `roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)` via `rememberLauncherForActivityResult`; fallback `Settings.ACTION_HOME_SETTINGS`.
3. Remember dismissal in settings (`homePromptDismissed`).
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 023: <summary>`, push, report, stop.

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
