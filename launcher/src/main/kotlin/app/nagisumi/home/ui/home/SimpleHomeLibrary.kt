// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.ui.drawer.AppListRow
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.LibraryApp
import app.nagisumi.launcher.core.LibraryLocation
import app.nagisumi.launcher.core.SearchRanker
import kotlinx.coroutines.launch

@Composable
internal fun SimpleHomeLibrary(
    entries: List<LibraryApp>,
    iconLoader: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onShowShortcut: (AppKey, Boolean) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val byKey = remember(entries) { entries.associateBy { it.entry.key } }
    val duplicates = remember(entries) {
        entries.groupingBy { it.entry.label }.eachCount().filterValues { it > 1 }.keys
    }
    val results = remember(query, entries, byKey) {
        if (query.isBlank()) entries else
            SearchRanker.rank(query, entries.map { it.entry }).mapNotNull { byKey[it.key] }
    }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val fieldFocus = remember { FocusRequester() }
    val firstFocus = remember { FocusRequester() }

    fun moveFocus(index: Int, target: FocusRequester) {
        scope.launch {
            if (index >= list.layoutInfo.totalItemsCount) return@launch
            list.scrollToItem(index)
            withFrameNanos { }
            // A profile or query may change while scrolling a target into composition.
            runCatching { target.requestFocus() }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().clip(NgRadius.Card).background(NgColors.Surface)
            .imePadding().padding(NgSpace.m),
        state = list,
    ) {
        item {
            Text(stringResource(R.string.simple_library_title), style = NgType.title)
            Text(
                stringResource(R.string.simple_library_help),
                modifier = Modifier.padding(vertical = NgSpace.s),
                style = NgType.caption.copy(color = NgColors.TextSecondary),
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.search_hint)) },
                modifier = Modifier.fillMaxWidth().focusRequester(fieldFocus)
                    .onPreviewKeyEvent {
                        val forward = it.key == Key.DirectionDown ||
                            (it.key == Key.Tab && !it.isShiftPressed)
                        if (it.type == KeyEventType.KeyDown && forward && results.isNotEmpty()) {
                            moveFocus(1, firstFocus)
                            true
                        } else false
                    },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    if (results.isNotEmpty()) moveFocus(1, firstFocus)
                }),
                singleLine = true,
            )
        }
        if (results.isEmpty()) {
            item {
                Text(
                    stringResource(if (entries.isEmpty()) R.string.simple_home_empty
                    else R.string.simple_search_no_apps),
                    modifier = Modifier.padding(NgSpace.m),
                )
            }
        }
        itemsIndexed(results, key = { _, it -> it.entry.key.serialize() }) { index, item ->
            val app = item.entry
            val location = stringResource(when (item.location) {
                LibraryLocation.Page -> R.string.simple_library_on_page
                LibraryLocation.LibraryOnly -> R.string.simple_library_only
                LibraryLocation.Dock -> R.string.simple_library_in_dock
                LibraryLocation.Folder -> R.string.simple_library_in_folder
            })
            val subtitle = if (app.label !in duplicates) location else {
                val profile = stringResource(
                    if (app.isWorkProfile) R.string.simple_search_work_profile
                    else R.string.simple_search_personal_profile,
                )
                stringResource(R.string.simple_library_profile_location, profile, location)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    AppListRow(
                        app, iconLoader, onLaunch, onLongPress = null, secondaryLabel = subtitle,
                        modifier = if (index == 0) Modifier.focusRequester(firstFocus)
                            .onPreviewKeyEvent {
                                val back = it.key == Key.DirectionUp ||
                                    (it.key == Key.Tab && it.isShiftPressed)
                                if (it.type == KeyEventType.KeyDown && back) {
                                    moveFocus(0, fieldFocus)
                                    true
                                } else false
                            } else Modifier,
                    )
                }
                if (item.location == LibraryLocation.Page ||
                    item.location == LibraryLocation.LibraryOnly
                ) {
                    val add = item.location == LibraryLocation.LibraryOnly
                    IconButton(onClick = { onShowShortcut(app.key, add) }) {
                        Icon(
                            if (add) Icons.Outlined.Add else Icons.Outlined.Remove,
                            contentDescription = stringResource(
                                if (add) R.string.simple_library_add_action
                                else R.string.simple_library_remove_action,
                                app.label,
                            ),
                        )
                    }
                }
            }
        }
    }
}
