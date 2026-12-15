# C4: Musubi send challenge and permissions

The in-process manager retains the challenged receiver and the original
send operation, not the entered PIN. Each request can be retried,
cancelled, or expired once. Retry checks the same known endpoint and
cannot follow a replacement receiver. The PIN dialog is deliberately
not saved across activity recreation.

Network permission is requested only at the Nearby action; there is no
network startup while it is denied. Optional notification permission
has its own explanatory action and is not a condition for sharing.

Debug build, lint and 15 tests passed. On the Galaxy A54 first, the
isolated QA build checked both denial paths, followed by instrumented
activity recreation, one-shot retry, cancel, disappeared peer and
timeout. The final isolated Android emulator checked actual Android
local-network denial and the visual PIN dialog losing typed test text
on rotation. No actual peer was contacted; the test application had
no Internet permission and was removed after use.
