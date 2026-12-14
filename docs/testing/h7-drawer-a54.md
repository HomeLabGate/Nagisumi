# H7 drawer measurements on the Galaxy A54

14 December 2026 · [Home follow-up](../handoffs/family-review-2026-12-14.md)

## Setup

SM-A546E, Android 17, 1080 × 2340, 120 Hz mode, AC power, battery saver off.
Wireless ADB. Standard Home, unchanged wallpaper and installed app set. The daily Home
role remained with the release package. The arm64 debug builds used version code 10,
`-Pnagisumi.skipNative=true`, separate QA IDs, account providers and suite permissions,
and no HOME category. No signed-release or native dictation measurement is implied.

Both revisions had identical temporary trace sections around grid measurement, window
attribute writes and the settled-state effect. Perfetto captured gfx, view, input, wm and
FrameTimeline. Traces stayed local. Start the QA activity explicitly and wait for idle.
On each fresh install the first swipe failed to produce an open settle and Back rendered
zero frames. Exclude these startup attempts from gesture comparisons.

## Traces

A 350 ms swipe from (540, 1700) to (540, 500), Back, a second open, a tap in search,
then a 400 ms downward swipe from (540, 610) to (540, 1760). Times in ms from trace
start, measured at input dispatch and the settled-state effect. One valid trace per build.

| Build | Up → open | Back → closed | Down → closed | Keyboard after down |
| --- | --- | --- | --- | --- |
| 2129cc5 | 159 → 1311 | 1612 → 2446 | 5290 → 6496 | Still visible |
| 12c4c4e | 133 → 1279 | 1522 → 2372 | 5097 → 6313 | Hidden |

- Neither first open measured the grid. The first grid measure after Back took 2.32 ms
  and 2.17 ms respectively. The phone reported cross-window blur disabled and neither
  trace recorded a blur write. Blur-enabled performance remains unknown.
- Across the open gesture, Compose positioned callbacks fell from 173.5 to 35.4 ms
  total. Semantics checks took 94.2 and 113.3 ms total. Several FrameTimeline app
  deadline misses overlapped semantics work, including at patch settle. Overlap alone
  cannot establish cause. Preserve accessibility throughout motion.
- From the downward swipe through two seconds later, baseline measured the grid once
  (2.1 ms) while leaving the IME visible. The patch measured it six times (100.1 ms
  total, 45.7 ms peak) as the IME went away. This is a separate cost from normal Back.
  Repeat with a populated query before changing inset handling.

## Warm measurements

Discard five cycles per package. Alternate baseline then patch for three pairs of five
cycles each. Check QA focus before each input, wait 850 ms after each gesture and reset
package gfxinfo separately before each swipe and Back. This includes per-gesture sampling
overhead and differs from earlier whole-loop runs. Each cell gives missed deadlines over
frames, then median per-gesture p50/p90/p95/p99 in ms. Use gfxinfo consistently here.
FrameTimeline's app deadline classification is a separate metric.

| Pair | Build | Open | Back |
| --- | --- | --- | --- |
| 1 | 2129cc5 | 84/591 · 12/19/24/26 | 22/482 · 10/14/16/21 |
| 1 | 12c4c4e | 70/618 · 11/17/20/25 | 26/474 · 9/14/17/28 |
| 2 | 2129cc5 | 61/608 · 12/18/21/25 | 23/485 · 10/13/16/19 |
| 2 | 12c4c4e | 68/620 · 11/17/19/23 | 23/477 · 9/13/16/26 |
| 3 | 2129cc5 | 59/613 · 12/18/21/25 | 18/485 · 10/14/17/22 |
| 3 | 12c4c4e | 68/613 · 11/17/20/24 | 16/480 · 9/13/15/25 |

Battery temperature ranged from 34.4 to 34.6 °C. Baseline and patch missed 204/1812
(11.26%) and 206/1851 (11.13%) on open, 63/1452 (4.34%) and 65/1431 (4.54%) on Back.
The pooled rates are close. Opening missed more deadlines in the last two patch runs.

## Single-variable experiment

Reuse the drawer's press-time bounds lookup for occupied dock slots in 12c4c4e.
Run the same alternating series with a fresh baseline measurement at 34.8–35.0 °C.

| Pair | Build | Open | Back |
| --- | --- | --- | --- |
| 1 | 2129cc5 | 67/607 · 12/17/20/23 | 16/490 · 10/13/15/21 |
| 1 | Dock | 89/587 · 11/20/22/26 | 33/464 · 10/14/16/29 |
| 2 | 2129cc5 | 50/618 · 11/17/19/23 | 12/479 · 10/13/15/20 |
| 2 | Dock | 72/607 · 11/18/21/27 | 22/474 · 9/13/15/29 |
| 3 | 2129cc5 | 62/609 · 12/18/20/25 | 16/490 · 10/13/15/20 |
| 3 | Dock | 65/621 · 11/17/19/26 | 19/473 · 9/13/16/28 |

Discarded. The candidate lost both gestures in every pair against 2129cc5. The baseline
had more warmup, so these numbers cannot isolate the dock change's cost versus 12c4c4e.
Keep H7 open for a repeatable improvement. Tasks 119 and 121 remain open.

## Interaction and build checks

- 12c4c4e passed a slow 850 ms upward swipe and a rapid reopen after Back. The drawer's
  Open settings action appeared once in the accessibility tree in both cases. This
  checks visibility only. TalkBack order, reduced motion and large text remain unverified.
- The handoff's debug assembly and JVM checks passed offline with native ASR skipped.
  Gradle reused current results for 187 tests with no failures or skips. Gallery and
  Music had no app-level test sources.
- Searching for Voice Bench showed two QA entries. With the baseline task already
  running, tapping the first result surfaced baseline MainActivity. Retrying after
  reinstalling both clean QA builds opened qabase VoiceBenchActivity and hid the IME.
  Cold target launch passed. Warm duplicate-label launch remains inconclusive.
- Left both isolated QA packages installed at the pinned sources without trace markers
  or the dock experiment. Returned to the original daily Home and verified the role.

## Follow-up · search dismissal on 14 December

Both QA packages used 12c4c4e in this follow-up. The control used the original code.
Test one change at a time on the same A54 with AC power and cross-window blur off.
Discard the first cycle after installation. Check QA focus before each gesture and
keyboard visibility before and after swipe dismissal. Use a synthetic no-match query
and then a blank field. Sample each gesture separately with gfxinfo. Reverse the
order of the middle pair. These short debug comparisons are exploratory.

Each cell gives missed deadlines over frames and the median of per-run p99 in ms.

| Experiment | Open | Back | Filled swipe | Blank swipe |
| --- | --- | --- | --- | --- |
| Control, six cycles | 85/729 · 24 | 17/572 · 23 | 111/861 · 129 | 98/890 · 83 |
| Ignore IME insets once closed | 76/738 · 24 | 21/565 · 26 | 87/951 · 175 | 92/978 · 85 |
| Control, three cycles | 34/375 · 22 | 6/284 · 20 | 39/455 · 117 | 53/453 · 69 |
| Keep unplaced grid during search | 45/363 · 25 | 7/284 · 22 | 47/430 · 101 | 50/428 · 105 |

Perfetto measured the 1.2 seconds after clearing focus. The first experiment cut
blank-field grid measurement from 86.1 ms over six passes to 2.2 ms in one pass.
With a query it concentrated 152.8 ms over four passes into one 137.5 ms pass.
The longest UI frame in the next 600 ms rose from 168 to 254 ms. Reject this change
despite the lower overall missed count. Temperature ranged from 35.7 to 36.0 °C.

Keeping the grid composed but skipping measurement and placement while filtering
still cost 99.4 ms after populated search versus 106.0 ms in its control trace.
The control had more warmup. Temperature ranged from 36.2 to 36.5 °C. Reopening
cleared the query, filtered search exposed five clickable nodes versus 36 initially,
and rapid reopen passed. The duplicate Voice Bench target again surfaced the other
QA MainActivity. Exact warm launch remains unresolved. Reject this change too.

Both original QA APKs were restored and verified by SHA-256. No motion change shipped.
For the next pass, trace the first swipe after install separately from warmed gestures.
Check whether input reaches the draggable before the first complete grid layout.

### Repeat the functional check

Use an unlocked SM-A546E at 1080 × 2340 in portrait with the release launcher holding
Home. Start an isolated QA build on its standard desktop with setup complete, keyboard
auto-open off and no overlays. Leave the phone untouched during the check. For example,
with ANDROID_SERIAL set to the device selected in ADB, run the following from the hub.

```bash
python3 scripts/check-drawer-a54.py "$ANDROID_SERIAL" qapatch
```

The check uses only the two QA names, requires foreground focus, checks the search
field before typing and never submits the synthetic query. It reads the accessibility
tree in memory. An exit other than zero invalidates the run including printed rows.
Tree inspection adds idle time between gestures, so compare only like runs.

On restored 12c4c4e the check rejected a first swipe that rendered 75 frames but
left the drawer closed. The warm retry passed open, Back, filled and blank keyboard
dismissal and clean reopen. It refused input on daily Home. The original 2129cc5
build is expected to fail keyboard dismissal. No TalkBack or native voice sign-off.

## First swipe and grid reconstruction fix · 14 December

The Galaxy A54 received the full 1,200 px gesture. On the instrumented control, the
drawer moved 1,159 px on the first attempt and 1,059 px on the second. Both stopped
short of the 1,170 px threshold and settled closed. The first press arrived after
startup with the grid already laid out. A low frame count alone did not explain it.

The fix observes release before Compose settles the drag. Only a single pointer that
started on closed Home, moved the sheet and travelled at least halfway can contribute
the final upward delta while the sheet is still short of halfway. It consumes no
events and leaves the existing fling and distance settings intact. In the first
patched trace, the offset changed from 1,188 to 1,161 on release, crossing halfway.
Four instrumented QA updates with this fix each opened on the first and second swipes.
The final upward deltas on the first attempts were 27, 106, 198 and 757 px.

The drawer now reserves keyboard space at the end of the scrollable grid. Search
keeps the grid composed but skips its layout while results are shown. The grid and
letter index use the keyboard animation target. The desktop ignores keyboard resizing
on the clock page and keeps safe drawing insets on the widgets page.

### Grid measurement in Perfetto

Same A54, same QA slot, debug arm64 with native ASR skipped, existing onboarding
state and unchanged Home role. These were in-place updates. Start the QA activity,
wait eight seconds and send the original swipe with no warmup. After two swipe/Back
cycles, capture populated and empty query dismissals as separate gestures. Measure
the grid in the 1.2 seconds following the focus-clear marker. Each cell gives
measurement count, total ms and longest pass in ms. One trace per variant.

| Build | Filled | Blank |
| --- | --- | --- |
| Original 3e48d8b | 3 / 196.35 / 94.90 | 5 / 94.09 / 43.62 |
| Retained grid with live keyboard content padding and release fix | 14 / 32.62 / 2.61 | 15 / 31.11 / 2.76 |
| Use final keyboard bounds for the grid | 2 / 5.19 / 2.60 | 2 / 4.75 / 2.38 |
| Also use final bounds for the index | 2 / 5.56 / 2.83 | 2 / 7.15 / 4.17 |
| Also keep the desktop still | 2 / 6.35 / 3.43 | 2 / 6.20 / 3.12 |

In the 750 ms after populated search closed, the last change reduced Compose
measure-and-layout calls from 24 to 3 and their total from 184.4 to 48.4 ms.
Grid sections are nested within that work. These figures do not measure launch
latency or total gesture duration. Cold frames could still be very slow.

### Uninstrumented debug check

Used the same qapatch package slot, original APK first and then the final QA APK.
Discard the first cycle and report the next three. Each cycle measured open, Back,
filled swipe and blank swipe in that order. Each cell gives gfxinfo missed deadlines
over frames and median per-gesture p50/p90/p95/p99 in ms.

| Gesture | Original | Final |
| --- | --- | --- |
| Up | 59/341 · 11/21/25/29 | 62/348 · 12/21/24/27 |
| Back | 22/273 · 10/17/18/28 | 16/276 · 10/16/18/28 |
| Filled search swipe | 67/394 · 10/21/34/150 | 43/489 · 10/16/19/73 |
| Blank search swipe | 56/421 · 12/20/30/105 | 51/482 · 11/17/22/27 |

The original first swipe left zero Back frames. On the final build, the first swipe
rendered 40 frames with 26 misses and Back rendered 65. It opened but still stuttered.
Battery temperature rose from 36.5 to 36.9 °C. The ordinary open miss share rose
slightly in this small sequential sample. Do not claim a general motion improvement
or release readiness from the keyboard results.

The updated A54 check passed with the final APK. Short slow drag stayed closed,
long slow drag opened, rapid Back and reopen worked, and search dismissed without
a stale query. The index bottom moved from 2301 to 1349 px with the keyboard and
returned after dismissal. The index was absent while filtering. Selecting the
synthetic Voice Bench result opened the matching QA activity and hid the keyboard.
These checks cover the accessibility tree, not spoken TalkBack order. The earlier
duplicate-label warm task ambiguity was not independently resolved.

Both hub verification commands passed with native ASR skipped. 189 JVM tests passed,
including release-position regression cases. Gallery and Music still had no app-level
test sources. The normal incremental build passed again after a clean launcher rebuild.

Reversed the APK order for an open/Back-only comparison. Discarded three cycles
after each update and measured five at 37.0 °C. The final APK missed 92/587 on open
and 26/464 on Back, versus the original's 97/573 and 34/456. Median p99 was 28/26 ms
versus 30/30 ms. Ordinary open results were mixed across the two comparisons.
The broader H7 smoothness gate remains open. Restored the original QA APK, checked
its SHA-256 and verified daily Home was foreground and still held the Home role.

## Process-cold drawer accessibility experiment · 14 December

Compared the exact `1e69574` source with one change: keep the precomposed drawer
grid drawn, but do not publish the offscreen or still-entering drawer's
accessibility descendants until open settle. No changes to gestures, search
layout, keyboard insets, artwork or animation timing. The search field already
waits for open settle before accepting input.

A54, wireless ADB, same test-only package and data, arm64 debug APK with native
ASR skipped. Four process-cold starts per build, in candidate/control order
twice with two starts per block. Wait eight seconds after activity launch; then
run the same 350 ms swipe and Back once cold and once warm. Reset package gfxinfo
per gesture. No hierarchy dump while preparing or measuring those four gestures;
Back must leave the test activity focused. Battery 35.9–36.0 °C.

| Gesture | Control misses / frames | Candidate misses / frames | Median p99, control → candidate | Frames >33.3 ms, control → candidate |
| --- | ---: | ---: | ---: | ---: |
| Cold open | 103 / 177 | 123 / 278 | 95 → 87 ms | 86 → 83 |
| Cold Back | 84 / 267 | 74 / 270 | 61 → 65 ms | 39 → 33 |
| Warm open | 117 / 364 | 89 / 434 | 44 → 41 ms | 57 → 28 |
| Warm Back | 53 / 335 | 52 / 333 | 40 → 40 ms | 8 → 8 |

After the first input event (1.2-second window), one Perfetto trace per build
showed Compose semantics checks dropping from 313.7 to 155.1 ms total and
semantics bounds updates from 258.3 to 173.0 ms. These are slice durations, not
end-to-end savings. The candidate rendered more cold-open frames, so the lower
miss fraction alone does not prove the cold animation is consistently smooth.
The clearest gain is normal repeat opening; cold opens still produce long frames.

The candidate passed the A54 drawer open, Back, populated and blank search
dismissal, index visibility and clean reopen check. The two launcher JVM
suites passed 90 tests. The accessibility tree was checked after settle;
spoken TalkBack order, reduced motion and native voice were not verified.

As a diagnostic only, force-compiling the unchanged QA APK with Android's
`speed` mode did not eliminate the cold stalls: two cold opens missed 40/60
frames and had p99 readings of 150 and 93 ms at 36.3 °C. This is not a matched
release build or proof about launch-time profile coverage. The compilation
experiment was limited to the QA package.

A separate incremental experiment also pruned the covered desktop's
accessibility children. At 36.3–36.4 °C it still had long cold-open frames
(62/168 misses, p99 133 and 93 ms); drawer-only control in that
short follow-up had 63/133 misses, p99 81 and 93 ms. Do not stack it
on the retained candidate. The original QA APK was restored and verified by
SHA-256, with the original daily Home role and activity intact.

Keep H7, 119 and 121 open. Do not promote this experiment to the signed daily
build until cold motion and spoken accessibility are verified on a release-like
QA build. Raw traces, on-device hierarchies and device identifiers are not
included in this note.

## Release-like comparison · 14 December

**Decision:** Keep the current H7 source at `1e69574`. Do not carry the
experimental drawer semantics change into the signed preview. The serious,
repeatable cold stutter from the debug benchmark did not reproduce on the
optimized control. The semantics candidate saves some accessibility processing,
but did not produce a repeatable release-mode responsiveness advantage.

### Research and setup

- [Android's benchmark guidance](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview)
  calls for a non-debuggable, preferably minified target. The earlier tests used
  a debug APK, which made the result useful for diagnosis but not a release gate.
- [ProfileInstaller guidance](https://developer.android.com/topic/performance/baselineprofiles/manually-create-measure)
  documents a manual profile install and `speed-profile` compilation. Test both
  builds in this mode and also test ordinary sideloads without forcing either step.
- [Perfetto FrameTimeline](https://perfetto.dev/docs/data-sources/frametimeline)
  separates app deadline misses from compositor scheduling. These counts are
  not interchangeable with `gfxinfo` missed deadlines.
- [AOSP shell swipe implementation](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/input/InputShellCommand.java)
  waits for motion event processing; the repeatable synthetic swipe is not a
  substitute for judging the feel with a finger.

Same Galaxy A54 and same test-only package, signer, settings, wallpaper and Home
role throughout. Install and benchmark only the profileable, minified,
non-debuggable arm64 QA variants of `1e69574` and `90acd1a3`, with native
ASR skipped in both. Both carried the embedded baseline profile and confirmed
successful profile installation in the compiled tests. On each QA process
start, wait either two or eight seconds, then run swipe up and Back once cold
and once again warm. Reset package counters independently per gesture. No
hierarchy polling during the measured swipes. The ordinary sideloads ran
candidate → control → candidate; their first open included a separate trace.

### Results

| Build and condition | Cold-open misses / frames | Cold-open per-run p99 | Cold-open frames >33.3 ms | Warm-open misses / frames |
| --- | ---: | --- | ---: | ---: |
| Debug control, previous session | 103 / 177 | 95 ms median | 86 | 117 / 364 |
| Release-like control, profile compiled | 7 / 526 | 22, 14, 22, 16 ms | 0 | 6 / 537 |
| Release-like candidate, profile compiled | 7 / 508 | 200, 16, 12, 14 ms | 3 | 11 / 530 |
| Release-like control, ordinary sideload | 19 / 383 | 36, 17, 18 ms | 1 | 6 / 265 |
| Release-like candidate, ordinary sideloads | 41 / 765 | 28, 22, 25, 34, 19, 20 ms | 3 | 9 / 531 |

The ordinary-sideload cold rows include each first-after-update trace; the
profile-compiled rows exclude the additional trace run. The candidate's one
profile-compiled outlier occurred on its first recorded open after update.
An ordinary-sideload control first swipe had one ~39 ms frame; the following
process-cold opens peaked below 19 ms in the recorded framestats. This is not
a claim of zero dropped frames. One optimized trace per variant showed
semantics check totals of 35.2 ms for the control and 6.0 ms for the candidate,
but broadly smooth app frames in both; the candidate also had more on-time
frames tagged Buffer Stuffing. Retain the control rather than claiming this
change fixes a release problem or changing accessibility behavior unnecessarily.

The phone's real daily Home is still its earlier shared-dock build and was not
updated. QA measurements do not sign off the installed daily build, spoken
TalkBack, cross-window blur or native dictation. Keep broader tasks 119 and 121
open.


On the chosen release-like control, short slow drag stayed closed, long slow
drag opened, and rapid Back/reopen worked. Search, index visibility and keyboard
dismissal with both a blank field and a synthetic populated query passed.
The original QA APK bytes and daily Home role/activity were verified after
the tests. No external app launch or spoken screen-reader test was run here.
