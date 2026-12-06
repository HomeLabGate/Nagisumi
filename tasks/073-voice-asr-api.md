# Task 073: `:voice:asr` engine interface and server engine

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [072](072-voice-audio.md)  
**Size:** small (one session, one commit)  

## Goal

Define `SpeechEngine` (shaped for tinyasr's live events) and port Dewtype's server STT client as the first, optional engine.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/network/`
- `../Dewtype/app/src/main/java/app/dewtype/data/ServerProfile.kt`
- `../Dewtype/native/tinyasr/include/tinyasr.h` (the `tinyasr_session_*` comment: event types commit, replace, partial, language, eou)

## Steps

1. Create `voice/asr` (android-library, package `app.nagisumi.voice.asr`) and include it. It depends on `:core:common`, `:voice:audio`, `:voice:core`, OkHttp, kotlinx.serialization.
2. ```kotlin
interface SpeechEngine {
  val id: String
  suspend fun prepare(): Outcome<Unit>
  /** Consumes 16 kHz mono PCM16 frames until the flow completes (that is 'stop'). */
  fun transcribe(frames: Flow<ShortArray>): Flow<AsrEvent>
  fun release()
}
sealed interface AsrEvent {
  data class Commit(val text: String) : AsrEvent   // final words, to append
  data class Partial(val text: String) : AsrEvent  // open words, replaces the previous Partial
  data class EndOfTurn(val probability: Float) : AsrEvent
  data class Final(val text: String) : AsrEvent    // whole session text, once, after the flow completes
  data class Error(val message: String) : AsrEvent
}
```
3. `ServerSpeechEngine`: buffers frames, encodes WAV (`WavEncoder`), sends it with `SttClient` (port `SttClient`, `SttRequestBuilder`, `UrlPolicy`, `AuthHeaderProvider`, `HttpClientFactory`, `ServerProfile`), emits one `Final`. Leave `CleanupClient` out.
4. Port `SttRequestBuilderTest`, `UrlPolicyTest`, `AuthHeaderProviderTest` from `../Dewtype/app/src/test/java/app/dewtype/`; add a MockWebServer test for `ServerSpeechEngine`.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 073: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header (plus the `Portions from ... (GPL-3.0-or-later), see NOTICE` line when it holds ported code); no secrets or personal details committed.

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
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
