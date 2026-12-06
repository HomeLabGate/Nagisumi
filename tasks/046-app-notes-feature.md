# Task 046: Notes app: port the Markdown notes editor

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [045](045-app-notes-scaffold.md)  
**Size:** small (one session, one commit)

## Goal

Port Scrollback's notes list, editor and Markdown view.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/notes/`
- `../Scrollback/app/src/main/java/app/scrollback/notes/Markdown.kt`
- `../Scrollback/docs/guide/notes-editor.md`

## Steps

1. Port `feature/notes/NotesScreen.kt`, `NoteEditorScreen.kt`, `MarkdownView.kt` and `notes/Markdown.kt` into `app.nagisumi.notes`.
2. Notes folder: use SAF folder grant (ask on first run) as in Scrollback; files stay plain `.md`.
3. Opening a `.md` from another app (VIEW intent) opens the editor.
4. Port the Markdown unit tests.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 046: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Builds; tests pass.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:notes:assembleDebug :apps:notes:testDebugUnitTest
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Create, edit and reopen a note; open a .md from Files.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
