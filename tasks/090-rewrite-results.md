# Task 090: Record rewrite results and decide the runtime

**Phase:** Phase 6: Speak & Rewrite (Telegram-inspired)  
**Depends on:** [089](089-custom-styles.md)  
**Size:** small (one session, one commit)  
**Owner-gated:** yes, see AGENTS.md section 1a

## Goal

Summarise the rewrite benchmark and set the default model.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/benchmarks/`
- `docs/VOICE.md`

## Steps

1. If no `docs/benchmarks/rewrite-bench-*.csv`: this task is owner-gated: mark it `[~]` (waiting for owner rewrite benchmark) as AGENTS.md section 1a says.
2. Add 'Rewrite results' to VOICE.md: per model tokens/s, median latency, mean rating per style, verdict vs pass bar. Set `defaultRewriteModel`. If none pass: default to rules only and add a question to OPEN_QUESTIONS about llama.cpp or the server (Ollama) engine.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 090: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Docs updated.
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
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
