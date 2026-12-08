# Intents and deep links

Audit from task 060. Every suite app answers `nagisumi://<app>/<route>` deep
links through an exported `DeepLinkActivity` guarded by the signature
permission `app.nagisumi.permission.SUITE`, which every suite app (and the
launcher) declares and uses. Only apps signed with the suite key can call
these routes. The route table lives in `:core:contracts` (`SuiteRoutes`);
a unit test asserts every `SuiteApp` has at least one route.

Routes: `home` opens the app (the matched route is passed to `MainActivity`
as the `app.nagisumi.extra.ROUTE` extra), `open?uri=<encoded uri>` opens a
document through the app's existing `ACTION_VIEW` handling, and Music also
answers `now-playing`.

| App | Package | Deep links | Other intent filters |
| --- | --- | --- | --- |
| Feed | `app.nagisumi.feed` | `nagisumi://feed/home` | `MAIN`/`LAUNCHER` |
| Gallery | `app.nagisumi.gallery` | `nagisumi://gallery/home`, `nagisumi://gallery/open?uri=` | `MAIN`/`LAUNCHER`, `VIEW image/*` |
| Music | `app.nagisumi.music` | `nagisumi://music/home`, `nagisumi://music/now-playing` | `MAIN`/`LAUNCHER`, `VIEW audio/*` |
| Player | `app.nagisumi.player` | `nagisumi://player/home`, `nagisumi://player/open?uri=` | `MAIN`/`LAUNCHER`; FullPlayer `VIEW video/*` (content/file/http/https, BROWSABLE), `VIEW application/x-matroska` (content/file) |
| Files | `app.nagisumi.files` | `nagisumi://files/home` | `MAIN`/`LAUNCHER` |
| Notes | `app.nagisumi.notes` | `nagisumi://notes/home`, `nagisumi://notes/open?uri=` | `MAIN`/`LAUNCHER`, `VIEW`/`EDIT text/markdown`, `text/plain` |
| Office | `app.nagisumi.office` | `nagisumi://office/home`, `nagisumi://office/open?uri=` | `MAIN`/`LAUNCHER`, `VIEW` PDF, DOCX, XLSX, PPTX, CSV/TSV, `text/plain`, `text/markdown` |
| Nearby | `app.nagisumi.nearby` | `nagisumi://nearby/home` | `MAIN`/`LAUNCHER`, `SEND`/`SEND_MULTIPLE */*` |
| Icons | `app.nagisumi.icons` | `nagisumi://icons/home` (contract only, app not built yet) | - |
| Wallpapers | `app.nagisumi.wallpapers` | `nagisumi://wallpapers/home` (contract only, app not built yet) | - |
| Launcher | (launcher applicationId) | none | `MAIN`/`HOME`/`LAUNCHER`; declares and uses `app.nagisumi.permission.SUITE` to call suite deep links |

Notes:

- Debug builds use the `.debug` applicationId suffix but the same deep link
  hosts and permission name, so a debug and a release build of the suite
  cannot be installed side by side (duplicate signature permission).
- `open?uri=` forwards as `ACTION_VIEW` with read/write URI grants; the
  caller must already hold a grant for the document URI.
