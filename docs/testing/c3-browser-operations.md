# C3: Todana browser navigation and safe moves

Toolbar and system Back share the same order: clear selection, close
search, ascend a directory, then leave. The working directory survives
recreation. Renames invalidate both the directory and search data,
selection is pruned against the displayed results, and sorting is
cached for the loaded list and settings.

Debug build, lint, and 26 unit tests passed. The A54 was tested first
using generated files in an isolated package. Both Back controls,
renaming a search result, rotation inside a nested folder, and preserving
the original after a denied move passed. Final emulator smoke repeated
denied-move integrity and Back. No existing app or personal files changed.
