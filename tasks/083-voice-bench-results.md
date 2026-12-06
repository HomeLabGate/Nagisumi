# Task 083: Record ASR results and choose the default pack

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [082](082-voice-server-fallback.md)  
**Size:** small (one session, one commit)  
**Owner-gated:** yes, see AGENTS.md section 1a  

## Goal

Summarise the owner's benchmark and set the default tinyasr pack and decode settings.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/VOICE.md`
- `docs/benchmarks/`
- `voice/models/src/main/kotlin/app/nagisumi/voice/models/ModelPacks.kt`

## Steps

1. If no `docs/benchmarks/asr-bench-*.csv` exists: this task is owner-gated: mark it `[~]` (waiting for owner benchmark) as AGENTS.md section 1a says, commit, push, and continue with the next unchecked task.
2. Otherwise add a 'Results' section to `docs/VOICE.md`: a table per pack and mode (median RTF, p90 first partial, mean WER quiet and noisy, peak RAM, download size) and the pass-bar verdict (WER ≤ 10% quiet, first partial ≤ 700 ms, RTF ≤ 0.3, extra RAM ≤ 400 MB).
3. Set `ModelPacks.DEFAULT_ENGLISH_PACK` to the best passing pack, and the default beam (1 or 4) and mode in `VoiceSettings`; update the tests that pin the default.
4. If no pack passes: keep `en-ru-uk` as the default but mark the on-device engine 'beta' in Settings → Voice, add a Q16 follow-up in `docs/OPEN_QUESTIONS.md` proposing an optional sherpa-onnx (Apache-2.0) comparison task, and do not implement it. The owner decides.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 083: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Docs updated, default set.
- [ ] Every new Kotlin/KTS file has the SPDX header (plus the `Portions from ... (GPL-3.0-or-later), see NOTICE` line when it holds ported code); no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash

scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
