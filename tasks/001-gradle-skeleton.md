# Task 001: Gradle project skeleton

**Phase:** Phase 0: Foundation  
**Depends on:** none  
**Size:** small (one session, one commit)

## Goal

Create an empty, building Gradle project with the wrapper and version catalog, no modules yet.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/settings.gradle.kts`
- `../Scrollback/build.gradle.kts`
- `../Scrollback/gradle.properties`
- `../Scrollback/gradle/libs.versions.toml`
- `../Scrollback/gradle/wrapper/gradle-wrapper.properties`

## Steps

1. If `../Scrollback` does not exist, run `git clone https://github.com/PouryaFA81/Scrollback ../Scrollback` (read-only reference).
2. Copy `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` and `gradle/wrapper/gradle-wrapper.properties` from ../Scrollback unchanged. Make `gradlew` executable.
3. Create `settings.gradle.kts` like Scrollback's (pluginManagement + dependencyResolutionManagement with google() and mavenCentral(), `RepositoriesMode.FAIL_ON_PROJECT_REPOS`), `rootProject.name = "Nagisumi"`, and no `include(...)` yet (leave a comment `// modules are added by later tasks`).
4. Create `gradle/libs.versions.toml` by copying Scrollback's file. Add plugin aliases `android-library = { id = "com.android.library", version.ref = "agp" }` and `kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }`.
5. Create root `build.gradle.kts` declaring all plugins from the catalog with `apply false` (android-application, android-library, kotlin-compose, kotlin-jvm, ksp).
6. Copy `gradle.properties` from Scrollback (keep JVM args, AndroidX flags).
7. Add the SPDX header (see AGENTS.md section 4) to every `.kts` file you create.
8. Tick this task in `tasks/PROGRESS.md`, commit as `task 001: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] `./gradlew help` succeeds.
- [ ] No module directories exist yet.
- [ ] Wrapper files are byte-identical to Scrollback's.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain help
```

## Do not touch

- Any file in ../Scrollback
- docs/
- tasks/ (except PROGRESS.md tick)
- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
