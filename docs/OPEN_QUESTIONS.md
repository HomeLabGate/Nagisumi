# Open questions

The plan below uses the **default** in bold until the owner decides. The agent must not change a
default on its own; it adds new questions here and stops.

| # | Question | Default used in the plan |
| --- | --- | --- |
| Q1 | Which "Telegram new feature" inspired you? | **Telegram 13.3 (20 Nov 2026): voice dictation while recording (text appears live, processed on device) + AI editor rewrite styles → "Speak & Rewrite" in the voice IME.** Alternatives: live captions in calls; Bot API 10.4 interactive message widgets (→ could become mini-widgets on the home screen); unread-only chat folders (→ notification inbox page). |
| Q2 | Repo visibility. The suite installer and in-app updates read GitHub Releases; a private repo returns 404 to anonymous requests. | **Private for now**; make it public before the first release (Scrollback and Dewtype are public). |
| Q3 | Application ID: new `app.nagisumi.home` or reuse v1's `app.nagisumi` (would update over v1 if the same key)? | **`app.nagisumi.home`**, so v1 and v2 install side by side during testing. |
| Q4 | What happens to Scrollback? Keep it as the all-in-one app, or retire it once the suite exists? Should Scrollback later consume `core/*` from this repo? | **Keep Scrollback unchanged** (read-only from here). Suite code is a port; decide later. |
| Q5 | Shared server accounts across suite apps (add Nextcloud once) or per app? | **Per app first**, shared accounts provider in Phase 4b. |
| Q6 | Double-tap to lock needs Device Admin (deprecated for this) or an Accessibility Service (against v1's rule). | **No double-tap-to-lock** on stock Android; enable it on the custom ROM. |
| Q7 | Voice: on-device only, or keep the Dewtype server as fallback? Persian later? | **On-device English first; Dewtype server engine as optional fallback; Persian later.** |
| Q8 | LLM runtime for Speak & Rewrite: ONNX Runtime GenAI (MIT), llama.cpp (MIT, needs NDK), or Google LiteRT-LM/MediaPipe (conflicts with "no Google SDKs")? | **Evaluate ONNX Runtime GenAI and llama.cpp; exclude Google SDKs unless you allow it.** |
| Q9 | ROM base for the A54: GSI on a Treble base, unofficial device tree, or later a different device? Unlocking the A54 bootloader trips Knox (Samsung Pay/Secure Folder lost for good). | **GSI first, research only in Phase 9.** |
| Q10 | Release signing key: new key for the suite or reuse Scrollback's? | **New Nagisumi key**, kept in local `keystore/`, backed up by you. |
| Q11 | Persian/RTL support (v1 had it) — when? | **English only until Phase 8**, strings ready for translation. |
| Q12 | Full QWERTY keyboard in the IME, or voice-only panel that switches back to your keyboard? | **Voice-only panel first**; a full keyboard is a later, separate project. |
| Q13 | Which Nagisumi v1 features to carry (Focus tools, planner, calendar widget, Nextcloud notes, Talk)? | **None in v2.0**; revisit after Phase 4. |
| Q14 | Dewtype relicensed MIT -> GPL-3.0-or-later on 2026-12-05 and Phase 5 now ports Dewtype's tinyasr engine (GPL-3.0-or-later). Is that fine for the launcher and the suite? | **Yes.** Nagisumi v2 is GPL-3.0-or-later already. Notices updated; only the GPL versions of Dewtype are used. The apps must keep offering their source (the repo becomes public before release, Q2). |
| Q15 | Build toolchain for tinyasr: Rust (stable, edition 2024) with Android targets, NDK 27.2.12479018 and CMake 3.22.1. As of 2026-12-06 they are not installed on the owner's Omarchy machine. | **Task 075 tries a user-space install (rustup, sdkmanager); if that is refused it builds with `-Pnagisumi.skipNative=true`** and the owner installs the toolchain. **Owner action:** install Rust + NDK + CMake before device tests of voice. |
| Q16 | If no tinyasr pack passes the English pass bar on the A54 (WER 7.6 % on FLEURS suggests it may be close), compare against sherpa-onnx (Moonshine, streaming Zipformer, Whisper tiny.en)? | **Not planned.** Decided after task 083 from the owner's benchmark. |
| Q17 | Dewtype app and Nagisumi Voice both installed: Dewtype's floating bubble shows whenever a real keyboard is visible (Dewtype 0.6.1), including Nagisumi's own voice panel and the drawer search keyboard. | **Leave Dewtype unchanged.** Nagisumi's drawer does not open the keyboard by default (task 031e); Nagisumi Voice replaces the bubble once built. Tell Dewtype Bot only if the bubble misbehaves for real. |
| Q18 | App-list visibility: `<queries>` MAIN/LAUNCHER intent (Play-safe) or `QUERY_ALL_PACKAGES` (needs a Play declaration). | **Both are in use (task 031b)** because the intent-only form could not be checked on the phone this session. The permission may be removed after the owner verifies the intent form alone; the launcher is distributed outside Play anyway. |
