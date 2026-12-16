<p align="center">
  <img src="docs/assets/nagisumi-mark.svg" width="120" height="120" alt="The Nagisumi ensō mark">
</p>
<h1 align="center">Nagisumi · 凪墨</h1>
<p align="center"><strong>A quieter Android home, with the apps to match.</strong></p>
<p align="center">
  <a href="https://homelabgate.github.io/Nagisumi/"><strong>Website</strong></a> ·
  <a href="https://github.com/HomeLabGate/Nagisumi/releases/latest"><strong>Get Nagisumi</strong></a> ·
  <a href="docs/guide/README.md">User guide</a> ·
  <a href="docs/APP_REPOSITORIES.md">App repositories</a> ·
  <a href="tasks/PROGRESS.md">Roadmap</a> ·
  <a href="LICENSE">GPL-3.0-or-later</a>
</p>

Nagisumi starts with a true-black canvas, a small dock, and a drawer you can search by typing
or speaking. Keep that wallpaper-first layout, or switch to **Simple Home** for app pages,
folders, a separate dock and widgets. The launcher works without the companion apps.

## Get started

**Requires Android 13 or later.** In the [latest public release](https://github.com/HomeLabGate/Nagisumi/releases/latest),
choose the Home APK for your device. On most recent ARM phones, use the ARM64 build.
The release also lists SHA-256 checksums. On-device dictation requires an ARM64 device.

1. Install Home and open it. Try it before deciding whether to set it as your default launcher.
2. In **Settings → Apps**, choose only the companion apps and packs you want. You can also install
   their signed APKs separately.
3. Optional: download a dictation model in **Settings → Voice**. Enable the Nagisumi keyboard only
   if you want dictation outside the launcher, too.

No account is required for local use. Server features, update checks and voice-model downloads
need a network connection. Nagisumi does not include ads or analytics.

## The suite

| App | What it's for |
| --- | --- |
| **Feed** · **Gallery** | Browse local videos and photos |
| **Music** · **Player** | Play your music and videos; connect supported self-hosted servers if you want |
| **Files** · **Notes** | Browse files and keep plain-text or Markdown notes |
| **Office** | Open supported documents and spreadsheets; not an Office editing replacement |
| **Nearby Share** | Share files locally with compatible devices |

<strong>Modern or Traditional.</strong> The two wallpaper collections pair with a separate icon pack.
The images below are actual release artwork, not screenshots.

<p align="center">
  <img src="design/wallpaper-packs/modern/thumbnails/01-stillwater.webp" width="150" alt="Modern collection: Stillwater">
  <img src="design/wallpaper-packs/traditional/thumbnails/01-enso-and-reflection.webp" width="150" alt="Traditional collection: Ensō and Reflection">
</p>
<p align="center"><img src="design/icon-packs/ink/preview.webp" width="620" alt="Preview of the Nagisumi Ink icon pack"></p>

## What v0.1.3 covers

Standard Home remains the default. Home adds optional double-tap lock and notification
badges. Simple Home gains app pages, folders, search, a separate dock and widgets. All eight
companions and both packs are updated. Independent previews and the custom ROM are separate.

## Build or contribute

- [Build from source and sign](docs/RELEASING.md)
- [Architecture](docs/ARCHITECTURE.md) · [Design signature](docs/design/POURYA_DESIGN_SIGNATURE.md)
- [Project roadmap and task progress](tasks/PROGRESS.md)
- [What's in v0.1.3](docs/releases/v0.1.3.md) · [Privacy](docs/guide/privacy.md)

```sh
scripts/build-apk.sh --no-release
scripts/check-private.sh
```

The native voice build uses Rust and the pinned Android NDK/CMake; see the
[voice guide](docs/VOICE.md). For a development build without the native library, pass
`-Pnagisumi.skipNative=true` to Gradle.

## Family and credits

[Scrollback](https://github.com/HomeLabGate/Scrollback) is the source of several suite apps and
their design. [Nagikura](https://github.com/HomeLabGate/Nagikura) is a separate local-first ledger.
[Kakehashi](https://github.com/HomeLabGate/kakehashi) is a standalone Android AI workspace app.
Voice builds on [Dewtype](https://github.com/PouryaFA81/Dewtype) and
[tinyasr](https://github.com/dkaraush/tinyasr). See [third-party notices](THIRD_PARTY_NOTICES.md)
and [NOTICE](NOTICE), including the reserved branding and app identifiers.
All Nagisumi apps use [GPL-3.0-or-later for their own code](docs/APP_LICENSES.md). Wallpaper art was
supplied by the owner from Gemini-generated exports.
