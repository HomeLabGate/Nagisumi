# Task 084: `:voice:rewrite` interface and rule-based engine

**Phase:** Phase 6: Speak & Rewrite (Telegram-inspired)  
**Depends on:** [082](082-voice-server-fallback.md)  
**Size:** small (one session, one commit)

## Goal

Define `RewriteEngine` and an instant rule-based engine.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/VOICE.md (section 4)`
- `docs/ARCHITECTURE.md (section 8)`

## Steps

1. Create `voice/rewrite` (android-library; pure logic in a `rules` package that is JVM-testable), include it.
2. `enum class RewriteStyle { FIX, SHORTER, FORMAL, FRIENDLY, LIST, CUSTOM }`; `interface RewriteEngine { suspend fun rewrite(text: String, style: RewriteStyle, instruction: String? = null): Outcome<String>; val supports: Set<RewriteStyle> }`.
3. `RuleRewriteEngine` supports FIX (cleanup rules from `:voice:core` + sentence capitalisation + final punctuation + remove doubled words) and LIST (split sentences into `- ` bullets).
4. Tests: ≥ 8 cases.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 084: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:rewrite:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
