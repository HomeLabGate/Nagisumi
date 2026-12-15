# C2: Ema image viewer

The viewer keeps the requested or last settled media key instead of
falling back to a numeric position on a replacement list. If the image
is missing it shows an error and Back; a different photo is not rendered.

Pinch and the Zoom/Reset control scale the fitted image between 1× and 4×.
Panning is bounded by the actual fitted image. At a horizontal edge, a
deliberate outward drag can change pages; pinch gestures cannot turn a page.

Verification: debug build, Android lint and seven unit tests passed.
An isolated fixture app generated its own pictures in its cache.
On the Galaxy A54 first, and then on the disposable Android emulator,
the fixture covered a missing requested image with other images present,
reordering, rotation, deletion of the currently displayed image, failed
decoding, and zoom followed by inside-edge and past-edge swipes. Back
worked from both error states. No private gallery was opened, and the
temporary APK was removed.
