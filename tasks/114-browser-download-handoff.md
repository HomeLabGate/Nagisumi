# Task 114: Connect Browser and Downloads with explicit handoff

**Phase:** Phase 10: Everyday suite quality and new optional apps

**Depends on:** 112,113

## Goal

Connect the two optional apps without making either required.

## Read first

- [AGENTS.md](../AGENTS.md) and [progress](PROGRESS.md).
- [Design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).

## Acceptance criteria

- [ ] Browser can offer to hand off an explicitly chosen ordinary download; standalone Downloads still accepts pasted/shared URLs.
- [ ] Do not transfer cookies, auth headers or browsing history between apps. Authenticated pages and unsupported transfers keep a clearly labeled safe browser/system fallback.
- [ ] On A54, test with both apps present and with Downloads absent; no crash, surprise download or default-browser change.

## Verify

Test both positive and fallback handoffs with synthetic HTTP fixtures and assert the final files are intact.

Keep work in a review branch. Never use private endpoints, documents, device IDs or APK keys in Git.
