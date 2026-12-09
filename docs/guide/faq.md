# FAQ

**Does Nagisumi need an internet connection or an account?**
No. Everything except your own servers, model downloads, suite-app installs and the tap-only
update check works offline, with no account.

**Which Android versions are supported?**
Android 13 and newer.

**Do I have to install the suite apps?**
No. The launcher works fully on its own and falls back to your system apps. Install only the
suite apps you want, from onboarding or **Settings → Apps**, and remove them any time.

**Can I go back to my old launcher?**
Yes. Android **Settings → Apps → Default apps → Home app** switches back; your old layout is
untouched.

**Does voice typing send my voice to a server?**
No. Recognition runs on the phone with a model you download once. A server engine is
available only if you configure your own server. See [Voice typing](voice-typing.md).

**Why won't dictation start in some fields?**
Password, PIN, one-time-code and card fields refuse recording on purpose.

**The rewrite chips say I need a model. Why?**
Shorter/Formal/Friendly and custom styles use an on-device language model (about 1 GB).
Download one in **Settings → Voice → Rewrite model**. Fix and List work without it.

**My home server works on Wi-Fi but not over my VPN.**
If your VPN routes all traffic through the tunnel it may not reach your home network. Turn
on LAN bypass / split tunneling in the VPN app, or add an alternate address for the server in
**Settings → Servers**.

**Where are the screenshots?**
They land with the v0.1.0 release, at `docs/assets/screens/` in the repository.

**What license is Nagisumi under?**
GPL-3.0-or-later. See the README and NOTICE in the repository.

**Is it on F-Droid or Google Play?**
Not yet. Releases are APKs from the GitHub releases page for now.
