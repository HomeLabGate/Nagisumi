# Task 077: ASR benchmark screen (debug only)

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [076](076-voice-more-engines.md)  
**Size:** small (one session, one commit)

## Goal

Measure each model on the owner's own clips on the A54.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/VOICE.md (section 3, Evaluation)`

## Steps

1. Debug-only activity 'Voice Bench' in the launcher (`src/debug`): pick a folder of WAV clips + `references.txt` (`file.wav<TAB>text`), download chosen models, run each model on every clip, show a table and write `asr-bench-<date>.csv` (model, clip, RTF, first-partial ms, total ms, peak RSS MB from `Debug.getPss`, load ms, WER).
2. WER in a pure tested function `Wer.compute(ref, hyp)` (lowercase, strip punctuation) in `:voice:core`.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 077: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] WER tests pass; builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:core:test :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Put these in your final report; only the owner can do them:

- Record 20 clips (quiet and noisy), run Voice Bench, put the CSV at `docs/benchmarks/` and tell the agent 'next'.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
