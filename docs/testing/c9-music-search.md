# C9: Music library search and scrolling

Search has a fixed field and explicitly searches songs by title, artist, or album. Empty results offer Clear. Back restores the previous tab and scroll position; selecting another tab exits search. Only the current tab's library query is collected. Playback queue ownership is unchanged.

- Music debug Kotlin compilation and 33 media unit tests passed, including literal wildcard handling.
- Galaxy A54 first: an isolated offline build indexed 1,200 generated silent tracks while shuffling an existing generated library of 80. Current item and queue remained unchanged. Deep Songs scroll restored after Back and after switching through Artists. Search scope, no results, Clear and a matching result passed.
- Final clean emulator checked scope, matching and nonmatching searches, Clear, Back, and tab switching. The temporary package was removed from both devices.
