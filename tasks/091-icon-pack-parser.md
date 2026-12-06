# Task 091: Icon pack support: discovery and appfilter parser

**Phase:** Phase 7: Icons, wallpapers and theming  
**Depends on:** [089](089-custom-styles.md)  
**Size:** small (one session, one commit)

## Goal

Read installed ADW/Nova-format icon packs.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/ASSETS.md (section 3)`

## Steps

1. launcher-core: `AppFilterParser.parse(xmlText): IconPackMap` (component → drawable name, plus iconback/iconmask/iconupon/scale) using `org.xmlpull` via kxml2 (catalog has it) so it runs on the JVM; tests with a fixture XML.
2. launcher: `IconPackRepository` finds packs via intents `org.adw.launcher.THEMES` and `com.novalauncher.THEME`, loads `appfilter` from `res/xml` or `assets/appfilter.xml` via `createPackageContext`, resolves drawables by name.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 091: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Tests pass; builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher-core:test :launcher:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
