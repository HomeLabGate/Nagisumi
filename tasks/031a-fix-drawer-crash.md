# Task 031a: FIX crash: drawer settle throws IllegalArgumentException

**Phase:** Phase 1 fixes (from the owner's A54 phone checks, 2026-12-06)  
**Depends on:** [030](030-about-licenses.md)  
**Size:** small (one session, one commit)  

## Goal

Swiping down in the open drawer, or swiping left on the home pager, crashes the launcher with `AnchoredDraggableState was configured through a constructor without providing positional and velocity threshold`. Fix it.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher/src/main/kotlin/app/nagisumi/home/ui/drawer/DrawerSheet.kt`: `DrawerState` (around line 85) and `DrawerNestedScroll.onPostFling` (around line 161)
- `core/design` `NgMotion` (spring specs)

## Steps

1. In `DrawerState`, replace `AnchoredDraggableState(initialValue = initial)` with the constructor that takes all four settle parameters (it was verified to work in a diagnostic copy):
   ```kotlin
   internal val draggable = AnchoredDraggableState(
       initialValue = initial,
       positionalThreshold = { distance -> distance * 0.5f },
       velocityThreshold = { 400f },
       snapAnimationSpec = NgMotion.spring(),
       decayAnimationSpec = exponentialDecay(),
   )
   ```
   (import `androidx.compose.animation.core.exponentialDecay`; no fully-qualified names inline). Keep the thresholds as named private constants with a comment on why.
2. Check every other `AnchoredDraggableState(` and `anchoredDraggable` use in `launcher/` (home pager, widgets page, menus) for the same missing parameters and fix them the same way. `rg -n 'AnchoredDraggableState\(' launcher`.
3. Add a unit test if the state can be constructed on the JVM (for example a Robolectric or plain test that creates `DrawerState`, updates anchors, calls `settle(velocity)` and asserts no exception and that the value ends at an anchor). If it genuinely needs a Compose test rule, add a Compose UI test under `launcher/src/test` using the existing test setup; if neither is feasible, say why in the commit message.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 031a: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] `DrawerState.draggable` is built with positional and velocity thresholds and both animation specs.
- [ ] No other `AnchoredDraggableState` in the launcher uses the incomplete constructor.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:testDebugUnitTest :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Open the drawer, swipe down from the list top to close it: no crash, it settles closed.
- On the home pager swipe left to the widgets page and back: no crash.
- Fling the drawer open and shut a few times at different speeds.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
- Do not change the phone's default HOME app and do not use adb: the owner runs the phone rechecks
