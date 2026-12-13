# Task 117: Give standalone Nagisumi apps consistent display names

**Phase:** Phase 10: Everyday suite quality and new optional apps

**Depends on:** the owner's naming decision; no dependency on ROM tasks.

## Read first

- [Suite naming proposal](../docs/design/SUITE_NAMING.md).
- [Design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).
- [Architecture](../docs/ARCHITECTURE.md) and [intent contracts](../docs/INTENTS.md).

## Acceptance criteria

- [ ] Apply accepted Android labels through resources; retain compact suite-only labels inside Home.
- [ ] App IDs, exact components, signers, permissions, installer/update identifiers, data folders
  and defaults are unchanged. Nagikura, Kakehashi and Scrollback keep their standalone branding.
- [ ] On the A54, check Android app lists and open/share choosers at normal and large text sizes;
  check that Home search finds both short and full names. Test a safe in-place upgrade with the
  same original signer, without clearing data or changing default apps.

## Verify

Build and lint the affected modules, compare packaged app IDs and manifest contracts before and
after, and test the display labels and upgrade separately on A54.
