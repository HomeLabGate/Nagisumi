# C8: wide read-only sheets

The XLSX viewer composes only visible columns plus two columns of overscan on each side. The header row and row numbers stay pinned, and scroll state is restored on rotation. This change does not affect spreadsheet editing.

- Debug Kotlin compilation and 13 office unit tests passed, including column-window bounds and resize behavior.
- Galaxy A54 first: a generated 120-row × 200-column workbook parsed correctly, reached the first and last values, and restored both scroll offsets on activity recreation. The imported fixture SHA-256 was unchanged.
- Final synthetic Android emulator: checked the visible first and last cell, frozen labels, and row/column context after rotation. Temporary QA packages were removed from both devices.
