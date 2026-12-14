# Simple Home preview

Simple Home is opt-in in **Settings → Home screen**. This mode puts installed, visible apps
directly on Home in a scrollable grid. Hidden apps stay hidden, custom names and the icon pack
apply, and the grid reuses the same launch and long-press actions as the drawer. The standard
Home layout, its dock choices, and the hosted widget list are unchanged when switching modes.

The bottom **Quick panel** handle opens on an upward swipe or tap, above the Android gesture
area. Swiping the apps grid scrolls the grid instead. The panel opens launcher settings,
offers **Use standard Home**, and shows the same hosted widgets as the standard Home widget
page. Adding a widget opens the Android provider picker/bind workflow; long-press on a hosted
widget to remove it from Nagisumi. No separate widget hosting, permissions, or default-home
role changes are introduced.

## Phone acceptance checklist

- [ ] Settings → Home screen → Simple Home; Back shows the apps without another gesture.
- [ ] Scroll the grid, then swipe the far-bottom in-app handle. Panel opens; Back returns to the grid.
- [ ] Tap the handle with display/font scaling enabled; controls remain reachable.
- [ ] Add a nonpersonal widget (e.g., clock). Cancel a bind once, then allow it; verify the widget
  appears and can be removed without affecting its underlying app.
- [ ] **Use standard Home** brings clock/dock/drawer back with the old layout intact.
- [ ] Enable the mode again and relaunch. Mode persists; check that existing renamed/hidden app
  states are honored in both modes. Check reduced motion and RTL.
