# Task 071: `:voice:core` text pipeline from Dewtype

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [070](070-shared-accounts-client.md)  
**Size:** small (one session, one commit)  

## Goal

Port Dewtype's English text processing (cleanup rules, dictionary and snippets, transcript guard, styles) as a pure Kotlin library.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/text/` and `../Dewtype/app/src/main/java/app/dewtype/data/WritingStyles.kt`, `../Dewtype/app/src/main/java/app/dewtype/data/CleanupOptions.kt`
- `../Dewtype/app/src/test/java/app/dewtype/` tests: CleanupRulesTest, TranscriptGuardTest, WritingStylesTest, DictionarySnippetProcessorTest
- `../Dewtype/NOTICE` and `../Dewtype/docs/THIRD_PARTY.md` (Dewtype is GPL-3.0-or-later since 2026-12-05; the old clone was replaced)
- `docs/VOICE.md` (section 2)

## Steps

1. If `../Dewtype` is missing or its `git log -1` is not newer than 2026-12-05: `git clone https://github.com/PouryaFA81/Dewtype ../Dewtype` (see AGENTS.md section 5). Never pull into an old clone; re-clone.
2. Create `voice/core` (kotlin-jvm, package `app.nagisumi.voice.core`) and include `:voice:core` in `settings.gradle.kts`.
3. Port `CleanupRules`, `DictionarySnippetProcessor`, `TranscriptGuard`, `StyleFormatter`, `WritingStyles`, `CleanupOptions` and the **pure** parts of `DictationPipeline` (no Android or network types; if a function needs them, leave it for the task that uses it and say so in the commit message). Drop Persian code (`PersianTextNormalizer`); keep a `Language` enum with only `EN` plus a comment that more are added later.
4. Every ported file keeps the SPDX line and gets `// Portions from Dewtype (GPL-3.0-or-later), see NOTICE`.
5. Port the unit tests listed above (English cases only).
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 071: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] `:voice:core` tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header (plus the `Portions from ... (GPL-3.0-or-later), see NOTICE` line when it holds ported code); no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:core:test
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
