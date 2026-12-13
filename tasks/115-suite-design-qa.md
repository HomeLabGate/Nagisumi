# Task 115: Apply the design signature through the real suite flows

**Phase:** Phase 10: Everyday suite quality and new optional apps

**Depends on:** none (owner-directed follow-up)

## Goal

Apply the design signature in each affected screen as its flow is repaired, not as a suite-wide restyle that obscures regression causes.

## Read first

- [AGENTS.md](../AGENTS.md) and [progress](PROGRESS.md).
- [Design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).

## Acceptance criteria

- [ ] Use the existing Ng tokens and established navigation. Test true-black, warm-paper only where a light palette exists, contrast, large text, transparent fallback and reduced motion.
- [ ] Keep launcher wallpaper, icon pack selection, independent APK behavior and default apps unchanged unless separately authorized.
- [ ] Use a build-and-fixture matrix for every task. Record A54 build variant, entry point, success, denial and recovery with no private data; use unit tests/preview/emulator labels honestly.

## Verify

Use [the design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md). Run targeted lint/build and attach a sanitized per-app result to the review.

Keep work in a review branch. Never use private endpoints, documents, device IDs or APK keys in Git.
