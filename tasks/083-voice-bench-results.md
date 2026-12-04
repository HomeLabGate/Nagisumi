# Task 083: Record ASR results and choose the default model

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [082](082-voice-server-fallback.md)  
**Size:** small (one session, one commit)  
**Owner-gated:** yes, see AGENTS.md section 1a

## Goal

Summarise the owner's benchmark and set the default model.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/VOICE.md`
- `docs/benchmarks/`

## Steps

1. If no `docs/benchmarks/asr-bench-*.csv` exists: this task is owner-gated: mark it `[~]` (waiting for owner benchmark) as AGENTS.md section 1a says.
2. Otherwise (the owner put the CSV there after running Voice Bench) add a 'Results' section to docs/VOICE.md: table per model (median RTF, p90 first partial, mean WER quiet/noisy, RAM, size) and the pass bar verdict. Set `defaultAsrModel` in `models.json` to the best passing model; if none pass, set the server engine as default and note it in OPEN_QUESTIONS.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 083: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Docs updated, default set.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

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
