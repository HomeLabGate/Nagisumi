# Next Nagisumi update: staging checklist

This is a preparation record, not a release announcement. Do not replace the public
catalog or modify the installed production suite during QA.

## Release lanes

| App | Source to reconcile | Distribution |
| --- | --- | --- |
| Home and Voice | H8–H16 and the current launcher review | Suite |
| Wallpapers | C18 | Suite |
| Ema Gallery | C19 | Suite |
| Todana Files | C20 | Suite |
| Musubi Nearby | C21 | Suite |
| Nagare Feed | C22 | Suite |
| Utsuroi Player | C23 and the bright-video overlay fix | Suite |
| Fude Notes | C24 | Suite |
| Bunsho Office | C25 | Suite |
| Nagisumi Music | C26 | Suite |
| Icons | C27 and Home’s Look route | Suite |
| Web | `review/c28-private-tabs` at `3a6176a` | Independent, debug prototype |
| Downloads | `review/c29-download-destinations` at `6fd431a` | Independent preview |
| Messages | C30 at `0762fb2` | Independent prototype |
| Phone | `review/c31-edit-pasted-number` at `7ec43e9` | Independent prototype |
| Kakehashi | C32 at `a4b9c13` | Independent release |
| Nagikura | `review/c33-report-drill-down` at `d7d5a57` | Independent release |
| Scrollback | C34 maintainer evidence only; no candidate to ship | Maintainer-owned |

## Gates

1. Start with the last public suite, v0.1.2 (versionCode 12). Verify SHA256SUMS,
   certificate, package IDs, provider authorities and catalog targets. Use the
   next available version after checking remote tags; never reuse a version code.
2. Reconcile each standalone source against its corresponding hub module and
   shared dependencies. Check the actual diffs, not just the SOURCE_COMMIT
   marker. Keep standalone previews out of the production suite catalog.
3. Run affected unit tests, lint, representative app-only phone tests and a
   clean emulator pass. Use only generated fixtures, dummy notification content
   and separate debug package IDs. Verify Home still works without companions.
4. Build signed candidates with the existing signer in the local release
   workflow. Retain the non-debuggable APKs; verify each signer, all hashes,
   architecture coverage and all 29 APK filenames across eleven catalog entries. Preserve Player’s
   [VideoLAN/LGPL notices and corresponding source links](v0.1.2.md#players-videolan-libraries).
5. Upgrade from the preceding public APKs in a disposable profile. Verify
   production default Home, permission prompts, optional packages and signed
   suite handoffs. Check that debug builds cannot cross the signature boundary.
6. Prepare changelog, release notes and independent release artifacts. The owner
   runs the publish step in [RELEASING.md](../RELEASING.md). No test APK belongs
   in a public release.


## Release preparation performed

- Verified the SHA-256 checksums, one identical signing certificate, and version code 12
  for the eleven retained public v0.1.2 ARM64 or universal baseline APKs.
- Catalog generation self-test passed. No next-release APK was signed, tagged, or published.
- Compared tracked module source (including tests and resources) against each local snapshot
  of its public standalone main. These counts are a queue for reconciliation, not an
  instruction to overwrite every difference. Audit shared modules separately. Preserve
  local branches such as Wallpapers’ C1 review; do not reset existing checkouts.

| Standalone repo | Main snapshot | Differing paths |
| --- | --- | ---: |
| Nagare | `b94124a` | 13 |
| Todana | `25c40e1` | 7 |
| Ema | `a087622` | 12 |
| Nagisumi-Music | `a89fd60` | 9 |
| Musubi | `4193d5a` | 7 |
| Fude | `e526425` | 13 |
| Bunsho | `d2dac81` | 14 |
| Utsuroi | `3ce7af3` | 12 |
| Nagisumi-Icons | `fa4d767` | 5 |
| Nagisumi-Wallpapers | `bd4ad12` | 7 |

The first all-suite build preflight passed: all eleven normal debug packages
assembled from the staged source, with their expected separate debug IDs.
This does not replace standalone reconciliation, signed release assembly,
or in-place upgrades over v0.1.2.
