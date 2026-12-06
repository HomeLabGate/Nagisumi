# Task 094: Nagisumi icon pack app

**Phase:** Phase 7: Icons, wallpapers and theming  
**Depends on:** [093](093-import-assets-script.md)  
**Size:** small (one session, one commit)

## Goal

`app.nagisumi.icons` in ADW/Nova format.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Create `packs/icons` app module: activity with ADW/Nova theme intent filters, `res/xml/appfilter.xml`, `drawable.xml`, iconback (black squircle vector), iconmask, scale 0.7, a simple preview screen of all icons.
2. Initial icons: vector placeholders for the suite apps and 12 common system apps (phone, messages, camera, clock, calculator, calendar, maps, browser, settings, contacts, mail, gallery) using Lucide-style paths you write. The owner will replace them with Gemini art via the import script.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 094: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; launcher lists the pack.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :packs:icons:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Generate icons with the Gemini prompts in docs/ASSETS.md, run import-assets.py, rebuild.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
