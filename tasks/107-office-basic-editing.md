# Task 107: Add basic Office editing without breaking originals

**Phase:** Phase 10: Everyday suite quality and new optional apps

**Depends on:** 106

## Goal

Deliver an honest, small local editor after file opening works. Keep PDF read-only. Don't promise Microsoft Office parity.

## Read first

- [AGENTS.md](../AGENTS.md) and [progress](PROGRESS.md).
- [Design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).

## Acceptance criteria

- [ ] Ship one round-trip slice per format: DOCX paragraphs/basic styles, XLSX simple cell values without changing other formulas, and PPTX existing slide text edits. Start with Save a copy and disclose unsupported features.
- [ ] Use synthetic fixtures with media and unsupported parts. Re-open output in the app and an independent reader; preserve unmodified package parts, originals, and existing formulas. Make failed writes recoverable.
- [ ] On A54, edit and save a copy of one document, sheet and deck using ordinary Android storage.

## Verify

Run parser/writer round-trip and corrupt-file tests, Office lint/build and the A54 save-copy checklist.

Keep work in a review branch. Never use private endpoints, documents, device IDs or APK keys in Git.
