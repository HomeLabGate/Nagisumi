# Nagisumi ROM: research

Status: research only (Phase 9). Nothing here is a commitment to ship a ROM,
and no step in this document should be run on a daily-driver phone without the
owner deciding first. The decided default stays as recorded in
`docs/OPEN_QUESTIONS.md` Q9: **GSI first, research only in Phase 9.**
See also `docs/ARCHITECTURE.md` section 10.

Researched 2026-12-09. Device facts and vendor policy change; re-check every
claim marked with a source before acting on it.

## Why a ROM at all

As regular apps, the launcher and suite are guests: the user must pick the
default HOME app, grant notification access by hand, confirm every install,
and some features are simply unavailable (double-tap to lock is the recorded
example, Q6). As system / privileged apps in our own image, Nagisumi could
preset those defaults and use privileged permissions. The cost is owning an
entire Android build: security patches, device bring-up, signing keys, OTA
updates, and support for every hardware quirk. That trade is the whole
question; the rest of this document prices it.

## Option A: GSI on a Treble base (the Q9 default)

A Generic System Image is a pure-AOSP system image that runs on any device
with Treble vendor interfaces (Android 9+); the vendor partition (drivers,
HALs) stays the manufacturer's [1]. We would build a GSI from AOSP or a
LineageOS-based tree, add `vendor/nagisumi` (task 104), and flash it over the
stock vendor base.

- The Galaxy A54 5G (`a54x`, Exynos 1380, launched on Android 13) is listed
  as Treble-supported, A/B, arm64 in the TrebleDroid device table [2], so a
  GSI is technically plausible on it.
- Pros: one image for many devices; no per-device tree to maintain; fastest
  path to priv-app features; works on hardware we already own.
- Cons: the vendor base freezes at whatever Samsung last shipped, so vendor
  security patches and HAL fixes stop; GSI quirks (camera, fingerprint,
  VoLTE/IMS, brightness, audio routing) are common on Exynos and are ours to
  work around in the system image; Samsung-specific features disappear with
  One UI; Play Integrity / banking apps may refuse an unlocked, custom-signed
  system.

## Option B: LineageOS-based device tree for the A54

As of this research there is **no official LineageOS build for the Galaxy
A54 / `a54x`** (the architecture doc already records this, and current
official-device listings still do not include it; check the LineageOS wiki
device list before assuming otherwise) [3]. An unofficial tree would mean
writing and maintaining the device tree ourselves: kernel config, vendor
blobs extraction, HAL sepolicy, recovery, and every Android-version bring-up,
for an Exynos platform with limited public documentation.

- Pros: full control, proper OTA, vendor side can be updated as far as blobs
  allow.
- Cons: by far the most work, and it is recurring work per Android release;
  single-device payoff; high brick/maintenance risk. Not recommended unless
  a maintained unofficial tree appears that we can build on.

## Option C: a different device with official LineageOS

Pick hardware that already has an official LineageOS maintainer and build
Nagisumi as a vendor layer on top of that tree. Current official listings
include, for example, recent Google Pixel models and Fairphone models [3];
the exact list changes, so choose from the wiki at purchase time.

- Pros: device bring-up, kernel, and security patches are upstream's problem;
  we maintain only `vendor/nagisumi`; unlockable bootloaders are normal on
  these brands.
- Cons: means buying and carrying a different phone; Nagisumi-as-ROM then
  targets that device, not the A54; still a full Android build to produce
  and sign per release.

## Samsung bootloader unlock and Knox (read before touching the A54)

Two separate, mostly irreversible consequences:

1. **Unlock availability is shrinking.** US/Canadian Galaxy models never
   offered OEM unlocking. International models did, via the OEM unlocking
   toggle plus Download mode confirmation (which wipes the phone). Since
   One UI 8 (2025), multiple reports say Samsung removed the OEM unlocking
   option in all regions, with no official statement and no official way
   back; downgrading is blocked once the bootloader revision increases
   [4][5]. Practical consequence: **check whether the toggle still exists
   before accepting a One UI update**, because updating first may remove
   the option permanently. Do not update a phone intended for ROM work
   until this is decided.
2. **Knox trips permanently.** Flashing unofficial software burns the Knox
   warranty e-fuse (0x0 to 0x1); no firmware flash resets it. Knox-backed
   features then stop working, including Secure Folder and Samsung Pay, and
   Knox enterprise containers can no longer be created or opened [6][7].
   Relocking and returning to stock does not restore them.

So even the "easy" GSI route on the A54 costs Secure Folder / Samsung Pay
forever, may already be impossible if the phone is on One UI 8+, and wipes
the device. That is an owner decision, not a build step.

## Build machine needs

AOSP's own requirements are the floor: a 64-bit x86 Linux machine, at least
400 GB free disk (250 GB checkout + 150 GB build), and a minimum of 64 GB
RAM; Google quotes roughly 40 minutes for a full build on a 72-core / 64 GB
machine versus about 6 hours on a 6-core / 64 GB machine [8]. A
LineageOS/GSI tree is the same order of magnitude; community GSI guides
quote about 120 GB free storage and 16 GB+ RAM as a practical minimum,
with ccache (25-100 GB) cutting rebuild times substantially [9]. Budget
realistically:

- Disk: 500 GB+ NVMe dedicated to the tree, ccache, and output images.
- RAM: 64 GB preferred; less means swapping or failed link steps.
- CPU: as many cores as possible; build time is the iteration cost.
- Time: hours for the first sync and build, tens of minutes per incremental
  build, plus per-release merging of security patches.
- Signing: release keys for the ROM (separate from the app keystore),
  stored offline and backed up; losing them strands installed devices.
- A spare test device: never develop a ROM on the only phone.

CI note: hosted runners are far below these specs, so ROM builds would be a
local/self-hosted job, unlike the app builds.

## What system / priv-app status unlocks

Privileged apps live in a `priv-app` directory on a system partition and can
be granted `signature|privileged` permissions through an allowlist XML in
`/etc/permissions`; on Android 9+ a missing allowlist entry stops the device
booting, so the allowlist is part of the product definition (task 104) [10].
Concretely for Nagisumi:

- **Double-tap to lock** (Q6): the launcher can call the power manager
  directly instead of needing Device Admin or an Accessibility Service.
- **Default roles preset**: HOME, dialer, SMS, browser, and the voice IME
  can be the defaults out of the box via overlays/role configuration,
  instead of first-run picker dialogs.
- **Notification access** for the launcher/glance features can be granted
  in the image rather than by the user in Settings.
- **Silent installs/updates** of suite apps (privileged install permission),
  so the catalog installer stops prompting per APK.
- **Own Settings and SystemUI theming**: true-black glass across quick
  settings, lock screen, and Settings, not just inside our apps.
- Preinstalled suite + packs, removed bloat, and system properties tuned
  for the launcher (recents, gesture navigation) are all image-level
  choices once we own the image.

Each of these is also a responsibility: privileged permissions are exactly
the ones that must be allowlisted deliberately, one by one.

## Risks

- **Irreversibility on Samsung**: Knox trip is permanent; One UI 8+ may
  remove unlocking entirely [4][6].
- **Security maintenance**: a ROM that lags monthly patches is worse than
  stock. Owning the image means merging patches and shipping OTAs forever,
  or telling users to stop using it.
- **Hardware regressions**: camera quality, fingerprint, IMS/VoLTE,
  widevine level, and battery behaviour commonly degrade on GSI/Exynos
  combinations; some may never match stock.
- **App compatibility**: banking/payment apps and Play Integrity checks may
  refuse custom-signed, unlocked systems.
- **Data loss / brick risk** during flashing and bring-up; mitigated only
  by a spare device and tested recovery images.
- **Scope creep**: a ROM turns an app project into an OS project. Phase 9
  is deliberately research and scaffolding only; shipping needs a separate
  owner decision with the costs above accepted.

## Recommendation

Keep the Q9 default: research and scaffold (`vendor/nagisumi`, task 104;
system-only feature plan, task 105), do not flash anything yet. Before any
A54 experiment, the owner must decide on the Knox loss and check the OEM
unlocking toggle before further One UI updates. If a ROM is ever pursued
seriously, Option C (officially supported, unlock-friendly hardware) has
the lowest recurring cost; Option A (GSI) is the cheapest experiment on
existing hardware; Option B (own A54 tree) is not worth it without an
upstream tree to build on.

## Sources

1. AOSP, Generic system images:
   <https://source.android.com/docs/core/tests/vts/gsi>
2. TrebleDroid wiki, Samsung device table (Galaxy A54 5G `a54x`, A/B, arm64):
   <https://github-wiki-see.page/m/TrebleDroid/treble_experimentations/wiki/Samsung>
3. LineageOS official device listings (no Galaxy A54 entry; Pixel and
   Fairphone models listed): <https://www.fdaytalk.com/lineageos-24/> and
   <https://techverge.io/lineage-os-android-rom-supported-device-list-downloads/>
4. Bootloader unlock status by brand, Samsung One UI 8 removal reports:
   <https://droid-developers.com/bootloader-unlock-brands-2026/>
5. Samsung bootloader unlock guide, One UI 8 note:
   <https://firmwareindex.com/guides/samsung-bootloader-unlock/>
6. Samsung Knox, e-fuse behaviour and lost features:
   <https://en.wikipedia.org/wiki/Samsung_Knox>
7. Knox warranty bit explainer:
   <https://samupdater.com/samsung-knox-explained/>
8. AOSP build hardware requirements:
   <https://source.android.com/docs/setup/start>
9. TrebleDroid, How to build a GSI (disk/RAM/ccache guidance):
   <https://github-wiki-see.page/m/TrebleDroid/treble_experimentations/wiki/How-to-build-a-GSI%3F>
10. AOSP, Privileged permission allowlist:
    <https://source.android.com/docs/core/permissions/perms-allowlist?authuser=6>

## Optional lab device: Galaxy A01

The A01 would be a **test target**, not the build computer. [AOSP's workstation requirements](https://source.android.com/docs/setup/start/requirements)
recommend at least 400 GB free for a current checkout and build. Do not copy the A54 instructions to
the A01. [Samsung documents Android 12 for SM-A015F](https://www.samsung.com/africa_en/support/model/SM-A015FZBDXFE/);
the current Nagisumi app baseline is Android 13 (API 33). The presence of an unofficial tree for one
A01 model does not establish unlock availability, stock restore compatibility, or an Android 13+
base for others. See [task 120](../tasks/120-a01-rom-readiness.md). A ROM is not needed to use the
launcher every day.
