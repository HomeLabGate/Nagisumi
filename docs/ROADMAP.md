# Roadmap

112 small, sequential tasks (105 planned + 075a, 079a + the Phase 1 fix tasks 031a-031e) in 10 phases. The live checklist is [tasks/PROGRESS.md](../tasks/PROGRESS.md);
this page explains the phases and their exit criteria. Owner device checks happen at the end of
Phases 1, 3, 5 and 6.

| Phase | Tasks | Milestone / exit criteria |
| --- | --- | --- |
| **0. Foundation** | 001–010 (10) | Gradle monorepo, `:core:common`, `:core:design` with Scrollback's tokens and glass components, launcher shell, privacy guard, build script, CI green, design gallery on the phone |
| **1. Launcher MVP** | 011–031 (21) | Nagisumi is the daily home screen on the A54: HOME role, wallpaper + scrim, clock/date, glass dock, swipe-up drawer with search and scrubber, long-press menu with shortcuts, hide/rename, gestures, widgets page, glance cards, settings, backup, about. Owner runs `docs/testing/launcher-mvp.md` |
| **2. Shared libraries** | 032–044 (13) | Scrollback's reusable layers ported into `core/*`: contracts, crash, servers (HTTP, WebDAV/Nextcloud, Subsonic/Jellyfin, SFTP/SMB, UI), media (DB, sources, utils), files, playback, update/installer. All ported tests pass |
| **3. Suite apps** | 045–061 (17) | Eight standalone APKs (Notes, Office, Gallery, Feed, Music, Player+Watch, Files, Nearby), each installable alone, with intent filters and `nagisumi://` deep links. Owner runs `docs/testing/suite-apps.md` |
| **4. Integration & packages** | 062–070 (9) | Launcher prefers suite apps as defaults, catalog + release scripts, Settings → Apps installer (download, verify, PackageInstaller), onboarding "Choose your apps", updates, shared server accounts |
| **5. Nagisumi Voice** | 071–083 plus 075a, 079a (15) | Dewtype pipeline ported (GPL), vendored tinyasr on-device ASR with live sessions, pack store, benchmark on the A54, voice IME with live dictation and polish, settings, search mic, optional server engine, default pack chosen from real results |
| **6. Speak & Rewrite** | 084–090 (7) | Rule + on-device LLM rewrite engines, benchmark, rewrite chips with undo, command mode on selection, custom styles, runtime/model decided from results |
| **7. Icons & wallpapers** | 091–097 (7) | Icon pack support (ADW/Nova), themed icons, asset import script, Nagisumi icon pack, final app icons, wallpaper picker and wallpaper pack (Gemini art from the owner) |
| **8. Release & polish** | 098–102 (5) | Signing for every APK, accessibility and performance passes, docs and guide, v0.1.0 release checklist (owner publishes) |
| **9. Custom ROM path** | 103–105 (3) | `docs/ROM.md` research, `rom/vendor/nagisumi` skeleton, system-only features gated in code |

## After v0.1.0 (not yet tasked)

- Persian/RTL and Persian voice (Q11, Q7).
- Full QWERTY keyboard in the IME (Q12).
- Carry selected Nagisumi v1 ideas (focus tools, calendar/agenda card, Nextcloud notes) (Q13).
- Live captions for media playing in suite apps (Telegram 13.3 live captions idea).
- Building and flashing an actual ROM image.

## How tasks are written

Each task file has: goal, files to read first, exact steps, acceptance criteria, verify commands,
owner checks for the phone, and a "do not touch" list. One task = one session = one commit
(`task NNN: summary`). Tasks are sized for a model working without parallel streams.

## Phase 10: Everyday suite quality and new optional apps

Make today's suite dependable before adding optional APKs.
The [task queue](../tasks/PROGRESS.md#phase-10-everyday-suite-quality-and-new-optional-apps) separates Office opening and basic editing,
Files/Vert, Notes vaults, Music and Gallery from the GeckoView/Downloads experiments.
Keep the ROM roadmap independent. New apps do not become device defaults automatically.

Optional Files follow-up: [read-only Shizuku access to shared Android/data](../tasks/118-files-shizuku-shared-data.md).
It is separate from normal storage, VERT conversion, and private app data.
