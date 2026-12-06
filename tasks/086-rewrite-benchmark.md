# Task 086: Rewrite benchmark screen (debug only)

**Phase:** Phase 6: Speak & Rewrite (Telegram-inspired)  
**Depends on:** [085](085-rewrite-llm-engine.md)  
**Size:** small (one session, one commit)

## Goal

Measure rewrite speed and quality on the A54.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Debug activity 'Rewrite Bench': 20 built-in sample messages (10-60 words, in `assets/rewrite-samples.txt`, written by you, generic content), run each style with each downloaded LLM, show output, tokens/s, total ms, peak RAM; owner rates each output 1-5 with buttons; export CSV `rewrite-bench-<date>.csv`.
2. Tick this task in `tasks/PROGRESS.md`, commit as `task 086: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Run Rewrite Bench, rate outputs, put the CSV in `docs/benchmarks/`.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
