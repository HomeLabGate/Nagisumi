# H2 · Widget scroll ownership

Control: `ac192b7`. On Galaxy A54, a long upward swipe starting inside an
overflowing standard Home widget list opened the app drawer instead of
scrolling the widgets.

Only the drawer's descendants can hand off nested scrolling to the drawer.
Direct drawer drags are available on the settled desktop and while the drawer
is showing, but not on the widget page. The shade recognizer only arms on
the desktop and latches the initial direction, so a horizontal or upward
gesture does not become a shade pull on reversal. Pinch and Simple Home
behavior are unchanged.

See Android Developers' [nested scrolling guidance](https://developer.android.com/develop/ui/compose/touch-input/scroll/nested-scroll-modifiers).

## A54 verification

Matched control and candidate APKs used the isolated arm64 debug QA package
with native ASR skipped and a scratch-only synthetic widgets list:

- An embedded native ScrollView scrolled, confirmed by its actual scroll
  offset, without opening the drawer.
- The overflowing list reached its last row and the Add widget button,
  then returned toward the top. A downward top-edge pull, a diagonal swipe,
  and a gesture reversal stayed on the widget page without opening the
  drawer or shade.
- A short list retained its widget page and Add widget in both vertical
  directions.
- Swiping up on the clock page still opened the drawer, and dragging down
  from the top of the drawer grid closed it.
- 96 launcher-core and launcher JVM tests passed. The original QA APK bytes
  and the daily Home role were verified after testing.

No real widget data was used. This was functional QA, not a release motion
benchmark or a daily launcher upgrade. The scratch fixture and its markers
are not part of the app source.
