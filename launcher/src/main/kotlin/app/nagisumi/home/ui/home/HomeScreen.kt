// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import android.graphics.Rect
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import app.nagisumi.home.R
import app.nagisumi.home.data.DockAvailability
import app.nagisumi.home.system.GlanceState
import app.nagisumi.launcher.core.AppKey
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType

private val WIDGETS_BOTTOM_RESERVE = 190.dp
private val DockSlotSize = 56.dp

/** Home page: clock and date top-left, empty glass dock floating above the gesture bar. */
@Composable
fun HomeScreen(
    clock: ClockState,
    onClockClick: () -> Unit,
    dock: List<AppKey?>,
    dockLabels: Map<AppKey, String> = emptyMap(),
    dockAvailability: Map<AppKey, DockAvailability> = emptyMap(),
    dockIcon: @Composable (AppKey) -> Unit,
    onDockClick: (AppKey, Rect) -> Unit,
    onDockLongClick: (AppKey, Rect) -> Unit,
    onEmptySlotClick: (Int) -> Unit,
    onSwipeDown: () -> Unit,
    onPinchIn: () -> Unit,
    onLongPressEmpty: (IntOffset) -> Unit,
    glance: GlanceState,
    onAlarmClick: () -> Unit,
    onBatteryClick: () -> Unit,
    pagerState: PagerState,
    widgetsPage: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    canSwipeDown: () -> Boolean = { true },
    banner: (@Composable () -> Unit)? = null,
    onDoubleTapEmpty: (() -> Unit)? = null,
) {
    val longPressEmpty = rememberUpdatedState(onLongPressEmpty)
    val doubleTapEmpty = rememberUpdatedState(onDoubleTapEmpty)
    val canLock = onDoubleTapEmpty != null && pagerState.currentPage == 0
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NgColors.HomeScrimTop, NgColors.HomeScrimBottom),
                ),
            )
            // Inside the insets, so a pull from the status bar edge is not our gesture.
            // Search owns the keyboard. Keep the desktop still and let widgets handle the IME.
            .windowInsetsPadding(
                if (pagerState.currentPage == 0) {
                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                } else {
                    WindowInsets.safeDrawing
                },
            )
            .homeGestures(canSwipeDown, onSwipeDown, onPinchIn)
            .pointerInput(canLock) {
                // Children (clock, dock) handle their own presses; this fires on bare space.
                detectTapGestures(
                    onDoubleTap = if (canLock) ({ doubleTapEmpty.value?.invoke() }) else null,
                    onLongPress = { offset ->
                        longPressEmpty.value(IntOffset(offset.x.toInt(), offset.y.toInt()))
                    },
                )
            }
            .padding(horizontal = NgSpace.screenH),
    ) {
        // Horizontal page changes remain independent of vertical widget scrolling.
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            if (page == 0) {
                Column(Modifier.padding(top = NgSpace.xl)) {
                    val clockLabel = stringResource(R.string.home_clock_open)
                    BasicText(
                        text = clock.time,
                        style = NgType.clockLarge.copy(color = NgColors.TextPrimary),
                        modifier = Modifier
                            .semantics(mergeDescendants = true) {
                                contentDescription = "${clock.time}, $clockLabel"
                                role = Role.Button
                            }
                            .clickable(onClick = onClockClick),
                    )
                    BasicText(
                        text = clock.date,
                        style = NgType.body.copy(color = NgColors.TextSecondary),
                    )
                    GlanceCards(
                        state = glance,
                        onAlarmClick = onAlarmClick,
                        onBatteryClick = onBatteryClick,
                        modifier = Modifier.padding(top = NgSpace.l),
                    )
                }
            } else {
                // Keeps the widgets clear of the dock and page dots below.
                Box(Modifier.fillMaxSize().padding(bottom = WIDGETS_BOTTOM_RESERVE)) {
                    widgetsPage()
                }
            }
        }
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = NgSpace.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NgSpace.l),
        ) {
            banner?.invoke()
            PageDots(count = pagerState.pageCount, current = pagerState.currentPage)
            Dock(
                dock = dock,
                labels = dockLabels,
                availability = dockAvailability,
                icon = dockIcon,
                onClick = onDockClick,
                onLongClick = onDockLongClick,
                onEmptyClick = onEmptySlotClick,
            )
        }
    }
}

/** Glass pill with one circular slot per dock position; empty slots show a faint plus. */
@Composable
internal fun Dock(
    dock: List<AppKey?>,
    labels: Map<AppKey, String>,
    availability: Map<AppKey, DockAvailability>,
    icon: @Composable (AppKey) -> Unit,
    onClick: (AppKey, Rect) -> Unit,
    onLongClick: (AppKey, Rect) -> Unit,
    onEmptyClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    opaque: Boolean = false,
    replaceUnavailable: Boolean = false,
) {
    // Five fixed slots used to squeeze the last app on narrow phones. Reduce gaps first.
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val available = maxWidth - NgSpace.m * 2
        val gap = ((available - DockSlotSize * dock.size) / (dock.size - 1))
            .coerceIn(NgSpace.xs, NgSpace.l)
        val slotSize = ((available - gap * (dock.size - 1)) / dock.size)
            .coerceIn(NgSpace.xs, DockSlotSize)
        Row(
            modifier = Modifier
                .chromeGlass(NgRadius.Pill)
                .then(if (opaque) Modifier.background(NgColors.SurfaceHigh) else Modifier)
                .padding(NgSpace.m),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            dock.forEachIndexed { slot, key ->
                val state = availability[key]
                if (key == null || state == DockAvailability.MISSING) {
                    val label = if (key == null) {
                        stringResource(R.string.dock_add_app)
                    } else {
                        stringResource(R.string.dock_replace_app, labels[key] ?: key.packageName)
                    }
                    PlaceholderSlot(slotSize, label, "+", onClick = { onEmptyClick(slot) })
                } else if (state != DockAvailability.READY) {
                    val label = stringResource(
                        R.string.dock_unavailable_app, labels[key] ?: key.packageName,
                    )
                    PlaceholderSlot(
                        slotSize, label, "–",
                        onClick = if (replaceUnavailable) ({ onEmptyClick(slot) }) else null,
                    )
                } else {
                    var bounds by remember { mutableStateOf(Rect()) }
                    Box(
                        Modifier
                            .size(slotSize)
                            .onGloballyPositioned { coords ->
                                val r = coords.boundsInWindow()
                                bounds = Rect(
                                    r.left.toInt(), r.top.toInt(),
                                    r.right.toInt(), r.bottom.toInt(),
                                )
                            }
                            .semantics(mergeDescendants = true) {
                                contentDescription = labels[key] ?: key.packageName
                                role = Role.Button
                            }
                            .combinedClickable(
                                onLongClick = { onLongClick(key, bounds) },
                                onClick = { onClick(key, bounds) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) { icon(key) }
                }
            }
        }
    }
}

@Composable
private fun PlaceholderSlot(size: Dp, label: String, glyph: String, onClick: (() -> Unit)? = null) {
    val action = Modifier.clickable(enabled = onClick != null) { onClick?.invoke() }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(NgColors.TextTertiary.copy(alpha = 0.15f))
            .semantics(mergeDescendants = true) {
                contentDescription = label
                role = Role.Button
            }
            .then(action),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(glyph, style = NgType.title.copy(color = NgColors.TextTertiary))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Preview(showBackground = true, backgroundColor = 0xFF000000, fontScale = 2f)
@Composable
private fun HomeScreenPreview() {
    NagisumiTheme {
        HomeScreen(
            clock = ClockState("9:41", "Sunday, 6 December"),
            onClockClick = {},
            dock = listOf(null, null, null, null),
            dockIcon = {},
            onDockClick = { _, _ -> },
            onDockLongClick = { _, _ -> },
            onEmptySlotClick = {},
            onSwipeDown = {},
            onPinchIn = {},
            onLongPressEmpty = {},
            glance = GlanceState(),
            onAlarmClick = {},
            onBatteryClick = {},
            pagerState = rememberPagerState { 2 },
            widgetsPage = {},
        )
    }
}
