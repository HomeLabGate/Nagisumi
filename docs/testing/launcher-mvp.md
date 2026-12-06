# Launcher MVP device checklist

Run this on the Galaxy A54 with the debug build of `app.nagisumi.home` (Phase 1, tasks 011–031).
Fill in each `Result:` line with PASS, FAIL (say what happened) or SKIP (say why). Tell the agent
about every FAIL before the next phase starts.

Tip: check 1 first. Several checks (shortcuts, role) only work while Nagisumi is the home app.

## 1. Default home role

**Do:** Install the debug build. Press Home and choose Nagisumi, Just once, then Always. Open Settings → Home screen.

**Expect:** Nagisumi can be chosen as home. Settings says it is your home screen. Before choosing Always, the card 'Make Nagisumi your home screen' shows above the dock; Set opens the system dialog and the card disappears afterwards; × hides it for good.

Result:

## 2. Wallpaper and scrim

**Do:** Set any bright wallpaper and press Home.

**Expect:** The wallpaper is visible, darker toward the bottom (scrim), clock text stays readable. Back on home does nothing.

Result:

## 3. Clock and date

**Do:** Look top-left. Switch the system between 12 h and 24 h. Tap the clock.

**Expect:** Large light clock with the date line below. The format follows the system after a minute at most. Tapping the clock opens the alarms list.

Result:

## 4. Drawer: open and close

**Do:** Swipe up from the middle of home. Swipe down at the top of the grid. Press Back with the drawer open.

**Expect:** The drawer follows the finger and settles with a small spring, one tick haptic when it opens. Swipe down at the top or Back closes it. Home shrinks and fades while it opens.

Result:

## 5. Drawer: blur

**Do:** Open the drawer over a colourful wallpaper.

**Expect:** The wallpaper behind the drawer is blurred and the sheet is see-through glass.

Result:

## 6. Drawer: grid and launch

**Do:** Scroll the grid. Tap an app. Return home.

**Expect:** Icons and one-line labels in 4 columns. The app opens with the system animation and the drawer is closed when you come back.

Result:

## 7. Search: by name and initials

**Do:** Open the drawer and type part of an app name, then its initials (for example the first letters of two words).

**Expect:** Ranked results appear, the top hit is highlighted, Go/Enter launches it. Clear (×) restores the grid. Rotate with a query typed: the query stays.

Result:

## 8. Search: web fallback

**Do:** Type text that matches no app and press Go, or tap the row.

**Expect:** One row 'Search the web for …' appears and opens a web search in your browser app.

Result:

## 9. Search never shows hidden apps

**Do:** Hide an app (see check 15), then search for its name.

**Expect:** The hidden app is not listed.

Result:

## 10. Letter scrubber

**Do:** Drag along the A–Z strip on the right of the grid, then tap a letter.

**Expect:** The grid jumps to that letter, a bubble shows it, and a tick haptic fires on each new letter. Letters with no apps are absent. The strip is hidden while searching.

Result:

## 11. Long-press menu

**Do:** Long-press an app in the drawer.

**Expect:** A glass menu opens next to the icon with a confirm haptic: App info, Uninstall (not for system apps), Hide, Rename, Add to dock, Hidden apps…, plus up to 4 app shortcuts when the app has them. Tapping outside closes it.

Result:

## 12. App shortcuts

**Do:** Long-press an app that has shortcuts (for example a messenger or the camera).

**Expect:** Its shortcuts appear at the top of the menu and tapping one opens it. This needs Nagisumi to be the home app.

Result:

## 13. Dock defaults

**Do:** On first run with an empty dock look at the dock.

**Expect:** Up to four slots are filled with your dialer, messages, browser and camera apps. Missing ones are left as faint plus slots.

Result:

## 14. Dock: edit

**Do:** Tap a faint plus slot, pick an app. Long-press a dock icon and choose Remove from dock. Restart the launcher (force stop it).

**Expect:** Picking fills that slot. Removing empties it. After a restart the dock stays as you left it, even if you emptied it completely.

Result:

## 15. Hide and rename

**Do:** Long-press an app → Hide. Open the drawer, then Hidden apps… from the menu or Settings → Apps. Unhide it. Long-press another app → Rename, save, then Reset.

**Expect:** Hidden apps leave the grid and dock and show on the Hidden apps screen with Unhide. A rename appears in the grid and in search; Reset returns the system name; saving a blank name also resets.

Result:

## 16. Swipe-down shade

**Do:** Swipe down on empty home space.

**Expect:** The notification shade opens. On a ROM that blocks it, nothing happens and nothing crashes.

Result:

## 17. Pinch to settings

**Do:** Pinch two fingers together on home.

**Expect:** Settings opens. Drag up/down and the pager still work.

Result:

## 18. Home long-press menu

**Do:** Long-press empty home space.

**Expect:** A small glass menu shows Settings, Widgets and Wallpaper at the touch point. Widgets scrolls to the widgets page. Wallpaper opens the system wallpaper chooser.

Result:

## 19. Pager and dots

**Do:** Swipe left and right on home.

**Expect:** Two pages: Home and Widgets. The page dots above the dock follow the swipe, and vertical drawer drag works on both pages.

Result:

## 20. Widgets

**Do:** On the Widgets page tap Add widget, pick a widget (one with a setup screen too), then long-press it and choose Remove widget.

**Expect:** The picker lists widgets grouped by app with previews. The widget appears full width at its natural height, updates live, and is removed on request. Restart the launcher: widgets stay.

Result:

## 21. Glance cards

**Do:** Set an alarm and look under the clock. Plug in the charger.

**Expect:** Next alarm and battery cards appear; the alarm card disappears when no alarm is set; the battery card says charging while plugged in. Tapping them opens alarms and battery usage.

Result:

## 22. Settings screen

**Do:** Open Settings (gear in the drawer search row, pinch, or home menu). Change columns to 5, toggle keyboard-on-drawer, change dock size.

**Expect:** Changes apply at once: the drawer uses 5 columns, the keyboard opens with the drawer when switched on, and the dock grows or shrinks keeping the first icons.

Result:

## 23. Backup and restore

**Do:** Settings → Backup → Export, save the file. Change some settings. Restore the file. Then try restoring a random text file.

**Expect:** Export reports success. Restore brings back the saved dock, hidden apps, renames and options (widgets on this phone are kept). A wrong file shows a clear message and changes nothing.

Result:

## 24. About and licences

**Do:** Settings → About.

**Expect:** Version name, 'Based on Nagisumi by Pourya FA', a source link that opens the repository, and a licences screen with the GPL text and the third-party notices.

Result:

## 25. Uninstall updates the list

**Do:** Install a small app, check it is in the drawer, then uninstall it from the long-press menu.

**Expect:** The app appears and disappears from the drawer without restarting the launcher.

Result:

## 26. Work profile apps

**Do:** With a work profile set up, open the drawer.

**Expect:** Work apps are listed as well and launch. (Skip if you have no work profile.)

Result:

## 27. Rotation

**Do:** Rotate the phone on home, in the drawer, in search and in Settings.

**Expect:** Nothing is lost: open drawer, query, current page and settings stay.

Result:

## 28. Font scale 200%

**Do:** Set the system font size to the largest and display size to large; look at home, drawer, menu and settings.

**Expect:** Text stays readable, labels truncate with an ellipsis, nothing overlaps the dock or gets cut off.

Result:

## 29. Battery saver (no blur)

**Do:** Turn battery saver on, then open the drawer.

**Expect:** The drawer still works; without blur the sheet and scrim are nearly opaque instead. Turn battery saver off and the blur returns.

Result:
