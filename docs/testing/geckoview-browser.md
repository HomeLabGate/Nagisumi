# Nagisumi Web: standalone GeckoView spike (Task 112)

This is a one-tab ARM64 preview, not Firefox and not a lightweight built-in WebView. It
uses private-mode GeckoSession state (no app-managed history or credential store), supports
address/search, Back, Forward, Reload, and visible failures. It starts from a launcher icon,
does not register as Android's browser, and does not take over links or Android's defaults.
Search text is sent to DuckDuckGo only on submit. Sites still receive requests/cookies
needed for the active session. This preview is not an anonymity product.

## Engine and licensing

- GeckoView stable `162.0.20261204170453`, Mozilla's official ARM64 artifact:
  [Maven metadata](https://maven.mozilla.org/maven2/org/mozilla/geckoview/geckoview-arm64-v8a/maven-metadata.xml).
- Artifact SHA-256: `fcb06c7671f47759748b4789ce654a18c0c0d556d554a888fe50721b73e247bd`. The published AAR alone is about 90 MiB compressed.
  Measure the final APK; do not advertise this as a small download.
- The unmodified engine is MPL-2.0. See [MPL-2.0](https://www.mozilla.org/MPL/2.0/) and the
  [corresponding Mozilla source revision](https://hg.mozilla.org/releases/mozilla-release/rev/9fa68de01c402c443a7c85fd9b4d5f6ca3405a07).
  Nagisumi code remains GPL-3.0-or-later. Include engine and bundled third-party notices and
  working corresponding-source links before distributing the APK; the prototype is debug-only.
- Mozilla occasionally ships browser security fixes after the first stable version; pin a
  reviewed patch, verify its checksum, rebuild and retest. Nagisumi distribution must have an
  explicit owner and a timely update process, or keep the module out of releases.

## Boundaries

- TLS/protections are Gecko's. UI accepts HTTPS only (typed HTTP is promoted to HTTPS);
  top-level non-HTTPS redirects, external schemes and new tabs are denied. There is no
  certificate exception, credential collection, custom JS bridge, or mixed-content bypass.
- No broad file/storage access or downloads, no camera/mic/location grants, no launcher
  integration, ad blocking, sync or extensions. Gecko local network blocking is enabled
  and the permission delegate rejects site permissions.
- Upstream AAR declares a Play Services FIDO dependency. To obey the repository's
  no-GMS policy, this module excludes it and turns off unsupported WebAuthn in a fixed
  app-private configuration file before initializing Gecko. WebAuthn verification on
  the actual packaged build is a release blocker. Do not add stub Google classes or
  suppress unknown startup failures to make this appear production-ready.
- Session normally lasts until Activity destruction; rotation or process death may
  close the tab. Do not add Android saved-state browsing history in this prototype.

## Acceptance before any wider use

1. Build the opt-in module (temporary directory should be disk-backed):
   ```sh
   env TMPDIR=/var/tmp JAVA_TOOL_OPTIONS=-Djava.io.tmpdir=/var/tmp \
     nice -n 12 ./gradlew -Pnagisumi.webPreview=true -Pnagisumi.skipNative=true \
     --no-daemon --max-workers=1 \
     :apps:web:testDebugUnitTest :apps:web:assembleDebug
   ```
   Expected debug package: `app.nagisumi.web.debug`; APK:
   `apps/web/build/outputs/apk/debug/web-debug.apk`. Inspect the runtime dependency
   graph and manifest (no Google Play Services, dangerous permission, exported web-handler
   or unexpectedly exported Gecko component). Check a clean A54 install.
2. Open a public synthetic page such as `https://example.org` and then a made-up search
   phrase. Verify Back/Forward/Reload, keyboard/system bar fit, no popup escapes, and no
   extra app becoming the default. Use controlled test pages for network/TLS failures,
   unsupported scheme/redirects, blocked device grants, and WebAuthn detection; verify
   bad certificate does not offer a continue action.
3. Record APK size, 5 cold + 5 warm starts, memory after page load, comparable page load
   latency/media behavior, and the current browser baseline on A54. Keep URLs synthetic and
   disclose no device identifiers, actual records, browser history, or personal screenshots.
4. Decide go/no-go after data. Alternative if the engine is too heavy: system browser
   hand-off as a distinct feature, not a browser falsely branded as Gecko.
