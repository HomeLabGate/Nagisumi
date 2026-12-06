# Task 069: Shared accounts provider (launcher side)

**Phase:** Phase 4: Launcher integration and optional packages  
**Depends on:** [068](068-suite-updates.md)  
**Size:** small (one session, one commit)

## Goal

Let suite apps read server accounts added once in the launcher.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `core/servers/src/main/java/app/nagisumi/core/servers/`
- `docs/OPEN_QUESTIONS.md (Q5)`

## Steps

1. Launcher: Settings → Servers (reuse `ServersScreen`). Add `AccountsProvider` (`authorities=app.nagisumi.home.accounts`, `readPermission=app.nagisumi.permission.SUITE`, exported) returning accounts with credentials decrypted on request.
2. Contract (`:core:contracts`): column names and URIs.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 069: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleDebug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
