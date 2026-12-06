@AGENTS.md

# Quick rules (repeated on purpose)

- Continuous mode: do the **first unchecked task** in `tasks/PROGRESS.md`, then **immediately the next**, without waiting for "next".
- One task at a time, one tool call at a time. Never use the Task/Agent tool or subagents. No parallel anything.
- Per task: verify, tick PROGRESS.md, one commit `task NNN: <summary>`, `git push origin main`, a 1-2 line report.
- **Do not touch the wiki (`~/Work`) or run any `obsidian-wiki` / wiki skill** during tasks. The wiki is updated once, at the end of a phase (AGENTS.md section 1b).
- Stop only at a phase end (after the wiki step), when blocked after 3 attempts, on a failed push, or when a task needs the owner and cannot be skipped.
- Scrollback, Dewtype and Nagisumi v1 are read-only references.
