# Task 060: Deep links and intent audit for all apps

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [059](059-app-nearby.md)  
**Size:** small (one session, one commit)

## Goal

Make every suite app reachable by `nagisumi://` deep links and check intent filters match the contract.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `core/contracts/src/main/java/app/nagisumi/core/contracts/`

## Steps

1. Each app: add an exported `DeepLinkActivity` (or intent filter on MainActivity) for `nagisumi://<app>/...` routes listed in `SuiteApp` (at least `home`, plus `now-playing` for Music, `open?uri=` for Player/Office/Notes/Gallery).
2. Declare the signature permission `app.nagisumi.permission.SUITE` in every app manifest (`<permission android:protectionLevel="signature">` + `<uses-permission>`).
3. Add `docs/INTENTS.md` table: app, intent filters, deep links.
4. A unit test in `:core:contracts` asserts every SuiteApp has at least one route.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 060: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] All apps build; test passes.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain assembleDebug :core:contracts:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
