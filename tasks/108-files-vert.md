# Task 108: Make Files conversions stay in the app

**Phase:** Phase 10: Everyday suite quality and new optional apps

**Depends on:** none (owner-directed follow-up)

## Goal

Distinguish the VERT frontend from vertd. The VERT frontend converts non-video formats locally in the browser; a vertd server is a video backend, not a universal conversion API. Confirm the supported wire protocol against the upstream release before adding calls.

## Read first

- [AGENTS.md](../AGENTS.md) and [progress](PROGRESS.md).
- [Design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).

## Acceptance criteria

- [ ] Use separately labeled endpoint fields and an explicit compatibility/health check. Test the video upload → job → download path against a fixture service, with cancellation, expiry, network error and a saved result.
- [ ] Start non-video with a small in-app image conversion slice (e.g. PNG/JPEG/WebP), then evaluate audio/doc engines. Label unsupported conversions; never silently open Safari/Chrome or silently route a file to a public server.
- [ ] Always disclose whether a file stays on-device or is uploaded to the configured endpoint. Never commit or log private URLs/auth, disable TLS checks, or upload an owner file during verification.
- [ ] On A54, select a synthetic source, check progress, pick the destination, and cancel without losing the original. Test owner-hosted vertd only when its configuration and intended synthetic upload are available.

## Verify

Run Files unit/build and fixture-service integration tests. Use upstream [VERT FAQ](https://github.com/VERT-sh/VERT/blob/main/docs/FAQ.md) and [video guide](https://github.com/VERT-sh/VERT/blob/main/docs/VIDEO_CONVERSION.md).

Keep work in a review branch. Never use private endpoints, documents, device IDs or APK keys in Git.
