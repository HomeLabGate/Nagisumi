# Releasing Nagisumi

How release APKs are signed and published. Publishing is **owner only**:
agents build and verify, the owner runs the release scripts.

## Local debug check

Run `scripts/build-suite.sh --debug` and then
`python3 scripts/make-catalog.py dist/<version>-debug`. This keeps test APKs
out of the release directory. The launcher and eight apps each produce two
ARM splits and one universal APK. Each resource pack produces one universal APK.

## Signing setup

Every APK (launcher, suite apps, icon/wallpaper packs) is signed with one
key from the local `keystore/` directory, wired up in
the root `build.gradle.kts`. `keystore/` is git-ignored; nothing in it is
ever committed, printed, or uploaded.

Without `keystore/`, `./gradlew assembleRelease` still succeeds, just
unsigned (that is how CI verifies release builds, R8 included). Unsigned
APKs cannot be installed as updates, so a real release needs the keystore.

### Create the key (once)

```bash
mkdir -p keystore
keytool -genkeypair -v \
  -keystore keystore/release.jks \
  -alias nagisumi \
  -keyalg RSA -keysize 4096 -validity 10000
```

Then create `keystore/keystore.properties` (also git-ignored) with the
passwords chosen above:

```properties
storeFile=release.jks
storePassword=<keystore password>
keyAlias=nagisumi
keyPassword=<key password>
```

`storeFile` is the file name inside `keystore/`. If the properties file
exists but a value is missing, the build fails at configuration time and
names the missing key.

### Back it up

Back up the whole `keystore/` directory somewhere safe and offline.
If the key is lost, future release updates cannot install over existing
release installs (Android requires the same signing certificate), and
every user would have to uninstall first. There is no recovery.

## Release build

Release builds run R8 minification and resource shrinking for every
module. A module that needs extra keep rules adds its own
`proguard-rules.pro` next to its `build.gradle.kts`; it is picked up
automatically.

## Publish a release (owner only)

1. Bump `versionCode`/`versionName` in the modules being released and
   commit. Tag the release commit `vX.Y.Z` and push the tag.
2. Build the suite (refuses to run without `keystore/keystore.properties`,
   so release APKs are never silently unsigned):

   ```bash
   scripts/build-suite.sh
   ```

   This builds the launcher (published as `home`), every suite app and
   the packs, and copies the APKs into `dist/<version>/`.
3. Generate the catalog and checksums:

   ```bash
   python3 scripts/make-catalog.py dist/<version>
   ```

   This writes `catalog.json` (with each APK's signing certificate
   SHA-256) and `SHA256SUMS` next to the APKs.
4. Publish the GitHub Release for the pushed tag:

   ```bash
   scripts/publish-release.sh vX.Y.Z [notes-file]
   ```

   This attaches every APK in `dist/<version>/` plus `catalog.json` and
   `SHA256SUMS`. Without a notes file it uses the annotated tag message.

To sanity-check a built APK's signer before publishing:

```bash
apksigner verify --print-certs dist/<version>/nagisumi-home-<version>-universal-release.apk
```

## Release checklist

Run through this before publishing a release. Publishing stays owner
only; the agent prepares everything up to this list.

- [ ] Q2 decided: is the repo public? The suite installer and in-app
      updates read GitHub Releases, and a private repo returns 404 to
      anonymous requests, so the repo must be public before the first
      release (see `docs/OPEN_QUESTIONS.md`).
- [ ] All device checklists done on the phone:
      `docs/testing/launcher-mvp.md` and `docs/testing/suite-apps.md`,
      plus the owner checks noted in the task files for this release.
- [ ] Version bumped everywhere: `versionName` and `versionCode` match
      in the launcher, every suite app and both packs, and
      `CHANGELOG.md` plus `docs/releases/vX.Y.Z.md` are written.
- [ ] Keystore backed up: the whole `keystore/` directory exists
      locally and an offline backup is confirmed (see "Back it up"
      above). Never commit or upload it.
- [ ] Release commit tagged `vX.Y.Z` and the tag pushed.
- [ ] `scripts/build-suite.sh` run; APKs land in `dist/<version>/`.
- [ ] `python3 scripts/make-catalog.py dist/<version>` run;
      `catalog.json` and `SHA256SUMS` sit next to the APKs.
- [ ] `scripts/check-private.sh` run on the release notes
      (`docs/releases/vX.Y.Z.md`) and the changelog entry: no personal
      domains, server URLs, IPs, usernames or other private details.
- [ ] `scripts/publish-release.sh vX.Y.Z docs/releases/vX.Y.Z.md` run
      by the owner; the GitHub Release carries every APK plus
      `catalog.json` and `SHA256SUMS`.
- [ ] Clean-phone check: on a phone without Nagisumi (or after
      uninstalling), install the launcher APK from the published
      release, finish onboarding, and install at least one suite app
      through the launcher installer (Settings → Apps). Confirm the
      catalog download, SHA-256 and certificate checks pass against
      the public release.
