# C6: Utsuroi playback request recovery

An invalid new request clears the old item instead of leaving its
picture or playback state under the new request. A later valid item
can start the engine after an empty launch. Permission and resolution
callbacks are tied to the current request. Retry reopens the same
source while access is available; clear permission errors do not
display a misleading retry of the old item. The controls remain
locked across requests and invalid playback cannot enter PiP.

Debug build, lint, and 28 unit tests passed. The A54 was tested first
using a task-isolated build and generated files: empty launch, valid A,
invalid B, valid C, same-source retry, lock preservation, and real
picture-in-picture with a valid unlocked clip passed. A final
disposable Android emulator checked same-task request recovery and
the native-engine availability path. Neither test read personal
media, and the test packages were removed.
