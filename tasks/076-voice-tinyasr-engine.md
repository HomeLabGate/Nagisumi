# Task 076: Live tinyasr sessions and `TinyAsrSpeechEngine`

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [075a](075a-voice-native-jni.md)  
**Size:** small (one session, one commit)  

## Goal

Expose tinyasr's live streaming sessions through JNI and wrap them as a `SpeechEngine` that emits Commit, Partial, EndOfTurn and Final.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/native/tinyasr/include/tinyasr.h` (the session section and the event JSON)
- `../Dewtype/app/src/main/java/app/dewtype/engine/OnDeviceTranscriber.kt` (`TinyAsrTranscriber`: one pinned thread, loaded-pack cache)
- `../Dewtype/app/src/main/java/app/dewtype/files/Segmenter.kt` (how Dewtype feeds the library)

## Steps

1. JNI: add `nativeSessionNew(handle, langs, beam, lowCpu): Long`, `nativeSessionPush(session, pcm: FloatArray): String`, `nativeSessionFinish(session): String`, `nativeSessionFree(session)`, wrapping `tinyasr_session_new/push/finish/free`. `clock` = NULL, `beam` = 1 by default (greedy, lowest latency; the benchmark compares 4), `langs` = "en". Return the library's JSON array of events as a string.
2. Pure Kotlin `SessionEvents.parse(json): List<TinyEvent>` for the event types `commit`, `replace`, `partial` (open + tail words), `language`, `eou`; unit-test it with the sample shapes from the header comment (empty array, commit with join words, partial then commit, eou).
3. `TinyAsrSpeechEngine(store: PackStore, packId: String)`: `prepare()` loads the pack and the VAD on one dedicated thread pinned to the big cores (as `TinyAsrTranscriber` does; keep at most one pack loaded) and returns `Outcome.Error` if `TinyAsrNative.isAvailable` is false or the pack is not installed. `transcribe(frames)` groups 20 ms frames into ~100 ms float blocks, pushes them, maps events to `AsrEvent` (`Commit` = joined words with `AsrText.join`, `Partial` = open + tail words, `EndOfTurn` = p), and on completion or cancellation calls finish and frees the session in `finally`; the last call emits `Final` with all committed text.
4. Also `suspend fun transcribeWav(wav: ByteArray, beam: Int): Outcome<String>` using the whole-recording path from 075a (for benchmark and command mode).
5. Unit-test the engine with a fake `TinyAsrApi` interface (extract the JNI calls behind it so the engine is testable on the JVM): frames in, events out, session freed on cancel.
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 076: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Tests pass; the engine never calls native code when `isAvailable` is false.
- [ ] Every new Kotlin/KTS file has the SPDX header (plus the `Portions from ... (GPL-3.0-or-later), see NOTICE` line when it holds ported code); no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:asr:testDebugUnitTest -Pnagisumi.skipNative=true
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
