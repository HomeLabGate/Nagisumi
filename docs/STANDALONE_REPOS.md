# Standalone Nagisumi app repositories

Keep `HomeLabGate/Nagisumi` as the Android Home and Voice project and the signed suite
release hub. Give apps independent source and issue trackers in stages. A source split must
not require users to uninstall, sign in again, or leave their current release channel.

## Extraction order

| First | Why | Preserve |
| --- | --- | --- |
| [Downloads](https://github.com/HomeLabGate/Nagisumi-Downloads) (public pilot) | New app; only the leaf design module is shared | App ID, GPL notice, pinned source of the design components |
| Icons, then Wallpapers | No project-library dependencies | Existing package IDs, resource APIs, and wallpaper provider and signature permission |
| Web | Standalone shape, but still a GeckoView prototype | Package identity, pinned engine and security review |
| Notes, Nearby, Gallery, Feed, Files, Office, Music, Player | All depend on common suite contracts; several also depend on Files, Media, Servers and Playback | Module versions, public contracts, data locations, signing identity |
| Home and Voice | Home owns discovery, the compatibility catalog and Voice's native engine | Keep them in this repo for now |

The [repository directory](APP_REPOSITORIES.md) lists the independent source snapshots.
The original modules remain in the release hub so the current signed updater keeps working. Nagikura, Scrollback and Kakehashi already have their own repositories and do not
need to be extracted from the suite.

## Shared code

The design module is a leaf and does not have a published AAR. For the first pilot, pin its
source to the public v0.1.0 tag, record the source revision and keep its license and notices.
Don't clone or publish personal server configuration, build caches, signer files, or the
owner's raw artwork. When two or more apps need shared changes, version the shared code or
publish it as a small set of Android libraries instead of maintaining independent copies.

Home companion apps share `core:common`, `core:contracts`, `core:crash` and `core:design`.
In particular, even Notes reaches Media and Servers through Files. Extracting an individual
`apps/` directory without those dependencies will not produce a buildable app.

## Release compatibility

- Keep the production package IDs, content-provider authorities and signature permissions.
  Debug variants should be isolated, not a reason to change production identities.
- Reuse the existing suite signing certificate and increase version codes monotonically.
  Keep the signing material in the owner's local release workflow, not in the new repos.
- The currently shipped launcher resolves catalog asset **filenames** against assets in the
  **same HomeLabGate/Nagisumi release**. Keep mirroring signed companion APKs there, with
  the version-1 `catalog.json` and `SHA256SUMS`. A release in a new repo is not automatically
  an update source for v0.1.0.
- Keep standalone builds, lint and unit tests independent, then verify signature and hash,
  update over the preceding public APK on a test device, and verify the legacy Home catalog
  before retiring any old module build.

- Before publishing each split, carry over the [app license and required notices](APP_LICENSES.md).
