# Task 077: ASR benchmark screen (debug only)

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [076](076-voice-tinyasr-engine.md)  
**Size:** small (one session, one commit)  

## Goal

Measure tinyasr's English packs on the owner's own clips on the A54.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/VOICE.md` (section 3, Evaluation and pass bar)
- `../Dewtype/native/tinyasr/README.md` (model table)

## Steps

1. Debug-only activity 'Voice Bench' in the launcher (`src/debug`): pick a folder of 16 kHz mono WAV clips with `references.txt` (`file.wav<TAB>text`), choose packs from `ModelPacks.english` (download with progress), run every chosen pack on every clip in two modes: **live** (frames fed in real time through `TinyAsrSpeechEngine`, beam 1) and **file** (whole clip, beam 4). Show a table and write `asr-bench-<date>.csv` with columns: pack, mode, clip, rtf, first_partial_ms (live only), total_ms, load_ms, peak_pss_mb (`Debug.getPss`), wer.
2. WER in a pure tested function `Wer.compute(ref, hyp)` in `:voice:core` (lowercase, strip punctuation, word-level Levenshtein).
3. Optional comparison engines (sherpa-onnx and others) are **not** part of this task; they only come in if task 083 says tinyasr fails the pass bar.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 077: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] WER tests pass; the launcher debug build compiles.
- [ ] Every new Kotlin/KTS file has the SPDX header (plus the `Portions from ... (GPL-3.0-or-later), see NOTICE` line when it holds ported code); no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:core:test :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Record 20 clips (quiet and noisy) as 16 kHz mono WAV, write `references.txt`, run Voice Bench, put the CSV at `docs/benchmarks/` and tell the agent `retry 083`.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
