# Task 054: working-tree checkpoint

This branch preserves the six pending Music server changes from the local review worktree, based on main at `67f73ba`. Main already contains task 053. This is work in progress, not a tested implementation; task 054 stays unchecked.

The snapshot adds the server screen and duplicate controls, account wiring, local-network permissions, and an authenticated Coil fetcher. No build was run on this snapshot. Start with `tasks/054-app-music-servers.md`. Run `./gradlew --console=plain :apps:music:assembleDebug` and `scripts/check-private.sh`. Review the server routes, duplicate setting persistence, and whether adding a source actually makes songs appear. On the A54, the owner should add a test server and stream a track; do not record credentials or personal URLs in Git.

Use this branch to resume the draft. Do not merge it as-is or mark the task done before the required checks pass.
