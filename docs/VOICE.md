# Nagisumi Voice and Speak & Rewrite

## 1. Goal

Bring Dewtype into the launcher as an on-device voice keyboard, English only for now, and find out
whether small models are good enough on the reference phone (Samsung Galaxy A54: Exynos 1380,
4× Cortex-A78 + 4× A55, Mali-G68, 6 or 8 GB RAM). Then add Telegram-style rewrite.

## 2. What we reuse from Dewtype (MIT)

| Dewtype | Nagisumi module | Change |
| --- | --- | --- |
| `audio/AudioRecorder`, `EnergyVad`, `SilenceGuard`, `SessionLimit`, `WavEncoder`, `AudioTuning` | `:voice:audio` | none beyond package names |
| `text/CleanupRules`, `DictionarySnippetProcessor`, `TranscriptGuard`, `StyleFormatter`, `DictationPipeline` | `:voice:core` | English only; drop `PersianTextNormalizer` for now |
| `text/SensitiveFieldPolicy` | `:voice:ime` | rewritten for `EditorInfo.inputType` instead of accessibility nodes |
| `network/SttClient`, `SttRequestBuilder`, `UrlPolicy`, `CleanupClient` | `:voice:asr` (server engine) | optional fallback engine |
| `service/*` (bubble, accessibility, tile) | not ported | replaced by the IME |

## 3. Speech-to-text candidates (on device)

All run through **sherpa-onnx** (Apache-2.0, ONNX Runtime, Android AAR, no Google).

| Model | Size (int8) | Streaming | Notes |
| --- | --- | --- | --- |
| Moonshine v2 Tiny (en) | ~30–60 MB | yes (cached, sliding window) | fastest; start here |
| Moonshine v2 Base (en) | ~60–110 MB | yes | likely best size/quality |
| Streaming Zipformer (en) | ~70 MB | true streaming | lowest first-word latency |
| Whisper tiny.en / base.en | ~40 / ~80 MB | no (chunked) | baseline |
| Parakeet TDT 0.6B (en) | ~600 MB | no | quality ceiling; probably too heavy |

**Evaluation (Phase 5 benchmark screen, debug build):** owner records 20 English clips (5–20 s,
quiet and noisy) once; the benchmark runs every downloaded model on them and saves a CSV:
real-time factor, first-partial latency, total latency, peak RSS, model load time, and WER
against the owner's typed reference text. **Pass bar** (default, adjustable): WER ≤ 10% on quiet
clips, first partial ≤ 700 ms, RTF ≤ 0.3, peak extra RAM ≤ 400 MB.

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
