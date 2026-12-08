# Task 053 handoff: Music app and Android CI

Status at 2026-12-08: main is still at task 052 (`3c82522`). Task 053 is unchecked. Neither pull request is merged. No changes were made to the read-only reference repositories.

| Work | Where to pick up | Verification |
| --- | --- | --- |
| Music app and Scrollback port | [Draft PR #1](https://github.com/PouryaFA81/Nagisumi-v2/pull/1), `dot/task-053-music`, `c5a163b` | `:apps:music:assembleDebug` completed in [run 48011916949](https://github.com/PouryaFA81/Nagisumi-v2/actions/runs/48011916949); full CI failed, so that run skipped the privacy guard. No phone test. |
| Restore Android CI | [PR #2](https://github.com/PouryaFA81/Nagisumi-v2/pull/2), `dot/fix-android-ci`, `c589604` | Privacy guard, Gitleaks, and launcher lint cleared. [Run 48018163590](https://github.com/PouryaFA81/Nagisumi-v2/actions/runs/48018163590) then failed at `:apps:notes:lintDebug`. |

## Pick up locally

1. Fetch both branches. Create a fresh integration worktree to avoid overwriting an existing checkout:
   `git fetch origin` then `git worktree add -b review/task-053 ../nagisumi-task-053 origin/dot/fix-android-ci`.
2. On the CI branch, inspect `apps/notes/src/main/kotlin/app/nagisumi/notes/MainActivity.kt:52`. Lint reported three errors and showed `WrongConstant` first. Run `./gradlew --console=plain :apps:notes:lintDebug` and read the full lint report before editing. Check which flags the URI API actually accepts; preserve existing access behavior. Keep the Notes fix separate from the Music commit.
3. Once CI is in a known-good state, review and bring in the Music commit (`c5a163b739e04364036e4654a14f43d3f0fd3a53`) on the integration branch. Run `./gradlew --console=plain :apps:music:assembleDebug` and `scripts/check-private.sh` on the combined tree. The earlier Music build and the privacy guard on the CI-only branch were different runs; neither proves both checks on the same revision.
4. If verification passes, update task 053 per `AGENTS.md`, land the reviewed changes, and continue with task 054 (Music servers). For the owner on the Galaxy A54: add a local music folder, play a song, then check background playback and lock-screen controls. The draft also has a standalone `audio/*` open flow worth smoke-testing.

PR #2 intentionally leaves the launcher visibility permission unchanged. The lint exception applies only to its manifest declaration because [Q18](../OPEN_QUESTIONS.md) keeps that fallback until the narrower query is checked on the phone. Do not disable lint as a whole.
