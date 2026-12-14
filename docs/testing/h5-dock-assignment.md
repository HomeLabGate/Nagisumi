# H5 · Explain dock moves before saving them

The dock picker labels an app's existing slot in both the list and search results,
including the slot number in its Android accessibility label. Picking a pinned app previews the
source and destination and says that the source slot will be empty. Replacing a
pin also says what will be removed from the dock. Nothing is moved, uninstalled,
or written just to show a preview. Back or Cancel dismisses the preview and
returns to the picker; the saved pins stay put. An unpinned app can fill an
empty slot directly. Selecting an app already in the destination is a no-op.

A preview stays pending across Activity rotation. On confirmation the store
checks the source and destination again before applying the single change. If
one changed in the meantime, the picker asks for a fresh choice rather than
changing a different slot from the one previewed. Search Go uses the same
selection path as a tap and does nothing for an empty query.

## Recheck

    ./gradlew :launcher-core:test :launcher:testDebugUnitTest :launcher:assembleDebug

Run the phone cases in a disposable launcher with five synthetic slots: reach
slot five at 320 dp with 200% text, read the existing slot badge, and try
rotation, Back, selecting the newly pinned app a second time, and Go with
both an empty and a filtered query. Check the dock before preview, after
cancel, and after confirm. Try a missing-target replacement as well.

References: [Compose state saving](https://developer.android.com/develop/ui/compose/state-saving),
[Compose dialogs](https://developer.android.com/develop/ui/compose/components/dialog),
and [DataStore transactions](https://developer.android.com/topic/libraries/architecture/datastore).

## Results · Galaxy A54

- At 320 dp and 200% text, slot five opened its picker and the move preview
  named exactly which slot would become empty. The same preview survived
  rotation to landscape and back. Back dismissed the preview, then the
  picker, without changing any pins.
- Empty Go left the picker and dock unchanged. Filtered Go opened the same
  preview as a tap; Confirm moved the pin exactly once.
- Picking the moved app again still showed its current source. Cancel left
  both slots untouched. A different app replaced the missing pin only
  after confirmation.
- An isolated Android accessibility probe verified each tested app and its
  current slot were exposed together in one label. A real TalkBack voice
  session was not used.

All 110 unit tests and the uninstrumented debug build passed. The original
QA APK was restored. Test settings were held in memory, and the A54's daily
launcher APK and default Home role were not changed.
