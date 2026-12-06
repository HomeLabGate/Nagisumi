# Task 080: Voice settings and onboarding

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [079a](079a-voice-ime-polish.md)  
**Size:** small (one session, one commit)

## Goal

Settings → Voice in the launcher.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/ui/SettingsScreen.kt`
- `../Dewtype/app/src/main/java/app/dewtype/ui/DictionaryScreens.kt`

## Steps

1. Until task 083 decides from the benchmark, the provisional default is the tinyasr pack `en-ru-uk` (33.4 MB download, English). Sections: Keyboard (enable shortcut `Settings.ACTION_INPUT_METHOD_SETTINGS`, picker), Voice pack (`ModelPacks.english` from `:voice:models`: size, download/delete with progress via `PackStore`, storage used, default; explain that packs are GPL-3.0-or-later and downloaded from the tinyasr repository), Input (tap vs hold, auto-stop, session limit), Text (cleanup rules toggles, dictionary, snippets), Privacy (local history off by default).
2. Onboarding gets an optional 'Voice typing' step that offers the English pack download (shows the size, suggests Wi-Fi).
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 080: <summary>`, push, then continue with the next task (AGENTS.md section 1).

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
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
