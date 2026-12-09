# Releasing Nagisumi

How release APKs are signed and published. Publishing is **owner only**:
agents build and verify, the owner runs the release scripts.

## Signing setup

Every APK (launcher, suite apps, icon/wallpaper packs) is signed with one
key from the local `keystore/` directory, wired up in
`gradle/signing.gradle.kts`. `keystore/` is git-ignored; nothing in it is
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
