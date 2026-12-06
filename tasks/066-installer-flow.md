# Task 066: Download, verify and install suite apps

**Phase:** Phase 4: Launcher integration and optional packages  
**Depends on:** [065](065-installer-ui.md)  
**Size:** small (one session, one commit)

## Goal

Wire the install button: download → verify → PackageInstaller.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`

## Steps

1. Declare `REQUEST_INSTALL_PACKAGES`. If `packageManager.canRequestPackageInstalls()` is false, explain and open `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` for our package.
2. Download with OkHttp into `cacheDir/suite/` with progress; verify with `ApkVerifier` (SHA-256 from catalog, package name, cert matches the launcher's own signing cert); install with `SuiteInstaller`; show states (Downloading %, Verifying, Waiting for you, Installed, Failed + reason). Delete the APK afterwards.
3. Install queue runs one at a time.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 066: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- After the first GitHub release exists: install Notes from Settings → Apps.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
