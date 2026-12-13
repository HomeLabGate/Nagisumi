# Task 109: Give Notes Obsidian-style Markdown vault basics

**Phase:** Phase 10: Everyday suite quality and new optional apps

**Depends on:** none (owner-directed follow-up)

## Goal

Build on Notes, not a clone of Obsidian. Use owner-selected folders and ordinary Markdown files as the source of truth.

## Read first

- [AGENTS.md](../AGENTS.md) and [progress](PROGRESS.md).
- [Design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).

## Acceptance criteria

- [ ] Add a folder/vault picker, offline workspace search, Markdown preview, wikilinks, backlinks and tags in small slices. Preserve normal Markdown and external edits.
- [ ] Test renamed/removed files, duplicate basenames, scoped storage grants, and conflicts with edits from another app. Do not import plugins, proprietary code, or personal vault contents.
- [ ] On A54, use a three-note fictional vault, resolve both links and backlinks, edit a note and reopen it in an independent Markdown app.

## Verify

Run Notes unit tests, lint/build and synthetic vault tests. Treat graph, sync and plugins as later product decisions.

Keep work in a review branch. Never use private endpoints, documents, device IDs or APK keys in Git.
