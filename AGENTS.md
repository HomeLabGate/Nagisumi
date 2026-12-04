# AGENTS.md: rules for the coding agent

This is the rulebook for any AI agent (Kimi K3.1 Pro through fcc-claude, or anyone else) and for
humans working in this repository. `CLAUDE.md` imports this file. Read all of it before every task.

## 1. The one-task loop (mandatory)

You work on **exactly one task per session turn**, in order, and then you **stop**.

1. Read `tasks/PROGRESS.md`. Find the **first unchecked** line `- [ ]`. That is your task. Never
   pick another one, never skip ahead, never do two.
2. Open that task file in `tasks/` and read it fully, then read every file under "Read first".
3. If the task's "Depends on" tasks are not checked in PROGRESS.md, stop and tell the owner.
4. Do the steps. Stay inside the task's scope. Respect its "Do not touch" list.
5. Run the "Verify" commands. They must pass. If they fail, fix the failure within the task's
   scope. After **3 failed attempts**, stop: write what failed in PROGRESS.md under "Blocked" and
   tell the owner. Do not commit broken builds.
6. Update `tasks/PROGRESS.md`: change the task's `- [ ]` to `- [x]`, add the date (YYYY-MM-DD)
   and the verification level (see section 6) at the end of the line.
7. Commit everything for the task in **one commit**, message format:
   `task NNN: <short imperative summary>` (example: `task 004: add glass components to core-design`).
   Then `git push origin main`.
8. Print a short report: task number, what changed (files), verification result, anything the
   owner must check on the phone. Then **stop and wait**. Do not start the next task until the
   owner says "next" (or pastes the kickoff prompt again).

## 1a. Owner-gated tasks

A few tasks need something only the owner can provide (benchmark CSVs recorded on the phone,
Gemini art). They say **Owner-gated** at the top. If the owner's input is missing:

1. Change the line in PROGRESS.md to `- [~] NNN ... (waiting for owner: <what>)`.
2. Commit `task NNN: waiting for owner - <what>`, push, report what the owner must do, stop.
3. Next session, continue with the first `- [ ]` task. When the owner says "retry NNN", do that
   `[~]` task first.

Phone checks listed under "Owner check" do **not** block: list them in your report and move on
when the owner says "next".

## 2. No parallelism (mandatory)

The model runs on NVIDIA NIM's free endpoint, which does not allow parallel streams.

- **One tool call at a time.** Never issue several tool calls in one message.
- **No subagents.** Never use the Task / Agent tool, never spawn background agents, never run
  `claude` or `fcc-claude` from inside a session. (`.claude/settings.json` denies these tools.)
- No background jobs that call a model. Gradle may run normally.
- Keep reads targeted: read the files the task names, use `grep`/`rg` before opening big files.

## 3. Project goal (short)

Nagisumi v2 is a true-black, glass-style Android **launcher** plus **standalone suite apps** split
out of Scrollback, a built-in on-device **voice keyboard** (from Dewtype), Speak & Rewrite, own
icon and wallpaper packs, and later a custom ROM. Details: `README.md`, `docs/ARCHITECTURE.md`.

## 4. Tech stack and conventions

- Kotlin 2.4, Jetpack Compose + Material 3 (dark only, heavily themed), Coroutines/Flow.
- Versions: copy them from Scrollback's `gradle/libs.versions.toml` (AGP 9.5.x, Kotlin 2.4.x,
  Compose BOM 2026.09.00). Add new libraries to the version catalog only.
- `minSdk 33`, `compileSdk`/`targetSdk 37`, Java 17 source/target. Gradle Kotlin DSL.
- DI: manual (an `AppContainer` per app), like Scrollback. No Hilt/Dagger.
- Storage: Room, DataStore. Network: OkHttp. Images: Coil 3. Blur: Haze.
- Every Kotlin/KTS file starts with:
  ```kotlin
  // SPDX-License-Identifier: GPL-3.0-or-later
  // Copyright (C) 2026 Pourya FA
  ```
  Files with code ported from Dewtype also keep a line: `// Portions from Dewtype (MIT), see NOTICE`.
- Package names: `app.nagisumi.<module>`; application IDs in `docs/ARCHITECTURE.md` section 3.
- Stateless composables + a ViewModel per screen. `rememberSaveable` for UI state that must survive
  rotation. No `!!` in production code. No blocking I/O on the main thread.
- User-facing strings in `strings.xml` (English only for now). No hard-coded UI text.
- Use design tokens from `:core:design` (`NgColors`, `NgSpace`, `NgRadius`, `NgMotion`, `NgType`).
  Never hard-code colours or sizes in feature code.
- Lines 100 characters or fewer. No wildcard imports. Comment the *why*.

## 5. Porting from Scrollback and Dewtype

- Clone them read-only next to this repo if missing:
  `git clone https://github.com/PouryaFA81/Scrollback ../Scrollback` and
  `git clone https://github.com/PouryaFA81/Dewtype ../Dewtype`.
- **Never** commit, push, or open PRs in Scrollback, Dewtype or Nagisumi v1. Read only.
- When you port a file: change the package to `app.nagisumi.*`, rename `Sb*` tokens to `Ng*`,
  keep behaviour the same unless the task says otherwise, and port its unit tests too.
- Port only what the task names. Do not drag in unrelated Scrollback features.

## 6. Verification levels

Every PROGRESS line ends with one of: **unit tests**, **build only**, **verified on device**
(only the owner can mark this), **not tested**. Never claim a device test you did not make.
Tasks that need the phone end with "Owner check" steps: list them in your report.

## 7. Privacy and secrets (mandatory)

- Never commit personal domains, server URLs, IPs, usernames, API keys, tokens, keystores, model
  files, or agent logs. Use `https://cloud.example.com` and `192.0.2.10` in examples.
- Never print or commit the NVIDIA key or anything from `fcc-server`.
- Run `scripts/check-private.sh` before every commit once it exists (task 006).

## 8. Product rules

- No Google Play services, Firebase, Google SDKs, analytics, ads or crash-reporting SDKs.
- No accessibility service in the launcher. Voice input is an **InputMethodService** (IME).
- AI models are downloaded on demand into app storage and checked by SHA-256; never bundled.
- The launcher works fully without any suite app installed (falls back to system apps).
- Do not change a decided default or delete a roadmap item. If something is unclear, stop and add
  it to `docs/OPEN_QUESTIONS.md`, then tell the owner.

## 9. When you are stuck

Stop. Write a "Blocked" note in `tasks/PROGRESS.md` (task number, what you tried, the exact error),
commit only that note with `task NNN: blocked - <reason>`, push, and report. Never guess past a
blocker and never "simplify" the task's acceptance criteria.
