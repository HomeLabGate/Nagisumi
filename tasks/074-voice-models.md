# Task 074: `:voice:models` tinyasr pack store and verified downloader

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [073](073-voice-asr-api.md)  
**Size:** small (one session, one commit)  

## Goal

Port Dewtype's pinned tinyasr model-pack catalog and download store, and split out a generic verified downloader that the Phase 6 LLM models will reuse.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/engine/ModelPacks.kt`, `PackStore.kt`, `PackLabels.kt`
- `../Dewtype/app/src/test/java/app/dewtype/ModelPacksTest.kt`, `PackStoreTest.kt`
- `../Dewtype/native/README.md` (pinned commit rule)
- `docs/VOICE.md` (section 3)

## Steps

1. Create `voice/models` (android-library, package `app.nagisumi.voice.models`) and include it. Depends on OkHttp and `:core:common` only. Gzip is unpacked with `java.util.zip`; no commons-compress.
2. Extract `VerifiedDownloader.download(url, sha256: String?, target, onProgress)`: resumable is NOT required; streams to a temp file, computes SHA-256 while copying, fails with `ChecksumMismatchException` on mismatch, renames on success. A `null` sha256 skips the check and returns the computed hash (used by Phase 6 for models whose hash is not known yet; the caller must show a warning).
3. Port `ModelPacks` (all 12 packs, pinned to tinyasr commit `fd5849b95a9bc7512f0c834158451aae219191fe`, real SHA-256 values and sizes copied unchanged), `PackStore` (built on `VerifiedDownloader`, files under `filesDir/models/tinyasr/`), `PackLabels`. Add `ModelPacks.english`: the packs whose languages include `en`; keep `DEFAULT_ENGLISH_PACK = "en-ru-uk"` (33.4 MB download, 38.3 MB on disk, plus the 1.9 MB Silero VAD file). Comment that the default is provisional until task 083.
4. Port `ModelPacksTest` and `PackStoreTest`; add a test for `VerifiedDownloader` with MockWebServer (match, mismatch, null hash).
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 074: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Tests pass; no model file is committed or bundled (AGENTS.md section 8).
- [ ] Every new Kotlin/KTS file has the SPDX header (plus the `Portions from ... (GPL-3.0-or-later), see NOTICE` line when it holds ported code); no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:models:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
