# H6 · Simplify setup and keep suite installs in sync

Home role and voice-pack setup are optional, with one Continue button on each
page. The apps page starts loading the catalog when reached, not on Welcome.
Continue works without a catalog or a selection. If apps are selected, Install
selected queues them, while Continue without apps does not.

Setup, Settings → Updates, and Settings → Apps use the same Activity-scoped
view model. Opening another destination reuses the catalog and install states
instead of starting another refresh. Settings shows new installs and failures
separately from available updates. Pending jobs retain their row even if a
catalog refresh won't list it. A missing terminal installer result is not
treated as success. This does not promise to resume downloads after Android
kills the process.

In Apps → Advanced, Done or Save dismisses the token keyboard. An unsaved
draft is kept only in memory for that screen. The licence screen reads the
packaged texts on the I/O dispatcher before showing the expandable notices.

## Recheck

    ./gradlew :launcher-core:test :launcher:testDebugUnitTest :launcher:assembleDebug

Use an isolated launcher. Exercise an offline catalog and choose Continue
without setting a role or downloading the voice pack. Queue a synthetic app
from setup, then verify the same attempt and progress in Apps and Settings.
Back out of Apps, try another install tap while the job is active, and
interrupt the installer; the job should be retryable, not marked installed.
Verify that Done hides the keyboard, and open the bundled GPL text.

References: [ViewModel scopes](https://developer.android.com/topic/libraries/architecture/viewmodel/viewmodel-apis),
[Compose side effects](https://developer.android.com/develop/ui/compose/side-effects),
and [PackageInstaller status callbacks](https://developer.android.com/reference/android/content/pm/PackageInstaller).

## Results

On an isolated Galaxy A54 build, setup finished after a simulated offline
catalog error without requesting the Home role or the voice pack. The
synthetic app queued in Setup showed the same progress in Apps and Settings.
Back, reopening Apps, and a repeat tap did not restart the catalog or
duplicate the attempt. A simulated installer cancellation appeared in
Settings; Retry started exactly one new attempt. Done dismissed the
Advanced token keyboard without saving a real credential.

The phone left the QA surface before the licence page was opened, so no
more input was sent. The packaged GPL and third-party texts were verified
against their source assets, and the exact licence loader passed a JVM
test that checks both reads occur off the calling thread. The expanded
licence page was not verified on the A54.

The clean debug build and all 114 unit tests passed. Phone QA did not use a
live GitHub transfer or install a suite APK. The original QA APK was
restored noninteractively; the daily A54 APK and Home role were unchanged.
