# Task 073: `:voice:asr` engine interface and server engine

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [072](072-voice-audio.md)  
**Size:** small (one session, one commit)

## Goal

Define `SpeechEngine` and port Dewtype's server STT client as one engine.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/network/`
- `../Dewtype/app/src/main/java/app/dewtype/data/ServerProfile.kt`

## Steps

1. Create `voice/asr` (android-library), include it.
2. `interface SpeechEngine { val id: String; suspend fun prepare(): Outcome<Unit>; fun transcribe(frames: Flow<ShortArray>): Flow<AsrEvent> ; fun release() }` with `AsrEvent.Partial(text)`, `Final(text)`, `Error(msg)`.
3. `ServerSpeechEngine`: buffers frames → WAV → `SttClient` (port SttClient, SttRequestBuilder, UrlPolicy, AuthHeaderProvider, HttpClientFactory, ServerProfile) → `Final`.
4. Port tests (`SttRequestBuilderTest`, `UrlPolicyTest`) and add a MockWebServer test for ServerSpeechEngine.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 073: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:asr:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
