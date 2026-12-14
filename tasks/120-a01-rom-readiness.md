# Task 120: Evaluate the spare Galaxy A01 as a ROM test target

**Phase:** Path to a custom ROM, research only. Not a launcher release dependency.

- [ ] Record only the exact model suffix, current Android version, and whether OEM unlocking is
  offered. Do not collect serial numbers or unlock, root, wipe, or flash a device in this task.
- [ ] Verify model‑specific bootloader, architecture, Treble/vendor and partition requirements,
  a current compatible ROM/device-tree baseline, and an official stock restore path.
  A01 Core is not interchangeable with A01; community work on another model is not compatibility.
- [ ] Assess whether a maintained Android 13+ base is realistic. The current launcher requires API
  33. Samsung documents stock Android 12 for SM-A015F, which cannot install that launcher as-is.
- [ ] Build the first ROM on a suitable Linux workstation or builder, not on the phone.
  The spare phone would be the target after a separate explicit flash decision and backup.
  Prefer the documented GSI-first approach when model-specific checks support it.

Sources: [Samsung SM-A015F support](https://www.samsung.com/africa_en/support/model/SM-A015FZBDXFE/),
[AOSP build requirements](https://source.android.com/docs/setup/start/requirements), and
[LineageOS official devices](https://wiki.lineageos.org/devices/). Record results in [ROM research](../docs/ROM.md).
