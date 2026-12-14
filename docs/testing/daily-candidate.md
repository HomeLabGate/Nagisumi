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
