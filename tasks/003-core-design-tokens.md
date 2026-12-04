# Task 003: `:core:design` module with Ng tokens and theme

**Phase:** Phase 0: Foundation  
**Depends on:** [001](001-gradle-skeleton.md)  
**Size:** small (one session, one commit)

## Goal

Create the design-system library with Scrollback's tokens renamed to `Ng*` and a `NagisumiTheme`.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/ui/theme/Tokens.kt`
- `../Scrollback/app/src/main/java/app/scrollback/ui/theme/Theme.kt`
- `../Scrollback/app/build.gradle.kts`
- `docs/DESIGN.md`

## Steps

1. Create `core/design/build.gradle.kts`: plugins android-library + kotlin-compose; `namespace = "app.nagisumi.core.design"`, compileSdk 37 (same block style as Scrollback's app), minSdk 33, Java 17, `buildFeatures { compose = true }`; deps: compose BOM, ui, ui-graphics, foundation, material3, ui-tooling-preview, debugImplementation ui-tooling, haze, haze-blur, core-ktx.
2. Add `include(":core:design")`.
3. Port `Tokens.kt` to `app/nagisumi/core/design/theme/Tokens.kt`: rename objects `SbColors→NgColors`, `SbRadius→NgRadius`, `SbSpace→NgSpace`, `SbGlass→NgGlass`, `SbMotion→NgMotion`. Values unchanged. Update the KDoc to say Nagisumi.
4. Port `Theme.kt` as `NagisumiTheme` (dark only, true black).
5. Add a JVM unit test `TokensTest` checking Background is 0xFF000000, Accent is 0xFFE7E9EA, Card radius 20.dp (compare `NgSpace`/values that are plain), and spring damping 0.78.
6. Tick this task in `tasks/PROGRESS.md`, commit as `task 003: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] `:core:design` builds; `TokensTest` passes.
- [ ] No `Sb` prefix remains in this module (`grep -rn 'Sb[A-Z]' core/design` is empty).
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :core:design:assembleDebug :core:design:testDebugUnitTest
```

## Do not touch

- ../Scrollback (read only)
- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
