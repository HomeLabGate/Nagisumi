# C10: Icons preview and Look shortcut

The preview opens Nagisumi Look only when the installed launcher handles the package-scoped action. That action only navigates to existing icon choices; users select a pack themselves. On unsupported launchers, the preview gives manual instructions. The color filter affects only the preview, never the installed icon resources. Tile art is decorative to screen readers; the visible label is announced once.

- Icons debug assembly and lint passed. Launcher unit tests and debug assembly passed (voice-native compilation not needed for this check).
- Galaxy A54 first: checked manual fallback with no supported target, fixture-only 200% font size, monochrome toggle, grid scroll, and one accessibility label per tested tile.
- Final synthetic emulator: repeated fallback and accessibility checks, verified the monochrome preview changed visible accent pixels, then installed a disposable companion launcher and opened Look from the preview. System remained selected, the pack was offered for manual selection, and the default launcher was unchanged. The fixtures were removed.
