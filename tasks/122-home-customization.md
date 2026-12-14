# 122: Extend launcher-owned Home customization

Read first: [Home customization](../docs/design/HOME_CUSTOMIZATION.md).

Ship in small steps: density preview, configurable folder layouts, provider-bounded widget
resize, then optional motion preferences. Existing Simple Home label visibility is reversible.
Persist layout choices without erasing positions. Use public Android APIs; Samsung Recents and
system gesture internals are outside a third-party launcher. Leave free placement and stickers as
later design work, not a blocker for the daily preview.

Verify on device: default unchanged, large text/RTL, widget/provider cancel and resize bounds,
restore previous layout, accessible labels, and Back behavior.
