# Task 097: Nagisumi wallpaper pack app

**Phase:** Phase 7: Icons, wallpapers and theming  
**Depends on:** [096](096-wallpaper-picker.md)  
**Size:** small (one session, one commit)

## Goal

`app.nagisumi.wallpapers` exposes its wallpapers to the launcher.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Artwork handoff

The [Modern and Traditional packs](../design/wallpaper-packs/README.md) already contain 24 finished wallpapers, thumbnails, manifests and one matching mark per collection. Use those assets in place of the placeholder step when present; don't regenerate or re-encode them. This does not supply the per-app icons for tasks 094 or 095.

## Steps

1. Create `packs/wallpapers` app: wallpapers in `assets/wallpapers/*.webp` + thumbnails + `index.json` (id, name). Exported `ContentProvider` (`app.nagisumi.wallpapers.provider`, read permission = SUITE) serving files; a simple gallery activity with Apply.
2. Launcher picker reads it via the provider.
3. If `assets/raw/wallpapers/` is empty, ship 2 generated dark gradient placeholders (owner adds art later; this does not block the task).
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 097: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :packs:wallpapers:assembleDebug :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Verify both collections and their matching icons on-device after the app integration.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
