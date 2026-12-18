# Gemini prototype: Android port review

Reviewed the React prototype’s feature and server-proxy changes against
the signed Android v0.1.3 source. Port behavior into the native modules; do not ship
the React workspace or deploy its Node proxy.

| Area | Android decision |
| --- | --- |
| Fude Notes | Keep the existing cursor-aware editor, system IME, vault-scoped wiki links and backlinks. Add clickable Markdown tags and a cursor-aware Insert note link action. The preview stays open until the user chooses a matching note. |
| Nagare Feed and Music | Keep native stored playlists, playback state and media libraries. Feed already has Watch Later and Unwatched. Browser demo metadata and sample items are not Android data. |
| Files | Keep real device file operations and collision handling, native VERT conversion, and the existing server clients. Verify remote create/upload for each supported protocol separately before claiming parity. |
| Gallery | Keep the granted-folder timeline, persistent access, selection and Share. The prototype's move/delete edits a browser-side list, not the underlying Android files. Real move/delete needs permission, conflict and source-preservation tests before release. |
| Nearby Share | Keep the native discovery and transfer protocol, PIN challenge and incoming offer review. Browser-tab messaging is not a production transport. |
| Bunsho Office | Keep native CSV/TSV editing and document viewers. Browser-local edits are not a substitute for saving a document through the Android picker. |
| Player and Servers | Keep native Jellyfin Watch, movie/show filters, remote music and connection checks. Do not introduce a server that handles account credentials and media traffic on behalf of the device. |
| Home and Voice | Keep Android's opt-in blank-space lock and current on-device voice and settings. React click targeting and browser microphone recording do not transfer directly to Android. Test any remaining gap through its Android entry point. |

## Release gate

This initial native change affects Fude Notes. Keep v0.1.3 public while the patch
is verified. A follow-up package needs the same signing certificate, a higher
version code, an in-place upgrade check, standalone source reconciliation and a
matching release catalog. Do not relabel a debug build as a public update.
