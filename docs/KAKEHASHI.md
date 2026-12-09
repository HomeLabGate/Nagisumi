# Kakehashi integration

Kakehashi (bridge) is a standalone Android AI gateway app in its own repo:
multi-provider chat with fallback routing, rate limits, and workspace/web
tools, with API keys encrypted in its own Keystore-backed store. Nagisumi
integrates with it as an optional companion, not as merged code.

## Principles

- Provider API keys never leave Kakehashi. They are not stored in Nagisumi
  and do not enter the shared-accounts provider.
- Nagisumi works fully without Kakehashi installed; Kakehashi works fully
  without Nagisumi.
- On-device first: rule-based and on-device LLM rewrite stay the default.
  Kakehashi is an opt-in cloud path, off until the user enables it, and
  never a silent fallback.
- The voice IME never sends sensitive-field text, and the cloud rewrite
  chip is labelled Kakehashi so sending text to a provider is explicit.
- No external tool access: protocol v1 has `status`, `chat`, and `rewrite`
  only. Kakehashi's workspace/web tools stay in-app and user-visible.

## Contract

`KakehashiContract` in `:core:contracts` mirrors Kakehashi's contract
constants; both repos pin the values with tests. Transport is a bound
service (`app.nagisumi.kakehashi.action.INTEGRATION`) using Android Messenger
with a JSON payload, protocol version 1. Callers are authenticated by
package name plus signing-certificate SHA-256 and must be approved in
Kakehashi's pairing screen per capability; approvals are revocable there.

Kakehashi is not a `SuiteApp` and not in the release catalog yet. Its
application ID is `app.nagisumi.kakehashi` (owner decision; renamed from
the original package, so it installs as a new app), but suite assumptions
(`.debug` suffix, shared signing key, catalog asset) do not hold yet.
Promotion is a later decision together with signing.

## Phases

0. Contract and docs in both repos (this change), pinned by unit tests.
1. Kakehashi integration service with pairing and `status` (Phase 1a,
   implemented on the Kakehashi side; granted `chat`/`rewrite` return
   `NOT_IMPLEMENTED` until Phase 2). Nagisumi Phase 1a adds the pure
   `KakehashiCodec` and status model in `:core:contracts` with unit tests.
   Next step: the `:ai:kakehashi-client` bound-service module and a
   Settings status surface (not installed / unpaired / paired), using the
   codec unchanged. Pairing is launched with `startActivityForResult` so
   Kakehashi can trust `getCallingPackage()`; requested capabilities ride
   in the `EXTRA_CAPABILITIES` intent extra and are shown to the user.
2. `chat` and `rewrite` capabilities; Nagisumi `RewriteEngine` adapter
   behind an opt-in toggle, cloud chip in the voice panel, launcher search
   "Ask Kakehashi" handoff. Absent, unpaired, or error states keep the
   original text.
3. Suite handoffs: share/send-to Kakehashi from Notes, Files, and Feed
   with an explicit preview of what will be sent; deep links.
4. Design alignment (true-black glass tokens), icon, CI and release
   decisions, package-ID/suite promotion decision.
