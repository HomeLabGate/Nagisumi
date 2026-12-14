# Changelog

All notable changes to Nagisumi are listed here, newest first. A Home-only
release can carry forward unchanged companion APKs at their original
versions. See [the release notes](docs/releases/) for tested flows.

## v0.1.1

A Home maintenance release. See [release notes](docs/releases/v0.1.1.md).
The companion apps and packs remain at v0.1.0.

- The Home button returns to the desktop, and widget scrolling no longer
  pulls open the drawer or notification shade.
- App icons refresh after updates. A missing dock app can be replaced;
  moving or replacing an existing pin shows a preview first.
- The drawer adapts when the keyboard is open, including narrow and
  right-to-left layouts, large text, and a more usable letter index.
- Optional setup is clearer. Settings and Apps share install progress,
  and licence files load off the UI thread.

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
