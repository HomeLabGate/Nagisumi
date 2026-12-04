# Task 007: Privacy guard and build script

**Phase:** Phase 0: Foundation  
**Depends on:** [006](006-launcher-app-shell.md)  
**Size:** small (one session, one commit)

## Goal

Add `scripts/check-private.sh` and `scripts/build-apk.sh` adapted from Scrollback.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/scripts/check-private.sh`
- `../Scrollback/scripts/build-apk.sh`
- `AGENTS.md (section 7)`

## Steps

1. Copy Scrollback's `check-private.sh` to `scripts/`; keep the git-ignored `.private-patterns` mechanism; add built-in regexes for common key formats (`nvapi-[A-Za-z0-9_-]{20,}`, `sk-[A-Za-z0-9]{20,}`, `ghp_[A-Za-z0-9]{30,}`, `gho_[A-Za-z0-9]{30,}`, `AKIA[0-9A-Z]{16}`, `-----BEGIN [A-Z ]*PRIVATE KEY-----`). It must exit non-zero on a match.
2. Write `scripts/build-apk.sh [module] [--install] [--no-release]`: default module `launcher`; builds debug (and release if `keystore/keystore.properties` exists), copies APKs to `dist/` with names `nagisumi-<module>-<versionName>-<abi>-<buildType>.apk`, reads versionName from the module's build file.
3. Make both executable. Mention them in README.md under a new short 'Build' section.
4. Tick this task in `tasks/PROGRESS.md`, commit as `task 007: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] `scripts/check-private.sh` exits 0 on the repo.
- [ ] A fake key makes it fail: create it without typing a key literal, e.g. `printf 'nvapi-%s\n' "$(head -c 30 /dev/zero | tr '\0' a)" > tmp-key.txt && git add -N tmp-key.txt`, run the guard (must fail), then `git rm --cached -q tmp-key.txt && rm tmp-key.txt`. Never commit it.
- [ ] `scripts/build-apk.sh --no-release` builds the launcher debug APK into `dist/`.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
scripts/check-private.sh
scripts/build-apk.sh --no-release
```

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
