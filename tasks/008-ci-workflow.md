# Task 008: GitHub Actions CI

**Phase:** Phase 0: Foundation  
**Depends on:** [007](007-scripts-guard-build.md)  
**Size:** small (one session, one commit)

## Goal

Build, unit-test and lint every module on push and pull request, plus privacy guard and gitleaks.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/.github/workflows/android.yml`

## Steps

1. Create `.github/workflows/android.yml` based on Scrollback's: JDK 21 temurin, install the Android platform, `./gradlew --console=plain assembleDebug test lintDebug` (root `test` covers pure-Kotlin modules and Android unit tests), then `scripts/check-private.sh`; second job gitleaks.
2. Do not add release signing or secrets to CI.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 008: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Workflow YAML is valid (`python3 -c "import yaml,sys;yaml.safe_load(open('.github/workflows/android.yml'))"`).
- [ ] Local equivalent command passes.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain assembleDebug test lintDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Put these in your final report; only the owner can do them:

- After the push, open the Actions tab on GitHub and confirm the run is green.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
