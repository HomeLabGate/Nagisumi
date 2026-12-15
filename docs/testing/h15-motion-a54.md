# H15 motion measurements on Galaxy A54

15 December 2026 · [Home follow-up](../handoffs/family-features.md#h15--check-the-feel-of-both-modes)

- Baseline source: `c8c732b` (public v0.1.2). Candidate: `bd85de9` (H8–H14).
  Both were separate non-debuggable, release-type QA builds signed with the same
  disposable key. They used the real launcher entry point, the same synthetic 45-app
  catalog, and a fictional target activity. Native ASR was skipped in both, and
  neither QA package had the Home role. These are not official release binaries.
- A54 Android 17, USB ADB, portrait 1080 × 2340, battery saver off, animator scale 1.
  Public Home role and settings were unchanged. Both test packages were removed after
  the comparison. No personal app names, screenshots, or raw logs were kept.
- After one functional smoke loop per build, measured a cold process start and first
  Standard drawer open per build, then three warm pairs in base/next, next/base,
  base/next order. Cold means force-stopped process with OS caches left intact,
  not first ever install. As in [H7](h7-drawer-a54.md), gestures were measured
  separately using reset/snapshot from `dumpsys gfxinfo` and actual UI state checks.
  These are deadline counts and frame times, not input-to-settle latency. Navigation
  checks did not change the system’s refresh, blur, or accessibility settings.

## Cold process

Activity start (`am start -W` TotalTime) was 707 ms baseline and 592 ms candidate.
One cold sample per build is not enough to claim a startup gain.

| Standard operation | Baseline | Candidate |
| --- | --- | --- |
| Standard drawer open | 5/129 · 17 ms | 3/132 · 17 ms |
| Standard drawer Back | 3/94 · 20 ms | 2/98 · 19 ms |
| Keyboard dismissal | 1/21 · 16 ms | 2/20 · 40 ms |
| Fictional app launch | 5/49 · 57 ms | 4/50 · 57 ms |
| Back from fictional app | 3/4 · 73 ms | 3/4 · 73 ms |

## Three warm runs per build

Cells show missed deadlines / total frames · p99 per run.

| Operation | Build | Pair 1 | Pair 2 | Pair 3 | Pooled misses | Median p99 |
| --- | --- | --- | --- | --- | --- | --- |
| Standard drawer open | Baseline | 5/129 · 16 ms | 10/123 · 14 ms | 2/133 · 11 ms | 17/385 (4.4%) | 14 ms |
| Standard drawer open | Candidate | 1/133 · 13 ms | 4/131 · 11 ms | 7/129 · 12 ms | 12/393 (3.1%) | 12 ms |
| Standard drawer Back | Baseline | 3/95 · 20 ms | 3/98 · 18 ms | 1/95 · 17 ms | 7/288 (2.4%) | 18 ms |
| Standard drawer Back | Candidate | 1/96 · 19 ms | 3/95 · 17 ms | 2/95 · 22 ms | 6/286 (2.1%) | 19 ms |
| Keyboard dismissal | Baseline | 1/21 · 21 ms | 0/21 · 16 ms | 1/21 · 22 ms | 2/63 (3.2%) | 21 ms |
| Keyboard dismissal | Candidate | 1/21 · 18 ms | 1/23 · 19 ms | 1/21 · 19 ms | 3/65 (4.6%) | 19 ms |
| Fictional app launch | Baseline | 3/47 · 46 ms | 5/48 · 61 ms | 3/50 · 61 ms | 11/145 (7.6%) | 61 ms |
| Fictional app launch | Candidate | 3/53 · 65 ms | 5/48 · 69 ms | 2/49 · 61 ms | 10/150 (6.7%) | 65 ms |
| Back from fictional app | Baseline | 3/4 · 81 ms | 4/4 · 81 ms | 3/4 · 57 ms | 10/12 (83.3%) | 81 ms |
| Back from fictional app | Candidate | 4/4 · 61 ms | 3/4 · 61 ms | 3/4 · 38 ms | 10/12 (83.3%) | 61 ms |
| Simple Home page change | Baseline | Not in baseline | — | — | — | — |
| Simple Home page change | Candidate | 5/88 · 40 ms | 6/87 · 31 ms | 6/88 · 32 ms | 17/263 (6.5%) | 32 ms |
| Simple Home folder open | Baseline | Not in baseline | — | — | — | — |
| Simple Home folder open | Candidate | 11/101 · 93 ms | 8/103 · 93 ms | 6/104 · 85 ms | 25/308 (8.1%) | 93 ms |
| Simple Home local search | Baseline | Not in baseline | — | — | — | — |
| Simple Home local search | Candidate | 1/56 · 32 ms | 2/56 · 16 ms | 1/57 · 18 ms | 4/169 (2.4%) | 18 ms |

## Interpretation and remaining checks

- Warm Standard drawer openings missed fewer frames overall on the candidate, but
  the direction reversed in pair three. Back and keyboard dismissal were close in
  this small sample. Launch p99 was somewhat higher on the candidate; misses were
  close and this synthetic transition is not a claim about launching real apps.
  Back-from-target recorded only four frames each time; do not infer smoothness
  from those percentiles.
- Simple Home paging, folders and the local-search overlay do not have comparable
  paths in the baseline. Candidate folder-open tails were 85–93 ms across all
  three runs. The repeatability flags an interaction to trace separately rather
  than a measured regression against the baseline. Do not sign off task 119 on
  this evidence alone.
- Clean Android 13 emulator after A54: a short interrupted drawer swipe stayed
  closed; a full swipe opened and Back dismissed; Simple Home moved one page.
  The disposable emulator had Remove animations and window blur disabled, exercising
  the opaque-fallback configuration. Blur-enabled performance was not measured.
- Accessibility labels and actions were checked through the hierarchy; spoken
  TalkBack output was not verified. Keep that H15 check and broader tasks 119 and
  121 open, including native voice and release upgrade verification.

## Folder-opening follow-up

The folder opens in the existing Home window instead of attaching a separate
Material bottom-sheet window. Editing still uses the shared modal. The folder pane
has its own accessibility title, keeps background Home controls out of the hierarchy
while open, and skips entry motion when Remove animations is set.

On the same USB A54, repeated the two-member synthetic folder case on matched
non-debuggable builds. Warm order alternated over five pairs, with one cold
process sample per variant. Each cell is missed deadlines / frames · p99.

| Run | Separate window | In-window sheet |
| --- | --- | --- |
| Cold | 31/77 · 125 ms | 3/42 · 57 ms |
| Warm 1 | 9/101 · 81 ms | 4/48 · 40 ms |
| Warm 2 | 10/102 · 81 ms | 6/47 · 31 ms |
| Warm 3 | 15/98 · 77 ms | 4/48 · 34 ms |
| Warm 4 | 13/96 · 113 ms | 4/48 · 36 ms |
| Warm 5 | 10/100 · 89 ms | 4/48 · 36 ms |

Warm pooled misses fell from 57/497 (11.5%) to 22/239 (9.2%), and the
median of the five p99s fell from 81 ms to 36 ms. The entry duration and
window arrangement changed together; the data does not isolate those two effects.
A single cold sample per variant is not a startup benchmark.

On the A54 and a clean Android 13 emulator with reduced motion, verified accessibility
isolation, Tab, Edit/Cancel, system Back, outside tap, swipe-down dismissal and
launch/return to the grid. Unit tests, lint and privacy checks passed. QA packages were
removed and Standard Home remained the phone's default. Spoken TalkBack remains a
separate unverified check.
