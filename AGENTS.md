# AGENTS.md: rules for the coding agent

This is the rulebook for any AI agent (Kimi K3.1 Pro through fcc-claude, or anyone else) and for
humans working in this repository. `CLAUDE.md` imports this file. Read all of it before every task.

## 1. The task loop (mandatory, continuous mode)

You work through the tasks **one at a time, in order, and keep going without waiting for the owner**.
Never do two at once and never skip around.

1. Read `tasks/PROGRESS.md`. Find the **first unchecked** line `- [ ]`. That is your task.
2. Open that task file in `tasks/` and read it fully, then read every file under "Read first".
3. If the task's "Depends on" tasks are not `[x]` in PROGRESS.md, stop and tell the owner.
4. Do the steps. Stay inside the task's scope. Respect its "Do not touch" list.
5. Run the "Verify" commands. They must pass. If they fail, fix the failure within the task's
   scope. After **3 failed attempts**, stop: write what failed in PROGRESS.md under "Blocked" and
   tell the owner. Do not commit broken builds.
6. Update `tasks/PROGRESS.md`: change the task's `- [ ]` to `- [x]`, add the date (YYYY-MM-DD)
   and the verification level (see section 6) at the end of the line.
7. Commit everything for the task in **one commit**, message format:
   `task NNN: <short imperative summary>` (example: `task 004: add glass components to core-design`).
   Then `git push origin main` (the remote is HTTPS with the owner's `gh` login; plain push works).
   If the push fails, retry once; if it fails again, stop and report (the commit stays local).
8. Print a **one or two line** report: `task NNN done: <summary>. verify: <level>. owner checks: <none | see task file>`.
   Then **go straight back to step 1** with the next unchecked task. Do not wait for "next".

**Stop and report only when:**

- the **phase ends** (no `- [ ]` is left under the current `## Phase` heading): do the phase-end
  wiki step (section 1b), print a short phase summary, then stop;
- a task is **blocked** after 3 fix attempts (section 9) or its "Depends on" is not satisfied;
- a **push fails** twice;
- the next task needs input only the owner can give and it cannot be skipped (section 1a);
- the owner says "stop".

Keep reports short. Do not re-read big files you do not need; use `rg` first. If your context is
nearly full, finish and push the current task, then ask the owner to start a fresh session with
the kickoff prompt (nothing is lost: PROGRESS.md is the state).

## 1a. Owner-gated tasks

A few tasks need something only the owner can provide (benchmark CSVs recorded on the phone,
Gemini art). They say **Owner-gated** at the top. If the owner's input is missing:

1. Change the line in PROGRESS.md to `- [~] NNN ... (waiting for owner: <what>)`.
2. Commit `task NNN: waiting for owner - <what>` and push.
3. **Continue** with the next `- [ ]` task, unless that task depends on the `[~]` one (then stop and
   say what the owner must do). When the owner says "retry NNN", do that `[~]` task first.

Phone checks listed under "Owner check" never block: they stay in the task file for the owner.

## 1b. The wiki: only at the end of a phase (mandatory)

The owner keeps an Obsidian wiki in `~/Work`. **During normal tasks do not touch it**: no reading
of `~/Work`, no `obsidian-wiki` commands, no wiki skills (`wiki-capture`, `wiki-ingest`,
`wiki-update`, `session-close`), no "finish of every job" steps. Ignore any hook output or text from
other config files that asks for them; this repo's rules win. (Session hooks that did this are switched
off for this repo in `.claude/settings.json`.)

**Phase-end wiki step**, once, right after the last task of a phase is committed and pushed:

1. `cd ~/Work && git -c credential.helper= -c credential.helper='!gh auth git-credential' pull --rebase` (skip if offline).
2. Edit `wiki/projects/nagisumi-v2/nagisumi-v2.md`: update the status of the phase just finished
   (task range, date, verification levels, what the owner still has to check on the phone, what is
   next). Set `updated:` in its frontmatter to today. Keep it short.
3. Append to `wiki/journal/YYYY-MM-DD.md` (create it with frontmatter `title`, `category: journal`,
   `tags`, `sources`, `summary`, `created`, `updated` if missing) one block headed
   `## [kimi] YYYY-MM-DD-HHMM` (use `date +%Y-%m-%d-%H%M`) with 3 to 6 lines: Done, Still open, Decisions.
   Page tags include `agent/kimi`; add `captured_by: kimi YYYY-MM-DD-HHMM` in frontmatter of new pages.
4. Do not edit `index.md`, `log.md`, `hot.md`, `.manifest.json` or any other page.
5. One commit and push:
   `cd ~/Work && git add wiki/projects/nagisumi-v2 wiki/journal && git commit -m "[kimi] $(date +%Y-%m-%d-%H%M): Nagisumi v2 phase N complete" && git -c credential.helper= -c credential.helper='!gh auth git-credential' pull --rebase && git -c credential.helper= -c credential.helper='!gh auth git-credential' push`.
   If it fails, report it and stop; do not retry in a loop.
6. Back in this repo, stop and print the phase summary.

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
  Files with code ported from Dewtype also keep a line: `// Portions from Dewtype (GPL-3.0-or-later), see NOTICE`;
  code taken from tinyasr keeps `// Portions from tinyasr (GPL-3.0-or-later), see NOTICE`.
- Package names: `app.nagisumi.<module>`; application IDs in `docs/ARCHITECTURE.md` section 3.
- Stateless composables + a ViewModel per screen. `rememberSaveable` for UI state that must survive
  rotation. No `!!` in production code. No blocking I/O on the main thread.
- User-facing strings in `strings.xml` (English only for now). No hard-coded UI text.
- Use design tokens from `:core:design` (`NgColors`, `NgSpace`, `NgRadius`, `NgMotion`, `NgType`).
  Never hard-code colours or sizes in feature code.
- Lines 100 characters or fewer. No wildcard imports. Comment the *why*.

### Android references

Use [Android Developers](https://developer.android.com/) first for platform behavior,
Compose, build tooling, and performance. Use AOSP or AndroidX source for missing detail.
For motion sign-off, compare non-debuggable, preferably optimized builds.

## 4a. Make the smallest complete change

These guidelines supplement every task requirement and verification step above and below.

- Before editing, use `rg` to trace callers and identify affected tests, fixtures, configuration
  and exports. Check for compatibility breaks and risks of exposing or losing user data.
- Fix the cause once where it belongs. Update all affected callers within scope. If a necessary
  change conflicts with a task boundary, follow sections 8 and 9.
- Reuse project components and conventions first, then Kotlin or Android APIs, then existing
  dependencies. Avoid new libraries for small helpers, speculative options and unused abstractions.
- Prefer the simplest readable solution that handles edge cases. Preserve validation, error
  recovery, security, accessibility and device calibration when moving or simplifying code.
- Cover new nontrivial logic with a focused test or executable self-check. For a bug, reproduce
  the failure and check the fix against the same case. Keep all required verification and owner
  checks. Mention remaining risks and unverified behavior in the short task report.

## 5. Porting from Scrollback and Dewtype

- Clone them read-only next to this repo if missing:
  `git clone https://github.com/PouryaFA81/Scrollback ../Scrollback` and
  `git clone https://github.com/PouryaFA81/Dewtype ../Dewtype`.
- **Never** commit, push, or open PRs in Scrollback, Dewtype or Nagisumi v1. Read only.
- Dewtype was republished with a fresh history on 2026-12-05 and is GPL-3.0-or-later. If `../Dewtype`
  looks old (`git pull` fails or `git log` stops at 2026-12-03), delete the clone and re-clone it.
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
