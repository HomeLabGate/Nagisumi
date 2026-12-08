# Inkline · Nagisumi Phase 7 visual study

[Open the concept board](board.svg) or [try Stillwater on a phone](phone-trial/README.md). The idea is a family of calm, thin white marks on true black. The Home glyph uses a rounded square, a small dot, and a low wave. Use the same stroke and corner language across the suite; give each app a distinct silhouette before adding detail.

## Wallpaper candidates

| Candidate | What you see | Suggested use |
| --- | --- | --- |
| [Stillwater](wallpapers/stillwater.svg) | A single dim silver horizon and three ripples | Best default. It leaves the clock and dock quiet. |
| [Ink Bloom](wallpapers/ink-bloom.svg) | Ink spreading into an off-center, soft grey pool | An organic option with more texture. |
| [Glass Tide](wallpapers/glass-tide.svg) | Three traces along a rising glass edge | A sharper option with more depth. |

Each source is 1440 × 3120 with a black base. The artwork begins below the clock area and fades before the dock. Before importing, render WebP and 360 × 780 thumbnails; measure luminance (mean ≤ 12%) and file size (≤ 1.5 MB each), then check the actual A54 crops. The board shows approximate placement, not a device screenshot.

## Suite icons

The [12 SVG sources](icons/) are transparent 24-unit glyphs for the launcher, apps and packs. Rounded strokes are 1.55 units in this concept so the system stays legible without thickening every detail. Check 24 dp on the drawer, themed monochrome, and the most aggressive adaptive masks before approving. Existing task 095 still governs final asset import.

## Nagi Display

Start with [the ten original clock numerals](nagi-display/numerals.svg) and a colon. The square-ish curves and rounded terminals echo the glyph set. Equal advance widths keep the clock from shifting from minute to minute. Keep the existing system face for body text, app names and accessibility. The numeral SVG is an outline study, not an installable font. If the direction is approved, build a small display subset first, then test alignment, fallback and readability on the A54 before considering a full font.

This is design exploration for tasks 091–097. Nothing here is wired into an APK or marked complete in `tasks/PROGRESS.md`. Final imports and device checks still follow [the asset spec](../../docs/ASSETS.md).
