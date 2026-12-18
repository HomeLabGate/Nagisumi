# Changelog

All notable changes to Nagisumi are listed here, newest first. Versions
match the `versionName` shipped in every APK (launcher, suite apps and
packs share one version). Release notes for each version also live in
[`docs/releases/`](docs/releases/).

## v0.1.4

See the [release notes](docs/releases/v0.1.4.md) for the maintenance changes.

- Simple Home opens Quick Panel with an upward swipe, without an on-screen button.
- Gallery, Music, Feed, Office and Icons improve contrast on dark backgrounds.
- Player lists and searches ordinary Jellyfin videos.
- Fude adds Markdown tag navigation and a wiki-link shortcut.
- Files selects an available VERT output format and keeps the saved result name accurate.

## v0.1.3

See the [release notes](docs/releases/v0.1.3.md) for compatibility and update instructions.

- Home adds optional double-tap lock, notification dots or counts, and a richer Simple Home.
- Companion apps improve preview, file handling, playback, browsing, and saved position.
- Player removes the shadow rings from glass buttons over bright video.

## v0.1.2

See the [release notes](docs/releases/v0.1.2.md) for APK selection and upgrade instructions.

- Home returns to the desktop, keeps widget scrolling separate from the drawer and
  makes search, dock changes and optional setup easier on small screens.
- Gallery, Files, Nearby Share, Feed and Player handle missing content, interruptions
  and failed operations more reliably.
- Notes, Office and Music keep context while navigating large collections.
- Wallpapers offers an explicit target. Icons links to Look settings.

## v0.1.0

First public build. See [release notes](docs/releases/v0.1.0.md) for tested flows and limits.

### Launcher

- True-black glass home screen: pages, a glass dock, glance cards,
  widgets, gestures and work profile entries.
- Swipe-up app drawer with search, a letter scrubber, hidden apps and
  mic dictation in search. Search ignores trailing punctuation without changing the input.
- Optional Simple Home app grid with a swipe-up widget panel.
- First-run onboarding with a choose-your-apps step; the launcher works
  fully without any suite app and falls back to system apps.
- Settings for look, apps, voice and servers. Suite apps are installed
  and updated from inside the launcher, with SHA-256 and signing
  certificate verification; update checks are tap-only, nothing polls
  in the background.
- Shared server accounts: add Nextcloud, Jellyfin, Subsonic /
  OpenSubsonic, SFTP or SMB once in the launcher and suite apps can
  import them.
- Icon styles: system, Android themed icons, third-party icon packs,
  and the Nagisumi icon pack.
- Wallpaper picker with bundled wallpapers, the Nagisumi wallpaper pack
  (Modern and Traditional collections), and a shortcut to the system
  picker.
- Accessibility pass: TalkBack labels, reduced-motion fades and large
  font scale support.

### Suite apps

Each is a standalone APK in the same design system; install only the
ones you want.

- **Feed**: your videos, full screen.
- **Gallery**: folders, pictures and an image viewer.
- **Music**: local library plus Subsonic / OpenSubsonic and Jellyfin
  servers.
- **Player**: video playback (libVLC) with Watch for Jellyfin movies
  and shows.
- **Files**: file manager with archives, network storage (SFTP, SMB,
  Nextcloud) and Convert.
- **Notes** and **Office**: notes and documents.
- **Nearby Share**: LocalSend-compatible file sharing.

### Voice

- Nagisumi Voice, an on-device voice keyboard (English first): tap or
  hold the mic and words appear live in any text field. Dictation never
  records in password fields.
- Voice models download on demand into app storage and are checked by
  SHA-256; nothing is bundled. An optional server engine can be
  configured as a fallback.
- Speak & Rewrite: after dictating, tap Fix, Shorter, Formal, Friendly
  or List, or your own custom styles. Select text and speak an
  instruction to rewrite it. Undo always restores the original.
  Rewrites run on the phone with a downloaded model, also SHA-256
  checked.

### Privacy

- Offline first. No analytics, ads, trackers, Google Play services or
  crash-reporting SDKs. Your own servers are optional; no cloud account
  is ever required.

### Known limitations

- English only for now; strings are ready for translation.
- Final app icons and README screenshots are still landing.
- The default voice and rewrite models are provisional until the
  on-device benchmarks are recorded.
