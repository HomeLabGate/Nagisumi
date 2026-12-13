# Task 118: Optional Shizuku browser for shared Android/data

**Phase:** Phase 10: Everyday suite quality and new optional apps

**Depends on:** a deliberate user opt-in and a working ADB-mode Shizuku service on the test device.
The rest of Files must work without Shizuku.

## Goal

Give advanced users a read-only way to see what is inside an explicitly chosen app folder under
shared `Android/data` when their Android build permits it. This is shared, app-specific external
storage, not private app storage such as `/data/data` or `/data/user`. Do not assume that
Shizuku's ADB shell can access every path on every device.

## Read first

- [Design signature](../docs/design/POURYA_DESIGN_SIGNATURE.md).
- [Official Shizuku API](https://github.com/RikkaApps/Shizuku-API).
- [Android storage restrictions](https://developer.android.com/about/versions/11/privacy/storage).

## Acceptance criteria

- [ ] Explain what is shared and what is not, then ask with the standard Shizuku permission dialog
  only after the user opens Advanced storage and explicitly opts in. Do not auto-start, install,
  grant permissions, request root, or add a privileged default.
- [ ] Use the supported Shizuku adapter in ADB mode only. Limit it to bounded directory listings and
  basic metadata for one user-selected folder under the current user's shared `Android/data`.
  Reject path traversal, links leaving that root, other profiles/volumes, `Android/obb`, and all
  private storage. Do not expose a general-purpose command runner or use a root fallback.
- [ ] Keep this initial slice read-only: no file-content reads, index scans, uploads, sharing,
  writes, moves, or deletes. Don't retain or log browsed paths, filenames, or metadata.
- [ ] Handle not installed, not running, permission denied or revoked, inaccessible folders, and
  service disconnect/restart. Home and ordinary SAF/file browsing remain usable throughout.
- [ ] On A54, test using only a synthetic folder from a dedicated QA app, including allowed,
  denied and disabled conditions. If device policy prevents access, report it rather than
  changing permissions or probing another app's data.

## Verify

Unit-test root/path boundaries and failure-state UX. Build Files, verify with a disposable QA
fixture on A54 and document Android/OEM limitations as observed. Do not inspect any existing
app's external or private data during verification.
