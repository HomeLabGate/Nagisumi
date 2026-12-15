# C5: Nagare playback history

A visible, foreground video enters history once per visit only after
the current playback attempt has rendered a frame and is playing.
Each load uses its own Media3 key, so late frames cannot count for a
different or retried clip. Retry stays on the same page.

Debug build, lint, and six unit tests passed. First on the A54 and then
on the disposable Android emulator, isolated playback instrumentation
used a generated H.264 clip and a deliberately corrupt file. It
verified no entry before a delayed frame, no entry for a corrupt or
skipped clip, no duplicate on a second resume, and a same-page retry
that records only after playing. An emulator-only software decoder
worked around a failure in its virtual hardware decoder on the
offscreen test surface. No device media was accessed; fixtures removed.
