# H4 · Keep the app drawer usable with the keyboard open

The drawer uses one keyboard-aware viewport for the suite shortcuts, app grid,
letter rail, and search results. IME padding is applied inside the full-height
sheet so the keyboard does not redefine its open/closed anchors. The suite
strip yields space when the drawer is short. In a very short viewport, app
tiles become compact, one-column rows. The search field, clear action, and
settings stay in the header.

The 48 dp letter rail samples labels when there is not room for every glyph.
Taps target those displayed glyph slots; drags can also target the sections
between them. Persian initials get their own groups, and the rail and bubble
mirror with the surrounding layout in RTL. Screen readers get direct jump
actions and an all-letters picker: the latter also avoids exceeding Compose's
per-node custom-action limit. A touch user can open the picker by holding the rail.

## Recheck

    ./gradlew :launcher-core:test :launcher:testDebugUnitTest :launcher:assembleDebug

For phone QA, use a disposable launcher entry and synthetic app labels. Check
the last rail glyph and last visible row with the IME open, then drag backwards
to the first row. Check the search field, clear action and settings at narrow
width, large fonts and RTL landscape. On a taller viewport verify the suite
shortcuts return. Check the letter-picker action list without reading a private
app's hierarchy or changing the default launcher.

References: [Compose window insets](https://developer.android.com/develop/ui/compose/system/insets-ui),
[Compose accessibility semantics](https://developer.android.com/develop/ui/compose/accessibility/semantics),
and the [AndroidX custom-action limit](https://android.googlesource.com/platform/frameworks/support/+/1200825284a60254ff72367f509bc65ff993edd1/compose/ui/ui/src/androidMain/kotlin/androidx/compose/ui/platform/AndroidComposeViewAccessibilityDelegateCompat.android.kt).

## Results · Galaxy A54

- An initial QA build did not select the first letter at the end of a reverse
  rail swipe. Rechecking the touch-up position fixed the same swipe.
- The 320 dp drawer with 200% text passed with the real keyboard in portrait
  LTR and landscape RTL. The last section and last app were reachable (by
  scrolling the compact rows after jumping to Z when necessary). A reverse
  rail drag reached A. Search, Clear, and Settings remained reachable.
- The suite strip yielded its space in the cramped viewport and returned
  with the larger, keyboard-free viewport.
- A disposable Android accessibility service activated the Z jump in the
  cramped RTL drawer. This tested the accessibility bridge, not TalkBack's
  spoken announcements. No global accessibility, font, or display settings changed.

The uninstrumented source built and passed 105 unit tests, including Persian
and Latin section grouping and the complete sampled-letter hit map. Native
speech compilation was skipped for the debug QA build. The original QA APK
was restored. The A54's daily APK and default Home role were unchanged.
