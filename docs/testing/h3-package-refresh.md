# H3 · Refresh icons and recover missing dock targets

## Behavior

An APK can be replaced without changing its activity name or label. The launcher now
tracks resource generations by package and Android user, separately from the sorted
app list. Updating the selected icon pack also changes the generations of icons that
depend on it. A decode for an old generation cannot supply the new one. App and pack
icons render into 192 px square outputs; the bitmap LRU uses a 24 MiB byte budget.
Direct raster assets in icon packs are sampled before rendering. XML drawables and
system icons still use Android's resource loader.

A missing app in the standard Home dock stays in its original slot until the user taps
Replace and picks another app. A disabled, suspended, temporarily unavailable, or
paused-profile app is shown as unavailable instead. It keeps its pin and can return
when Android makes it available again. Pins do not depend on drawer visibility or labels.

## Verification

    ./gradlew :launcher-core:test :launcher:testDebugUnitTest :launcher:assembleDebug

JVM tests exercise unchanged labels and activities in different synthetic profiles,
independent app and pack generations, uninstall/reinstall generations, profile-wide
refreshes, and raster sampling. The work-profile cases use synthetic profile identities,
not any of the owner's accounts or apps.

References: [LauncherApps callbacks](https://developer.android.com/reference/android/content/pm/LauncherApps.Callback),
[LauncherApps package lookup](https://developer.android.com/reference/android/content/pm/LauncherApps#getApplicationInfo(java.lang.String,int,android.os.UserHandle)),
and [bitmap sampling](https://developer.android.com/topic/performance/graphics/load-bitmap).

Galaxy A54 QA used an isolated debug build and synthetic fixtures:

- Replaced a pinned APK with the same label and activity but a different icon.
  Its visible icon changed from red to green without leaving the launcher.
- Replaced a resource-only icon pack with the same mapping. Its visible icon
  changed from blue to magenta without changing the pinned app.
- Disabled and re-enabled a fixture. Its slot showed unavailable, not Replace,
  while disabled, and the original pin returned when enabled.
- Uninstalled that fixture and used the replacement picker to put another app
  in the exact vacated slot.

All 101 unit tests passed on the source without test instrumentation. The
debug assembly passed with the native speech build skipped for QA. The daily
launcher APK and Home role stayed unchanged; the original QA APK was restored
and the synthetic fixtures removed. No real managed profile was paused or resumed.
