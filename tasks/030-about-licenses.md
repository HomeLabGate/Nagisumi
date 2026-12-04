# Task 030: About and open-source licences

**Phase:** Phase 1: Launcher MVP  
**Depends on:** [024](024-launcher-settings.md)  
**Size:** small (one session, one commit)

## Goal

About screen with version, credits (Scrollback, Dewtype, Handy) and licence texts.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/about/OpenSourceLicenses.kt`
- `NOTICE`
- `THIRD_PARTY_NOTICES.md`

## Steps

1. Ship `assets/licenses/GPL-3.0.txt` (copy repo LICENSE) and `assets/licenses/third-party.md` (copy of THIRD_PARTY_NOTICES.md at build time is fine to do manually now).
2. Port the licences screen into `:core:design` as a reusable `OpenSourceLicensesScreen(texts)` so suite apps can reuse it.
3. Settings → About shows version name, 'Based on Nagisumi by Pourya FA', link to the GitHub repo, and the licences screen.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 030: <summary>`, push, report, stop.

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
