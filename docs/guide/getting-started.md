# Getting started

Nagisumi needs **Android 13 or newer**. It is a launcher plus optional suite apps, so setup
has two parts: install the launcher, then pick your apps.

## Install the launcher

1. Download the launcher APK (`nagisumi-home-<version>-…-release.apk`) from the releases page.
   Most phones want the **arm64-v8a** build; pick **universal** if you are not sure.
2. Open the APK on your phone and allow **Install unknown apps** for your browser or file
   manager when Android asks.
3. Open Nagisumi. The first-run steps ask you to set it as your **home app** — Android shows
   its own picker; choose Nagisumi. You can change this any time in Android
   **Settings → Apps → Default apps → Home app**.

Your old launcher and its layout stay untouched; switching back is always possible.

## Choose your apps

The onboarding **Choose your apps** step lists the suite apps and packs with their sizes:
Feed, Gallery, Music, Player, Files, Notes, Office, Nearby Share, the icon pack and the
wallpaper pack. Tick the ones you want — nothing is pre-forced — and Nagisumi downloads,
verifies (SHA-256 and signing certificate) and installs them. Android asks you to confirm
each install.

Skipped something? **Settings → Apps** shows the same catalog later, including updates:
**Check for updates** there is tap-only; nothing polls in the background.

Without a suite app, the launcher falls back to your system apps: the dock, search results
and "open with" choices simply use whatever Android would use.

## Optional: voice typing

The onboarding offers a voice step. It links to Android's keyboard settings, where you enable
**Nagisumi Voice**, and to **Settings → Voice**, where you download a speech model (about
30–40 MB, SHA-256 checked, stored only on your phone). See [Voice typing](voice-typing.md).

## Add your servers (optional)

If you run Nextcloud, Jellyfin, a Subsonic / OpenSubsonic server (such as Navidrome), SFTP or
SMB, add them once in **Settings → Servers**. The suite apps can import them from the launcher
instead of asking you to type everything again. Nagisumi never requires an account or a cloud
service; everything works offline without servers.

Next: [Launcher basics](launcher-basics.md).
