# Task 079a: Dictation polish: hold-to-talk, auto-stop, sensitive fields, feedback

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [079](079-voice-ime-dictation.md)  
**Size:** small (one session, one commit)  

## Goal

Hold-to-talk, auto-stop on silence and end of turn, no recording in sensitive fields, and the listening animation and haptics.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/data/HoldGesture.kt`, `../Dewtype/app/src/main/java/app/dewtype/text/SensitiveFieldPolicy.kt`, `../Dewtype/app/src/main/java/app/dewtype/audio/SilenceGuard.kt`, `SessionLimit.kt`
- `../Dewtype/app/src/test/java/app/dewtype/HoldGestureTest.kt`, `SensitiveFieldPolicyTest.kt`
- `docs/VOICE.md` (section 5), `docs/DESIGN.md` (Voice panel)

## Steps

1. Hold-to-talk on the mic (port `HoldGesture` logic) next to tap-to-toggle; the mode comes from a `VoiceSettings` object (defaults: tap).
2. Auto-stop: `SilenceGuard` after silence and `AsrEvent.EndOfTurn` with probability > 0.5 followed by a pause; `SessionLimit` stops at the configured length (default 120 s).
3. Sensitive fields: rewrite `SensitiveFieldPolicy` for `EditorInfo.inputType` and `imeOptions` (password, visible password, web password, number password, `IME_FLAG_NO_PERSONALIZED_LEARNING`): the mic is disabled and the panel shows a short note. Pure function with unit tests for every variation.
4. Breathing ring animation while listening and a red dot in `NgColors.Danger`; `confirm()` haptic on start and stop.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 079a: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; sensitive-field and hold-gesture tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header (plus the `Portions from ... (GPL-3.0-or-later), see NOTICE` line when it holds ported code); no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:ime:testDebugUnitTest :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Nothing records in a password field; hold-to-talk and auto-stop behave.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
