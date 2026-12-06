# Task 093: Asset import script

**Phase:** Phase 7: Icons, wallpapers and theming  
**Depends on:** [092](092-icon-pack-apply.md)  
**Size:** small (one session, one commit)

## Goal

`scripts/import-assets.py` turns Gemini output into Android resources.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/ASSETS.md (all)`

## Steps

1. Python 3 + Pillow only. Subcommands: `app-icon <png|svg> --module apps/music` (writes foreground 432 px webp per density or vector for SVG, monochrome, 512 px store icon, checks the glyph bounding box fits the 66 dp safe zone), `pack-icon <png|svg> --name phone`, `wallpaper <png> --name still-sea [--bundle launcher|pack]` (1440x3120 webp q90 cover-crop, 360x780 thumbnail, mean luminance ≤ 12% check).
2. SVG → Android vector: support Lucide subset (path, circle, rect, line, polyline; stroke attributes) with a small converter; refuse other elements.
3. `--self-test` generates fake inputs in a temp dir and checks outputs. Document usage in docs/ASSETS.md section 5.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 093: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Self-test passes.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
python3 scripts/import-assets.py --self-test
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
