# Task 116: Fill remaining Ink pack assets without redrawing approved marks

**Phase:** Phase 10: Everyday suite quality and new optional apps

**Depends on:** none (owner-directed follow-up)

## Goal

Use the owner's Gemini output, continue the ink family for new optional apps and improve small-size readability as needed.

## Read first

- [AGENTS.md](../AGENTS.md) and [progress](PROGRESS.md).
- [Design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).

## Acceptance criteria

- [ ] Generate separate Browser and Downloads foreground masters after their standalone app concepts are accepted. Keep them distinct from Gallery, Nearby and the existing system Browser icon.
- [ ] If revisiting an existing icon, use its current silhouette and cutouts; use the same geometry for monochrome. The original Home ensō and vermilion seal remain canonical. The Nagikura storehouse has no seal.
- [ ] Check pixel-safe masks, transparent holes, 24 px readability, warm-light and OLED preview; never bundle private screenshots or unprocessed 2K source exports.

## Verify

See the [copyable Gemini brief](../design/icon-packs/ink/GEMINI_PROMPT.md). Reuse the asset importer and verify the resulting APK's resource map.

Keep work in a review branch. Never use private endpoints, documents, device IDs or APK keys in Git.
