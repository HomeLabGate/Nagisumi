# Suite apps

Each suite app is a standalone APK in the same true-black glass design. Install the ones you
want from onboarding or **Settings → Apps**; the launcher then prefers them as the default for
their job (dock slots, search results, "open with"), and falls back to system apps for the
rest. Removing one never breaks the launcher.

| App | What it does |
| --- | --- |
| **Feed** | Your saved videos and pictures in a full-screen vertical feed: Random (shuffled) and Saved views, likes, playlists, notes, tags, search, duplicate finder and PIN-protected hidden items. Folders you pick, plus Nextcloud streaming. |
| **Gallery** | A grid of the pictures in your folders, with a swipeable full-screen viewer. |
| **Music** | Songs, artists, albums, folders and playlists, with background playback and lock-screen controls. Streams from your Subsonic / OpenSubsonic or Jellyfin server. |
| **Player** | A full movie player (libVLC) for almost any format: gestures, aspect modes, audio and subtitle tracks, speed, A-B repeat, picture-in-picture. **Watch** adds movies and shows from your Jellyfin server, with progress synced back. |
| **Files** | A file manager: storage summary, categories, recent files, copy/move/rename/delete/share/search, trash, archives (extract and compress), Office viewing, Convert, and network storage (SFTP, SMB, Nextcloud). |
| **Notes** | A Markdown notes editor. |
| **Office** | PDF, Word, Excel and PowerPoint viewer, with a CSV editor. |
| **Nearby Share** | Send and receive files over Wi-Fi with LocalSend-compatible apps. Encrypted, with Accept/Decline and an optional PIN; no internet or account needed. |

## Shared servers

Add a server once in the launcher (**Settings → Servers**) and the suite apps offer to import
it — Music and Player (Watch), Files network storage and Feed all understand the shared
accounts. Credentials stay Keystore-encrypted and are only sent to the addresses you
configured.

## Updates

**Settings → Apps → Check for updates** fetches the release catalog, verifies each APK's
SHA-256 and signing certificate, and installs with Android's confirmation. It only runs when
you tap; there are no background checks.

Next: [Voice typing](voice-typing.md).
