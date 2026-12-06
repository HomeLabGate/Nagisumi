# Architecture

One Gradle monorepo builds the launcher, every suite app, the packs and the shared libraries.
Shared code lives in `core/*` libraries; each APK is a thin app module on top of them.

## 1. Big picture

```
                    ┌──────────────────────────── Nagisumi launcher (app.nagisumi.home) ──┐
                    │ Home pages · Dock · Drawer + search · Gestures · Widgets · Settings │
                    │ Suite installer · Icon packs · Wallpapers · Nagisumi Voice (IME)    │
                    └────────┬──────────────────────────────┬─────────────────────────────┘
                             │ intents / deep links         │ PackageInstaller (opt-in)
     ┌───────────┬───────────┼───────────┬──────────┬───────┴───┬──────────┬───────────┐
   Feed      Gallery       Music      Player      Files       Notes     Office     Nearby
 (standalone APKs, each works alone; launcher prefers them as defaults when installed)
     └───────────┴───────────┴─── core/* shared libraries (design, servers, media, ...) ┘
```

## 2. Modules

| Module | Kind | What it holds | Comes from |
| --- | --- | --- | --- |
| `:core:design` | Android lib | `Ng*` tokens, theme, glass components, nav, sheets, icons | Scrollback `ui/theme`, `ui/components` |
| `:core:common` | Kotlin/Android lib | dispatchers, `Outcome`, safe logging, time/format helpers | new |
| `:core:contracts` | Android lib | application IDs, intent actions, deep links, suite catalog model, signature permission name | new |
| `:core:media` | Android lib | `MediaSource` abstraction, Room media index, feed ordering, duplicates, tags | Scrollback `data/*`, `core/*` |
| `:core:servers` | Android lib | accounts, Keystore credentials, OkHttp, redirects, probe, WebDAV/Nextcloud, Subsonic, Jellyfin, SFTP, SMB | Scrollback `accounts/`, `remote/` |
| `:core:files` | Android lib | file backends (Raw/SAF/MediaStore), sort, names, copy, trash, archives | Scrollback `files/` |
| `:core:playback` | Android lib | Media3 music service, mini player UI | Scrollback `player/`, `ui/components/PlaybackUi.kt` |
| `:core:update` | Android lib | GitHub Releases client, APK verification, PackageInstaller sessions | Scrollback `update/` (generalised) |
| `:core:crash` | Android lib | local-only crash log store and viewer | Scrollback `core/crash` |
| `:launcher` | app | `app.nagisumi.home`, HOME role, all launcher UI, hosts the Voice IME service | new (ideas from v1 `core/launcher`) |
| `:launcher-core` | Kotlin lib | pure launcher logic (ordering, search ranking, settings model, backup) with unit tests | new (ideas from v1) |
| `:apps:feed` | app | Feed (Random/Saved), Library (likes, playlists, history, search, hidden, duplicates), PIN | Scrollback `feature/feed`, `library`, `lock` |
| `:apps:gallery` | app | pictures grid + viewer | Scrollback `feature/pictures` |
| `:apps:music` | app | songs/artists/albums/folders/playlists, servers (Subsonic, Jellyfin) | Scrollback `feature/music` |
| `:apps:player` | app | libVLC movie player + Watch (Jellyfin movies and shows) | Scrollback `fullplayer/`, `feature/watch` |
| `:apps:files` | app | file manager, network storage, archives, trash, Convert (VERT) | Scrollback `feature/files`, `convert/` |
| `:apps:notes` | app | Markdown notes editor | Scrollback `feature/notes`, `notes/` |
| `:apps:office` | app | PDF/DOCX/XLSX/PPTX viewer, CSV editor | Scrollback `feature/office`, `office/` |
| `:apps:nearby` | app | Nearby Share (LocalSend v2) | Scrollback `nearby/`, `feature/nearby` |
| `:voice:core` | Kotlin lib | text pipeline: cleanup rules, dictionary/snippets, transcript guard, styles (English) | Dewtype `text/`, `data/` (GPL-3.0-or-later) |
| `:voice:audio` | Android lib | recorder, energy VAD, silence guard, session limit, WAV | Dewtype `audio/` (GPL-3.0-or-later) |
| `:voice:asr` | Android lib | `SpeechEngine` interface; on-device engine = vendored tinyasr (Rust, JNI, live sessions); optional server engine | Dewtype `engine/`, `network/` + `native/` (GPL-3.0-or-later) |
| `:voice:models` | Android lib | tinyasr pack catalog (pinned commit), verified downloader, storage, delete | Dewtype `engine/ModelPacks`, `PackStore` |
| `:voice:rewrite` | Android lib | `RewriteEngine` interface; rule-based + on-device LLM engine | new |
| `:voice:ime` | Android lib | `InputMethodService`, voice panel UI, rewrite chips | new |
| `:packs:icons` | app | `app.nagisumi.icons`, ADW/Nova-format icon pack | new (Gemini art) |
| `:packs:wallpapers` | app | `app.nagisumi.wallpapers`, wallpaper pack | new (Gemini art) |
| `rom/` | docs + makefiles | custom ROM path (vendor tree, overlays) | later |

Rules: apps depend on `core/*`, never on each other or on `:launcher`. `:launcher` depends on
`core/*` and `:voice:*`. Pure logic goes in Kotlin-only modules so unit tests run fast on the JVM.

## 3. Application IDs

| APK | applicationId | Debug suffix |
| --- | --- | --- |
| Launcher | `app.nagisumi.home` | `.debug` |
| Feed | `app.nagisumi.feed` | `.debug` |
| Gallery | `app.nagisumi.gallery` | `.debug` |
| Music | `app.nagisumi.music` | `.debug` |
| Player | `app.nagisumi.player` | `.debug` |
| Files | `app.nagisumi.files` | `.debug` |
| Notes | `app.nagisumi.notes` | `.debug` |
| Office | `app.nagisumi.office` | `.debug` |
| Nearby | `app.nagisumi.nearby` | `.debug` |
| Icon pack | `app.nagisumi.icons` | `.debug` |
| Wallpapers | `app.nagisumi.wallpapers` | `.debug` |

`app.nagisumi.home` differs from v1's `app.nagisumi`, so both can be installed side by side while
testing (see OPEN_QUESTIONS Q3). All suite APKs are signed with the **same key**, which lets them
share data through a `signature`-level permission `app.nagisumi.permission.SUITE`.

## 4. Inter-app contracts (`:core:contracts`)

- `SuiteApp` enum: id, debug id, display name, role (feed, gallery, music, player, files, notes,
  office, nearby), the intents it handles.
- Each suite app declares standard intent filters (`VIEW` for `video/*`, `audio/*`, `image/*`,
  `application/pdf`, office MIME types, `text/markdown`; `SEND` for Nearby), so Android's
  "Open with" offers it and the user can choose "Always".
- Deep links: `nagisumi://<app>/<route>` (for example `nagisumi://music/now-playing`), exported
  activities guarded by the suite permission where they expose private data.
- Shared accounts (later, Phase 4b): the launcher exposes a `ContentProvider`
  (`app.nagisumi.home.accounts`) guarded by the suite permission, so a server added once is
  visible to every suite app. Until then each app manages its own servers.

## 5. Default apps

Android has system roles only for Home, Browser, Dialer, SMS, Assistant and a few more; there is
no "default music app" role. So "the launcher uses our apps as default" means:

1. **Dock and home shortcuts** resolve each slot (Files, Music, Gallery, Player, ...) to the
   Nagisumi app when installed, else to the best system app for that intent.
2. **Launcher actions** (search results for files, "open recent media", widgets) launch Nagisumi
   apps by explicit intent.
3. **Onboarding** offers to request `ROLE_HOME` and explains how to set "Always open with" for
   media and documents. On a custom ROM (Phase 9) defaults are preset by overlays.

## 6. Suite installer (optional packages)

```
GitHub Release (Nagisumi-v2, tag vX.Y.Z)
  ├── nagisumi-home-<ver>-arm64-v8a-release.apk ... (one per app and ABI)
  ├── catalog.json        ← list of suite apps, versions, assets, sizes, SHA-256
  └── SHA256SUMS
```

- `catalog.json` schema (versioned, `schemaVersion: 1`): per app `id`, `name`, `summary`,
  `versionCode`, `versionName`, `minLauncherVersion`, `assets[{abi, file, sizeBytes, sha256}]`,
  `certSha256` (expected signing certificate).
- Flow: onboarding step "Choose your apps" (checkbox list, sizes shown, nothing pre-forced) →
  download with OkHttp to app cache → verify SHA-256 → verify package name and signing cert with
  `PackageManager.getPackageArchiveInfo` → install with a `PackageInstaller` session
  (`REQUEST_INSTALL_PACKAGES`; Android asks the user to confirm) → show result.
- Updates: Settings → Apps → "Check for updates" (tap only, no background polling, like
  Scrollback). Because the launcher is the installer of record, Android 12+ allows
  `USER_ACTION_NOT_REQUIRED` updates for apps it installed.
- Private repo: the anonymous GitHub API returns 404. Either the repo becomes public before the
  first release, or the optional read-only token flow from Scrollback is reused (OPEN_QUESTIONS Q2).

## 7. Nagisumi Voice (Dewtype inside the launcher)

Dewtype today is a floating bubble + Accessibility Service + self-hosted STT server. In v2 it
becomes an **input method (IME)** inside the launcher APK:

- `NagisumiVoiceService : InputMethodService` shows a compact glass voice panel instead of a
  keyboard: big mic, live transcript, "switch keyboard" (`switchToPreviousInputMethod`), and after
  speaking, Speak & Rewrite chips.
- Live text goes into the field with `InputConnection.setComposingText`, final text with
  `commitText`. No accessibility service, no overlay permission.
- Engines: on-device ASR via **tinyasr** (Dewtype's engine since 0.5; `docs/VOICE.md`), plus the old Dewtype
  server profile as an optional fallback engine.
- Models: downloaded on demand by `:voice:models` into `filesDir/models/`, SHA-256 checked,
  removable. The launcher APK stays small.
- Password, PIN and OTP fields (`inputType` variations) never record.

## 8. Speak & Rewrite (Telegram-inspired)

Assumption (see OPEN_QUESTIONS Q1): the "Telegram new feature" is Telegram 13.3's **voice dictation
while recording** (speech appears in the input field, processed on device) combined with its **AI
editor** (rephrase in a chosen style). In Nagisumi it is system-wide, inside the voice IME:

1. Speak → live text in the field.
2. Tap a chip: **Fix** (rules + model), **Shorter**, **Formal**, **Friendly**, **List**, or a custom
   style. The rewrite runs on device (`:voice:rewrite`), replaces the composed text, and **Undo**
   restores the original.
3. With text selected, a spoken instruction rewrites the selection (Dewtype's command mode).

`RewriteEngine` has a rule-based engine (instant, always available) and an on-device LLM engine
picked by the evaluation in Phase 6.

## 9. Theming

- Launcher reads third-party **ADW/Nova-format icon packs** (`appfilter.xml`) and the Nagisumi
  pack; falls back to adaptive icons, with an optional "monochrome (themed)" mode using each app's
  monochrome layer.
- Wallpapers: launcher picker with packs (bundled few + wallpaper pack APK), applied through
  `WallpaperManager`; the launcher window shows the system wallpaper with a dark scrim token.

## 10. Path to a custom ROM

Phase 9 is research and scaffolding only (see ROADMAP): a `rom/vendor/nagisumi` product makefile
that adds the launcher and suite as `priv-app`s, a privileged-permission allowlist, overlays that
make `app.nagisumi.home` the default HOME and preset defaults. Target first as a **GSI** on top of a
Treble-compatible base (the Galaxy A54 has no official LineageOS build), see OPEN_QUESTIONS Q9.
