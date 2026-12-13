# Task 106: Make Office reliably find and open documents

**Phase:** Phase 10: Everyday suite quality and new optional apps

**Depends on:** none (owner-directed follow-up)

## Goal

Office already has an OOXML reader and viewers; do not mistake that for full Office compatibility. Fix discovery and URI handoff before expanding the renderer.

## Read first

- [AGENTS.md](../AGENTS.md) and [progress](PROGRESS.md).
- [Design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).

## Acceptance criteria

- [ ] Make the system document picker, Office recents and Files → Open in Office agree on supported types. Cover Android content URIs, generic MIME with a filename, and file-provider permissions without requiring broad storage access.
- [ ] Verify synthetic PDF, DOCX, XLSX and PPTX via the picker and Files. Check unknown types, cancelled picks, expired grants and corrupt files; surface an actionable state rather than a blank screen.
- [ ] On A54, open a synthetic deck and move to slide two. Verify back navigation and that opening an existing document never overwrites the source.

## Verify

Run `:apps:office:testDebugUnitTest`, `:apps:files:testDebugUnitTest` where applicable, and both debug APK builds. Record which entry points were actually exercised.

Keep work in a review branch. Never use private endpoints, documents, device IDs or APK keys in Git.
