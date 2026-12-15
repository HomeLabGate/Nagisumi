# Nagisumi home customization

**Standard Home stays the Android default.** Keep the wallpaper-first desktop, clock, dock,
swipe-up drawer and widget page. Switching modes must preserve the existing layout.

**Simple Home is opt-in and should feel like iOS.** The current preview puts apps in a
vertical grid. The [next steps](../handoffs/family-features.md#home-and-voice) replace it
with horizontal pages, a stationary glass dock, pull-down search, editable folders and
an App Library. Preserve Nagisumi artwork, the tappable Quick panel and Android navigation.

## Home Up-inspired work

These are launcher-owned features, not promises of One UI parity.

- **Layout:** Simple Home can hide visual app labels without losing spoken names. Add a small
  grid density chooser with a preview next;
  never discard layout positions, widgets, folders or dock assignments when switching modes.
- **Folders:** Build on existing folder support. Add a compact/expanded popup choice and readable
  labels, then test long names, keyboard focus, and large text before adding display variants.
- **Widgets:** Search the existing Android host picker by app or widget name. Test add, system
  bind denial, provider setup cancel, relaunch and removal before adding resize. Start resize with
  provider bounds and collision checks. Offer a quick panel slot only after the Home slot is
  reliable. Keep personal provider content out of screenshots and fixtures.
- **Motion:** Keep the current responsive transition as default. Try at most one quieter
  alternative first. Match first-open and repeated drawer timing on the same phone, and
  verify the Android reduced-motion setting. Don't require blur for legibility.
- **Later DIY placement:** Start with a small set of bounded, snap-to-grid controls and undo.
  Free placement should wait until keyboard, RTL, rotation, reflow and accessibility are tested.

Do not copy Samsung artwork, access private One UI APIs, or try to replace system Recents,
navigation gestures, or Samsung's Good Lock controls. Android's public widget host keeps the
system permission and individual provider-configuration flows.

## Phone acceptance

1. On a standard Home, open Widgets from the edit menu; type part of an app name, then a widget
   name. Try an unmatched query and clear it. Test the picker with the keyboard visible.
2. Pick a non-personal clock widget and finish the Android consent/configuration if offered.
   Return to Home and relaunch; verify that it remains visible and removable.
3. Cancel a separate add at the system screen; verify that there is no blank widget left behind.
4. Check that Simple Home, when available, is reversible without losing the standard Home layout;
   try the quick panel handle, a swipe, Back, and Android's reduced-motion preference.

References: [Samsung's Home Up overview](https://news.samsung.com/global/exploring-good-lock-%E2%91%A0-the-ultimate-personalization-tool-discover-the-all-new-home-up)
and [Android widget hosting](https://developer.android.com/develop/ui/views/appwidgets/host).
