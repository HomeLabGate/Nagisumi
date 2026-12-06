# Task 070: Shared accounts in suite apps

**Phase:** Phase 4: Launcher integration and optional packages  
**Depends on:** [069](069-shared-accounts-provider.md)  
**Size:** small (one session, one commit)

## Goal

Suite apps import servers from the launcher when it is installed.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. `:core:servers`: `SharedAccountsClient` reads the provider (try release then debug authority); `ServersScreen` shows 'Use servers from Nagisumi' when available.
2. Adopt in Music, Player (Watch), Files and Feed.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 070: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] All apps build.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Add a server in the launcher; it appears in Music without retyping.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
