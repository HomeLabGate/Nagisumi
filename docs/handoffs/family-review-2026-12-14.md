# HomeLabGate Android review · 14 December 2026

Start with Home. Opening one app should take one predictable gesture and one tap, even after
an update, a rename, an interrupted search or a switch between profiles. Keep standard Home
as the default and preserve the existing artwork, wallpaper, dock order and suite independence.

## Scope and handoff

GitHub listed 18 public repositories. Nagisumi main at 2129cc5 differs from v0.1.0 (a22dc4f)
only in documentation and artwork for the docs. The eight extracted app source trees matched
the hub's corresponding `apps/*/src` directories. Use the current repository names below.
At review time GitHub's latest releases were Nagisumi v0.1.0, Scrollback v0.16.1 and
Nagikura v0.3.0. A repository without its own release can still ship through the suite.

These are source findings and test proposals unless explicitly recorded as exercised below.
There are no measurements of companion app latency here. Follow each repository's own rules.
For a signed suite fix, keep the hub and extracted sources in sync. See
[distribution](../STANDALONE_REPOS.md). Keep Scrollback read-only from this project.
No tasks here supersede or mark complete the existing [roadmap](../../tasks/PROGRESS.md).

**Recommended order**

1. H7 first. The [A54 results](#evidence-from-14-december) show a possible motion regression.
   Compare against 2129cc5, not a moving branch. Resolve the signal before a public release.
2. H1 then H2. Establish predictable Home, Back and scrolling before new customization.
3. H3 then H4. Check package changes and constrained screens before styling H5 and H6.
4. For independent work, start at C1, C2 and C3. The [repository directory](../APP_REPOSITORIES.md)
   maps the product names to their source repositories.

**Next-session prompt**

> Read AGENTS.md and docs/handoffs/family-review-2026-12-14.md. Work on H7 only as a
> direct launcher follow-up. Reproduce on an isolated QA build first. Preserve the Home role,
> installed packages, permissions, wallpaper and user data. Trace both builds, run the
> launcher checks below and record which gestures passed, with build and device details.
> Leave unrelated ROM, artwork and release work untouched.

## Changes in this review

- System Back steps through onboarding and each step has its own list position.
- Closing the drawer clears focus and the query. A closed or stopped search cancels
  dictation. Failed app launches and web search now give feedback. Accessibility skips
  the desktop under the drawer.
- The app list waits for stored preferences and sorts the displayed names after renames.
  Ranking and Settings share one background lookup for the eight roles. Changing labels
  or dock size no longer requests another package scan.
- The dock distributes space evenly when five icons would overflow. Picking a slot names
  the destination, survives recreation, has Cancel and keeps unmatched queries local.
  Drawer cells calculate their source rectangle on press instead of on every reposition.

## Home and Voice · Nagisumi

Use launcher/src/main/kotlin/app/nagisumi/home as the path prefix below.

1. **H1 · High · Home should always return to the desktop.** MainActivity.onNewIntent sets
   only the optional route. AppNav handles Voice but has no explicit HOME action. In a test
   build, deliver MAIN + HOME from Settings, drawer search, a dock pick, a menu and the Simple
   Home panel. Check a second HOME on the widgets page. Handle each fresh HOME request once,
   pop launcher navigation, clear transient overlays, IME and pick state and return to page 1.
   Preserve ordinary Back, rotation, widget binding, external activity results and explicit
   Voice routing. Test repeated identical intents and rapid Home → drawer → Home. Never
   change the phone's default launcher to run this test.
2. **H2 · High · Let widgets scroll.** DrawerNestedScroll.onPreScroll consumes upward
   scroll whenever the drawer offset exceeds its open anchor. Its parent also wraps the
   widgets LazyColumn. HomeGestures watches downward travel on the initial pointer pass.
   Fill the page with enough test widgets to overflow. Swipe both ways from inside the list.
   The list should reach Add widget without opening the drawer or notification shade.
   Scope sheet handoff to drawer descendants and arbitrate Home gestures separately.
   Test diagonal swipes, a scrolling widget, a short list, the grid at index zero and
   rapid gesture reversal. Preserve the Simple Home handle.
3. **H3 · High · Remove dead app targets.** AppRepository refreshes on package events.
   IconLoader.clear has no caller and a cache entry only keys on app and style. Replace a
   fixture APK with the same label and component but different icon. Then uninstall it
   while docked. Invalidate affected icons including in-flight decodes, reload a visible
   icon even if the sorted list compares equal, and offer a way to replace a missing slot.
   Keep disabled and paused work-profile apps distinct from uninstall. Test duplicate
   labels across profiles and a pack update. Bound decoded pixels and cache bytes.
4. **H4 · High · Keep the app grid usable with the keyboard open.** DrawerSheet lays out
   a fixed search header and suite strip before the weighted grid. LetterScrubber draws
   every label inside a 20 dp strip and maps fractional height to the whole alphabet.
   At 320 dp width, landscape, 200% text and with the keyboard visible, check the last
   letter and the last grid row. Collapse the strip of suite apps when space runs out,
   sample visible index letters without losing actions, align targets to rendered positions,
   and give the thumb room. Verify a mixed Persian/Latin list, gestures in RTL and TalkBack.
   Keep the search box, clear action and settings reachable without horizontal clipping.
5. **H5 · Medium · Explain moves between dock slots.** The picker now names the slot
   and offers Cancel. LauncherSettings.withDockSlot moves an existing app without explaining
   that its old slot will become empty. Identify already-docked apps and preview that move.
   Back must leave previous slots intact. Check rotation, duplicate picks, an empty query
   and Go on a filtered result. Verify the last slot at 320 dp and 200% font scale.
6. **H6 · Medium · Simplify setup and Settings.** OnboardingScreen offers Continue and Skip
   with identical effects on Set Home and Voice. Keep one obvious next action and make
   choosing a role or downloading a pack clearly optional. Test offline setup, interrupted
   installation and keyboard dismissal. In AppNav, compare the owners of SuiteAppsViewModel
   in onboarding, Settings and Apps. A destination-scoped instance can disappear on Back.
   Verify pending progress survives leaving Apps and returns in Settings without duplicate
   downloads. Load licence assets away from composition.
7. **H7 · High · Profile the first drawer open and close on the A54.** Follow the
   measurement procedure below. Compare app frame deadlines with a system trace of
   gesture start, grid measurement, window blur at settle and keyboard dismissal. Label
   open and close separately. Change one variable per run. Require a repeatable drop in
   missed deadlines without regressing either gesture, app launches or accessibility.
   Keep debug data separate from the signed release baseline. See 119 and 121.

## Companion work orders

Each C number is a separate task. Start with the high-priority failures that can change the user's
content, show the wrong item or lose an action. The source locator names the relevant file or
function in that repository. Use only generated files, disposable accounts and test peers.

### C1 · High · Nagisumi-Wallpapers bd4ad12 · MainActivity.kt

**Finding**

Apply silently targets both Home and Lock. The button invokes setStream on the UI thread and
thumbnails decode during composition.

**Acceptance**

Reuse Home's explicit Home, Lock or Both choice. Decode and apply off main, disable duplicate
taps and show success or retry. Test with an emulator and stub manager. Verify the unchosen
surface never changes.

### C2 · High · Ema a087622 · ImageViewer.kt

**Finding**

IndexedImageViewer coerces a missing ID to page zero. Remove the requested image before
opening it while another image remains. The wrong picture can appear.

**Acceptance**

Resolve by stable ID, show unavailable with Back for a missing item and preserve the current
image across reorder. Add zoom and pan with paging only at the edge. Cover deletion, rotation
and a failed decode. See 111.

### C3 · High · Todana 25c40e1 · FileBrowserScreen.kt

**Finding**

System Back clears selection then search. The toolbar arrow pops a directory immediately.
Search results omit refresh from their effect keys. Rename a search result, then compare both
Back paths.

**Acceptance**

Use one back action. Refresh mutated results, discard stale selections and preserve the
working directory through rotation. Move sorting out of unrelated recompositions. Test a
denied move with the original intact. See 108 for conversion.

### C4 · High · Musubi 4193d5a · NearbyScreen.kt

**Finding**

lastTarget and pinFor live only in composition. A PIN challenge after rotation can lose its
destination. Startup asks for notifications alongside local network access.

**Acceptance**

Retain only the challenged peer and operation in memory across rotation. Never persist the
PIN. A challenge should allow retry or cancel exactly once. Explain permissions at the
relevant action. Test denied permissions, timeout and peer disappearance.

### C5 · High · Nagare b94124a · FeedScreen.kt

**Finding**

markWatched runs after prepare, before a frame renders. A broken or immediately skipped video
can enter history.

**Acceptance**

Record once for the matching rendered, playing ID. Test a corrupt clip, delayed first frame,
swipe-away and resume. Add retry for a failed source without losing the page.

### C6 · High · Utsuroi 3ce7af3 · FullPlayerActivity.kt and FullPlayerScreen.kt

**Finding**

onNewIntent returns silently on an invalid queue, and a missing engine ignores setQueue. A
playback error offers Next or Close.

**Acceptance**

Open valid A, invalid B, then valid C in the same task. Show a recoverable error for B, never
imply A is B, recover C even after an empty start. Add Retry where a grant is still valid.
Test PiP and a locked player.

### C7 · Medium · Fude e526425 · NotesScreen.kt

**Finding**

All matching notes render in one lazy item through shown.forEach. Search filters in
composition.

**Acceptance**

Use keyed lazy rows with the same card styling. Index or filter away from main. Open 2,000
synthetic notes, type rapidly, open a result and return to the same scroll anchor. Check save
failure and retry. See 109.

### C8 · Medium · Bunsho d2dac81 · OfficeScreens.kt, TableGrid

**Finding**

The table scrolls vertically in lazy rows but lays out every column per visible row. Headers
and row numbers scroll away.

**Acceptance**

Test a wide sheet within parser limits. Render visible columns with bounded overscan, preserve
row and column context and scroll location across rotation. Verify first and last cells and
unchanged originals. Keep viewer recovery separate from 107 editing.

### C9 · Medium · Nagisumi-Music a89fd60 · MusicScreens.kt

**Finding**

Five library flows collect at once. Only songs use the query. Switch to Artists while
searching or search from deep in the list. The field can be offscreen and an empty query
result has no message.

**Acceptance**

Make search visible on activation, state its scope, show no matches with Clear and restore
per-tab scroll. Collect only needed data. Check a large scan during playback, shuffle and
Back. See 110.

### C10 · Medium · Nagisumi-Icons fa4d767 · IconPreview

**Finding**

The preview tells the user to find Look settings, with no direct action. Each tile describes
the same label in both image and text.

**Acceptance**

Add a user-initiated path to Look when supported, otherwise clear manual instructions. No
automatic changes. One spoken label per tile. Verify a missing launcher, large text and
monochrome.

## Previews and independent apps

Use the same synthetic QA rules. Do not enable calling, messaging, account integrations
or live transfers for these tests.

### C11 · High · Nagisumi-Web 7245e4f · MainActivity.kt, BrowserScreen

**Finding**

The tab lives in remember and closes on disposal. Rotation can drop history. Back is disabled
while editing even after the IME hides.

**Acceptance**

Keep the live session across configuration changes without saving browsing history to disk.
Back cancels editing before page navigation. Visit two test pages, rotate with an edit and
test engine loss.

### C12 · High · Nagisumi-Downloads 2585bdf · MainActivity.kt, DownloadQueue.kt

**Finding**

A shared URL is accepted only on fresh creation and input belongs to the Activity. Rotation
can lose the draft. The foreground poll re-reads and sorts the whole queue every 750 ms while
active or 2.5 s idle.

**Acceptance**

Retain the draft in memory across rotation, avoid duplicate enqueues and preserve a newer
share. Query active IDs, refresh on completion and resume. Test 500 completed jobs and one
active job, cancellation and retry.

### C13 · High · Nagisumi-Messages 008b552 · ComposeMessageScreen.kt

**Finding**

The number and draft live in remember. A rotation loses a composed message. Clear is
immediate.

**Acceptance**

Retain in a memory-only ViewModel, never saved state, logs or backups. Provide undo or
confirmation for clearing a nonempty draft. Rotate, cancel handoff and simulate no SMS
handler. Use an intent stub only.

### C14 · Medium · Nagisumi-Phone b2cfe81 · PhoneScreen

**Finding**

The in-progress number also lives only in remember. The scrollable keypad and bottom action
can separate at high text scale.

**Acceptance**

Retain digits only in memory for configuration changes. Keep Delete and the handoff reachable
in landscape. Test localized digits and invalid plus sequences with an intent stub. No calls.

### C15 · High · kakehashi e1cdfad · ui/MainActivity.kt

**Finding**

applyPendingStreamText and reply completion scroll to the bottom even after a reader scrolls
up. Messages are views in a ScrollView.

**Acceptance**

Follow output only when already near the end. Show Jump to latest otherwise. Test 300
messages, a streamed reply, selection, cancellation and rotation using a fake transport.
Measure layout cost before migrating to a recycling list.

### C16 · Medium · Nagikura 2ea68ab · ui/Transactions.kt

**Finding**

Filtering runs in composition. Form fields use remember and the editing target is transient.

**Acceptance**

Test 10,000 generated rows with English and Persian dates. Move filtering off main, preserve
an in-progress edit through rotation in memory, respect lock and wipe rules and never
duplicate a save. Use a disposable test ledger only.

### C17 · Medium · Scrollback 6a0b91a · feature/notes/NotesScreen.kt

**Finding**

The single-card note list and in-composition filter also exist here. This independent app
needs its own release path.

**Acceptance**

Hand the Fude large-vault fixture to that maintainer. Measure time to first row and return to
the same result. Do not modify Scrollback in this checkout.

## Evidence from 14 December

The debug build used an isolated package, separate provider and signature permission, and
no HOME registration. Native ASR was skipped. These checks used the Galaxy A54 on Android 17,
with no changes to the daily launcher, grants, accounts or wallpaper. The original and patched
builds were tested sequentially. This was a launcher test, not device coverage of all apps.

- Baseline setup ignored system Back on Set as home. The patch returned to Welcome.
- After a fictional search and downward swipe, the original keyboard stayed up over Home.
  The patched drawer settled with the IME hidden and restored Home height. Reopening did
  not require dismissing the keyboard. A tap and an upward swipe each opened Simple Home's
  panel. Back dismissed it and Use standard Home returned to the clock.
- In the five-slot dock, tapping the empty fifth slot displayed the target and Cancel.
  No match kept search local. Cancel left the slot empty. Choosing a debug benchmark entry
  from results filled the fifth slot, closed search and left the IME hidden. Long-pressing
  that result and renaming it with an A prefix moved it to the first grid cell and
  updated the dock. The QA app was removed and the original Home role verified.
- All hub debug modules assembled with native ASR skipped. All 11 adaptive icons declare
  background, foreground and monochrome. Mask appearance still needs separate review.
  JVM tests passed for launcher-core (70), Home (18), voice IME (39), Feed (3), Files (5),
  Nearby (11), Notes (5), Office (11) and Player (25). Gallery and Music had no app-level
  unit test sources. Standalone repositories were reviewed from source only.

**Drawer measurements**

Five swipe-up and Back cycles per run, after warming, with per-package gfxinfo reset.
Each row is one run. Each timing column is in milliseconds.

| Debug build | Run | Janky / frames | Janky % | p50 | p90 | p95 | p99 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Original | 1 | 102 / 1035 | 9.86 | 10 | 18 | 21 | 27 |
| Original | 2 | 73 / 1049 | 6.96 | 10 | 15 | 18 | 24 |
| Original | 3 | 56 / 1071 | 5.23 | 10 | 15 | 17 | 22 |
| First patch | 1 | 100 / 1031 | 9.70 | 10 | 17 | 20 | 28 |
| First patch | 2 | 77 / 1041 | 7.40 | 10 | 16 | 19 | 26 |
| First patch | 3 | 70 / 1046 | 6.69 | 10 | 15 | 18 | 26 |
| Final patch | 1 | 131 / 1019 | 12.86 | 10 | 19 | 23 | 29 |
| Final patch | 2 | 96 / 1056 | 9.09 | 10 | 16 | 19 | 27 |
| Final patch | 3 | 61 / 1060 | 5.75 | 10 | 15 | 17 | 22 |

The final median jank share was higher (9.09% versus 6.96%). Both builds improved with
repetition. Sequential debug runs cannot separate a code regression from warmup, power
or thermal effects. Treat this as a possible regression and prioritize H7 before release.
The package lookup changes affect startup and settings. This gesture loop does not time them.

## Repeatable checks

Run the launcher, IME and suite checks from the hub.

```bash
./gradlew --console=plain --max-workers=1 -Pnagisumi.skipNative=true \
  :launcher-core:test :launcher:testDebugUnitTest :voice:ime:testDebugUnitTest assembleDebug
./gradlew --console=plain --max-workers=1 -Pnagisumi.skipNative=true \
  :apps:feed:testDebugUnitTest :apps:files:testDebugUnitTest :apps:gallery:testDebugUnitTest \
  :apps:music:testDebugUnitTest :apps:nearby:testDebugUnitTest :apps:notes:testDebugUnitTest \
  :apps:office:testDebugUnitTest :apps:player:testDebugUnitTest
scripts/check-private.sh
```

- Use `-Pnagisumi.skipNative=true` for motion-only QA. Test real dictation separately with
  native ARM support. Start a short synthetic phrase, close by swipe, Back and app launch,
  then background the activity. Verify recording stops, no stale words return and a new
  session starts cleanly. Try permission denial without saving audio.
- Measure the same phone and refresh setting with the same app list, wallpaper, layout,
  power mode and build type. Warm once, reset per-package gfxinfo, repeat identical swipes
  and Back, then record total frames, janky frames and p50/p90/p95/p99. Repeat three times
  per revision, alternate order and capture a trace for outliers. Separate cold start from
  warm scrolling. A single debug sample cannot establish a release improvement.
- Compare screen reader order with visual order. Try 320 and 412 dp widths, 100% and 200%
  font scale, RTL, reduced motion, keyboard open and offline. Use a disposable emulator for
  configuration or wallpaper changes. Check cancellation, relaunch and recovery at every
  document, permission or external app boundary.
- Each independent app task needs its own build, unit tests for the state transition and
  a synthetic interaction check. Record the commit, device, fixture size, result and what
  remains unverified. Do not copy real files, screenshots, server addresses or app lists
  into evidence.
