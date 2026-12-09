# Changelog

All notable changes to Nagisumi are listed here, newest first. Versions
match the `versionName` shipped in every APK (launcher, suite apps and
packs share one version). Release notes for each version also live in
[`docs/releases/`](docs/releases/).

## v0.1.0 (unreleased)

First public release. Everything below is new.

### Launcher

- True-black glass home screen: pages, a glass dock, glance cards,
  widgets, folders, gestures and a work profile.
- Swipe-up app drawer with search, a letter scrubber, hidden apps and
  mic dictation in search.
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
