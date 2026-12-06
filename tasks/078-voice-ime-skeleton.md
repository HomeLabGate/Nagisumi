# Task 078: Voice IME service skeleton

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [077](077-voice-benchmark.md)  
**Size:** small (one session, one commit)

## Goal

An input method that shows the glass voice panel.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/VOICE.md (section 5)`
- `docs/DESIGN.md (Voice panel)`

## Steps

1. Create `voice/ime` (android-library, compose), include it; launcher depends on it.
2. `NagisumiVoiceService : InputMethodService` declared in the library manifest with `BIND_INPUT_METHOD`, `android.view.InputMethod` intent filter, `res/xml/method.xml` (one English subtype, settingsActivity = launcher settings).
3. Compose inside the IME: create a `ComposeView` and set `ViewTreeLifecycleOwner`, `ViewTreeSavedStateRegistryOwner` (and ViewModelStore) on the window decor view (the service implements LifecycleOwner + SavedStateRegistryOwner).
4. Panel UI (static): 280 dp glass panel, big mic, transcript line, switch-keyboard button (`switchToPreviousInputMethod()`, fallback `InputMethodManager.showInputMethodPicker`).
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 078: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; the keyboard appears when enabled (owner check).
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Enable 'Nagisumi Voice' in Settings → Keyboards, switch to it in a text field: panel shows; switch back works.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
