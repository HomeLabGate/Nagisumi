# Task 004: Port glass components

**Phase:** Phase 0: Foundation  
**Depends on:** [003](003-core-design-tokens.md)  
**Size:** small (one session, one commit)

## Goal

Port Scrollback's glass modifiers and screen scaffold into `:core:design`.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/ui/components/Glass.kt`
- `../Scrollback/app/src/main/java/app/scrollback/ui/components/GlassScreen.kt`
- `../Scrollback/app/src/main/java/app/scrollback/ui/Locals.kt`

## Steps

1. Port `Glass.kt` → `app/nagisumi/core/design/components/Glass.kt` (Modifier.glass, chromeGlass, GlassIconButton, GlassSheet and anything else in the file).
2. Port `GlassScreen.kt` → `components/GlassScreen.kt`. Where it depends on app-specific code (for example a settings local), replace it with a parameter or a `CompositionLocal` defined in `:core:design` (`LocalOpenSettings` becomes an optional `onSettings: (() -> Unit)?` parameter).
3. Only port `Locals.kt` items that these two files need, into `components/Locals.kt`.
4. Use `Ng*` tokens. Add `@Preview` functions on true black for GlassIconButton and GlassScreen.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 004: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Module builds.
- [ ] No reference to `app.scrollback` packages.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:design:assembleDebug :core:design:testDebugUnitTest
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
