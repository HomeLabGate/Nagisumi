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
