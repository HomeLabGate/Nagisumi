# Task 079: Live dictation into the text field

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [078](078-voice-ime-skeleton.md)  
**Size:** small (one session, one commit)  

## Goal

Tap the mic, speak, see the words appear live; finished sentences are cleaned and committed.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/text/TextInsertionLogic.kt`, `../Dewtype/app/src/main/java/app/dewtype/text/DictationPipeline.kt`
- `../Dewtype/app/src/test/java/app/dewtype/TextInsertionLogicTest.kt`
- `docs/VOICE.md` (section 5)

## Steps

1. Mic permission: an IME cannot request `RECORD_AUDIO`; if missing, the panel shows 'Allow microphone' which opens a small launcher activity that requests it (and returns).
2. Tap-to-toggle start/stop. Start: `AudioRecorder.frames()` into `TinyAsrSpeechEngine` (pack from settings, provisional default `ModelPacks.DEFAULT_ENGLISH_PACK`). If no pack is installed, the panel says 'Download a voice pack' and opens Settings → Voice.
3. Events to the field via `currentInputConnection`: `Partial` → `setComposingText`; `Commit` → `DictationPipeline` (cleanup rules, dictionary, snippets, transcript guard) → `commitText` with smart spacing (port the pure pieces of `TextInsertionLogic` into `:voice:ime` or `:voice:core`, with their tests); `Final` → commit any remainder and clear composing text. `Error` → short message in the panel.
4. Pure `DictationSession` class (state machine: Idle, Listening, Finishing) with unit tests using a fake engine; the service only wires Android.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 079: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; the state machine and spacing tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header (plus the `Portions from ... (GPL-3.0-or-later), see NOTICE` line when it holds ported code); no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:ime:testDebugUnitTest :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Download the English pack in Settings → Voice (task 080) or via Voice Bench, enable the keyboard, dictate a message in a messenger: words appear while speaking.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
