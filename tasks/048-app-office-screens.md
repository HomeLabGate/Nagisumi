# Task 048: Office app: viewer screens

**Phase:** Phase 3: Standalone suite apps  
**Depends on:** [047](047-app-office.md)  
**Size:** small (one session, one commit)

## Goal

Port the PDF viewer and Office screens.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `../Scrollback/app/src/main/java/app/scrollback/feature/office/OfficeScreens.kt`
- `../Scrollback/app/src/main/java/app/scrollback/feature/office/PdfViewer.kt`

## Steps

1. Port both files into `app.nagisumi.office`; home screen = recent documents + 'Open file' (SAF).
2. VIEW intents open the right viewer directly.
3. Tick this task in `tasks/PROGRESS.md`, commit as `task 048: <summary>`, push, report, stop.

## Acceptance criteria

- [ ] Builds.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :apps:office:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Put these in your final report; only the owner can do them:

- Open a PDF, a DOCX, an XLSX and a CSV from the Files app or a messenger.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
