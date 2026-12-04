# Task 011: `:launcher-core` models, ordering and search ranking

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [002](002-core-common.md)  
**Size:** small (one session, one commit)

## Goal

Pure-Kotlin launcher logic with unit tests: app model, A-Z ordering, search ranking.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/ARCHITECTURE.md (section 2)`

## Steps

1. Create `launcher-core` (kotlin-jvm), package `app.nagisumi.launcher.core`; include it.
2. `AppEntry(key: AppKey, label: String, packageName: String, activityName: String, userId: Long, isWorkProfile: Boolean)` and `AppKey` (packageName/activityName/userId) with stable `serialize()`/`parse()`.
3. `AppOrdering.sort(apps, locale)` using `java.text.Collator` (secondary strength), labels trimmed, ties by package name.
4. `SearchRanker.rank(query, apps): List<AppEntry>`: score exact > prefix > word-start ("tg" matches "Telegram"? no - initials: "gm" matches "Google Maps") > contains > subsequence fuzzy; case and accent insensitive; empty query returns empty list.
5. Tests: `AppOrderingTest` (accents, case, emoji label), `SearchRankerTest` (≥ 10 cases incl. initials and ties), `AppKeyTest` (round trip).
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 011: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] All tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher-core:test
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
