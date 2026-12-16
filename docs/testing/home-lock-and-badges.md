# Home lock, badges, and Player overlay verification

- Settings → Home offers Double-tap to lock and notification badges: Off, Dots,
  or Counts. Both are off on a fresh install. Lock activation asks for Android's
  force-lock-only device admin permission. It may require the device credential
  after locking. Turning the feature off revokes its admin role.
- Badges ask separately for Android notification access. Counts are eligible
  active notifications, not unread message totals. Group summaries and channels
  that disallow badges are excluded. Off stops counting; no notification content
  or counts are persisted.
- Launcher core and launcher unit tests passed (96 and 42); launcher lint had
  no errors. Player unit tests passed (31); Player lint had no errors.
- Galaxy A54: playback advanced on a generated near-white H.264 clip with the
  transport controls visible and no external rings. Tested the isolated Home's
  disabled double tap, desktop long press, and settings labels. No notification
  or device admin permissions were granted on the A54. Removed the QA variants;
  the public Player remained installed and public Nagisumi retained the Home role.
- Disposable Android 13: a single tap and double tap while disabled did not lock.
  With consent simulated on the fixture, a double tap locked both Standard Home
  and blank Simple Home space. Two eligible and one badge-disabled synthetic
  notifications produced a count of two or one dot as selected. Off, revocation,
  and notification dismissal cleared the badge. No personal notification was used.

For repeatable app-only QA, build Home and Player with
`-PnagisumiQaIsolation=true`; this changes only their debug package IDs and
shared permission. Never publish these builds or use them to generate the catalog.
