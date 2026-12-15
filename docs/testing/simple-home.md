# Simple Home preview

Simple Home is opt-in in **Settings → Home screen**. This mode puts installed, visible apps
directly on wallpaper-backed, horizontal pages. The page count and previous/next buttons
are accessible alternatives to swiping. Hidden apps stay hidden, custom names and the icon pack
apply, and the grid reuses the same launch and long-press actions as the drawer. The standard
Home layout, its dock choices, and the hosted widget list are unchanged when switching modes.

The bottom **Quick panel** handle opens on an upward swipe or tap, above the Android gesture
area. Horizontal swipes on the grid change pages instead. The panel opens launcher settings,
offers **Use standard Home**, and shows the same hosted widgets as the standard Home widget
page. Adding a widget opens the Android provider picker/bind workflow; long-press on a hosted
widget to remove it from Nagisumi. No separate widget hosting, permissions, or default-home
role changes are introduced.

## Phone acceptance checklist

- [ ] Settings → Home screen → Simple Home; Back shows the apps without another gesture.
- [ ] Swipe between app pages, then swipe up on the far-bottom in-app handle. Panel opens; Back returns to the grid.
- [ ] Tap the handle with display/font scaling enabled; controls remain reachable.
- [ ] Add a nonpersonal widget (e.g., clock). Cancel a bind once, then allow it; verify the widget
  appears and can be removed without affecting its underlying app.
- [ ] **Use standard Home** brings clock/dock/drawer back with the old layout intact.
- [ ] Enable the mode again and relaunch. Mode persists; check that existing renamed/hidden app
  states are honored in both modes. Check reduced motion and RTL.

## H8 paging verification (2026-12-15)

- The A54 ran a separate synthetic fixture with no Home category before the emulator.
  It covered zero apps, one app, exact and overflow page capacity, removal of the last
  page, and all 150 profile-aware identities without duplication. Page buttons, horizontal
  swipes, both Quick panel triggers, long press and the Home reset callback passed.
- Rotation retained the prior page's first app. RTL, simulated 320 dp and 200% text, and
  labels-off accessibility nodes were checked. Spoken output was not auditioned.
- The daily Home package and default were not changed by the fixture. It was uninstalled
  immediately after the A54 run.
- The normal debug build passed lint, 117 unit tests and the privacy guard. The temporary
  fixture activity, manifest changes and QA app ID were not part of the reviewed source.
- The clean Android 17 emulator passed the same synthetic paging cases, then the actual
  launcher started in Standard, switched to Simple Home in Settings and returned to Standard
  through the Quick panel. The physical A54 covered the panel swipe.

## H9 dock verification (2026-12-15)

- Standard keeps up to five independent slots; Simple Home starts with four favorites and
  saves its own slot order. Both persisted through mode switches and relaunch.
- A54 over USB first, then a clean Android 17 emulator: 45 synthetic profile-aware apps.
  Checked a stationary dock across pages, no duplicate tiles, the fifth Standard pin,
  missing versus temporarily unavailable slots, restoration, Cancel, Replace, Move,
  and global Hide. Unpinned or unhidden items returned to the grid.
- The dedicated QA app could not launch real apps or become the home app. It was removed
  from the A54 and Standard Home's Android default was unchanged.
- Normal debug build and lint passed, along with 120 unit tests and the privacy guard.

## H10 search verification (2026-12-15)

- A downward swipe in the app grid or its Search button opens a focused local search
  field. Opening and dismissing the keyboard does not remeasure the pages under search;
  a Home request still resets to page one. See [Android Developers: window insets](https://developer.android.com/develop/ui/compose/system/insets-ui).
- On the A54, renamed and same-name personal/work fixtures resolved, hidden results
  stayed hidden, and pressing Go with no result triggered no web action. The explicit
  web button called only the test stub.
- Permission denial and the missing-pack prompt used real app-permission UI for the
  disposable QA package. Synthetic frames tested mixed Persian and Latin with trailing
  punctuation, and closing released the fake engine. No audio was recorded.
- Build, lint, privacy guard and 161 unit tests are the release-independent checks.
- The clean Android 17 emulator passed the same search, keyboard, permission, and
  fictional voice cases after the physical A54. The A54 QA app was removed and its Android
  default stayed the public launcher.

## H11 app order verification (2026-12-15)

- Long-press an app to open **Edit Home**. Tap a tile for Move before, Move after or
  Move to page. For a cross-page drag, hold a tile, move it to the edge, then pause there
  before continuing. Cancel discards the draft; Done saves it; Undo reverses the last
  preview. Standard Home does not use this order.
- The A54 tested a 45-app synthetic grid, including paired profile identities. Accessible
  moves, cross-page insertion, rotation and a cold relaunch retained the intended order.
  An edge hold advanced one page; Undo and Cancel made no unwanted changes. Simulated
  removal during a drag neither duplicated the source nor triggered a launch.
- A fixture-only app received the simulated removal; no real package was removed.
  The fixture was uninstalled afterward and the Android default stayed the public
  launcher.
- The clean Android 17 emulator passed the same fixture after the A54. Debug build,
  lint, privacy guard and 126 unit tests also passed.

## H12 folder verification (2026-12-15)

- The earlier `bc4ba73` prototype informed folder membership, but the current grid
  keeps a stable folder anchor and explicitly orders profile-aware members. Creation is
  available from an app's long-press menu. No package or app data is moved by grouping.
- A54 tested an editable 48-character name, rename focus, separate accessible names for
  two identical labels in different profiles, reorder, and temporarily unavailable and
  hidden members. The surviving members stayed reachable; restoring the fixture restored
  the original group. Both move-out of the last member and confirmed dissolve restored
  the original loose shortcuts. Back dismissed the open folder before leaving Edit Home.
- The test used fictional app and profile identities. No app was launched or uninstalled
  by the folder actions. The QA build was removed afterward; Android default was unchanged.
- Debug build, lint, privacy guard and 130 launcher unit tests passed.
- The final clean Android 17 emulator passed the complete same fixture after the A54.
  Spoken names were checked through the accessibility hierarchy, not audio playback.

## H13 App Library verification (2026-12-15)

- The final Simple Home page lists visible apps by name, including apps in folders or
  the dock. Remove shortcut only affects the app pages; the app stays installed and
  remains searchable here. Add it back from the library without altering its saved
  order. Global Hide remains separate.
- On the A54, the library-only state survived relaunch and restored to the grid. Search
  correctly kept dock and folder entries, separated identical labels across profiles,
  and excluded a hidden fixture. Profile removal/restoration and a completely empty
  library remained on the library page.
- Hardware keyboard Tab moved from the field to a result and Enter hit the fictional
  launcher. A real rightward swipe advanced a page in the RTL fixture. The test app
  was removed and the Android default was unchanged.
- The same final clean Android 17 emulator check passed after the A54. Debug build,
  lint, privacy guard and 133 launcher unit tests passed.

## H14 hosted widget verification (2026-12-15)

- The leading Widgets page is adjacent to the first app page. Quick Panel links to
  the same page, so it never creates a second host view. Back and a fresh Home request
  return to the first app page; Standard Home still has its existing widget page.
- On the A54, canceling both Android bind consent and the fictional widget's configure
  screen left zero IDs. One approved clock then kept exactly one ID across modes.
  The native list advanced independently of paging; a horizontal swipe outside the
  widget changed page. Standard's widget scroll did not open its drawer.
- The fixture's vertical resize stopped at its 216 dp provider limit and the size was
  retained when switching modes. View size changes use [Android's widget host API](https://developer.android.com/develop/ui/views/appwidgets/host);
  host IDs and sizes stay local and are not exported in settings backups. The widget
  exposes a provider label and an accessible options action.
- The fictional app and widget were removed from the A54. No blanket provider grant,
  private widget, or default launcher setting was changed.
- The final clean Android 13 x86_64 emulator repeated bind/configure cancellation,
  one host ID, native scroll, horizontal paging, Standard widget scroll, provider
  size cap and persistence, Back, and repeated Home. The Android 13 hierarchy exposed
  the native clock text, so the test checked its distinct screen position as well as
  the host ID. Debug build, unit tests, lint and privacy guard also passed.
