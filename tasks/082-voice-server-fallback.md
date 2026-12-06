# Task 082: Optional server engine (Dewtype profile)

**Phase:** Phase 5: Nagisumi Voice (on-device dictation)  
**Depends on:** [081](081-voice-launcher-search.md)  
**Size:** small (one session, one commit)

## Goal

Keep your self-hosted STT as an optional engine.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Dewtype/app/src/main/java/app/dewtype/data/ServerProfile.kt`
- `../Dewtype/app/src/main/java/app/dewtype/ui/ProfilesSection.kt`
- `../Dewtype/app/src/main/java/app/dewtype/data/Backup.kt`

## Steps

1. Settings → Voice → Engine: On device (default) or Your server. Server profile form (URL with UrlPolicy, auth type, model name) stored with the Keystore credential store. Import a Dewtype profile export JSON (secrets excluded).
2. Tick this task in `tasks/PROGRESS.md`, commit as `task 082: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; import parser test passes.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :voice:asr:testDebugUnitTest :launcher:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
