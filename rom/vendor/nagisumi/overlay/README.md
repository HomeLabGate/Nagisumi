# Resource overlays (stub)

Runtime resource overlays (RROs) for the Nagisumi system image will live
here, one directory per target package, each with its own `Android.bp`
(`runtime_resource_overlay`) and `res/values/` overrides. Nothing is
overlaid yet; candidates from `docs/ROM.md`:

- `framework-res` — default HOME/IME/role configuration, true-black
  system colours.
- `SystemUI` — quick settings and lock screen in the glass style.
- `Settings` — matching theme and a Nagisumi entry point.

Add an overlay only with the feature that needs it, and list its module
in `../nagisumi.mk` (`PRODUCT_PACKAGES`) at the same time.
