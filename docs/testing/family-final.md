# Family review · Final local checks · 2026-12-15

[Original acceptance cases](../handoffs/family-review-2026-12-14.md) ·
[Next feature requests](../handoffs/family-features.md)

## What the builds cover

The hub contains H1–H7. C1–C16 were checked from Git archives of the local review branches
in the table below. C10 has two parts. The Icons preview can offer a shortcut to Look only
when the Home side is present. C17 covers the unchanged Scrollback baseline and the
maintainer fixture. No companion branch was merged by this check.

All 19 debug builds produced APKs. Local outputs under `dist/family-review/` include
67 APKs grouped by build, SHA256SUMS, the C15 patch and the C17 fixture archive.
These files are excluded from Git. The two Home builds are alternatives.

The first hub run found two Compose lint errors in VoiceProfilePicker. The import callback
now reads the latest Compose resources through LocalResources and rememberUpdatedState
after file I/O. Both Home rows include this correction on top of the listed base revision.
C15 also includes a local compatibility patch. The remaining archives are unmodified.

**C15 needs the patch before integration.** The original APK assembled and 160 tests
passed, but lint reported six errors. Five came from using Android's
[Insets API](https://developer.android.com/reference/android/graphics/Insets) on API 26–28.
The patch uses the four legacy padding values directly. The sixth flagged the legacy
Back fallback. The drawer already registers and unregisters an OnBackInvokedCallback
on API 33+. The patch limits the lint suppression to that legacy override. Retest drawer
Back and keyboard padding on old and modern Android. The C15 branch is unchanged.
The tested diff is `dist/family-review/c15-android-compat.patch` against `33d5658`.

**C17 has two outstanding lint errors.** Scrollback disables abortOnError, so the Gradle
task exits successfully. The manifest uses a mixed-case MIME type at line 114, and
CrashLogScreen.kt reads Locale.getDefault() in composition at line 145. Both belong to
the independent maintainer. Neither is part of the Notes fixture.

To reproduce a companion check, find the branch starting with `review/cN-` in the
named checkout, where N is the original work order number. Verify the base hash before
building. HomeLook is the hub's separate `review/c10-icon-look` branch. Scrollback has
no review branch. Check it only in a disposable copy.

## Build table

Offline debug assembly, JVM tests and debug lint. Normal Gradle caching was enabled.
APK counts include ABI splits. Tests include shared modules where run, so do not add the
rows as unique tests. Warning counts exclude hints. Icons has no app unit tests.
The hub includes all eight apps, two packs, launcher, Voice and shared modules.

| Work | Checkout | Base | Module | APKs | Passed | Skipped | Lint errors | Warnings |
| --- | --- | --- | --- | ---: | ---: | ---: | ---: | ---: |
| H1–H7 | hub | `c52bcd9` | `:launcher` | 29 | 494 | 3 | 0 | 201 |
| C1 | Nagisumi-Wallpapers | `4e01a0a` | `:packs:wallpapers` | 1 | 6 | 0 | 0 | 6 |
| C2 | Ema | `4c5a7b1` | `:apps:gallery` | 3 | 110 | 2 | 0 | 11 |
| C3 | Todana | `968b4bd` | `:apps:files` | 3 | 129 | 2 | 0 | 14 |
| C4 | Musubi | `1fb257d` | `:apps:nearby` | 3 | 137 | 2 | 0 | 14 |
| C5 | Nagare | `a9a618e` | `:apps:feed` | 3 | 128 | 2 | 0 | 12 |
| C6 | Utsuroi | `f105931` | `:apps:player` | 3 | 153 | 2 | 0 | 31 |
| C7 | Fude | `7f77dcb` | `:apps:notes` | 3 | 129 | 2 | 0 | 14 |
| C8 | Bunsho | `ec6a662` | `:apps:office` | 3 | 135 | 2 | 0 | 15 |
| C9 | Nagisumi-Music | `75ce0ca` | `:apps:music` | 3 | 108 | 2 | 0 | 17 |
| C10 | Nagisumi-Icons | `57e01a2` | `:packs:icons` | 1 | 0 | 0 | 0 | 20 |
| C10 | HomeLook | `9fab883` | `:launcher` | 3 | 115 | 0 | 0 | 37 |
| C11 | Nagisumi-Web | `c5069aa` | `:apps:web` | 1 | 8 | 0 | 0 | 3 |
| C12 | Nagisumi-Downloads | `18f9456` | `:apps:downloads` | 1 | 7 | 0 | 0 | 3 |
| C13 | Nagisumi-Messages | `72c70e6` | `:apps:messages` | 1 | 3 | 0 | 0 | 2 |
| C14 | Nagisumi-Phone | `83ecaec` | `:apps:phone` | 1 | 4 | 0 | 0 | 3 |
| C15 | kakehashi | `33d5658` | `:app` | 1 | 160 | 0 | 0 | 50 |
| C16 | Nagikura | `71c0320` | `:app` | 1 | 57 | 0 | 0 | 31 |
| C17 | Scrollback | `6a0b91a` | `:app` | 3 | 157 | 3 | 2 | 79 |

The hub and several app snapshots skip SFTP and SMB integration without test servers.
The hub also skips the native recognizer host test without a pack and WAV. Scrollback
skips SFTP, SMB and VERT. Native speech was included in both ARM64 Home builds.

Reproduce the full hub check from the repo root with the Android SDK and native toolchain.

```bash
./gradlew --console=plain --offline --max-workers=2 assembleDebug testDebugUnitTest \
  :core:common:test :voice:core:test :launcher-core:test lintDebug --continue
```

For C2–C9 run the module's assembleDebug and lintDebug plus root testDebugUnitTest.
Other companions use all three tasks on the named module. For the C10 Home row also
run :launcher-core:test.

## What still needs integration

- The reviewed C1–C10 module source trees all differ from the copies in the hub. A hub-only
  build does not deliver those fixes. Include Todana's shared file operations, Music's
  shared search changes and both sides of C10 when reconciling. See the
  [distribution contract](../STANDALONE_REPOS.md).
- Web is debug-only. Downloads, Messages and Phone remain separate previews. Kakehashi,
  Nagikura and Scrollback have independent release paths. Check newer main changes before
  integrating older review branches.
- C17's archive passed its integrity check. All 2,000 generated note names and contents
  matched the deterministic fixture. The earlier A54 median to first row was 6,973 ms.
  A matching row returned on Back, but the exact query after settling was confirmed only
  on the emulator. This is evidence for the Scrollback maintainer, not a source fix.

## Verification limits

This pass did not install, sign for production or publish anything. No new device runs.
Earlier QA notes cover [Home](h1-home-intent.md), [widgets](h2-widget-scroll.md),
[package changes](h3-package-refresh.md), [keyboard](h4-drawer-ime.md),
[dock](h5-dock-assignment.md), [setup](h6-setup-and-install-queue.md) and
[drawer timing](h7-drawer-a54.md). Companion QA notes live under docs/testing at each
review revision. Prior synthetic checks do not cover every live provider or account.

Still open on device are spoken TalkBack, a real managed profile, widget provider setup,
the expanded licence page, real native dictation and an integrated upgrade. Keep the
existing roadmap items open. Standard Home defaults to the wallpaper, clock and drawer.
Simple Home still uses a vertical grid. The iOS-inspired changes start at H8.
