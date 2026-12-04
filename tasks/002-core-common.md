# Task 002: `:core:common` module (pure Kotlin)

**Phase:** Phase 0: Foundation  
**Depends on:** [001](001-gradle-skeleton.md)  
**Size:** small (one session, one commit)

## Goal

Add a small pure-Kotlin library with helpers every module can use, with unit tests.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/ARCHITECTURE.md (section 2)`
- `AGENTS.md`

## Steps

1. Create `core/common/build.gradle.kts` using the `kotlin-jvm` plugin, `jvmToolchain` not set, Java/Kotlin target 17, dependencies: kotlinx-coroutines-core (add `coroutines-core` to the catalog, same version as coroutines), test: junit, coroutines-test.
2. Add `include(":core:common")` to settings.gradle.kts.
3. In package `app.nagisumi.core.common` create: `DispatcherProvider` (interface with io/default/main + `DefaultDispatchers`), `Outcome<T>` (sealed: `Ok(value)`, `Err(error: Throwable, message: String)` with `map`, `getOrNull`), `SafeLog` (object with `d/i/w/e(tag, msg)` that takes a lambda; a `redact(String)` that masks URLs, emails and IPv4 addresses as `<url>`, `<email>`, `<ip>`; prints with `println` in JVM so it is testable; a settable sink).
4. Write unit tests: `OutcomeTest`, `SafeLogRedactTest` (at least 6 cases: http/https URL, email, IPv4, mixed text, empty, no match).
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 002: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Module builds and all tests pass.
- [ ] Every file has the SPDX header.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:common:test
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
