# Suite apps device checklist

Manual test list for the eight standalone suite apps (Phase 3, tasks 045-060).
Run it on the Galaxy A54 with the debug builds. Fill in each `Result:` line
with PASS, FAIL (say what happened) or SKIP (say why). Tell the agent about
every FAIL before the next phase starts.

The point of this list: every app must work on its own, without the Nagisumi
launcher installed, and must answer the intents other apps send it. The
intent and deep-link table is in [docs/INTENTS.md](../INTENTS.md).

## Setup

- Install one app at a time for its section, with the Nagisumi launcher
  uninstalled (or at least not the default home app), so nothing silently
  depends on it.
- Keep a stock/other-vendor app installed for each job (gallery, player,
  files) so the system chooser has something to offer besides Nagisumi.
- Debug builds use the `.debug` applicationId suffix. A debug and a release
  build of the suite cannot be installed side by side (duplicate signature
  permission, see docs/INTENTS.md), so uninstall one before installing
  the other.
- For server checks use your own servers only. Never write a real server
  address, username or password into this file or a bug report; use
  `https://cloud.example.com` style placeholders.

## Checks that apply to every app

Run these once per app, in addition to the app's own section below.

- [ ] Installs alone: the APK installs with no other Nagisumi app present,
  and the app opens from the stock launcher's app list.
- [ ] Works without the launcher: the main screen loads real content (or a
  clear empty state) and the core action of the app works end to end.
- [ ] Rotation: rotate on the main screen and on a detail screen; scroll
  position, typed text and playback survive, nothing restarts from zero.
- [ ] Background: press Home, use another app for a minute, come back from
  Recents; state is as you left it. Swipe the app away and reopen; it
  starts cleanly with no crash dialog.
- [ ] About/licenses opens and shows the GPL notice and third-party
  notices; the crash reporter does not fire on a normal run.
- [ ] Uninstall and reinstall: no leftover data breaks the first run, and
  permissions are asked again only when the feature needs them.

## Feed (`app.nagisumi.feed`)

- [ ] First run with no sources shows an empty state that explains how to
  add content, not a blank screen or a spinner forever.
- [ ] The feed scrolls smoothly through a long list; images/videos load
  and stop loading when scrolled far past.
- [ ] Like an item, then find it again under Library likes; unlike removes
  it there too.
- [ ] Add items to a playlist, reorder or remove one, and play the
  playlist through.
- [ ] History records what you opened; search finds items by title and
  shows a clear no-results state.
- [ ] Set a PIN, lock the app, and unlock with the PIN; a wrong PIN is
  refused and hidden items stay hidden while locked.
- [ ] Hide an item and confirm it disappears from the feed and search;
  unhide it from the hidden-items view.
- [ ] Duplicate items (same content twice) are flagged or merged as the
  duplicates view describes, without deleting the original.

Result:

## Gallery (`app.nagisumi.gallery`)

- [ ] First run asks for photo access only when needed; denying it shows
  an explanation with a way to grant it later, not a crash.
- [ ] The pictures grid loads the device photos, newest first, and
  scrolls without stutter or wrong thumbnails.
- [ ] Open a photo full screen; swipe between photos; pinch to zoom and
  pan; rotate while zoomed.
- [ ] Open an image from another app (Files, a browser download) and pick
  Gallery in the chooser: `VIEW image/*` lands on that image.
- [ ] Share a photo out to another app from the full-screen view.
- [ ] Delete or trash a photo (if offered) and confirm the grid and the
  system gallery agree afterwards.
- [ ] A very large image and a corrupt/zero-byte image file both fail
  gracefully with a placeholder, not a crash.

Result:

## Music (`app.nagisumi.music`)

- [ ] The library screens load local audio after granting media access;
  albums, artists and tracks agree with each other.
- [ ] Play a track; pause, seek, skip; the now-playing screen and the
  media notification stay in sync.
- [ ] Open the Now Playing link from a suite-signed caller with Music
  closed, then again with the library visible. Both open the player.
  Go back and rotate. The link should not reopen the player.
- [ ] Background playback: press Home and turn the screen off; music keeps
  playing and the notification controls still work. A phone call or
  another app's audio pauses or ducks it, then it resumes sensibly.
- [ ] Open an audio file from Files and pick Music: `VIEW audio/*` starts
  playing that file.
- [ ] Add a Subsonic server in Settings, browse its library and stream a
  track; remove the server and confirm it is gone.
- [ ] Add a Jellyfin server, browse and stream a track the same way.
- [ ] With the server unreachable (airplane mode), browsing shows a clear
  error and local playback still works.
- [ ] Rotate and background during server playback; playback continues
  and the queue survives.

Result:

## Player (`app.nagisumi.player`)

- [ ] Home shows recent videos; Open file picks a video and plays it.
- [ ] Play an MKV with subtitles from Files: video, audio and the
  subtitle track all work, and subtitle selection sticks.
- [ ] Open a video from another app and pick Player: `VIEW video/*` (and
  `application/x-matroska`) opens the full player.
- [ ] Picture-in-picture: leave the app during playback; the PiP window
  keeps playing and tapping it returns to the full player.
- [ ] Seek, pause, change speed/aspect if offered; rotate to landscape
  and back without losing position.
- [ ] Watch tab: add a Jellyfin server in Settings, browse movies and
  shows, open a detail page and play a movie and a show episode.
- [ ] A broken or unsupported file shows an error message, not a black
  screen or a crash.
- [ ] Background: audio keeps playing or pauses as designed when the
  screen turns off, and the notification matches the state.

Result:

### Player device check: files opened from other apps

Use the test files in `/sdcard/Movies/NagisumiTest` on the A54 (the good
MP4, the MKV and the broken MP4), plus any audio file (e.g. an MP3 or FLAC
in `/sdcard/Music`). Debug build: `app.nagisumi.player.debug`.

- [ ] content:// MP4: run
  `adb shell am start -a android.intent.action.VIEW -d content://media/external/video/media/<id> -t video/mp4 --grant-read-uri-permission -p app.nagisumi.player.debug`
  (with the MP4's MediaStore id). Video and audio start on their own;
  logcat `SbPlayer` shows Playing (0x104) and Vout (0x112), not just
  Opening/Buffering/ES added/Length.
- [ ] content:// MKV: open the MKV from a file manager / Files with
  "Open with → Nagisumi Player". It starts the same way.
- [ ] File path, permission not yet granted: revoke Player's media
  permissions (or reinstall), then open the MKV by raw path (from Nagisumi
  Files, or a `file:///sdcard/Movies/NagisumiTest/...` VIEW intent). The
  permission prompt appears even though the file is not readable yet, and
  granting it starts playback; denying it shows the no-access message,
  not a black screen.
- [ ] Second file while the player is open: with the MP4 playing (or the
  permission prompt just granted for it), open the MKV from another app.
  The MKV opens, not the MP4 again (singleTask `onNewIntent`).
- [ ] Raw-path audio: open an audio file by raw path from Files. If audio
  access is not granted yet, the prompt asks for it and granting it plays
  the file; letting it finish shows the finished state, not an error.
- [ ] Controls on the MP4 and the MKV: pause and resume with the Play
  button, seek forwards and back, and let the MP4 play to the end. A
  normal end shows the finished state, not an error.
- [ ] Broken MP4: open it the same way as the good MP4. It shows
  "Nagisumi can't play this file…" instead of ending silently at 0, even
  though libVLC reports Playing before EndReached (no Vout, clock at 0,
  "moov atom not found" in the log). It must not skip to a next item.
- [ ] First play after install: uninstall, reinstall, open Player and let
  it sit on the home screen for a minute (the font cache builds in the
  background), then play the MP4. It should start in about a second, not
  after the ~26 s font-database scan. Also try opening the MP4 straight
  from another app immediately after reinstall: the player shows
  "Preparing fonts for the first playback…" and then plays, once only;
  later plays start at once and subtitles still render.

Result:

## Files (`app.nagisumi.files`)

- [ ] Home shows the storage card, categories, recent files and
  locations; numbers roughly match system Settings storage.
- [ ] Browse internal storage and a granted SAF folder; deny a permission
  once and confirm the app explains instead of crashing.
- [ ] The optional all-files-access and media-permission flows open the
  right system screens and the app notices when you return.
- [ ] Open files of several types: each fires `ACTION_VIEW` and lands in
  a sensible app (suite app when installed, chooser otherwise).
- [ ] Move a file to Trash, restore it, then delete it for good; the
  Trash screen and the folder agree at each step.
- [ ] Move a disposable test folder containing a hidden file between
  storage providers. Check the hidden file at the destination using a
  browser that shows hidden files. If the provider rejects it, the
  original folder must remain intact.
- [ ] Cancel a multi-file move midway. Completed items remain at the
  destination and the interrupted source file is still readable.
- [ ] Archives: extract a ZIP (and one TAR.GZ or 7z) into a new folder;
  compress selected files into a ZIP and open the result.
- [ ] Network storage: add an SFTP or SMB server and a Nextcloud
  account, browse and download a file; wrong credentials give a clear
  error.
- [ ] Convert: convert a video through VERT/vertd and open the result;
  with the server unreachable the error is clear and retryable.
- [ ] Rotate and background during a long copy or extraction; progress
  survives and the operation finishes correctly.

Result:

## Notes (`app.nagisumi.notes`)

- [ ] Create a note, type Markdown, and confirm it renders and saves
  without an explicit save button (or with one, consistently).
- [ ] Kill and reopen the app: the note is still there, unchanged.
- [ ] Open a `.md` file from Files and pick Notes: `VIEW`/`EDIT`
  `text/markdown` and `text/plain` open it in the editor.
- [ ] Edit that external file, save, and confirm the change is on disk
  when reopened from Files.
- [ ] Grant Notes a single document through the system picker. Verify
  it opens without granting the entire folder. With read-only access,
  edit and press Back. Keep editing preserves the draft. Discard changes
  exits without modifying the file.
- [ ] Type while autosave runs, undo, then immediately close and reopen
  the note. The last visible text should match the saved text.
- [ ] Search finds notes by title and body text; an empty search shows a
  clear state.
- [ ] Rotate mid-edit with the keyboard up: text, cursor and scroll
  survive.
- [ ] Delete a note and confirm it leaves the list; a note with a very
  long line or large paste does not jank or crash the editor.

Result:

## Office (`app.nagisumi.office`)

- [ ] Open a PDF from Files and pick Office: pages render, scroll and
  pinch-zoom work, rotation keeps the page.
- [ ] Open a DOCX: text, headings and tables render readably.
- [ ] Open an XLSX: sheets switch, cells and numbers render, wide sheets
  scroll sideways.
- [ ] Open a PPTX: slides render in order and swiping moves between them.
- [ ] Open CSV/TSV and plain text/Markdown files: they render as a table
  or text, not as binary garbage.
- [ ] A corrupt document and an unsupported format both show a clear
  error instead of crashing.
- [ ] A large PDF (100+ pages) opens without freezing the app and
  backgrounding/returning keeps the page.

Result:

## Nearby (`app.nagisumi.nearby`)

- [ ] The app opens, asks for the notification/local-network permissions
  it needs, and shows this device as discoverable.
- [ ] Send a file to the LocalSend desktop app on the same Wi-Fi; the
  transfer completes and the file is intact.
- [ ] Receive a file sent from the desktop app; accept and decline both
  work, and the accepted file lands where the app says it does.
- [ ] Share a file from another app (Files, Gallery) and pick Nearby:
  `SEND`/`SEND_MULTIPLE */*` queues it for sending.
- [ ] Send several files at once and one large file; progress is shown
  and cancelling mid-transfer leaves no partial file behind.
- [ ] Background the app during a transfer: the foreground-service
  notification shows progress and the transfer finishes.
- [ ] With Wi-Fi off or on a different network, discovery shows a clear
  empty/error state instead of spinning forever.
- [ ] Rotate during discovery and during a transfer; state survives.

Result:

## Voice keyboard

- [ ] Stop dictation and immediately start another recording. The second
  recording stays active until stopped or silence ends the session.
- [ ] Switch fields while rewriting. The old transcript and Undo disappear,
  and no rewrite lands in the new field. Repeat with a password field.
- [ ] In a long document, dictate near the end and use Rewrite and Undo.
  Verify that only the dictated passage changes.
