# Task 104: `rom/vendor/nagisumi` product skeleton

**Phase:** Phase 9: Path to a custom ROM (research and scaffolding)  
**Depends on:** [103](103-rom-research.md)  
**Size:** small (one session, one commit)

## Goal

Makefiles that would add Nagisumi to an AOSP/Lineage build.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/ROM.md`

## Steps

1. Create `rom/vendor/nagisumi/`: `nagisumi.mk` (PRODUCT_PACKAGES for launcher, suite apps, packs), `prebuilt/Android.bp` with `android_app_import` entries (presigned, `privileged: true` for the launcher, `overrides: ["Launcher3", "Launcher3QuickStep", "Trebuchet"]`), `permissions/privapp-permissions-nagisumi.xml`, `default-permissions/` for runtime grants, `overlay/` README stub, and `rom/README.md` explaining how to include it. Not built in CI.
2. Tick this task in `tasks/PROGRESS.md`, commit as `task 104: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Files exist; XML is well-formed (`python3 -c 'import xml.dom.minidom as m;[m.parse(f) for f in [...]]'`).
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
