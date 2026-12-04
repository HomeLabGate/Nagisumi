# Task 006: `:launcher` app shell

**Phase:** Phase 0: Foundation  
**Depends on:** [005](005-chrome-components.md)  
**Size:** small (one session, one commit)

## Goal

Create the launcher application module that opens a true-black screen using `NagisumiTheme`.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/build.gradle.kts`
- `../Scrollback/app/src/main/AndroidManifest.xml`
- `../Scrollback/app/src/main/res/values/themes.xml`
- `docs/ARCHITECTURE.md (section 3)`

## Steps

1. Create `launcher/build.gradle.kts` (android-application + kotlin-compose): namespace `app.nagisumi.home`, applicationId `app.nagisumi.home`, minSdk 33, target/compile 37, versionCode 1, versionName "0.0.1", debug `applicationIdSuffix = ".debug"` and `versionNameSuffix = "-debug"`, Java 17, compose on, ABI splits like Scrollback (arm64-v8a, armeabi-v7a, universal). Depend on `:core:design`, `:core:common`, activity-compose, lifecycle-runtime-compose, lifecycle-viewmodel-compose.
2. `include(":launcher")`.
3. Manifest: application label `@string/app_name` ("Nagisumi"), theme `Theme.Nagisumi` (true-black, no action bar, edge-to-edge), `MainActivity` exported with MAIN/LAUNCHER for now.
4. `MainActivity` (package `app.nagisumi.home`) calls `enableEdgeToEdge()` and shows `NagisumiTheme { HomePlaceholder() }` with a centred `LargeTitle("Nagisumi")`.
5. Add simple vector adaptive icon placeholders (`ic_launcher_background` black, `ic_launcher_foreground` white circle, `ic_launcher_monochrome`).
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 006: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] `./gradlew :launcher:assembleDebug` produces an APK.
- [ ] App installs and shows a black screen with the title (owner check).
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleDebug
```

## Owner check (on the Galaxy A54)

Put these in your final report; only the owner can do them:

- Install `launcher/build/outputs/apk/debug/*universal*.apk` on the A54; it opens to a black screen saying Nagisumi.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
