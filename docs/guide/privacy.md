# Privacy

Nagisumi is built to need nothing from you: no account, no cloud, no tracking.

- **Offline first.** The launcher and suite apps work without a network. They talk only to
  the servers you add yourself (Nextcloud, Jellyfin, Subsonic, SFTP, SMB, a VERT or speech
  server), to nearby devices while Nearby Share is open, and to GitHub only when you tap
  **Check for updates** or install a suite app. There are no background update checks.
- **No tracking.** No analytics, ads, trackers, Google Play services or crash-reporting SDKs.
- **Voice stays on the phone.** Speech recognition and rewrite run on-device with models you
  download on demand (SHA-256 checked, app-private storage). Dictation never records in
  password, PIN, one-time-code or card fields. History is off by default and never leaves the
  device. A server engine exists only if you configure your own.
- **Credentials stay protected.** Server passwords, keys and tokens are encrypted with a key
  from the Android Keystore and are only sent to the addresses you configured for that
  server. Shared accounts between the launcher and suite apps are guarded by a
  signature-level permission, so only Nagisumi-signed apps can read them.
- **Your files stay yours.** Folders you add are granted through Android's folder picker;
  removing a folder or a suite app never deletes your files.

Next: [FAQ](faq.md).
