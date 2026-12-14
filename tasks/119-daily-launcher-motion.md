# Task 119: Make daily launcher motion smooth and consistent

**Phase:** Everyday suite quality. This is independent of ROM bring-up.

## Build

- Use shared Compose navigation motion throughout the launcher and the eight suite apps;
  short directional travel and fades, mirrored in RTL, with no route transition when
  Android's Remove animations setting is on.
- Keep Drawer movement under the finger and honor the existing scroll hand-off between
  the sheet and app grid. Move a graphics layer rather than relaying out the grid each frame.
  Read animation preferences as state and change wallpaper window blur at settle boundaries.
- Keep app search, Back, dock selection, rapid re-open and keyboard behavior intact.
  Don't animate each icon on scroll. Don't add an animation runtime or ship decorative assets
  to achieve a native navigation transition.

## Acceptance

- [ ] Compile the launcher and all eight suite navigation entry points.
- [ ] Try closed → open, Back to close, slow drag, rapid reopen and search on the A54 with a
  separate QA ID before calling this daily-driver ready. Compare frame timing when possible
  and keep the phone's existing Home role, icon pack, wallpaper, data and permissions unchanged.
- [ ] Label whether the APK includes native voice. A build without it is motion QA, not the
  daily or public release. Run the existing clean-phone, native voice and upgrade checks in
  [release instructions](../docs/RELEASING.md) before release.
