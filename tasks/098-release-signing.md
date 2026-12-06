# Task 098: Release signing for all modules

**Phase:** Phase 8: Release and polish  
**Depends on:** [097](097-pack-wallpapers-module.md)  
**Size:** small (one session, one commit)

## Goal

One signing setup for every APK from the local keystore.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/build.gradle.kts (signing block)`
- `../Scrollback/docs/DEVELOPMENT.md (Release signing)`

## Steps

1. Root `gradle/signing.gradle.kts` (or a small function in each module) reading `keystore/keystore.properties` (git-ignored); when missing, release builds stay unsigned. Apply to launcher, apps, packs. R8 + resource shrinking on for release.
2. Write `docs/RELEASING.md`: create the key (`keytool` command), back it up, build-suite, make-catalog, publish-release (owner only).
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 098: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] `assembleRelease` succeeds without a keystore (unsigned).
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain assembleRelease
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
