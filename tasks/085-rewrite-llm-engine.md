# Task 085: On-device LLM engine (ONNX Runtime GenAI)

**Phase:** Phase 6: Speak & Rewrite (Telegram-inspired)  
**Depends on:** [084](084-rewrite-api.md)  
**Size:** small (one session, one commit)

## Goal

Run a small LLM on the phone to rewrite text.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/VOICE.md (section 4)`
- `docs/OPEN_QUESTIONS.md (Q8)`

## Steps

1. Add ONNX Runtime GenAI for Android (`com.microsoft.onnxruntime:onnxruntime-genai-android`, check the latest version on Maven Central; MIT) to the catalog and `:voice:rewrite`. Add to THIRD_PARTY_NOTICES.md (both copies, kept identical).
2. Add an `LlmCatalog` object to `:voice:models` (same shape as `ModelPacks`: id, name, url, size, `sha256: String?`, files): Qwen3 0.6B and Qwen3 1.7B int4 ONNX exports for CPU (find official or ORT-GenAI-compatible exports on Hugging Face; Apache-2.0). Download them with `VerifiedDownloader` from task 074; where the SHA-256 is not known yet use `null`, which makes the downloader log the computed hash and the UI show an 'unverified' badge (the owner fills the hash in later).
3. `LlmRewriteEngine(modelDir)`: chat template prompt per style (system: 'Rewrite the user's message. Keep the meaning and language. Output only the rewritten message.' + style line), `max_length` ≈ input tokens + 120, temperature 0.3, stop on end token; runs on a single-thread dispatcher; cancellable.
4. Prompt builder is pure and unit-tested.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 085: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; prompt tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:rewrite:testDebugUnitTest :voice:rewrite:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
