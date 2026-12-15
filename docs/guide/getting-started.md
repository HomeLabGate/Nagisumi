# Getting started

Nagisumi needs **Android 13 or newer**. It is a launcher plus optional suite apps, so setup
has two parts: install the launcher, then pick your apps.

## Install the launcher

1. Download the launcher APK (`nagisumi-home-<version>-…-release.apk`) from the releases page.
   Most phones want the **arm64-v8a** build; pick **universal** if you are not sure.
2. Open the APK on your phone and allow **Install unknown apps** for your browser or file
   manager when Android asks.
3. Open Nagisumi. Choose **Continue** to try it first, or select it in Android's Home
   picker. Change this later under **Settings → Apps → Default apps → Home app**.

Your old launcher and its layout stay untouched; switching back is always possible.

## Choose your apps

The onboarding **Choose your apps** step lists the suite apps and packs with their sizes:
Feed, Gallery, Music, Player, Files, Notes, Office, Nearby Share, the icon pack and the
wallpaper pack. Choose the apps you want and tap **Install selected**. Nagisumi downloads,
verifies (SHA-256 and signing certificate) and installs them. Android asks you to confirm
each install.

Skipped something? **Settings → Apps** shows the same catalog later, including updates:
**Check for updates** there is tap-only; nothing polls in the background.

Without a suite app, the launcher falls back to your system apps: the dock, search results
and "open with" choices simply use whatever Android would use.

## Optional: voice typing

Download the optional voice pack during setup or later in **Settings → Voice**. Enable
**Nagisumi Voice** in Android keyboard settings to dictate in other apps.
See [Voice typing](voice-typing.md).

## Add your servers (optional)

If you run Nextcloud, Jellyfin, a Subsonic / OpenSubsonic server (such as Navidrome), SFTP or
SMB, add them once in **Settings → Servers**. The suite apps can import them from the launcher
instead of asking you to type everything again. Nagisumi never requires an account or a cloud
service; everything works offline without servers.

Next: [Launcher basics](launcher-basics.md).
