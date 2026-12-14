<!-- Hero: wordmark, tagline and subtitle. Text only for now, so the page reads fine
     before the final app icon (task 095) and screenshots land. -->
<h1 align="center">Nagisumi</h1>

<p align="center">
  <strong>A calm, true-black home screen, with the apps to match.</strong>
</p>

<p align="center">
  <em>Nagisumi</em> (凪墨): <em>nagi</em>, a calm windless sea, and <em>sumi</em>, black ink.<br>
  An Android launcher plus a suite of standalone apps in one design system: true-black OLED,
  frosted "liquid glass" surfaces, large titles, springy motion and haptics.<br>
  It works fully offline. Your own servers are optional. Nothing is tracked.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/release-v0.1.0%20soon-000000?style=flat-square" alt="First release: v0.1.0, coming soon">
  <img src="https://img.shields.io/badge/Android-13%2B%20(minSdk%2033)-000000?style=flat-square&logo=android&logoColor=white" alt="Android 13 or newer (minSdk 33)">
  <img src="https://img.shields.io/badge/Kotlin-2.4-555555?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.4">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-555555?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose with Material 3">
  <img src="https://img.shields.io/badge/license-GPL--3.0--or--later-000000?style=flat-square" alt="License: GPL-3.0-or-later">
  <img src="https://img.shields.io/badge/offline--first-no%20tracking-000000?style=flat-square" alt="Offline-first, no tracking">
</p>

<p align="center">
  <a href="#download">Download</a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#features">Features</a> ·
  <a href="docs/guide/README.md">User guide</a> ·
  <a href="tasks/PROGRESS.md">Progress</a>
</p>

---

Most launchers are either a grid of icons with ads, or a minimal list that makes you work
harder. Nagisumi is a full home screen — pages, a glass dock, a swipe-up drawer with search,
gestures and widgets — plus the everyday apps rebuilt in the same true-black glass style:
**Feed, Gallery, Music, Player, Files, Notes, Office and Nearby Share**. Each suite app is its
own APK and works on its own; the launcher simply prefers them when they are installed, and
falls back to your system apps when they are not.

On top of that sits **Nagisumi Voice**: an on-device voice keyboard. Speak, and the words
appear live in any text field — no server, no account. After dictating, one tap rewrites the
text (Fix, Shorter, Formal, Friendly, List) with a small model that also runs on the phone.

> **Status: v0.1.0 in preparation.** The launcher, suite apps, voice typing, rewrite and the
> icon/wallpaper packs are built; the first signed release is being prepared. Work happens one
> small task at a time, see [tasks/PROGRESS.md](tasks/PROGRESS.md). The repository is private
> for now, so download links only work for people with access until it goes public.

## Screenshots

<!-- Owner: add the images at these paths (WebP, portrait). The table is ready for them. -->
<table align="center">
  <tr>
    <td align="center"><img src="docs/assets/screens/home.webp" width="200" alt="Home screen"><br><sub><b>Home</b> · pages, glass dock, glance cards</sub></td>
    <td align="center"><img src="docs/assets/screens/drawer.webp" width="200" alt="App drawer"><br><sub><b>Drawer</b> · search, letter scrubber, mic</sub></td>
    <td align="center"><img src="docs/assets/screens/voice.webp" width="200" alt="Voice typing panel"><br><sub><b>Voice</b> · live dictation and rewrite chips</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/assets/screens/feed.webp" width="200" alt="Feed app"><br><sub><b>Feed</b> · your videos, full screen</sub></td>
    <td align="center"><img src="docs/assets/screens/music.webp" width="200" alt="Music app"><br><sub><b>Music</b> · library, player, your servers</sub></td>
    <td align="center"><img src="docs/assets/screens/settings.webp" width="200" alt="Launcher settings"><br><sub><b>Settings</b> · look, apps, voice, servers</sub></td>
  </tr>
</table>

<p align="center"><sub>Screenshots land with the v0.1.0 release. More in the <a href="docs/guide/README.md">user guide</a>.</sub></p>

## Features

<table>
  <tr>
    <td width="33%" valign="top">
      <img src="docs/assets/icons/launcher.svg" width="40" height="40" alt="Launcher icon"><br>
      <b>Launcher</b><br>
      Home pages, a glass dock, a swipe-up drawer with search and a letter scrubber, gestures,
      widgets, folders, hidden apps and a work profile. Long-press for wallpapers, icon packs
      and settings.
    </td>
    <td width="33%" valign="top">
      <img src="docs/assets/icons/suite.svg" width="40" height="40" alt="Suite apps icon"><br>
      <b>Suite apps</b><br>
      <b>Feed</b> (your videos, full screen), <b>Gallery</b>, <b>Music</b>, <b>Player</b> with
      Watch, <b>Files</b>, <b>Notes</b>, <b>Office</b> and <b>Nearby Share</b> — standalone
      APKs, installed only if you pick them.
    </td>
    <td width="33%" valign="top">
      <img src="docs/assets/icons/voice.svg" width="40" height="40" alt="Voice typing icon"><br>
      <b>Voice typing</b><br>
      An on-device voice keyboard (English first). Tap or hold the mic, speak, and the words
      appear live in any text field. Models download on demand and are SHA-256 checked; your
      own server is an optional fallback.
    </td>
  </tr>
  <tr>
    <td valign="top">
      <img src="docs/assets/icons/rewrite.svg" width="40" height="40" alt="Rewrite icon"><br>
      <b>Speak &amp; Rewrite</b><br>
      After dictating, tap <b>Fix</b>, <b>Shorter</b>, <b>Formal</b>, <b>Friendly</b> or
      <b>List</b> — or your own custom styles. Select text and speak an instruction to rewrite
      it. Undo always brings the original back.
    </td>
    <td valign="top">
      <img src="docs/assets/icons/packs.svg" width="40" height="40" alt="Icon and wallpaper packs icon"><br>
      <b>Icon &amp; wallpaper packs</b><br>
      The Nagisumi icon pack and the Modern / Traditional wallpaper collections, plus support
      for third-party icon packs and Android themed icons.
    </td>
    <td valign="top">
      <img src="docs/assets/icons/servers.svg" width="40" height="40" alt="Self-hosted servers icon"><br>
      <b>Your servers only</b><br>
      Nextcloud, Jellyfin, Subsonic / OpenSubsonic, SFTP and SMB, added once in the launcher
      and shared with the suite apps. No cloud account is ever required.
    </td>
  </tr>
  <tr>
    <td valign="top">
      <img src="docs/assets/icons/privacy.svg" width="40" height="40" alt="Privacy icon"><br>
      <b>Privacy</b><br>
      Offline first. No analytics, ads, trackers, Google Play services or crash SDKs. Voice
      models and rewrites run on the phone; dictation never records in password fields.
    </td>
    <td valign="top">
      <img src="docs/assets/icons/updates.svg" width="40" height="40" alt="Updates icon"><br>
      <b>Tap-only updates</b><br>
      <b>Settings → Apps → Check for updates</b> fetches the catalog, verifies SHA-256 and the
      signing certificate, and installs. Nothing polls in the background.
    </td>
    <td valign="top">
      <img src="docs/assets/icons/license.svg" width="40" height="40" alt="Open-source license icon"><br>
      <b>Free and open source</b><br>
      Licensed under the GPL-3.0-or-later. Third-party licenses are listed in
      [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
    </td>
  </tr>
</table>

The [user guide](docs/guide/README.md) explains everything screen by screen: getting started,
launcher basics, the suite apps, voice typing, rewrite, icon packs and wallpapers, privacy
and an FAQ.

## Download

Nagisumi needs **Android 13 or newer**. The first release, **v0.1.0**, will be published on the
[releases page](https://github.com/HomeLabGate/Nagisumi/releases) with one signed APK per app
(the launcher is `nagisumi-home-<version>-…-release.apk`), a `catalog.json` and a `SHA256SUMS`
file. Until then there is nothing to download yet — build from source below, or watch
[tasks/PROGRESS.md](tasks/PROGRESS.md).

**Install order**

1. Install the launcher APK (`nagisumi-home-…`). Open the APK on your phone and allow
   **Install unknown apps** for your browser or file manager when Android asks.
2. Open Nagisumi and follow the first-run steps: set it as your home app, then **choose your
   apps** — pick which suite apps and packs to install. Nothing is forced, and you can add or
   remove them later in **Settings → Apps**.
3. Optionally enable **Nagisumi Voice** in Android's keyboard settings (the onboarding has a
   shortcut) and download a voice model in **Settings → Voice**.

To check a download by hand, compare its SHA-256 with the line in `SHA256SUMS`
(for example `sha256sum nagisumi-home-0.1.0-arm64-v8a-release.apk`). The in-app installer does
this check, plus the signing-certificate check, for every suite app it installs.

> The repository is **private** for now, so these links only work for people with access until
> it goes public.

## Principles

- True black, glass, motion with purpose. Not an e-reader any more.
- Offline first. No analytics, ads, trackers, Google Play services or crash SDKs.
- Your servers only (Nextcloud, Jellyfin, Subsonic, SFTP, SMB, your own STT server).
- On device first for AI. Models are downloaded on demand, never bundled into the launcher APK.
- GPL-3.0-or-later, same as Scrollback. Dewtype (GPL-3.0-or-later since 2026-12-05) and tinyasr
  (GPL-3.0-or-later) code is reused with attribution; Handy's MIT notice is kept in NOTICE.

## Build from source

```bash
scripts/build-apk.sh --no-release  # Build the launcher debug APKs into dist/
scripts/build-apk.sh --install     # Also install the universal debug APK with adb
scripts/check-private.sh           # Check tracked files for private details and keys
```

The build script defaults to `launcher`, also builds release APKs when
`keystore/keystore.properties` exists, and includes the module, version, ABI and build type in
each output name. Additional local secret patterns can be kept in the gitignored
`.private-patterns` file. Release signing and publishing are documented in
[docs/RELEASING.md](docs/RELEASING.md).

The on-device voice engine (`:voice:asr`) builds `libnagisumi_asr.so` from the vendored
tinyasr Rust source in `native/tinyasr`. That needs Rust (stable, edition 2024) with the
Android targets, plus the NDK and CMake versions the module pins:

```bash
curl --proto '=https' --tlsv1.2 -sSf https://sh.rustup.rs | sh -s -- -y --profile minimal
rustup target add aarch64-linux-android x86_64-linux-android
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "ndk;27.2.12479018" "cmake;3.22.1"
```

Without Rust, build with `-Pnagisumi.skipNative=true` (for example
`./gradlew assembleDebug -Pnagisumi.skipNative=true`); everything still builds and the
on-device engine simply reports itself unavailable. Re-vendor tinyasr at a new commit with
`scripts/update-tinyasr.sh <commit>`.

## Documents

| File | What it covers |
| --- | --- |
| [docs/guide/README.md](docs/guide/README.md) | User guide: getting started, launcher, suite apps, voice, rewrite, packs, privacy, FAQ |
| [AGENTS.md](AGENTS.md) | Rules for the coding agent and humans |
| [docs/KICKOFF_PROMPT.md](docs/KICKOFF_PROMPT.md) | The prompt to start and continue the agent |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Modules, APKs, contracts, installer, Voice, ROM path |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Phases and milestones |
| [docs/DESIGN.md](docs/DESIGN.md) | The Scrollback design system carried over, launcher patterns |
| [docs/ASSETS.md](docs/ASSETS.md) | Icon and wallpaper specs, Gemini prompts, import pipeline |
| [docs/VOICE.md](docs/VOICE.md) | Nagisumi Voice and Speak & Rewrite, model evaluation plan |
| [docs/RELEASING.md](docs/RELEASING.md) | Release signing and publishing (owner only) |
| [docs/OPEN_QUESTIONS.md](docs/OPEN_QUESTIONS.md) | Decisions waiting on the owner |
| [docs/testing/launcher-mvp.md](docs/testing/launcher-mvp.md) | Phase 1 device checklist for the A54 |
| [docs/testing/suite-apps.md](docs/testing/suite-apps.md) | Phase 3 device checklist for the suite apps |
| [tasks/](tasks/) | Numbered, small, sequential tasks with acceptance criteria |

## Related repositories (read only from this project)

- [Scrollback](https://github.com/HomeLabGate/Scrollback): source of the design system and the apps.
- [Nagikura](https://github.com/HomeLabGate/Nagikura): a separate, local-first personal ledger.
- [Dewtype](https://github.com/PouryaFA81/Dewtype): source of the dictation pipeline
  (GPL-3.0-or-later). The on-device engine is [tinyasr](https://github.com/dkaraush/tinyasr)
  (GPL-3.0-or-later).
- Nagisumi v1 (private): the e-reader launcher. Some launcher logic (app list, profiles, backup)
  is worth reading; its Ink & Paper design is retired.

## License

GPL-3.0-or-later. Copyright (C) 2026 Pourya FA. The software is licensed under the GPL; the Nagisumi name, logo,
icons, and application IDs are reserved as described in [NOTICE](NOTICE).
Wallpaper art was supplied by the owner from Gemini-generated exports.
