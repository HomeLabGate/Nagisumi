# Task 113: Build a standalone downloads manager

**Phase:** Phase 10: Everyday suite quality and new optional apps

**Depends on:** none (owner-directed follow-up)

## Goal

Start with the basics people use in ADM, without borrowing branding or depending on the Browser.

## Read first

- [AGENTS.md](../AGENTS.md) and [progress](PROGRESS.md).
- [Design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).

## Acceptance criteria

- [ ] Accept an explicit share/paste of an HTTPS URL, show a persistent queue with progress, retry/cancel, and open/share. Save via MediaStore or SAF with explicit destination and collision handling.
- [ ] Test restart, low storage, offline/server errors, redirects and cancellation. Only offer resume when the server supports ranges and identity/ETag is validated; never append blindly.
- [ ] On A54, receive an explicit URL into the standalone app, cancel, retry, reopen the app and open the resulting fixture through Files.

## Verify

Run queue/storage/resume tests against a fixture server, build the standalone APK and verify persistence on A54.

Keep work in a review branch. Never use private endpoints, documents, device IDs or APK keys in Git.
