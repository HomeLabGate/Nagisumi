# Kickoff prompt for Kimi K3.1 Pro in fcc-claude

## One-time setup (owner)

1. Install Free Claude Code and start the proxy: `fcc-server` (keep it running). In the Admin UI
   (`http://127.0.0.1:8082/admin`) add your NVIDIA NIM key under Providers, and in Model Config set
   the **default model and every tier (Opus, Sonnet, Haiku)** to `nvidia_nim/moonshotai/kimi-k3.1-pro`
   (pick it from the dropdown; the exact label may differ). Routing every tier to the same model plus
   the settings below keeps it to one stream at a time. If your FCC version has a concurrency or
   rate-limit setting for the provider, set it to **1**.
2. On the Omarchy machine the checkouts already live as siblings under `~/Projects`.
   Point fcc-claude at the v2 repo:
   ```bash
   cd ~/Projects/Nagisumi-v2
   ```
   Tasks and this prompt expect Scrollback and Dewtype as siblings
   (`../Scrollback`, `../Dewtype` → `~/Projects/Scrollback`, `~/Projects/Dewtype`).
   If a sibling is missing:
   ```bash
   git clone https://github.com/PouryaFA81/Scrollback ~/Projects/Scrollback
   git clone https://github.com/PouryaFA81/Dewtype ~/Projects/Dewtype
   git clone https://github.com/PouryaFA81/Nagisumi-v2 ~/Projects/Nagisumi-v2
   ```
   Do not clone Nagisumi-v2 into a random folder and then forget the siblings;
   `fcc-claude` should be started from `~/Projects/Nagisumi-v2`.
3. The repo ships `.claude/settings.json`, which denies the Task/Agent (subagent) tools and turns
   off Claude Code's non-essential background model calls, so no second stream is opened.
4. You need a JDK 17+ (21 is fine) and the Android SDK (platform 37) with `ANDROID_HOME` set, as for
   Scrollback.
5. Start: `fcc-claude` inside the repo folder, then paste the prompt below.

## The prompt (paste at the start of every session)

```text
You are the coding agent for Nagisumi v2. Work strictly sequentially: one tool call at a time,
no subagents, no Task/Agent tool, no parallel commands (my NVIDIA endpoint allows only one stream).

1. Read CLAUDE.md and AGENTS.md fully, then tasks/PROGRESS.md.
2. Pick ONLY the first line marked "- [ ]" (if I wrote "retry NNN", do that task instead).
3. Open that task file in tasks/, read it and every file under "Read first".
4. Do exactly its steps, nothing outside its scope.
5. Run its "Verify" commands until they pass (max 3 fix attempts; then follow the Blocked rule).
6. Tick the task in tasks/PROGRESS.md with today's date and the verification level.
7. Make one commit "task NNN: <summary>" and run git push origin main.
8. Report: task number, files changed, verify output summary, and the owner checks for my phone.
Then STOP and wait. Do not start the next task until I say "next".
```

## Continuing

After each task, review the commit, do any owner checks on the phone, then type `next` (same
session) or start a new `fcc-claude` session and paste the prompt again. A fresh session every few
tasks keeps the context small and the model sharp.

Useful one-liners:

- `next` → do the next task.
- `retry 083` → retry an owner-gated task after you added the CSV or art.
- `stop` → the agent should only report status.
