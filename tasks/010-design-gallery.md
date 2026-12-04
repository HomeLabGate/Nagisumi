# Task 010: Design gallery screen (debug only)

**Phase:** Phase 0: Foundation  
**Depends on:** [009](009-design-additions.md)  
**Size:** small (one session, one commit)

## Goal

A debug-only screen in the launcher that shows every `:core:design` component on true black, to eyeball the style on the phone.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `core/design/src/main/java/app/nagisumi/core/design/components/`

## Steps

1. Add `launcher/src/debug/java/app/nagisumi/home/debug/DesignGalleryActivity.kt` and declare it in `launcher/src/debug/AndroidManifest.xml` with its own MAIN/LAUNCHER entry labelled "Nagisumi Gallery".
2. Show a scrolling `GlassScreen` with sections: colours (swatches), type scale, GlassIconButton, GlassPill, SegmentedToggle, SettingsRow in SectionCard, NgSwitch, EmptyState, FloatingGlassNav (3 items), a GlassSheet opened by a button, haptic buttons (tick/confirm/reject).
3. Use a sample image background (a vector gradient drawable) under one glass card to show the blur.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 010: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Debug APK has two launcher entries; release does not include the gallery.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleDebug :launcher:assembleRelease
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Put these in your final report; only the owner can do them:

- Open 'Nagisumi Gallery' on the A54: glass blur visible, springs feel right, haptics fire.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
