# Task 079: Live dictation into the text field

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [078](078-voice-ime-skeleton.md)  
**Size:** small (one session, one commit)

## Goal

Speak and see words appear live; final text cleaned and committed.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Mic: `RECORD_AUDIO` permission (an IME cannot request it: if missing, open a launcher activity that requests it).
2. Tap-to-toggle and hold-to-talk; auto-stop after silence (SilenceGuard); session limit.
3. Partials → `currentInputConnection.setComposingText`; Final → `DictationPipeline` (cleanup rules, dictionary, snippets) → `commitText` with smart spacing (port `TextInsertionLogic` pieces).
4. Sensitive fields (password/PIN/OTP variations, see VOICE.md) → mic disabled with a short note.
5. Breathing ring animation while listening, red dot `NgColors.Danger`; `confirm()` haptic on start/stop.
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 079: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Builds; unit tests for sensitive-field detection pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:ime:testDebugUnitTest :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Put these in your final report; only the owner can do them:

- Dictate a message in a messenger; words appear while speaking; nothing records in a password field.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
