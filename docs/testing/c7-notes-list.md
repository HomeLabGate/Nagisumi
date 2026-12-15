# C7: Fude note search, anchor, and save retry

Notes use keyed lazy rows while retaining the grouped card styling.
Name and folder indexing/filtering run on a worker dispatcher. The
editor captures a stable row key and its offset before opening a note,
and the list restores that anchor after returning. Save failures keep
the draft and display Retry save.

Kotlin compilation and seven unit tests passed. A54 instrumentation
first populated 2,000 generated notes in the isolated app’s sandbox,
checked matching results and stable keys, and verified a simulated
write failure left the original untouched until an identical retry
succeeded. The final emulator repeated the fixture and visually
checked rapid search, visible Retry save, and returning to the same
note scroll anchor. Both temporary QA installations were removed.
