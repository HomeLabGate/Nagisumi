# Progress

**Continuous mode.** The agent works on the **first `- [ ]` line**, finishes it, then immediately
continues with the next one without waiting for the owner (AGENTS.md section 1). It stops only at
the end of a phase (after the wiki step, AGENTS.md section 1b), when blocked, when a push fails,
or when the next task needs something from the owner.
Mark done as `- [x] NNN ... — YYYY-MM-DD — <verification level>`.
Owner-gated tasks waiting for the owner are marked `- [~]` with a reason (AGENTS.md 1a); the agent
skips them and goes on unless a later task depends on them.

## Phase 0: Foundation

- [x] 001 [Gradle project skeleton](001-gradle-skeleton.md) — 2026-12-04 — build only
- [x] 002 [`:core:common` module (pure Kotlin)](002-core-common.md) — 2026-12-04 — unit tests
- [x] 003 [`:core:design` module with Ng tokens and theme](003-core-design-tokens.md) — 2026-12-05 — unit tests
- [x] 004 [Port glass components](004-glass-components.md) — 2026-12-05 — unit tests
- [x] 005 [Port chrome components and swipe tabs](005-chrome-components.md) — 2026-12-05 — unit tests
- [x] 006 [`:launcher` app shell](006-launcher-app-shell.md) — 2026-12-05 — build only
- [x] 007 [Privacy guard and build script](007-scripts-guard-build.md) — 2026-12-05 — build + manual guard check
- [x] 008 [GitHub Actions CI](008-ci-workflow.md) — 2026-12-05 — unit tests
- [x] 009 [Type scale, haptics and press feedback](009-design-additions.md) — 2026-12-05 — unit tests
- [x] 010 [Design gallery screen (debug only)](010-design-gallery.md) — 2026-12-05 — build only

## Phase 1: Launcher MVP

- [x] 011 [`:launcher-core` models, ordering and search ranking](011-launcher-core-module.md) — 2026-12-06 — unit tests
- [x] 012 [HOME role and wallpaper window](012-home-role-window.md) — 2026-12-06 — build only
- [x] 013 [App repository with profiles and live updates](013-app-repository.md) — 2026-12-06 — build only
- [x] 014 [Home layout: clock, date and dock frame](014-home-layout.md) — 2026-12-06 — build only
- [x] 015 [Launcher settings model and DataStore](015-settings-store.md) — 2026-12-06 — unit tests
- [x] 016 [App drawer sheet](016-app-drawer.md) — 2026-12-06 — build only
- [x] 017 [Search in the drawer](017-drawer-search.md) — 2026-12-06 — build only
- [x] 018 [Letter scrubber with haptics](018-letter-scrubber.md) — 2026-12-06 — unit tests
- [x] 019 [Long-press app menu](019-app-long-press-menu.md) — 2026-12-06 — unit tests
- [x] 020 [Dock with default apps](020-dock.md) — 2026-12-06 — unit tests
- [x] 021 [Hidden apps screen and rename dialog](021-hidden-rename.md) — 2026-12-06 — build only
- [x] 022 [Home gestures](022-home-gestures.md) — 2026-12-06 — build only
- [x] 023 [Set-as-default onboarding card](023-default-home-onboarding.md) — 2026-12-06 — build only
- [x] 024 [Launcher settings screen](024-launcher-settings.md) — 2026-12-06 — unit tests
- [x] 025 [Blur behind the drawer](025-wallpaper-blur.md) — 2026-12-06 — build only
- [x] 026 [Home pages with page dots](026-home-pager.md) — 2026-12-06 — build only
- [x] 027 [App widgets on the widgets page](027-widgets-host.md) — 2026-12-06 — unit tests
- [x] 028 [Glance cards on home](028-home-glance.md) — 2026-12-06 — build only
- [x] 029 [Backup and restore launcher settings](029-settings-backup.md) — 2026-12-06 — unit tests
- [x] 030 [About and open-source licences](030-about-licenses.md) — 2026-12-06 — build only
- [~] 031 [Launcher MVP device checklist](031-mvp-device-checklist.md) (checklist written 2026-12-06; waiting for owner: phone checks in progress, results in `docs/testing/launcher-mvp.md`)

## Phase 2: Shared libraries from Scrollback

Phase 1 fixes first (found by the owner's A54 phone checks; tasks 031a-031e, not a phase of their own):

- [x] 031a [FIX crash: drawer settle throws IllegalArgumentException](031a-fix-drawer-crash.md) — 2026-12-06 — unit tests
- [x] 031b [FIX the drawer showing only 32 of about 201 apps](031b-fix-app-visibility.md) — 2026-12-06 — build only
- [x] 031c [FIX next-alarm card tap: Permission Denial](031c-fix-alarm-card-tap.md) — 2026-12-06 — unit tests
- [x] 031d [FIX search results: long-press opens the app menu](031d-fix-search-result-long-press.md) — 2026-12-06 — unit tests
- [x] 031e [Drawer search must not open the keyboard by default](031e-drawer-search-no-autofocus.md) — 2026-12-06 — unit tests

- [x] 032 [`:core:contracts` suite IDs, deep links and catalog model](032-core-contracts.md) — 2026-12-06 — unit tests
- [x] 033 [`:core:crash` local crash log](033-core-crash.md) — 2026-12-06 — unit tests
- [x] 034 [`:core:servers` part 1: accounts, credentials, HTTP](034-servers-http.md) — 2026-12-06 — unit tests
- [x] 035 [`:core:servers` part 2: WebDAV and Nextcloud](035-servers-webdav.md) — 2026-12-06 — unit tests
- [x] 036 [`:core:servers` part 3: Subsonic and Jellyfin](036-servers-media-apis.md) — 2026-12-06 — unit tests
- [x] 037 [`:core:servers` part 4: SFTP, SMB and remote storage](037-servers-remote-fs.md) — 2026-12-06 — unit tests
- [x] 038 [`:core:servers` part 5: servers screens](038-servers-ui.md) — 2026-12-06 — build only
- [x] 039 [`:core:media` part 1: Room database and prefs](039-media-db.md) — 2026-12-06 — unit tests
- [x] 040 [`:core:media` part 2: MediaSource and library repository](040-media-sources.md) — 2026-12-07 — unit tests
- [x] 041 [`:core:media` part 3: ordering, duplicates, tags, PIN](041-media-core-utils.md) — 2026-12-07 — unit tests
- [x] 042 [`:core:files` file backends](042-core-files.md) — 2026-12-07 — unit tests
- [x] 043 [`:core:playback` music service and mini player](043-core-playback.md) — 2026-12-07 — unit tests
- [x] 044 [`:core:update` releases, verification and installer](044-core-update.md) — 2026-12-07 — unit tests

## Phase 3: Standalone suite apps

- [x] 045 [Notes app scaffold](045-app-notes-scaffold.md) — 2026-12-07 — build only
- [x] 046 [Notes app: port the Markdown notes editor](046-app-notes-feature.md) — 2026-12-07 — unit tests
- [x] 047 [Office app: scaffold and parsers](047-app-office.md) — 2026-12-08 — unit tests
- [x] 048 [Office app: viewer screens](048-app-office-screens.md) — 2026-12-08 — unit tests
- [x] 049 [Gallery app: scaffold and pictures grid](049-app-gallery.md) — 2026-12-08 — build only
- [x] 050 [Feed app: scaffold and feed](050-app-feed.md) — 2026-12-08 — build only
- [x] 051 [Feed app: Library (likes, playlists, history, search)](051-app-feed-library.md) — 2026-12-08 — unit tests
- [x] 052 [Feed app: PIN lock, hidden items, duplicates](052-app-feed-privacy.md) — 2026-12-08 — unit tests
- [x] 053 [Music app: scaffold and library screens](053-app-music.md) — 2026-12-08 — build only
- [x] 054 [Music app: Subsonic and Jellyfin servers](054-app-music-servers.md) — 2026-12-08 — unit tests
- [x] 055 [Player app: scaffold and libVLC player](055-app-player.md) — 2026-12-08 — unit tests
- [x] 056 [Player app: Watch (Jellyfin movies and shows)](056-app-player-watch.md) — 2026-12-08 — unit tests
- [x] 057 [Files app: scaffold and file manager](057-app-files.md) — 2026-12-08 — unit tests
- [x] 058 [Files app: archives, network storage, Convert](058-app-files-tools.md) — 2026-12-08 — unit tests
- [x] 059 [Nearby app: LocalSend-compatible sharing](059-app-nearby.md) — 2026-12-08 — unit tests
- [x] 060 [Deep links and intent audit for all apps](060-suite-deeplinks-audit.md) — 2026-12-08 — unit tests
- [x] 061 [Suite apps device checklist](061-suite-device-checklist.md) — 2026-12-08 — unit tests

## Phase 4: Launcher integration and optional packages

- [x] 062 [Default app resolver prefers suite apps](062-default-app-resolver.md) — 2026-12-08 — unit tests
- [x] 063 [Suite apps in dock defaults and drawer](063-drawer-suite-section.md) — 2026-12-09 — unit tests
- [x] 064 [Suite build and catalog generation](064-suite-release-script.md) — 2026-12-09 — unit tests
- [x] 065 [Settings → Apps: suite catalog screen](065-installer-ui.md) — 2026-12-09 — unit tests
- [x] 066 [Download, verify and install suite apps](066-installer-flow.md) — 2026-12-09 — unit tests
- [x] 067 [First-run onboarding: choose your apps](067-onboarding-choose-apps.md) — 2026-12-09 — unit tests
- [x] 068 [Update check for installed suite apps](068-suite-updates.md) — 2026-12-09 — unit tests
- [x] 069 [Shared accounts provider (launcher side)](069-shared-accounts-provider.md) — 2026-12-09 — unit tests
- [x] 070 [Shared accounts in suite apps](070-shared-accounts-client.md) — 2026-12-09 — unit tests

## Phase 5: Nagisumi Voice (on-device dictation)

Built on Dewtype's tinyasr engine (see `docs/VOICE.md`); Dewtype is GPL-3.0-or-later since 2026-12-05.

- [x] 071 [`:voice:core` text pipeline from Dewtype](071-voice-core.md) — 2026-12-09 — unit tests
- [x] 072 [`:voice:audio` recorder, VAD and PCM helpers from Dewtype](072-voice-audio.md) — 2026-12-09 — unit tests
- [x] 073 [`:voice:asr` engine interface and server engine](073-voice-asr-api.md) — 2026-12-09 — unit tests
- [x] 074 [`:voice:models` tinyasr pack store and verified downloader](074-voice-models.md) — 2026-12-09 — unit tests
- [x] 075 [Vendor tinyasr and build the native library](075-voice-native-build.md) — 2026-12-09 — build only (native)
- [x] 075a [tinyasr JNI bindings for whole recordings](075a-voice-native-jni.md) — 2026-12-09 — unit tests
- [x] 076 [Live tinyasr sessions and `TinyAsrSpeechEngine`](076-voice-tinyasr-engine.md) — 2026-12-09 — unit tests
- [x] 077 [ASR benchmark screen (debug only)](077-voice-benchmark.md) — 2026-12-09 — unit tests
- [x] 078 [Voice IME service skeleton](078-voice-ime-skeleton.md) — 2026-12-09 — build only
- [x] 079 [Live dictation into the text field](079-voice-ime-dictation.md) — 2026-12-09 — unit tests
- [x] 079a [Dictation polish: hold-to-talk, auto-stop, sensitive fields, feedback](079a-voice-ime-polish.md) — 2026-12-09 — unit tests
- [x] 080 [Voice settings and onboarding](080-voice-settings.md) — 2026-12-09 — unit tests
- [x] 081 [Mic in launcher search](081-voice-launcher-search.md) — 2026-12-09 — unit tests
- [x] 082 [Optional server engine (Dewtype profile)](082-voice-server-fallback.md) — 2026-12-09 — unit tests
- [~] 083 [Record ASR results and choose the default pack](083-voice-bench-results.md) (waiting for owner: ASR benchmark CSV in docs/benchmarks/)

## Phase 6: Speak & Rewrite (Telegram-inspired)

- [x] 084 [`:voice:rewrite` interface and rule-based engine](084-rewrite-api.md) — 2026-12-09 — unit tests
- [x] 085 [On-device LLM engine (ONNX Runtime GenAI)](085-rewrite-llm-engine.md) — 2026-12-09 — unit tests
- [x] 086 [Rewrite benchmark screen (debug only)](086-rewrite-benchmark.md) — 2026-12-09 — build only
- [x] 087 [Rewrite chips in the voice panel](087-ime-rewrite-chips.md) — 2026-12-09 — unit tests
- [x] 088 [Rewrite selected text by voice (command mode)](088-ime-command-mode.md) — 2026-12-09 — build only
- [x] 089 [Custom rewrite styles](089-custom-styles.md) — 2026-12-09 — build only
- [~] 090 [Record rewrite results and decide the runtime](090-rewrite-results.md) (waiting for owner: rewrite benchmark CSV in docs/benchmarks/)

## Phase 7: Icons, wallpapers and theming

- [x] 091 [Icon pack support: discovery and appfilter parser](091-icon-pack-parser.md) 2026-12-09 unit tests
- [x] 092 [Apply icon packs and themed icons](092-icon-pack-apply.md) 2026-12-09 build only
- [x] 093 [Asset import script](093-import-assets-script.md) 2026-12-09 unit tests
- [x] 094 [Nagisumi icon pack app](094-pack-icons-module.md) 2026-12-09 build only
- [ ] 095 [Final app icons for launcher and suite](095-suite-app-icons.md) (Ink assets imported; full-suite build and device icon checks remain)
- [x] 096 [Wallpaper picker in the launcher](096-wallpaper-picker.md) 2026-12-09 build only
- [x] 097 [Nagisumi wallpaper pack app](097-pack-wallpapers-module.md) 2026-12-09 build only

## Phase 8: Release and polish

- [x] 098 [Release signing for all modules](098-release-signing.md) 2026-12-09 build only
- [x] 099 [Accessibility and reduced motion pass](099-accessibility-pass.md) 2026-12-09 build only
- [x] 100 [Performance pass](100-performance-pass.md) 2026-12-09 build only
- [x] 101 [README screenshots and user guide](101-docs-guide.md) 2026-12-09 build only
- [x] 102 [v0.1.0 release checklist](102-release-checklist.md) 2026-12-09 build only

## Phase 9: Path to a custom ROM (research and scaffolding)

- [x] 103 [ROM research document](103-rom-research.md) 2026-12-09 build only
- [x] 104 [`rom/vendor/nagisumi` product skeleton](104-rom-vendor-skeleton.md) 2026-12-09 build only
- [ ] 105 [System-only features plan](105-rom-system-features.md)

## Phase 10: Everyday suite quality and new optional apps

Owner-directed app queue; independent of the unfinished ROM tasks in Phase 9.
Priority: **106 Office → 108 Files**, then the core suite flows, then the new apps.
A54 verification uses synthetic fixtures and does not change the default launcher.

- [ ] 106 [Make Office reliably find and open documents](106-office-reliable-open.md)
- [ ] 107 [Add basic Office editing without breaking originals](107-office-basic-editing.md)
- [ ] 108 [Make Files conversions stay in the app](108-files-vert.md)
- [ ] 109 [Give Notes Obsidian-style Markdown vault basics](109-notes-vault-basics.md)
- [ ] 110 [Give Music the everyday Samsung Music workflow](110-music-library-flow.md)
- [ ] 111 [Give Gallery the everyday Samsung Gallery workflow](111-gallery-library-flow.md)
- [ ] 112 [Prototype a small GeckoView search browser](112-geckoview-browser-spike.md)
- [ ] 113 [Build a standalone downloads manager](113-downloads-manager.md)
- [ ] 114 [Connect Browser and Downloads with explicit handoff](114-browser-download-handoff.md)
- [ ] 115 [Apply the design signature through the real suite flows](115-suite-design-qa.md)
- [ ] 116 [Fill remaining Ink pack assets without redrawing approved marks](116-ink-additional-assets.md)
- [ ] 117 [Give standalone Nagisumi apps consistent display names](117-brand-display-labels.md) (proposal ready; no labels changed)
- [ ] 118 [Optional Shizuku browser for shared Android/data](118-files-shizuku-shared-data.md) (read-only first; A54 access not verified)
- [ ] 119 [Make daily launcher motion smooth and consistent](119-daily-launcher-motion.md)
- [ ] 120 [Evaluate the spare Galaxy A01 as a ROM test target](120-a01-rom-readiness.md) (research only; exact model and compatibility required)

## Phase 11: Daily launcher controls and preview

- [ ] 121 [Verify the app-first layout, widget panel and dictation search](121-simple-home-daily.md)
- [ ] 122 [Add Home Up-inspired layout and folder controls](122-home-customization.md)
- [ ] 123 [Verify the signed suite and prepare public distribution](123-signed-suite-preview.md)

## Owner-requested post-release review

This review was requested separately from the phase queue. **H1 (return Home),
H2 (widget scrolling), H3 (stale app targets), H4 (drawer with keyboard),
H5 (dock move previews), and H6 (setup and Settings) passed their checks.**
See the
[handoff](../docs/handoffs/family-review-2026-12-14.md#home-and-voice--nagisumi)
for acceptance details and the companion work orders.

H7 release-like A54 checks passed on the current H7 code. The signed ARM64 preview was
built and verified, not installed or published. The experimental accessibility patch
was not selected. Broader tasks 119 and 121 remain open.

- [x] 124 [Home interactions and family review](../docs/handoffs/family-review-2026-12-14.md) — 2026-12-14 — unit tests
- [x] 125 [Profile H7 drawer gestures on A54](../docs/testing/h7-drawer-a54.md) (measurement complete, motion fix open) — 2026-12-14 — unit tests
- [x] 126 [Add guidance for small, complete changes](../AGENTS.md#4a-make-the-smallest-complete-change) — 2026-12-14 — not tested
- [x] 127 [Add H7 A54 regression check and compare keyboard dismissal](../docs/testing/h7-drawer-a54.md) (motion fix open) — 2026-12-14 — unit tests
- [x] 128 [Handle first-swipe release and avoid drawer grid reconstruction](../docs/testing/h7-drawer-a54.md#first-swipe-and-grid-reconstruction-fix--14-december) — 2026-12-14 — unit tests

- [x] 129 [Validate H7 in an optimized A54 QA build](../docs/testing/h7-drawer-a54.md#release-like-comparison--14-december) — 2026-12-14 — build only (A54 QA evidence in note; signed update not installed)
- [x] 130 [H1: Return to the desktop on a fresh system Home request](../docs/testing/h1-home-intent.md) — 2026-12-15 — unit tests (A54 QA details in note)
- [x] 131 [H2: Keep widget-page scrolling separate from drawer and shade gestures](../docs/testing/h2-widget-scroll.md) — 2026-12-15 — unit tests (A54 QA details in note)
- [x] 132 [H3: Remove stale app icons and dock targets](../docs/testing/h3-package-refresh.md) — 2026-12-15 — unit tests (A54 QA details in note)
- [x] 133 [H4: Keep the app grid usable with the keyboard open](../docs/testing/h4-drawer-ime.md) — 2026-12-15 — unit tests (A54 QA details in note)
- [x] 134 [H5: Explain moves between dock slots](../docs/testing/h5-dock-assignment.md) — 2026-12-15 — unit tests (A54 QA details in note)
- [x] 135 [H6: Simplify setup and Settings](../docs/testing/h6-setup-and-install-queue.md) — 2026-12-15 — unit tests (A54 setup and queue QA details and limits in note)
- [x] 136 [Check H1–C17 builds and plan family features](../docs/testing/family-final.md)
  (C15 patch local, C17 lint findings open) — 2026-12-15 — unit tests
- [x] 137 [Integrate H1–H7 and C1–C10 for v0.1.2](../docs/releases/v0.1.2.md)
  (29 release APKs, 524 tests passed, 3 fixture skips) — 2026-12-15 — unit tests

The [next family requests](../docs/handoffs/family-features.md) are selectable by ID.
Start with H8 for iOS-inspired Simple Home. Standard Home remains the Android default.
These follow-ups are separate from the numbered phase queue.
