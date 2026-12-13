# Nagisumi suite naming proposal

Give the standalone tools a clear family name on Android, and use short names inside Nagisumi Home
where the suite context is already obvious. Treat this as a display-label change, not a package rename.

| Tool | Android app label | Label inside Nagisumi Home |
| --- | --- | --- |
| Home | Nagisumi Home | Home |
| Feed | Nagisumi Feed | Feed |
| Files | Nagisumi Files | Files |
| Gallery | Nagisumi Gallery | Gallery |
| Music | Nagisumi Music | Music |
| Nearby | Nagisumi Nearby | Nearby |
| Notes | Nagisumi Notes | Notes |
| Office | Nagisumi Office | Office |
| Player | Nagisumi Player | Player |
| Icon pack | Nagisumi Icons | Icons |
| Wallpapers | Nagisumi Wallpapers | Wallpapers |
| Voice | Nagisumi Voice | Voice (IME/settings only, not a drawer app) |
| Optional browser | Nagisumi Web | Web |
| Optional downloads manager | Nagisumi Downloads | Downloads |

Keep **Nagikura**, **Kakehashi** and **Scrollback** as distinct existing products, not renamed
Nagisumi utilities. The Ink visual family can tie them together without changing those brand names.

Use the full names for Android's app drawer, Settings → Apps, share/open choosers and suite
catalog. Inside Home, shorten only recognized suite entries; preserve names for third-party apps
and accessibility context when the app would otherwise be ambiguous.

Do not change the application IDs, activities, signing keys, file-provider authorities, intent
contracts, storage or icon-pack mappings to change a label. An in-place update should retain data
and defaults. Before rollout, check that names fit on a Galaxy A54 with large text and that
Music, Player, Gallery and Photos are distinguishable in system choosers.
