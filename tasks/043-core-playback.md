# Task 043: `:core:playback` music service and mini player

**Phase:** Phase 2: Shared libraries from Scrollback  
**Depends on:** [042](042-core-files.md)  
**Size:** small (one session, one commit)

## Goal

Port the Media3 playback layer and the glass mini player UI.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/player/`
- `../Scrollback/app/src/main/java/app/scrollback/ui/components/PlaybackUi.kt`

## Steps

1. Create `core/playback/build.gradle.kts` (android-library, namespace `app.nagisumi.core.playback`, minSdk 33, compileSdk 37, Java 17; add compose only if UI files are ported) and `include(":core:playback")`.
2. Port these Scrollback files into package `app.nagisumi.core.playback` (keep sub-packages): `player/MusicPlayer.kt`, `player/MusicService.kt`, `player/Playback.kt`, `player/AudioArt.kt`, `ui/components/PlaybackUi.kt`.
3. Rename `Sb*` tokens to `Ng*`, replace `app.scrollback` imports, keep behaviour. Add only the dependencies these files need (from the version catalog).
4. Port the matching unit tests from `../Scrollback/app/src/test/` (search by class name with `rg -l`).
5. The `MusicService` is declared in this library's manifest (`foregroundServiceType=mediaPlayback`) so the Music app gets it by manifest merge.
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 043: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:playback:assembleDebug :core:playback:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
