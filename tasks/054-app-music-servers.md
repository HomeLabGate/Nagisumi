# Task 054: Music app: Subsonic and Jellyfin servers

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [053](053-app-music.md)  
**Size:** small (one session, one commit)

## Goal

Enable music servers using `:core:servers` UI.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/docs/guide/music-servers.md`

## Steps

1. Settings → Servers uses `ServersScreen` from `:core:servers`; remote songs appear and stream; 'hide duplicates across servers' setting (`MusicMerge`).
2. Tick this task in `tasks/PROGRESS.md`, commit as `task 054: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:music:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Add your Navidrome/Jellyfin, stream a song.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
