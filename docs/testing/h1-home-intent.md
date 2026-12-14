# H1 · System Home intent

Review branch against `30f4b10`. [Android Activity onNewIntent](https://developer.android.com/reference/android/app/Activity#onNewIntent(android.content.Intent))
and [Intent CATEGORY_HOME](https://developer.android.com/reference/android/content/Intent#CATEGORY_HOME)
are the platform references.

Treat each MAIN + HOME intent as a new desktop request, not an ordinary
Back press or a replay on Activity recreation. Explicit Voice routing remains
separate. Home clears drawer search, focus, dock selection, and transient
surfaces; the page resets without a scroll animation. Keep Settings document
and Voice-profile picker callbacks outside their destinations so a navigation
pop does not unregister a pending result.

## Verification so far

- Offline launcher-core and launcher JVM tests passed: 93 tests, no failures.
- Separate arm64 debug QA APK built without native ASR. A54 default Home kept its
  original role. The targeted test intents never made QA the default launcher.
- System Home reset the widgets page to desktop page 1.
- Home closed the search keyboard and cleared a synthetic query.
- Two identical Home intents each left Settings and returned to desktop.
- Explicit Settings → Voice routing and Home from Voice both passed.

The remaining A54 checks passed in a separate, scratch-only QA fixture:

- Home canceled an open dock pick; the next drawer open was normal.
- Home dismissed a desktop long-press menu, the Simple Home panel, and the
  widget picker. The Simple Home mode itself did not change.
- A simulated widget-permission cancellation still reached the host after
  Home dismissed the picker, releasing the temporary widget ID.
- After Home popped Settings, a synthetic export result still completed.
  After Home popped Voice, a synthetic invalid document result was handled
  and did not import a profile. The fixture injected an Activity Result
  registry as described in the
  [Android Activity Result testing guide](https://developer.android.com/training/basics/intents/result).
  The system file picker was not opened and no personal files were used.
- Rotating the QA activity preserved the open drawer. A fresh Home intent
  in landscape closed it and returned to the first desktop page. The QA
  activity was returned to portrait.

The QA APK had a separate identity and did not hold the Home role. Its exact
original APK bytes were restored and the daily Home role and foreground
activity were verified. The scratch fixture is not included in the source
branch or a release; the daily launcher was not upgraded. External system
picker UI and an actual widget provider's configuration screen were not
opened in these synthetic tests.
