// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.SimpleAppOrder

internal enum class MoveAction { Before, After, Page }

@Composable
internal fun rememberSimpleOrderEditor(): SimpleOrderEditor {
    val draft = rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
    val undo = rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
    val selected = rememberSaveable { mutableStateOf<String?>(null) }
    val action = rememberSaveable { mutableStateOf<MoveAction?>(null) }
    return remember { SimpleOrderEditor(draft, undo, selected, action) }
}

/** The pager displays this draft until Done. Nothing in the editor writes preferences. */
internal class SimpleOrderEditor(
    draft: MutableState<ArrayList<String>?>,
    undo: MutableState<ArrayList<String>?>,
    selected: MutableState<String?>,
    action: MutableState<MoveAction?>,
) {
    private var draft by draft
    private var previous by undo
    private var selectedId by selected
    var action by action
        private set

    private var dragBase by mutableStateOf<List<AppKey>?>(null)
    var dragged by mutableStateOf<AppKey?>(null)
        private set
    var capacity by mutableIntStateOf(1)

    val editing: Boolean get() = draft != null
    val order: List<AppKey> get() = draft?.mapNotNull(AppKey::parse).orEmpty()
    val selected: AppKey? get() = selectedId?.let(AppKey::parse)
    val canUndo: Boolean get() = previous != null && dragged == null

    fun begin(keys: List<AppKey>) {
        if (!editing) draft = encode(keys)
    }

    fun select(key: AppKey) {
        if (editing && dragged == null && key in order) {
            selectedId = key.serialize()
            action = null
        }
    }

    fun choose(move: MoveAction) {
        action = move
    }

    fun closeMove() {
        selectedId = null
        action = null
    }

    fun moveNear(target: AppKey, after: Boolean) {
        val key = selected ?: return
        update(SimpleAppOrder.moveNear(order, key, target, after))
        closeMove()
    }

    fun moveToPage(page: Int) {
        val key = selected ?: return
        update(SimpleAppOrder.move(order, key, page * capacity))
        closeMove()
    }

    private fun update(keys: List<AppKey>) {
        if (keys != order) {
            previous = draft
            draft = encode(keys)
        }
    }

    fun startDrag(key: AppKey) {
        if (!editing || selected != null || dragged != null || key !in order) return
        dragBase = order
        dragged = key
    }

    fun dragTo(index: Int) {
        val base = dragBase ?: return
        val key = dragged ?: return
        if (base.isNotEmpty()) {
            val next = SimpleAppOrder.move(base, key, index.coerceIn(base.indices))
            if (next != order) draft = encode(next)
        }
    }

    fun endDrag(commit: Boolean) {
        val base = dragBase ?: return
        if (!commit) draft = encode(base)
        else if (base != order) previous = encode(base)
        dragged = null
        dragBase = null
    }

    fun sync(available: List<AppKey>) {
        if (!editing) return
        if (dragged?.let { it !in available } == true) endDrag(commit = false)
        if (selected?.let { it !in available } == true) closeMove()
        val merged = SimpleAppOrder.visible(order, available)
        if (order != merged) draft = encode(merged)
    }

    fun undo(available: List<AppKey>) {
        if (!canUndo) return
        val before = previous?.mapNotNull(AppKey::parse).orEmpty()
        draft = encode(SimpleAppOrder.visible(before, available))
        previous = null
    }

    fun cancel() {
        closeMove()
        endDrag(commit = false)
        previous = null
        draft = null
    }

    private fun encode(keys: List<AppKey>) = ArrayList(keys.map(AppKey::serialize))
}
