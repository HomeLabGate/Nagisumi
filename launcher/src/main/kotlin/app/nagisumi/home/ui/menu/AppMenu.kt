// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.menu

import android.content.pm.ShortcutInfo
import android.graphics.Rect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.launcher.core.AppKey

/** The icon a menu opened from; [bounds] are in window coordinates. */
data class MenuTarget(
    val key: AppKey,
    val label: String,
    val bounds: Rect,
    val inDock: Boolean,
)

/** What a menu row can ask the screen to do; the host applies it. */
class AppMenuActions(
    val shortcuts: suspend (AppKey) -> List<ShortcutInfo>,
    val onShortcut: (ShortcutInfo, Rect) -> Unit,
    val onAppInfo: (MenuTarget) -> Unit,
    val onUninstall: (MenuTarget) -> Unit,
    val onHide: (MenuTarget) -> Unit,
    val onRename: (MenuTarget) -> Unit,
    val onToggleDock: (MenuTarget) -> Unit,
    val onHiddenApps: () -> Unit,
    val isSystemApp: (AppKey) -> Boolean,
    val canAddToDock: Boolean,
    val onReplaceDock: ((MenuTarget) -> Unit)? = null,
    val onEditHome: (() -> Unit)? = null,
    val onCreateFolder: ((MenuTarget) -> Unit)? = null,
    val onRemovePageShortcut: ((MenuTarget) -> Unit)? = null,
)

/** Glass context menu anchored under (or over) the long-pressed icon. */
@Composable
fun AppMenu(
    target: MenuTarget,
    actions: AppMenuActions,
    onDismiss: () -> Unit,
) {
    val haptics = rememberHaptics()
    LaunchedEffect(target) { haptics.confirm() }
    val shortcuts by produceState(emptyList<ShortcutInfo>(), target.key) {
        value = actions.shortcuts(target.key)
    }
    val done: (() -> Unit) -> () -> Unit = { action -> { action(); onDismiss() } }

    Popup(
        popupPositionProvider = remember(target) { IconMenuPositioner(target.bounds) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            Modifier
                .width(MENU_WIDTH)
                .chromeGlass(NgRadius.Card)
                .padding(vertical = NgSpace.s),
        ) {
            shortcuts.forEach { shortcut ->
                MenuRow(shortcut.shortLabel?.toString() ?: shortcut.id) {
                    done { actions.onShortcut(shortcut, target.bounds) }()
                }
            }
            actions.onEditHome?.let { edit ->
                MenuRow(stringResource(R.string.simple_edit_home), done(edit))
            }
            if (!target.inDock) {
                actions.onCreateFolder?.let { create ->
                    MenuRow(stringResource(R.string.simple_folder_new), done { create(target) })
                }
                actions.onRemovePageShortcut?.let { remove ->
                    MenuRow(
                        stringResource(R.string.simple_library_remove_shortcut),
                        done { remove(target) },
                    )
                }
            }
            MenuRow(stringResource(R.string.menu_app_info), done { actions.onAppInfo(target) })
            if (!actions.isSystemApp(target.key)) {
                MenuRow(
                    stringResource(R.string.menu_uninstall),
                    done { actions.onUninstall(target) },
                )
            }
            MenuRow(stringResource(R.string.menu_hide), done { actions.onHide(target) })
            MenuRow(stringResource(R.string.menu_rename), done { actions.onRename(target) })
            if (target.inDock) {
                MenuRow(
                    stringResource(R.string.menu_remove_from_dock),
                    done { actions.onToggleDock(target) },
                )
                actions.onReplaceDock?.let { replace ->
                    MenuRow(
                        stringResource(R.string.menu_choose_dock_replacement),
                        done { replace(target) },
                    )
                }
            } else if (actions.canAddToDock) {
                MenuRow(
                    stringResource(R.string.menu_add_to_dock),
                    done { actions.onToggleDock(target) },
                )
            }
            MenuRow(stringResource(R.string.menu_hidden_apps), done(actions.onHiddenApps))
        }
    }
}

@Composable
private fun MenuRow(text: String, onClick: () -> Unit) {
    BasicText(
        text = text,
        style = NgType.body.copy(color = NgColors.TextPrimary),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = NgSpace.l, vertical = 12.dp),
    )
}

private val MENU_WIDTH = 224.dp

/** Below the icon when there is room, otherwise above; clamped to the window sides. */
private class IconMenuPositioner(private val icon: Rect) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = (icon.centerX() - popupContentSize.width / 2)
            .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val below = icon.bottom
        val y = if (below + popupContentSize.height <= windowSize.height) {
            below
        } else {
            (icon.top - popupContentSize.height).coerceAtLeast(0)
        }
        return IntOffset(x, y)
    }
}
