# Task 031b: FIX the drawer showing only 32 of about 201 apps

**Phase:** Phase 1 fixes (from the owner's A54 phone checks, 2026-12-06)  
**Depends on:** [030](030-about-licenses.md)  
**Size:** small (one session, one commit)  

## Goal

The manifest's `<queries>` is too narrow, so Android 11+ package visibility hides most launchable apps. Make the drawer list every launchable app.

## Read first

- `AGENTS.md` (rules) and `tasks/PROGRESS.md`
- `launcher/src/main/AndroidManifest.xml` (the `<queries>` block)
- `launcher/src/main/kotlin/app/nagisumi/home/data/AppRepository.kt`
- `docs/OPEN_QUESTIONS.md` (Q18)

## Steps

1. Add to `<queries>` the intent `<intent><action android:name="android.intent.action.MAIN" /><category android:name="android.intent.category.LAUNCHER" /></intent>` (the Play-safe way to see launcher activities). Keep the existing entries.
2. Confirm `AppRepository` gets its list from `LauncherApps` for every user profile (`getActivityList`) and not from `getInstalledApplications`; fix it if not. (`LauncherApps` itself is not limited by package visibility for the launcher role; the `<queries>` entry is what `PackageManager.queryIntentActivities` and icon/label lookups need.)
3. If, after the change, the owner's recheck still shows fewer apps than expected, add `<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />` (verified to fix it on the A54 in a diagnostic copy) and record that in `docs/OPEN_QUESTIONS.md` Q18. Do not add it before the intent form has been tried, unless the intent form alone cannot be checked by the owner this session: in that case add the intent form and the permission together, and note in Q18 that the permission may be removed later.
4. Add a one-line note on the choice to `docs/OPEN_QUESTIONS.md` Q18.
5. Tick this task in `tasks/PROGRESS.md`, commit as `task 031b: <summary>`, push, then continue with the next task (AGENTS.md section 1).

## Acceptance criteria

- [ ] Manifest has the MAIN/LAUNCHER query.
- [ ] Q18 states which form is in use.
- [ ] Every new Kotlin/KTS file has the SPDX header; no secrets or personal details committed.

## Verify

Run these and make sure they pass before committing:

```bash
./gradlew --console=plain :launcher:assembleDebug
scripts/check-private.sh
```

## Owner check (on the Galaxy A54)

Only the owner can do these. Do not wait for them; mention the task number in the one-line report.

- Open the drawer: the app count matches the system launcher (about 200 on the owner's phone, not 32); scrub through letters and search for apps that were missing before.

## Do not touch

- ../Scrollback, ../Dewtype and Nagisumi v1 (read-only references)
- Other tasks' scope: do not start the next task
- docs/OPEN_QUESTIONS.md defaults (add questions, never change defaults)
- LICENSE, NOTICE (unless this task says so)
- `~/Work` (the wiki): only the phase-end step in AGENTS.md section 1b may touch it
- Do not change the phone's default HOME app and do not use adb: the owner runs the phone rechecks
