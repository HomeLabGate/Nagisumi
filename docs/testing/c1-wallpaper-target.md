# C1: Wallpaper destination verification

- Apply opens a choice of Home screen, Lock screen, or Both screens; there
  is no implicit destination. Cancel does not write anything.
- Index and thumbnail loading, opening the artwork, and the wallpaper
  write run off the UI thread. Android can recreate the Activity when
  system colors change, so the in-flight state and result are retained.
- Run `./gradlew :packs:wallpapers:assembleDebug :packs:wallpapers:testDebugUnitTest :packs:wallpapers:lintDebug`.
  Six unit tests passed, including fake-manager destination isolation,
  background I/O, failure/retry, and duplicate write prevention.
- Tested the debug APK on a disposable Android emulator using the bundled
  artwork. Cancel left both IDs unchanged. Both used a shared image. Lock
  changed its ID without changing Home, and Home changed its ID without
  changing an independently set Lock. The gallery showed confirmation.
- No production APK, tags, or catalog entries were changed by this test.

## Physical device first, isolated write test last

On the Galaxy A54, a separately named temporary QA build displayed the
bundled thumbnails and all three destinations. Cancel and system Back
left both wallpaper IDs unchanged; the existing Wallpapers app was
left installed and unmodified. The temporary QA build was removed.

The final pass with that same build used only bundled images on the
disposable emulator. Cancel, Both, Lock-only and Home-only all passed.
Debug uses its application ID for the provider authority so its provider
does not collide with release; the signed launcher contract remains
`app.nagisumi.wallpapers.provider`.
