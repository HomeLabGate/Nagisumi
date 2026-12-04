# Task 080: Voice settings and onboarding

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [079](079-voice-ime-dictation.md)  
**Size:** small (one session, one commit)

## Goal

Settings → Voice in the launcher.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/ui/SettingsScreen.kt`
- `../Dewtype/app/src/main/java/app/dewtype/ui/DictionaryScreens.kt`

## Steps

1. Until the benchmark decides (task voice-bench-results), the provisional default model is Moonshine Base English. Sections: Keyboard (enable shortcut `Settings.ACTION_INPUT_METHOD_SETTINGS`, picker), Model (list from catalog, download/delete with progress, default), Input (tap vs hold, auto-stop, session limit), Text (cleanup rules toggles, dictionary, snippets), Privacy (local history off by default).
2. Onboarding gets an optional 'Voice typing' step.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 080: <summary>`, push, report, stop.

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
