# Task 064: Suite build and catalog generation

**Phase:** Phase 4: Launcher integration and optional packages  
**Depends on:** [063](063-drawer-suite-section.md)  
**Size:** small (one session, one commit)

## Goal

Scripts that build all release APKs and generate `catalog.json` + `SHA256SUMS`.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/scripts/publish-release.sh`
- `docs/ARCHITECTURE.md (section 6)`
- `scripts/build-apk.sh`

## Steps

1. `scripts/build-suite.sh`: runs `assembleRelease` (or debug with `--debug`) for launcher + all apps + packs, copies APKs to `dist/<version>/` with the naming from build-apk.sh.
2. `scripts/make-catalog.py`: reads `dist/<version>/`, each module's versionCode/versionName (parse build.gradle.kts), computes SHA-256 and sizes, reads signing cert SHA-256 via `apksigner verify --print-certs` when available (else leaves a clear error), writes `dist/<version>/catalog.json` (schemaVersion 1) and `SHA256SUMS`.
3. `scripts/publish-release.sh vX.Y.Z`: runs check-private on release notes, then `gh release create` with all files. The **owner** runs this, never the agent.
4. Unit-test make-catalog.py with a tiny pytest-free self-test (`python3 scripts/make-catalog.py --self-test`) using fake files.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 064: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] `python3 scripts/make-catalog.py --self-test` passes; `scripts/build-suite.sh --debug` builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
python3 scripts/make-catalog.py --self-test
scripts/build-suite.sh --debug
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
