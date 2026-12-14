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

The exact previous QA APK was restored after testing. No daily install or
release. Keep H1 open until checked with an open dock picker, app menu and
Simple Home panel, and with a synthetic external document/widget result and
rotation. Do not use real private files as fixtures.
