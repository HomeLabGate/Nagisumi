# Voice typing

**Nagisumi Voice** is a voice keyboard: speak, and the words appear live in any text field.
Recognition runs **on your phone** (English first) — no server and no account. A server you
run yourself is an optional fallback.

## Set it up

1. Enable the keyboard: Android **Settings → System → Keyboard → On-screen keyboard** (the
   onboarding and **Settings → Voice** link straight there), turn on **Nagisumi Voice**, then
   switch to it with the keyboard-switch button in any text field.
2. Download a speech model in **Settings → Voice**. Packs are about 30–40 MB, downloaded on
   demand from a pinned source, SHA-256 checked, and stored in app-private storage. They are
   never bundled into the APK. Delete a pack there to free the space.

## Dictate

- **Tap the mic** to start, tap again to stop — or **hold to talk** and release. Recording
  also stops by itself after a silence.
- Words appear as you speak; the final text is cleaned up (punctuation, capitalisation,
  filler words) before it lands in the field.
- Dictation also works in the launcher: the mic in the drawer search pill searches by voice.
- **Sensitive fields are never recorded**: password, PIN, one-time-code and card fields, and
  fields that ask for no personalised learning, refuse dictation.
- History is off by default and, if you turn it on, stays on the device.

## Optional server engine

If you run your own speech server (for example a Dewtype server), add it in
**Settings → Voice** and choose it as the engine. A Dewtype profile can be imported; secrets
are never imported — you re-enter them yourself. The on-device engine remains the default.

After dictating, the rewrite chips appear — see [Rewrite](rewrite.md).
