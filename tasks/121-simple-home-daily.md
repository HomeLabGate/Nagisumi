# 121: Verify the app-first layout, widget panel and dictation search

Read first: [Simple Home test](../docs/testing/simple-home.md) and the
[design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).

- Standard Home stays the default layout. Turn Simple Home on and off without altering
  existing dock positions or widgets. Check app launch, hidden/renamed apps, labels-off
  accessibility, and layout persistence after a relaunch.
- Tap and swipe up on the bottom handle independently. Scroll the grid without accidentally
  opening the panel; use Back to dismiss it. Add, cancel, remove and relaunch with a
  non-personal Android widget. Don't grant blanket binding permission for QA.
- Inspect the rounded Nagisumi Apps drawer section. Search for a known app with a trailing
  period and with an actual dictated phrase. Verify punctuation stays visible in the
  input while app matching ignores it. Preserve the original web query.
- Test standard Home, RTL, large text and reduced motion. Record the build/device and
  distinguish clean-launch from warmed-up frames. Don't change the phone's default launcher.

Verify: `./gradlew :launcher-core:test :launcher:testDebugUnitTest :launcher:assembleDebug`,
then reproduce the changed flows on the A54 with synthetic inputs. No personal captures.
