# Home 0.1.1 release review

## Scope

Reviewed the Home changes between v0.1.0 and the H6 close on main. This
cut adds release versioning, documentation, and the voice-import toast
resource lookup fix to that branch. Private preview-only layouts, widgets
and other features are not part of this cut.
No companion-app source or binary is updated.

## Review checks

- Home and Voice intents stay distinct. Home clears transient navigation,
  including picker drafts, while outstanding activity result handlers
  are owned above those destinations.
- Home widget scrolling does not share the drawer's nested-scroll region.
  The drawer's drag anchors remain outside keyboard padding, and the
  letter rail has bounded accessibility actions and an all-letters picker.
- Icon cache keys include package revisions by profile and pack revision.
  Bitmap output and cache bytes are bounded. A missing dock app can be
  replaced without treating a disabled or paused-profile app as removed.
- Dock moves and replacements explain the consequences before writing, and
  recheck the proposed source and destination in the settings transaction.
- Setup, Apps and Settings share the Activity-owned installer queue.
  Missing terminal install results do not count as success. Licence
  assets are read away from the UI thread.

## Release gates

Run the launcher, launcher-core and updater unit tests and
`./gradlew :launcher:lintDebug` before signing a minified Home build with
the existing certificate. Release lintVital does not replace debug lint. Validate the package ID, version
code, native libraries, permissions, baseline profile and APK digests.
Carry the earlier catalogue, already published companion APKs, and LGPL
notice forward by verified digest. Upload to a draft and compare its
complete asset inventory before it becomes the public latest release.

Exercise the signed public-version upgrade and the basic Home, drawer,
onboarding and licence screens on a disposable Android device. This is
not renewed device validation of every companion app or a claim of fresh
A54 performance measurements.
