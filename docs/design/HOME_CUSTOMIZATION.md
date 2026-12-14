# Nagisumi home customization

The default remains the existing wallpaper-first layout. Offer a reversible Simple Home that
puts apps directly on Home and gives its quick panel a labeled, tappable handle as an alternative
to swiping. Keep quick controls inside Nagisumi; the gesture must not fight Android navigation.

## Home Up-inspired work

These are launcher-owned features, not promises of One UI parity.

- **Layout:** Simple Home offers three density choices with an Apply step and schematic preview.
  It can hide visual app labels without losing spoken names.
  never discard layout positions, widgets, folders or dock assignments when switching modes.
- **Folders:** Build folder creation and persistence first, then add compact/expanded layouts and readable
  labels, then test long names, keyboard focus, and large text before adding display variants.
- **Widgets:** Search the Android host picker by app or widget name. Supported providers can resize
  vertically in the Widgets page or Simple Home quick panel; width is fixed. The chosen height
  stays on this device, with the same widget ID and provider. Keep personal provider content out
  of screenshots and fixtures. Reorder and horizontal-grid placement remain later work.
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
   Try a provider with vertical resizing: open Widget height, make it shorter/taller, apply,
   and check the widget content after it updates. Relaunch, try Original height, and verify that
   a non-resizable widget has no height control. Confirm the same widget can still be removed.
3. Cancel a separate add at the system screen; verify that there is no blank widget left behind.
4. Check that Simple Home, when available, is reversible without losing the standard Home layout;
   try the quick panel handle, a swipe, Back, and Android's reduced-motion preference.

References: [Samsung's Home Up overview](https://news.samsung.com/global/exploring-good-lock-%E2%91%A0-the-ultimate-personalization-tool-discover-the-all-new-home-up)
and [Android widget hosting](https://developer.android.com/develop/ui/views/appwidgets/host).
