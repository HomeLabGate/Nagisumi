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
You are the coding agent for Nagisumi v2. Read CLAUDE.md and AGENTS.md fully, then tasks/PROGRESS.md.
Work in continuous mode: do the first "- [ ]" task, then the next, and so on without waiting for me.
Strictly one task and one tool call at a time: no subagents, no Task/Agent tool, no parallel
commands (my NVIDIA endpoint allows one stream). For each task: read its file and "Read first",
do its steps, run its Verify commands (max 3 fix attempts), tick PROGRESS.md, commit
"task NNN: <summary>", git push origin main, print a 1-2 line report, continue.
Do NOT touch the wiki (~/Work) or run any wiki/obsidian-wiki command; it is updated only at the end
of a phase (AGENTS.md section 1b). Stop only at a phase end (after that wiki step), when blocked,
on a failed push, or when a task needs me and cannot be skipped. Start now with the first "- [ ]".
```

## Continuing

Nothing to do between tasks. When the agent stops at a phase end, review the summary, do the phone
checks listed in the task files (`Owner check`), then paste the prompt again (or type `continue`).
A fresh `fcc-claude` session per phase keeps the context small and the model sharp.

Useful one-liners:

- `continue` -> carry on with the first unchecked task.
- `retry 083` -> retry an owner-gated task after you added the CSV or art.
- `stop` -> finish the current task, then only report status.
