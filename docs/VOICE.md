# Nagisumi Voice and Speak & Rewrite

## 1. Goal

Bring Dewtype into the launcher as an on-device voice keyboard, English only for now, built on
Dewtype's own engine (tinyasr), and find out whether it is good enough on the reference phone (Samsung Galaxy A54: Exynos 1380,
4× Cortex-A78 + 4× A55, Mali-G68, 6 or 8 GB RAM). Then add Telegram-style rewrite.

## 2. What we reuse from Dewtype (GPL-3.0-or-later)

Dewtype has been **GPL-3.0-or-later since 2026-12-05** (it was MIT up to 0.4.0, and the history was
republished). Nagisumi v2 is GPL-3.0-or-later too, so the code can be ported; only the GPL versions
are used, and ported files say so. The MIT credit for the Handy-inspired pipeline design stays in
`NOTICE`. Dewtype's licence audit is `../Dewtype/docs/THIRD_PARTY.md`.

| Dewtype | Nagisumi module | Change |
| --- | --- | --- |
| `audio/AudioRecorder`, `EnergyVad`, `SilenceGuard`, `SessionLimit`, `WavEncoder`, `AudioTuning` | `:voice:audio` | package names; recorder also exposes 20 ms frames as a Flow |
| `text/CleanupRules`, `DictionarySnippetProcessor`, `TranscriptGuard`, `StyleFormatter`, `DictationPipeline` | `:voice:core` | English only; drop `PersianTextNormalizer` for now |
| `text/SensitiveFieldPolicy` | `:voice:ime` | rewritten for `EditorInfo.inputType` instead of accessibility nodes |
| `network/SttClient`, `SttRequestBuilder`, `UrlPolicy` | `:voice:asr` (server engine) | optional fallback engine |
| `engine/ModelPacks`, `PackStore`, `PackLabels` | `:voice:models` | verified downloader split out for reuse |
| `native/tinyasr` (vendored), `native/jni/dewtype_asr.c`, `engine/TinyAsrNative`, `OnDeviceTranscriber` | `:voice:asr` | JNI renamed to `nagisumi_asr`; live sessions added (Dewtype only uses whole recordings) |
| `service/*` (bubble, accessibility, tile) | not ported | replaced by the IME |

## 3. On-device speech-to-text: tinyasr (decided 2026-12-06)

Since 0.5, Dewtype recognises speech on the phone with **tinyasr** by Dmitry Karaush
(https://github.com/dkaraush/tinyasr): a Rust Zipformer2 recogniser with a C API, int4 weights,
ARM NEON/i8mm/dotprod kernels, built-in Silero VAD and an end-of-turn head, punctuation and
capitalisation, word timestamps. It offers **live streaming sessions** (partial and committed
words, end-of-turn events) and a whole-recording pass. Nagisumi v2 ports Dewtype's engine instead
of building another one.

| Fact | Value |
| --- | --- |
| Licence | tinyasr and its model files: GPL-3.0-or-later. Silero VAD: MIT. Training data YODAS v3: CC BY 3.0 (attribution only) |
| English packs | `en-ru-uk` (63M params, 33.4 MB download, 38.3 MB on disk; FLEURS WER 7.6 % two-pass / 10.5 % streaming), `en-es-it-pt` (32.2 MB), `en-fa` (30.1 MB), `en-km` (30.1 MB), `uz` (34.2 MB, has English) |
| Extra file | `silero_vad.onnx`, 1.9 MB, downloaded with the first pack |
| Runtime | `libnagisumi_asr.so` = JNI bridge + tinyasr static library built with Rust and the Android NDK (arm64-v8a, x86_64); ~46 MB RAM for a loaded 38 MB model |
| Download | On request only, from the tinyasr repository at the pinned commit `fd5849b9`, SHA-256 checked, unpacked into app-private storage. Never bundled |
| Other languages | 12 packs cover 20+ languages (Persian `en-fa`, Arabic, Turkish, Hindi, Chinese ...), which makes Phase 8 translation work easy |
| Build requirement | Rust (stable, edition 2024) with the Android targets, NDK 27.2.12479018, CMake 3.22.1. Without them use `-Pnagisumi.skipNative=true` |

Telegram's own model packs are never used (server-side, different terms).

**Evaluation (Phase 5 benchmark screen, debug build):** the owner records 20 English clips (5-20 s,
quiet and noisy) once; the benchmark runs the English packs in two modes (live session with greedy
decoding, whole clip with beam 4) and saves a CSV: real-time factor, first-partial latency, total
latency, peak RSS, load time and WER against the owner's typed references. **Pass bar** (default,
adjustable): WER <= 10 % on quiet clips, first partial <= 700 ms, RTF <= 0.3, peak extra RAM <= 400 MB.

If no tinyasr pack passes, task 083 records that and proposes an optional comparison with
sherpa-onnx (Apache-2.0; Moonshine, streaming Zipformer, Whisper tiny.en) as a separate, owner-approved
task. Nothing about sherpa-onnx is built until then.

## 4. Rewrite (LLM) candidates

| Runtime | License | Android | Notes |
| --- | --- | --- | --- |
| ONNX Runtime GenAI | MIT | AAR on Maven | no NDK build needed; supports Qwen/Phi/Gemma/Llama ONNX exports |
| llama.cpp | MIT | JNI + NDK/CMake | GGUF models, mature CPU kernels; harder build |
| LiteRT-LM / MediaPipe LLM | Apache-2.0 (Google) | AAR | excluded by default (no Google SDKs, Q8) |

| Model | Params | License | Expectation on A54 (CPU, 4-bit) |
| --- | --- | --- | --- |
| Qwen3 0.6B | 0.6B | Apache-2.0 | fast (~15–25 tok/s), weaker style control |
| Qwen3 1.7B | 1.7B | Apache-2.0 | ~6–10 tok/s, good rewrites |
| SmolLM3 3B | 3B | Apache-2.0 | probably too slow |
| Gemma 3 1B | 1B | Gemma terms | check license compatibility first |
| Llama 3.2 1B | 1B | Llama license | check license compatibility first |

Rewrites are short (≤ 80 output tokens), so a 1–2B model at ~8 tok/s gives about 5–10 s. Pass bar:
a rewrite of a 40-word message ≤ 6 s, owner rates ≥ 4/5 on 20 samples. If no model passes, Speak &
Rewrite ships with the rule-based "Fix" only and the server engine (your Ollama) as option.

## 5. IME behaviour

- Enable in Android Settings → Keyboard list; the launcher onboarding shows a one-tap shortcut to
  that screen and the IME picker.
- Hold-to-talk or tap-to-toggle (from Dewtype's `HoldGesture`); auto-stop after silence.
- Partial results → `setComposingText`; final → cleanup pipeline → `commitText`.
- Never records in password/PIN/OTP/card fields (`TYPE_TEXT_VARIATION_PASSWORD`,
  `VISIBLE_PASSWORD`, `WEB_PASSWORD`, `NUMBER_VARIATION_PASSWORD`, `IME_FLAG_NO_PERSONALIZED_LEARNING`
  treated as sensitive too).
- History is off by default and stays on the device.
