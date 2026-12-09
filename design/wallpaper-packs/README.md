# Nagisumi wallpaper packs

The artwork for both styles is ready. Reuse these exports for Phase 7 rather than generating new wallpapers or placeholders. This handoff does not install either pack, change app resources, or complete any Android task.

| Pack | Wallpapers | Cover | Matching icon |
| --- | ---: | --- | --- |
| [Modern Style](modern/) | 12 | Stillwater | Geometric silver arc and horizon |
| [Traditional Style](traditional/) | 12 | Enso and Reflection | Original Nagisumi v1 brush ensō, water reflection and vermilion seal |

[Preview both styles](preview.png)

Each folder has `pack.json` with stable IDs, names, a cover ID and paths; `wallpapers/` has 1440 × 3120 WebPs; `thumbnails/` has 360 × 780 WebPs. `icon/` has a full-color PNG and separate color and monochrome SVG foregrounds. The original JPEGs remain in the owner’s ZIPs; this repository contains the processed assets only.

For [task 097](../../tasks/097-pack-wallpapers-module.md), copy the finished WebPs and thumbnails into the wallpaper pack module and use the manifests to build the catalog, preserving the two collections. Use these WebPs as-is to avoid a second lossy encode. If wiring the cover icons into Android, use the matching foregrounds and check the adaptive safe zone. These are **two pack marks**, not replacements for all suite app icons in [task 095](../../tasks/095-suite-app-icons.md) or per-app glyphs for [task 094](../../tasks/094-pack-icons-module.md). The Traditional icon keeps the v1 identity; do not substitute the rejected square-and-wave concept.

Export verification: 24 wallpaper files and their 24 thumbnails decode at the dimensions above; every wallpaper is under 1.5 MB and at or below 12% mean grayscale luma. Two Traditional WebPs were darkened to meet the limit (Enso and Reflection, Nagi Calligraphy). Android integration and phone checks are still pending.
