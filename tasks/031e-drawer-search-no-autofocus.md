# Task 031e: Drawer search must not open the keyboard by default

**Phase:** Phase 1 fixes (from the owner's A54 phone checks, 2026-12-06)  
**Depends on:** [030](030-about-licenses.md)  
**Size:** small (one session, one commit)  

## Goal

Opening the drawer must never pop up the keyboard unless the owner turned on 'open keyboard on drawer'. (The keyboard also makes Dewtype's floating bubble appear.)

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher/src/main/kotlin/app/nagisumi/home/ui/drawer/SearchPill.kt` (`focusOnOpen`, ~line 44-48) and `DrawerSheet.kt` (`focusOnOpen = openKeyboardOnDrawer && state.isOpen`)
- `launcher-core/src/main/kotlin/app/nagisumi/launcher/core/LauncherSettings.kt` and `LauncherSettingsCodec.kt` (`openKeyboardOnDrawer`, default already `false`)
- `launcher/src/main/kotlin/app/nagisumi/home/ui/settings/SettingsScreen.kt` (the toggle)

## Steps

1. Verify the default is OFF on every path: `LauncherSettings`, the codec (missing key means false), a fresh install, and settings restore from a backup that lacks the key. Add or extend unit tests that pin `openKeyboardOnDrawer == false` for a missing key and for defaults.
2. Make `SearchPill`'s `focusOnOpen` parameter default to `false` and make sure nothing else requests focus when the drawer opens (`rg -n 'requestFocus' launcher`). Opening the drawer from a swipe must leave the pill unfocused; tapping the pill focuses it.
3. Make the settings toggle label and summary clear: 'Open keyboard when the drawer opens', summary 'Off by default. Tap the search box to type.' (strings in `strings.xml`).
4. If anything in the code turns the setting on implicitly (onboarding, restore), remove that.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 031e: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Default off is covered by tests; no code path focuses the search field when the drawer opens unless the setting is on.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher-core:test :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- With the setting off, open the drawer repeatedly: no keyboard and no Dewtype bubble. Turn it on in Settings: the keyboard opens with the drawer. Turn it off again (the owner's phone may have it on from testing).

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
- Do not change the phone's default HOME app and do not use adb: the owner runs the phone rechecks
