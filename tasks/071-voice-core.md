# Task 071: `:voice:core` text pipeline from Dewtype

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [070](070-shared-accounts-client.md)  
**Size:** small (one session, one commit)

## Goal

Port Dewtype's text processing (English) as a pure Kotlin library.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/text/`
- `../Dewtype/app/src/main/java/app/dewtype/data/WritingStyles.kt`
- `../Dewtype/app/src/main/java/app/dewtype/data/CleanupOptions.kt`
- `../Dewtype/NOTICE`
- `docs/VOICE.md (section 2)`

## Steps

1. If `../Dewtype` is missing: `git clone https://github.com/PouryaFA81/Dewtype ../Dewtype`.
2. Create `voice/core` (kotlin-jvm, package `app.nagisumi.voice.core`), include `:voice:core`.
3. Port `CleanupRules`, `DictionarySnippetProcessor`, `TranscriptGuard`, `StyleFormatter`, `DictationPipeline` (pure parts), `WritingStyles`, `CleanupOptions`. Drop Persian-specific code paths (keep an enum value for future languages). Keep the MIT attribution line in each file.
4. Port their unit tests from `../Dewtype/app/src/test/` (CleanupRules, TranscriptGuard, WritingStyles, etc.).
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 071: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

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
