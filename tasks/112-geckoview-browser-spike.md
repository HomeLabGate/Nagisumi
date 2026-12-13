# Task 112: Prototype a small GeckoView search browser

**Phase:** Phase 10: Everyday suite quality and new optional apps

**Depends on:** none (owner-directed follow-up)

## Goal

Build a small browser interface around Mozilla GeckoView, not a Firefox fork or a WebView rebrand. Keep it an optional standalone APK, with no change to device defaults.

## Read first

- [AGENTS.md](../AGENTS.md) and [progress](PROGRESS.md).
- [Design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).

## Acceptance criteria

- [ ] Prototype address/search, back/forward/reload and obvious error states. Measure APK size, cold/warm startup, memory and page responsiveness on A54 against the current browser and document the tradeoff.
- [ ] Use an actively maintained GeckoView stable line, document license notices and engine security-update ownership. Keep TLS and engine protections intact; no broad file access, untrusted JS bridge or custom credential collection.
- [ ] Decide go/no-go from the measured footprint. If a small shell still ships a heavy engine, say so; scope exclusions are sync, extensions and large background services.

## Verify

Use the [Mozilla GeckoView guide](https://mozilla.github.io/geckoview/consumer/docs/geckoview-quick-start). Build an opt-in standalone debug APK and smoke-test on A54 with public or controlled test pages.

Keep work in a review branch. Never use private endpoints, documents, device IDs or APK keys in Git.
