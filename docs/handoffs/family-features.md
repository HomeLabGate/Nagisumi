# Nagisumi family · Next features

Pick **H8** for the first visible Simple Home change. Pick **C20** for a standalone Files
feature or **C24** for Notes. Each ID is a separate request. This list follows the
[family review](family-review-2026-12-14.md) and leaves the [phase queue](../../tasks/PROGRESS.md)
intact. Nothing here is marked implemented by the review.

## How to start

> Work on H8 only from docs/handoffs/family-features.md in Nagisumi. Read the owning repo's
> instructions, the linked baseline and the related roadmap task. Start from the reviewed
> behavior, check what already exists, implement the smallest complete change and run the
> checks below. Preserve unrelated work. Report the revision, test results and remaining
> device checks, then stop. Do not publish, install over a daily app or change phone defaults.

Replace H8 with any ready ID. For a companion, open the [owning repository](../APP_REPOSITORIES.md)
and include the matching work order and common checks in that request. Use the
[reviewed commits](../testing/family-final.md) to check ancestry first. If a fix is still on
a review branch, preserve it on a new branch and reconcile newer work before integration.
Never reset main to an older snapshot. C34 is a maintainer handoff only.

**Suggested order**

1. H8 → H9 → H10 for pages, dock and search. Then H11 → H12 for arranging apps and folders.
   Add H13 and H14 before H15. H16 is an independent Voice feature.
2. Start with C20, C24, C25 or C26 for everyday file, note, document or music workflows.
   Other companion work can start independently unless it names a prerequisite.
3. Before a signed suite candidate, complete the [integration checks](#integration-checks).
   A passing standalone APK alone cannot update the installed family.

## Home and Voice

**Standard Home stays the Android default.** Keep its wallpaper, clock, configurable dock,
swipe-up drawer, widget page and shade gesture. No new preset on upgrade. **Simple Home is
the opt-in iOS-inspired experience.** Aim for predictable horizontal pages, an anchored
translucent dock, app search from the middle of the screen and direct manipulation. Keep
Nagisumi artwork, typography and Android navigation. Use the
[design signature](../design/POURYA_DESIGN_SIGNATURE.md)
and [Home customization plan](../design/HOME_CUSTOMIZATION.md).

### H8 · Swipe between app pages

- [x] In SimpleHomeScreen and HomeRoot, replace the continuous vertical app list and Apps
  heading with wallpaper-backed horizontal pages. Start with four columns on a typical
  portrait phone. Fit rows to the usable height and labels. Provide a visible page indicator
  with a spoken page count and a way to change pages without swiping.
- Keep the Quick panel handle tappable and swipeable. Preserve hidden apps, custom labels,
  icon packs, work-profile identities and long-press actions. A fresh Home request closes
  overlays and returns to the first page. Rotation keeps the anchor app visible.
- **Pass when** zero, one, exactly one page, one extra and 150 synthetic apps are reachable
  exactly once in the grid. Remove the only item on the last page. Check RTL, landscape,
  large text, labels off and returning to the original standard layout. See H1–H4 and task 121.
  Verified 2026-12-15 on A54 and a clean emulator; see [H8 results](../testing/simple-home.md#h8-paging-verification-2026-12-15).

### H9 · Keep favorites within thumb reach

- [x] After H8, place a floating rounded dock above the gesture inset. Keep it steady while
  pages move. Start Simple Home with up to four existing favorites in order. Give Simple Home
  its own saved slots so a fifth standard pin and later standard edits survive switching.
- Reuse AppKey, icon refresh and the H5 move preview. Suppress duplicate page tiles for docked
  items. Return unpinned items to a page. Ask before replacing a pin. Keep unavailable and
  uninstalled states distinct. Keep the Quick panel reachable and provide opaque glass fallback.
- **Pass when** moving, replacing, cancelling, hiding and restoring a fixture never leaves
  a dead shortcut or loses an app. Toggle modes twice, relaunch and compare both dock orders.
  Explicit global Hide remains global. A mode switch alone changes no pins.
  Verified 2026-12-15 on A54 and a clean emulator; see [H9 results](../testing/simple-home.md#h9-dock-verification-2026-12-15).

### H10 · Pull down to find an app

- [x] After H9, offer a Search control near the page dots and a downward swipe on the page
  body. Reuse drawer matching and the voice action. Focus the field immediately. Keep search
  local until an explicit web action. Leave the system top edge and Quick panel alone.
- **Pass when** a renamed app and two same-label profile apps resolve correctly, a hidden
  app stays absent and no match makes no request. Try mixed Persian and Latin text, trailing
  punctuation, mic denial and no pack. Back dismisses search without changing the page.
  Home clears it. Closing while dictating stops capture and ignores late results.
  Verified 2026-12-15 on A54 and a clean emulator; see [H10 results](../testing/simple-home.md#h10-search-verification-2026-12-15).

### H11 · Arrange icons and undo a move

- [x] After H9, add Edit Home to the existing long-press menu. Preview insertion, shift
  neighbors and let a deliberate edge hold cross one page. Offer Move before, Move after
  and Move to page without dragging. Include Done, Cancel and Undo. Respect reduced motion.
- Store order by profile-aware key. Install appends to the next free slot. Rename and
  temporary profile unavailability preserve placement. A cancelled move makes no write.
- **Pass when** moving across a full page survives rotation and restart, Undo restores the
  original order and an uninstall during drag cannot duplicate or launch a neighbor.
  Verified 2026-12-15 on A54 and a clean emulator; see [H11 results](../testing/simple-home.md#h11-app-order-verification-2026-12-15).

### H12 · Group apps into folders

- [x] After H11, review the earlier SimpleHomeFolder prototype at bc4ba73 before porting.
  Create a named folder by dropping two apps together or using a menu. Open over the page,
  rename, reorder, move out and dissolve the folder without uninstalling anything.
- **Pass when** a long name, duplicate labels, hiding a member, disabling a profile and
  removing the last member preserve reachable apps and deterministic order. Back closes
  the folder before leaving edit mode. Verify keyboard focus and spoken names. See task 122.
  Verified 2026-12-15 on A54 and a clean emulator; see [H12 results](../testing/simple-home.md#h12-folder-verification-2026-12-15).

### H13 · Browse the App Library

- [x] After H10 and H11, add a final library page with a searchable alphabetical list.
  Let users remove a shortcut from the pages and add it back from the library. Explain the
  distinction between removing a shortcut, hiding an app everywhere and uninstalling it.
- **Pass when** the library includes each visible app once, including dock and folder members.
  A removed shortcut stays off pages after restart. Hidden apps never surface. Check no
  visible apps, profile changes, keyboard navigation and RTL paging.
  Verified 2026-12-15 on A54 and a clean emulator; see [H13 results](../testing/simple-home.md#h13-app-library-verification-2026-12-15).

### H14 · Give widgets a place beside page one

- [x] After H8, add a leading widget page using the existing host and provider consent flow.
  Keep the handle as a shortcut to the same widgets and Settings. Avoid two live views for
  one host ID. Keep scroll inside long widgets. Use task 122 for provider-bounded resizing.
- **Pass when** a fictional clock survives switching modes, cancelled binding leaves no
  orphan, vertical scroll stays inside the widget and horizontal paging still works outside
  it. Check system Back and repeated Home. Recheck standard Home against H2.
  Verified on A54 and a clean Android 13 emulator; see [H14 results](../testing/simple-home.md#h14-hosted-widget-verification-2026-12-15).

### H15 · Check the feel of both modes

- [ ] After H8–H14, compare a non-debuggable baseline and candidate on the same A54 using
  the [H7 method](../testing/h7-drawer-a54.md). Time page changes, folder open, search,
  keyboard dismissal, app launch and return separately from the standard drawer.
- **Pass when** three alternating warm runs per build and separate cold opens are recorded.
  Investigate repeatable regressions before accepting motion. Check interrupted gestures,
  reduced motion, opaque fallback and spoken TalkBack. Record any limits for 119 and 121.
  A54 timing and clean reduced-motion/opaque checks are recorded in
  [H15 measurements](../testing/h15-motion-a54.md). Spoken TalkBack remains unverified.

### H16 · Try Voice before switching keyboards

- [x] In VoiceSettingsScreen, offer a small on-device practice field using DictationSession
  with a temporary sink. Make the local pack and microphone requirements clear. Give
  explicit Start, Stop and Clear controls. Keep the existing engine and keyboard choices.
- **Pass when** a synthetic phrase appears once, mic denial and missing packs have clear
  next steps and Back or backgrounding stops capture. No server fallback, saved recording,
  transcript history or changes to another app. Exercise the fake engine first and report
  real native recognition separately. Leave the benchmark decisions in 083 and 090.
  Verified on A54 and a clean Android 13 emulator with a fake engine and synthetic
  frames: missing pack blocks Start, denied permission offers recovery, the final
  phrase appears once, Clear discards it, and Back/background cancel the session.
  Keyboard selection and the public Home role were unchanged. Native recognition
  and actual microphone capture were not tested; 083 and 090 are unchanged.

## Standalone apps and packs

Each entry follows the corresponding C1–C17 review. Build the workflow in its own app.
Home, a sibling app, an account and a network connection must remain optional for local work.
When the feature already exists in part, reproduce its gaps first and retain the working parts.

### C18 · Wallpapers · Preview before applying

- [x] In the C1 gallery, open a full-screen preview for either collection. Toggle a fictional
  clock and icon overlay to judge legibility, then choose Home, Lock or Both. Preview alone
  never writes. Keep the artwork and provider contract intact.
- **Pass when** swiping designs, rotating and backing out make zero writes. A stub records
  one chosen destination on Apply and permits retry. Test real writes only on an emulator.
  Verified with a no-write A54 fixture and then a clean Android 13 emulator. Preview,
  swipe, rotation, overlays, destination selection and cancel wrote nothing on A54;
  explicit Apply and retry each reached the chosen stub destination once. In the
  emulator, Lock preserved Home, Home preserved Lock, and Both shared one image.
  Unit tests, lint and privacy checks passed; artwork and provider unchanged.

### C19 · Ema · Select across a photo timeline

- [x] Extend PicturesScreen and the C2 viewer with date groups, range selection and a count.
  Share just the selected items through the system chooser. Preserve selection by media ID
  when returning from a viewer or when the album reorders. See task 111.
- **Pass when** 500 fictional photos and videos span two albums and three dates. Revoke one
  grant mid-selection. Show the missing item, require review and never substitute a neighbor.
  Verify partial access, cancelled sharing and a missing video player with a stub.
  Verified on A54, then on a clean Android 13 emulator with 500 fictional items.
  Selection survived viewer return and reorder; a revoked URI required explicit
  review, and the chooser stub received only the two remaining IDs. Cancelling it
  retained selection, and an unavailable video player showed a recovery message.
  The test app requested no broad media permissions. Unit tests and lint passed.

### C20 · Todana · Resolve copy and move conflicts

- [x] Extend FileBrowserScreen and FileCopier with a preflight list of clashes, Keep both,
  Skip, an explicit Replace confirmation and per-file results. Let the user retry failures
  without recopying successful items. Keep conversion work in task 108.
- **Pass when** two same-name files, a short write, a revoked grant, a full destination and
  cancellation midway preserve every uncommitted original. Verify hashes after successful
  moves, show unsupported replacements safely and refresh the active search as in C3.
  JVM cases covered two clashes, same-length corruption, full destination, denied
  access and cancellation before the second move committed. A54 and clean Android 13
  emulator passed confirmation/cancel, Keep both, hash-verified moves, restoring access
  and retrying only the failed item, and active-search refresh. Every file was synthetic.
  Replace is offered only for a regular local file with an atomic staged replacement;
  SAF/server and folder conflicts offer Keep both or Skip instead. Conversion unchanged.

### C21 · Musubi · Review incoming transfers

- [x] In NearbyScreen, show the sending peer, item count, total size when known and the
  destination before accepting. Allow item selection where the protocol supports it.
  Show per-item progress and a summary with Open or Retry for applicable results.
- **Pass when** a fake peer offers duplicate filenames, disconnects mid-batch and retries.
  Never overwrite silently, retain a PIN or reopen a cancelled challenge. Denying network
  access must leave the explanation and recovery action reachable.

- **Verified:** 16 unit tests, lint, and synthetic loopback on the A54 then clean API 33.
  The chosen subset saved both same-name files independently, a mid-batch disconnect
  discarded only the partial file, and a fresh offer saved the remaining file. PIN
  challenge tests and denied-network recovery passed. Device fixtures used private
  synthetic storage; an external provider and a real LAN peer were not needed.

### C22 · Nagare · Watch later and unwatched filters

- [x] Build on LibraryScreen, existing playlists and C5 playback history. Add a one-tap
  Watch later action with Undo and an Unwatched filter inside a chosen folder or playlist.
  Keep the saved list separate from history. Respect the lock and hidden-item rules.
- **Pass when** a corrupt clip, a fast skip and an actual first frame update only the right
  rows. Reopen the filter after restart. Clearing history keeps saved items and files intact.

- **Verified:** seven unit tests, lint, A54 and clean API 33. Synthetic corrupt and
  fast-skipped clips remained unwatched; a rendered clip did not. Watch later Undo,
  a scoped folder and playlist, restart, and clearing history without deleting saved
  clips or changing the original file hashes all passed. Hidden clips stayed hidden.

### C23 · Utsuroi · Bookmark moments in local videos

- [x] Extend FullPlayerScreen with named timestamps, jump, rename and remove. Distinguish
  bookmarks from the automatic resume point and A–B repeat. Limit this slice to stable
  local sources. Keep remote and temporary requests out of bookmark storage.
- **Pass when** two clips with identical names retain different marks after relaunch.
  Test a shorter replacement, an expired grant, lock, PiP and C6's valid → invalid → valid
  sequence. A stale mark must never seek a different clip.

- **Verified:** 31 unit tests, lint, A54 and clean API 33 with an x86_64 QA build.
  Generated same-name videos kept different bookmarks after relaunch. Jump, rename,
  removal, lock, native PiP, valid → invalid → valid, and shorter replacement passed.
  A document without a persisted grant showed an access denial and no stale controls.
  Fixed the sheet to keep actions reachable when asynchronous content loads on a
  small screen. The fixture did not change anyone’s document grants.

### C24 · Fude · Follow links between Markdown notes

- [x] Start task 109 in a selected local folder. Index ordinary Markdown off the UI thread.
  Follow a wikilink from preview, show backlinks, disambiguate duplicate basenames by path
  and show a missing target without silently creating files. Preserve external edits.
- **Pass when** a three-note loop works offline. Rename one file externally, then edit a
  second in another editor. Re-index safely and preserve both versions on conflict. Return
  to the original query and row in the 2,000-note C7 fixture. Exercise failed save and retry.

- **Verified:** 11 unit tests, lint, A54 and clean API 33. The synthetic three-note
  loop and backlinks resolved offline; duplicate titles required a path choice and an
  external rename left a missing-target message without creating files. An independent
  write stayed intact while Fude saved the draft as a copy. Failed save and retry, and
  returning to the same query and row in 2,000 generated notes, passed.

### C25 · Bunsho · Find and return to a document

- [x] Start task 106 in OfficeHomeScreen and OfficeScreens. Show type and last location
  for recent documents. Reopen to the last valid page, slide or sheet. Let users remove
  a recent entry without deleting its file and reselect a document after a revoked grant.
- **Pass when** picker, generic content URI and Files open matching synthetic PDF, DOCX,
  XLSX and PPTX fixtures. Reopen slide two and the far corner of C8's wide sheet.
  Try a truncated deck and a corrupt file. Verify original hashes. Editing stays in 107.

- **Verified:** Office and Files unit tests, Office lint, both debug builds, A54 with
  synthetic picker responses and clean API 33 with DocumentsUI. PDF, DOCX, XLSX and
  PPTX opened via the picker, generic content URI and Files handoff. Page two, slide
  two and the far corner of the wide sheet reopened. The revoked-grant choice,
  damaged decks and removing a recent entry all kept generated source hashes intact.

### C26 · Music · Edit playlists without disrupting playback

- [x] Extend MusicScreens with playlist rename, reorder, multi-select removal and Undo.
  Distinguish editing a saved playlist from moving a track in the live queue. Preserve
  scoped C9 search and local playback without a configured server. See task 110.
- **Pass when** duplicate tracks can be moved independently. Shuffle 80 generated tracks,
  edit the source playlist during a scan of 1,200 more, then reopen. Current song, position,
  queue and saved order stay consistent. Test a removed source and media controls.

- **Verified:** Music and playback unit tests, Music lint/build, A54 and clean API 33.
  Shuffling 80 generated tracks with one repeated occurrence produced an 81-slot queue.
  While scanning 1,200 more tracks, moving only the duplicate, removing two entries with
  Undo, and renaming preserved the active song, playback progress, and exact queue.
  Reopen kept saved order, media-session controls paused/resumed the same queue, and a
  removed source left unavailable placeholders at their original queue indexes.

### C27 · Icons · Search the pack

- [x] Add search by bundled display name, a clear action, result count and tile details to
  IconPreview. Let users compare original and monochrome at launcher scale. Use the pack's
  own index without listing installed apps. Keep the C10 Look action optional.
- **Pass when** clearing search restores the previous position. Check a missing monochrome
  layer, 200% text, one spoken name per tile and Home absent, older or compatible. No
  preview action changes the applied pack.

- **Verified:** unit tests, lint, build, A54 and clean API 33 at app-only 200% text.
  Clearing search restored the prior grid position, tiles exposed one accessible name,
  and monochrome comparison either displayed the preview tint or explained why it
  showed the original. Synthetic absent, older and compatible Home states verified
  the optional Look action without changing the applied pack. No installed-app scan.

### C28 · Web · Manage a few private tabs

- [x] After task 112's engine checks, extend BrowserViewModel and BrowserTab with an
  in-memory tab switcher, new tab and close. Bound live sessions and explain the limit.
  Keep address edits, history and recovery scoped to each tab. Keep the debug-only gate.
- **Pass when** two bundled pages per tab retain distinct Back stacks across rotation.
  Reject a late callback from a closed tab. Retry one lost engine without revealing
  another tab's address. Closing the last tab and cold restart each give a blank start.

- **Verified:** Web standalone review commit `3a6176a`. ARM64 debug build,
  lint and 10 unit tests passed. Galaxy A54 and a clean Android 13 emulator
  used four offline pages. Both tabs kept separate Back histories and drafts
  through rotation; no fifth tab could be opened. Manual recovery stayed in
  the selected tab, a late closed-tab callback was discarded, and last-tab
  close and cold restart each started blank. The Web preview stays debug-only.

### C29 · Downloads · Choose a destination and resolve collisions

- [x] Extend DownloadDraft and DownloadQueue for task 113. Preview filename and destination,
  allow edits before enqueue and offer Keep both or Cancel on collision. Report actual
  completion separately from a failed export to a chosen folder. Never silently overwrite.
- **Pass when** a fixture backend covers a duplicate share, low storage, denial, offline
  retry, cancellation and restart. Check final bytes and C12's 500 idle jobs plus one active
  job. Offer Open and Share with Web absent. Keep browser handoff in task 114.

- **Verified:** Downloads standalone review commit `6fd431a`; APK, lint and
  10 unit tests. A54 and clean API 33 used an offline backend and synthetic SAF
  provider. Two identical shares queued once, filename edits were honored,
  Cancel left the original bytes untouched and Keep both wrote a separate
  matching file. Denial was reported separately from download completion, and
  choosing another folder did not transfer again. Low storage, offline Retry,
  cancellation, restart and generated Open/Share handoffs passed; only the
  active row was polled alongside 500 idle jobs. No live host or system picker
  was used by this fixture.

### C30 · Messages · Start a draft from shared text

- [x] Accept explicit plain text into ComposeMessageScreen. Preview incoming text and
  offer Replace, Append or Cancel when a draft exists. Keep the recipient unchanged.
  Reuse C13's memory-only draft and the explicit external composer action.
- **Pass when** delivery during rotation, two identical shares, oversized text, Cancel
  and a missing handler never silently lose or duplicate text. Cold start clears drafts.
  Test with synthetic text and a stub. No SMS role, inbox, contacts or actual send.

- **Verified:** Messages standalone review commit `0762fb2`; build, lint
  and eight unit tests passed. A54 and clean API 33 retained the share preview
  across rotation, appended identical deliveries once, and preserved the number
  on Replace, Cancel, oversized input and missing handler. The private stub
  received the exact synthetic compose intent. Nothing was sent. Both pending
  and accepted text cleared on cold start.

### C31 · Phone · Correct a pasted number

- [x] Let the user paste into the visible number field and edit a digit in place without
  clearing the whole number. Reuse C14 normalization for pasted and typed digits. Explain
  invalid input. Keep Delete and the explicit dialer handoff reachable.
- **Pass when** formatted fictional numbers, localized digits, misplaced pluses and multiline
  input produce a reviewed number or a clear error. Check rotation at 200% in landscape.
  No automatic clipboard read, history, contacts, default-role request or call. Stub all intents.

- **Verified:** Phone standalone review commit `7ec43e9`; eight JVM tests,
  lint and build. A54 and clean API 33 at app-only Persian 200% text checked
  format and localized digits, one in-place correction, misplaced plus and
  multiline errors, rotation, compact Delete, and a stub-only dialer handoff.
  The clean emulator exercised normal system paste with synthetic text. No
  contacts, history, actual call, or real-device clipboard access.

### C32 · Kakehashi · Find text in a long conversation

- [x] Add find-in-thread to the C15 reader with match count, previous, next and return
  to the original reading position. Search the current conversation locally. Never invoke
  a provider or tool for search. Retain selection and Jump to latest.
- **Pass when** a 300-message fake stream adds more matches without moving the reader.
  Check cancellation, rotation, no matches and switching threads. Compare layout cost
  against C15 before changing the rendering strategy.

- **Verified:** Kakehashi local review commit `a4b9c13`; lint, APK and
  164 JVM tests passed. A54 and clean API 33 ran offline 300-message streams,
  previous/next, no matches, cancellation, rotation, native selection, return
  to the original anchor, Jump to latest and a clean new conversation. Search
  never dispatched a provider or tool. A54 layout medians were 1.46 ms in the
  original C15 sample, 1.61 ms for the Find-closed rerun and 1.86 ms for the
  separate Find workload. Long frames and different scenarios limit comparison;
  no rendering migration was made.

### C33 · Nagikura · Drill into a report total

- [x] Connect a report category to its matching transaction list, preserving account,
  currency, date range and calendar. Show active filters and a clear return to the chart.
  Reuse C16's background filtering, editor guards and lock policy. Follow its bilingual rules.
- **Pass when** a synthetic 10,000-row ledger reconciles the visible rows to the chosen total
  in both calendars. Check transfers, excluded records and separate currencies. Edit once,
  go Back, lock and replace the test ledger. Old results must never reappear.

- **Verified:** Nagikura local review commit `d7d5a57`; APK, lint and
  59 JVM tests. A54 and clean API 33 used 10,000 encrypted fictional ledger
  entries in Gregorian and Jalali. Category totals reconciled to their exact
  rows, with account, currency, date, uncategorized and transfer exclusions.
  A guarded edit and Back preserved the updated report; the lock and a
  synthetic backup replacement cleared prior detail and stale rows.

### C34 · Scrollback · Hand off a faster Notes regression check

- [ ] Maintainer only. Keep Scrollback read-only here. Supply the C17 fixture and a test
  plan for keyed lazy rows, background search and restoration of the exact query and
  scroll anchor after the editor closes. Keep the independent release path.
- **Pass when** the maintainer compares three entries per build on the same device, reports
  time to first real row, checks the query again after settling and verifies unchanged bytes.
  Separate cached returns from fresh scans. Do not mark a source fix from baseline timings.

- **Handoff delivered; maintainer comparison pending.** The
  Scrollback-C34-maintainer-handoff archive contains the unchanged C17 fixture,
  runnable benchmark, worksheet, parser tests and a proposal for keyed rows,
  background search and stable query/anchor restoration. No Scrollback source
  or release changed.
- **Baseline only (0.16.1, commit `6a0b91a`):** Three entries on the Galaxy A54
  and three on clean API 33, same no-permission fixture APK. Fresh medians were
  14,807 and 11,427 ms; same-container re-entry medians were 8,606 and 7,343 ms.
  All six settled editor returns lost the filter and the visible anchor; all
  2,000 generated notes matched their original bytes. Do not mark the
  maintainer's candidate as verified until it is measured on the same device.

## Integration checks

These checks belong to a separate integration request. Complete each app independently.
Follow the [distribution contract](../STANDALONE_REPOS.md) and record exact revisions.

- [ ] **I1 · Reconcile reviewed sources.** Check C1–C10 against the hub one app at a time.
  Carry over tests, resources and manifest changes. Include C3's core:files copy logic,
  C9's core:media search and C10's Home Look route. Retest other users of shared code.
  Keep C11–C14 outside the existing signed catalog. C15–C17 have independent owners.
- [ ] **I2 · Check standalone use.** On a clean test profile, install only the app under
  test. Exercise its primary action offline with a generated fixture and no Home installed.
  Then check Home alone, the pair together, older or missing companions and revoked grants.
  No blank launch, forced setup, silent data loss or duplicate handoff.
- [ ] **I3 · Check upgrades.** Under the separate release workflow, verify package IDs,
  increasing version codes, signing continuity, provider authorities, hashes and catalog
  filenames. On a disposable profile test an in-place upgrade over the previous release
  with fictional data. Keep the owner's daily installation untouched. See task 123.

## Common checks for each request

1. Read the relevant source, tests, previous C or H evidence and [roadmap](../../tasks/PROGRESS.md).
   Run the original failure case before and after. Add a focused test for the new behavior.
   Keep the review ID and any broader phase task separate when recording progress.
2. In the owning checkout run the module checks below. Set MODULE to the Gradle
   path from the [build table](../testing/family-final.md), including the leading colon.

   ```bash
   MODULE=:launcher
   ./gradlew --console=plain "$MODULE:assembleDebug" "$MODULE:testDebugUnitTest" "$MODULE:lintDebug"
   ```

   For Home also run `:launcher-core:test` and affected Voice tests. For a shared library
   run its unit tests and rebuild all affected consumers. Run the repo's privacy guard.
3. Verify on an isolated A54 build first when available, then a disposable emulator. Use
   synthetic fixtures and fake peers, servers, communication handlers and accounts. Check
   rotation, Back, cancellation, restart, 320 dp width, 200% text, RTL and spoken labels.
   Report exact build, fixture size, observed result and any untested path. Never use daily
   content, live calls or messages, credentials or real transfers for these checks.
