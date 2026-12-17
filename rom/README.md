# Nagisumi ROM scaffolding

Research and scaffolding for a future Nagisumi system image (Phase 9).
Nothing here is built in CI or shipped in the app release; see
`docs/ROM.md` for the research, options, and risks behind it.

## Layout

- `vendor/nagisumi/` — a vendor layer in AOSP/Lineage layout. In a ROM
  source tree it lives at `vendor/nagisumi/`, next to the device tree.
  - `nagisumi.mk` — product makefile: packages + permission XML copies.
  - `prebuilt/Android.bp` — `android_app_import` entries for the signed
    release APKs (dropped into `prebuilt/` at image build time, never
    committed here).
  - `permissions/` — privapp permission allowlist for the launcher.
  - `default-permissions/` — runtime permission grants applied on first
    boot.
  - `overlay/` — resource overlays (stub; see its README).

## Including it in a build

1. Copy (or symlink) `vendor/nagisumi` into the ROM tree as
   `vendor/nagisumi`.
2. Build the signed release APKs from this repo
   (`scripts/build-suite.sh`, see `docs/RELEASING.md`) and copy them into
   `vendor/nagisumi/prebuilt/` with the file names `Android.bp` expects.
3. In the device product makefile, inherit the product fragment:

   ```make
   $(call inherit-product, vendor/nagisumi/nagisumi.mk)
   ```

4. Build as usual (`lunch <device>-userdebug && m`).

The launcher lands in `priv-app` and overrides the stock launchers;
suite apps and packs land in `app`. Privileged permissions are granted
only through the allowlist in `permissions/` — on Android 9+ a priv-app
requesting a `signature|privileged` permission that is not allowlisted
stops the device booting, so keep that file deliberate and minimal.
