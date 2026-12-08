# Nagisumi v2

> **Nagisumi** (凪墨): *nagi*, a calm windless sea, and *sumi*, black ink.
> Version 2 is a hard turn: from a stiff e-reader launcher to a full, fluid, true-black
> launcher and app suite in the **Scrollback** style.

**Status: planning.** No app code yet. Work happens one small task at a time, see
[tasks/PROGRESS.md](tasks/PROGRESS.md).

## What it is

Nagisumi v2 is an Android **home-screen launcher plus a suite of standalone apps** that share one
design system, the one Scrollback already uses: true-black OLED, frosted "liquid glass" surfaces,
One UI large titles, springy Telegram-style motion and haptics, calm X/Grok-style monochrome type.

1. **Launcher** (`app.nagisumi.home`): home pages, a glass dock, a swipe-up app drawer with search,
   gestures, widgets, wallpapers and icon packs.
2. **Suite apps**, split out of Scrollback into their own APKs, each usable on its own and used by
   the launcher as the default for its job: **Feed, Gallery, Music, Player (with Watch), Files,
   Notes, Office, Nearby Share**.
3. **Optional packages.** On first run (and later from Settings) the launcher offers the suite apps.
   You pick which to install; nothing is forced.
4. **Nagisumi Voice** (Dewtype, built in): an on-device, English-first voice keyboard. Speak and the
   words appear live in any text field. No server needed; your own Dewtype server is an optional
   fallback.
5. **Speak & Rewrite** (inspired by Telegram 13.3 voice dictation + AI editor): after dictating,
   one tap rewrites the text (Fix, Shorter, Formal, Friendly, List) with a small on-device model.
6. **Own look**: Nagisumi icon pack and wallpaper packs, generated with Gemini and post-processed by
   a script in this repo.
7. **Long term: a Nagisumi custom ROM** with the launcher and suite preinstalled as system apps.

## Principles

- True black, glass, motion with purpose. Not an e-reader any more.
- Offline first. No analytics, ads, trackers, Google Play services or crash SDKs.
- Your servers only (Nextcloud, Jellyfin, Subsonic, SFTP, SMB, your own STT server).
- On device first for AI. Models are downloaded on demand, never bundled into the launcher APK.
- GPL-3.0-or-later, same as Scrollback. Dewtype (GPL-3.0-or-later since 2026-12-05) and tinyasr (GPL-3.0-or-later) code is reused with attribution; Handy's MIT notice is kept in NOTICE.

## Build

```bash
scripts/build-apk.sh --no-release  # Build the launcher debug APKs into dist/
scripts/build-apk.sh --install     # Also install the universal debug APK with adb
scripts/check-private.sh           # Check tracked files for private details and keys
```

The build script defaults to `launcher`, also builds release APKs when
`keystore/keystore.properties` exists, and includes the module, version, ABI and build type in
each output name. Additional local secret patterns can be kept in the gitignored
`.private-patterns` file.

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
| [AGENTS.md](AGENTS.md) | Rules for the coding agent (Kimi in fcc-claude) and humans |
| [docs/KICKOFF_PROMPT.md](docs/KICKOFF_PROMPT.md) | The prompt to start and continue the agent |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Modules, APKs, contracts, installer, Voice, ROM path |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Phases and milestones |
| [docs/DESIGN.md](docs/DESIGN.md) | The Scrollback design system carried over, launcher patterns |
| [docs/ASSETS.md](docs/ASSETS.md) | Icon and wallpaper specs, Gemini prompts, import pipeline |
| [docs/VOICE.md](docs/VOICE.md) | Nagisumi Voice and Speak & Rewrite, model evaluation plan |
| [docs/OPEN_QUESTIONS.md](docs/OPEN_QUESTIONS.md) | Decisions waiting on the owner |
| [docs/testing/launcher-mvp.md](docs/testing/launcher-mvp.md) | Phase 1 device checklist for the A54 |
| [docs/testing/suite-apps.md](docs/testing/suite-apps.md) | Phase 3 device checklist for the suite apps |
| [tasks/](tasks/) | Numbered, small, sequential tasks with acceptance criteria |

## Related repositories (read only from this project)

- [Scrollback](https://github.com/PouryaFA81/Scrollback): source of the design system and the apps.
- [Dewtype](https://github.com/PouryaFA81/Dewtype): source of the dictation pipeline (GPL-3.0-or-later). The on-device engine is [tinyasr](https://github.com/dkaraush/tinyasr) (GPL-3.0-or-later).
- Nagisumi v1 (private): the e-reader launcher. Some launcher logic (app list, profiles, backup)
  is worth reading; its Ink & Paper design is retired.

## License

GPL-3.0-or-later. Copyright (C) 2026 Pourya FA. The Nagisumi name and logo are not covered by the
code license. See [NOTICE](NOTICE).
