# Daily launcher candidate

## Scope

- Finish the desktop-to-drawer interaction first, then the suite's navigation transitions.
  Use Compose Animation, already in the stack, rather than an extra engine. See
  [Android Developers: animation performance](https://developer.android.com/agents/skills/jetpack-compose/jetpack-compose-performance/references/animation).
- Use one low-priority worker on the laptop. Keep motion QA separate from a native-voice build,
  and keep a native-voice build separate from an owner-approved, signed public release.
- The first installable daily candidate needs a persistent, backed-up signer for Home and
  suite packages. Do not remove existing debug apps or change the default launcher during QA.
- Browser/Downloads icon art is ready; those apps, Shizuku browsing, and the ROM remain
  independent development tasks, not prerequisites for a usable Home.

## Public-readiness gate

Before changing visibility, review reachable history including historical branches, assets,
conversations/attachments, workflows and runner settings; remove private data rather than
assuming the current tree is the whole publication. Confirm notices and source attribution,
pin release and practical recovery checks, and test signing and installs. The public anonymous
catalog needs a published release with its signed APKs; changing visibility alone does not
make updates work.

Keep this draft private until those gates are satisfied.

## A54 motion QA (Home)

A native ARM64 test APK opened the drawer with a swipe, accepted a fictional search, returned to
Home via Back, and completed five repeat cycles without changing the default launcher. The test
APK was removed. A single Android frame-stat run reported 626 frames, 146 janky frames (23.3%),
and a 27 ms 90th percentile; there is no matched before/after baseline. This is functional evidence,
not a fluidity claim. Profile the drawer on a signed release before calling motion final.

The A54 also has existing debug APKs declaring the old suite signature permission. Stable builds
use a separate signature permission name so they can be installed alongside debug builds without
allowing debug and release suites to share privileged access. Package IDs are unchanged.
