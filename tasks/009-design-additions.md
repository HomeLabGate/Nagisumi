# Task 009: Type scale, haptics and press feedback

**Phase:** Phase 0: Foundation  
**Depends on:** [005](005-chrome-components.md)  
**Size:** small (one session, one commit)

## Goal

Add the missing design pieces the launcher needs: `NgType`, haptic helpers, press-scale modifier.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `docs/DESIGN.md (sections 2, 4, 5)`
- `core/design/src/main/java/app/nagisumi/core/design/theme/Tokens.kt`

## Steps

1. Add `NgType` in `theme/Type.kt`: clockLarge 72sp Light, largeTitle 34sp SemiBold, title 22sp SemiBold, body 16sp Normal, label 13sp Medium, caption 12sp Normal; system sans. Wire it into `NagisumiTheme` typography.
2. Add `components/Haptics.kt`: `rememberHaptics()` returning an object with `tick()`, `confirm()`, `reject()` using `LocalView.current.performHapticFeedback` with `HapticFeedbackConstants.CLOCK_TICK`, `CONFIRM`, `REJECT`.
3. Add `Modifier.pressScale(interactionSource)` in `components/Press.kt`: scales to 0.96 with `NgMotion.spring()` while pressed, no ripple.
4. Add `NgMotion.reduced(context)` that returns true when the system animator scale is 0 (Settings.Global.ANIMATOR_DURATION_SCALE).
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 009: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Module builds; a unit test checks the `NgType` sizes.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:design:assembleDebug :core:design:testDebugUnitTest
scripts/check-private.sh
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
