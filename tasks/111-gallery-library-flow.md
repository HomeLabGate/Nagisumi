# Task 111: Give Gallery the everyday Samsung Gallery workflow

**Phase:** Phase 10: Everyday suite quality and new optional apps

**Depends on:** none (owner-directed follow-up)

## Goal

Prioritize an easy timeline, albums and safe media actions without copying Samsung branding.

## Read first

- [AGENTS.md](../AGENTS.md) and [progress](PROGRESS.md).
- [Design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).

## Acceptance criteria

- [ ] Make scrolling, album navigation, selection and share responsive; support favorites and a reversible trash flow via platform facilities when available.
- [ ] Handle only permitted media, selected-photo access and stale URIs. Verify behavior for a synthetic album with images and video; do not touch the real camera roll.
- [ ] On A54, verify rotation, pinch/zoom, video handoff, multi-select and trash/restore with fixtures.

## Verify

Run Gallery unit/build checks and the A54 checklist. Treat edits, face grouping and cloud sync as later decisions.

Keep work in a review branch. Never use private endpoints, documents, device IDs or APK keys in Git.
