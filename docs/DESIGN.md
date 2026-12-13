# Design: the Scrollback style, carried over
Start with [Pourya’s Design Signature](design/POURYA_DESIGN_SIGNATURE.md) for new and repaired flows.

Nagisumi v2 drops v1's "Ink & Paper" e-reader look (serif type, page turns, 1 px rules, no
motion). It adopts **Scrollback's design system** as-is and extends it with launcher patterns.

## 1. References

X / Grok (true-black OLED, white/grey type, monochrome line icons, near-zero accent) · iOS liquid
glass (frosted floating surfaces) · Samsung One UI (large collapsing titles, generous spacing, big
radii, one-handed reach) · Telegram (springy motion, haptics) · Claude / Obsidian (calm type).

## 2. Tokens (`:core:design`, renamed `Sb*` → `Ng*`)

| Token | Value |
| --- | --- |
| Background | `#000000` true black · Surface `#0B0B0C` · SurfaceHigh `#151517` |
| Text | primary `#F2F2F2` · secondary `#9A9A9E` · tertiary `#5C5C61` · divider `#1AFFFFFF` |
| Accent | one near-white `#E7E9EA` (on-accent `#000000`); semantic only: like `#F91880`, danger `#FF453A` |
| Glass | blur 28 dp (RenderEffect via Haze) · fill `#1FFFFFFF` (strong `#33FFFFFF`) · scrim `#8C000000` · border gradient `#33FFFFFF` → `#0DFFFFFF` · shadow 18 dp · noise 0.04 |
| Over video | `#59000000` disc, no blur (SurfaceView can't be sampled) |
| Chrome | `ChromeSurface #F0121214`, highlight bubble `#24FFFFFF` (fixed, no backdrop sampling) |
| Radii | 14 small · 20 card · 24 large · 28 sheet · pill |
| Spacing | 4 · 8 · 12 · 16 · 20 (screen edge) · 24 · 32 |
| Type | system sans; 34 sp semibold large titles; 16 sp body (add `NgType` scale) |
| Motion | `spring(damping 0.78, stiffness 420)`; gentle = no-bounce, medium-low stiffness |
| Haptics | tick on toggles/tabs/drawer snap; confirm on long-press menus and likes |

## 3. Components to port

`Modifier.glass`, `Modifier.chromeGlass`, `GlassIconButton`, `FloatingGlassNav` (detached pill
bottom bar with springy bubble), `SegmentedToggle`, `SettingsButton`, `GlassScreen` + `LargeTitle` +
`CollapsingTopBar`, `GlassSheet`, `GlassPill`, `SectionCard` / `SettingsRow` / `RowDivider`,
`EmptyState`, `NgSwitch`, `SwipeTabs`, `LockScreen` keypad, `PlaybackUi` mini player.

## 4. Launcher patterns (new, same language)

- **Home**: wallpaper visible under a top-to-bottom scrim (`#00000000` → `#99000000`). Large clock
  (light weight, 72 sp) and date line top-left, One UI style. Below: glance cards (now playing,
  next event, battery) as **glass cards**. Bottom: a **glass dock** (pill, 4–5 icons) that floats
  16 dp above the gesture bar, using `chromeGlass`.
- **Pages**: horizontal pager. Page 0 = Home, page 1 = "Feed" glance (recent media from Feed app,
  if installed), extra pages = widgets. Page dots are small pills.
- **Drawer**: swipe up opens a full-height `GlassSheet` (28 dp top radius) with a search pill at the
  top (keyboard opens immediately, optional), app grid 4 or 5 columns, letter scrubber on the
  right edge with haptic ticks. Swipe down on the list top closes with a spring.
- **Search**: one pill; results grouped (Apps, Shortcuts, Contacts, Files, Settings, Web) in glass
  sections; mic button starts Nagisumi Voice.
- **Long-press**: glass context menu anchored to the icon (App info, Uninstall, Hide, Rename,
  Add to dock, app shortcuts), confirm haptic, background blurs slightly.
- **Gestures**: swipe down = notification shade, double-tap = lock (only if allowed, see Q6),
  swipe up = drawer, pinch = home edit mode.
- **Icons**: adaptive icons in a squircle mask (24 dp radius at 56 dp); optional monochrome themed
  mode (white glyph on `#151517`). Nagisumi icon pack: white line glyph on true-black squircle.
- **Voice panel (IME)**: 280 dp tall glass panel, black, big circular mic (88 dp) with a breathing
  ring while listening, live transcript line, row of rewrite chips (`GlassPill`), switch-keyboard
  button bottom-left, undo bottom-right.

## 5. Do and don't

- Do keep true black everywhere content lives; glass only on floating chrome and sheets.
- Do use springs for every enter/exit; respect "Remove animations" (reduced motion) by switching to
  fades.
- Don't add colour accents; colour only for meaning (like, danger, recording dot `#FF453A`).
- Don't use Material default ripples on glass; use the press scale (0.96) + tint from Scrollback.
