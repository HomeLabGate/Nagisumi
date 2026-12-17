// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.GlassSheet
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgMotion
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.ui.common.AppIconSize
import app.nagisumi.home.ui.drawer.AppCell
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.NotificationBadgeMode
import app.nagisumi.launcher.core.SimplePageLayout
import app.nagisumi.launcher.core.VisibleSimpleHomeFolder
import kotlinx.coroutines.launch

private val PanelTriggerMinHeight = 48.dp
private val SimpleHomeCellMinWidth = 64.dp
private val PageControlsHeight = 48.dp

/** Optional app-first layout using the same app data and launch path as the normal drawer. */
@Composable
internal fun SimpleHomeScreen(
    apps: List<AppEntry>,
    desktopRequest: Long,
    showLabels: Boolean,
    iconLoader: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onLongPress: (AppEntry, Rect) -> Unit,
    onOpenPanel: () -> Unit,
    banner: (@Composable () -> Unit)?,
    dock: (@Composable () -> Unit)? = null,
    onOpenSearch: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    editor: SimpleOrderEditor? = null,
    editToolbar: (@Composable () -> Unit)? = null,
    folders: Map<AppKey, VisibleSimpleHomeFolder> = emptyMap(),
    onOpenFolder: (String) -> Unit = {},
    library: (@Composable () -> Unit)? = null,
    leadingWidgets: (@Composable () -> Unit)? = null,
    widgetsRequest: Long = 0L,
    onDoubleTapEmpty: (() -> Unit)? = null,
    badgeMode: NotificationBadgeMode = NotificationBadgeMode.OFF,
    badgeCount: (AppKey) -> Int = { 0 },
) {
    val openPanel by rememberUpdatedState(onOpenPanel)
    val panelLabel = stringResource(R.string.simple_home_quick_panel)
    Column(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(NgColors.HomeScrimTop, NgColors.HomeScrimBottom)),
            )
            .windowInsetsPadding(
                WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    .union(WindowInsets.mandatorySystemGestures.only(WindowInsetsSides.Bottom)),
            )
            .semantics {
                if (editToolbar == null) {
                    customActions = listOf(CustomAccessibilityAction(panelLabel) {
                        openPanel()
                        true
                    })
                }
            }
            .padding(horizontal = NgSpace.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        banner?.invoke()
        SimpleHomePages(
            apps, desktopRequest, showLabels, iconLoader, onLaunch, onLongPress,
            modifier = Modifier.weight(1f),
            onOpenSearch = onOpenSearch,
            editor = editor,
            folders = folders,
            onOpenFolder = onOpenFolder,
            library = library,
            leadingWidgets = leadingWidgets,
            widgetsRequest = widgetsRequest,
            onDoubleTapEmpty = onDoubleTapEmpty,
            badgeCount = badgeCount,
            badgeMode = badgeMode,
        )
        if (editToolbar != null) {
            dock?.invoke()
            editToolbar()
        } else {
            Box(
                Modifier.fillMaxWidth().heightIn(min = PanelTriggerMinHeight)
                    // The swipe starts just above Android's Home gesture area. A tap still
                    // belongs to the dock, and horizontal paging stays on the page body.
                    .pointerInput(Unit) {
                        val threshold = NgSpace.xl.toPx()
                        var displacement = 0f
                        detectVerticalDragGestures(
                            onDragStart = { displacement = 0f },
                            onDragEnd = { if (displacement <= -threshold) openPanel() },
                        ) { _, amount -> displacement += amount }
                    }.padding(bottom = NgSpace.m),
                contentAlignment = Alignment.Center,
            ) {
                dock?.invoke()
            }
        }
    }
}

@Composable
private fun SimpleHomePages(
    apps: List<AppEntry>,
    desktopRequest: Long,
    showLabels: Boolean,
    iconLoader: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onLongPress: (AppEntry, Rect) -> Unit,
    modifier: Modifier = Modifier,
    onOpenSearch: (() -> Unit)? = null,
    editor: SimpleOrderEditor? = null,
    folders: Map<AppKey, VisibleSimpleHomeFolder> = emptyMap(),
    onOpenFolder: (String) -> Unit = {},
    library: (@Composable () -> Unit)? = null,
    leadingWidgets: (@Composable () -> Unit)? = null,
    widgetsRequest: Long = 0L,
    onDoubleTapEmpty: (() -> Unit)? = null,
    badgeMode: NotificationBadgeMode = NotificationBadgeMode.OFF,
    badgeCount: (AppKey) -> Int = { 0 },
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val keys = remember(apps) { apps.map { it.key } }
        var anchor by rememberSaveable(desktopRequest) { mutableStateOf<String?>(null) }
        var showingLibrary by rememberSaveable(desktopRequest) { mutableStateOf(false) }
        var showingWidgets by rememberSaveable(desktopRequest) { mutableStateOf(false) }
        var handledWidgets by rememberSaveable { mutableLongStateOf(widgetsRequest) }
        val reduced = NgMotion.rememberReduced()
        val scope = rememberCoroutineScope()
        val columns = (maxWidth / SimpleHomeCellMinWidth).toInt().coerceIn(1, 4)
        val labelHeight = if (showLabels) {
            with(LocalDensity.current) { NgType.label.lineHeight.toDp() } + NgSpace.xs
        } else 0.dp
        val rowHeight = AppIconSize + labelHeight + NgSpace.m
        val gridHeight = maxHeight - PageControlsHeight - NgSpace.m
        val rows = (gridHeight / rowHeight).toInt().coerceAtLeast(1)
        val layout = remember(keys, columns, rows) { SimplePageLayout(keys, columns * rows) }
        var lastCapacity by rememberSaveable { mutableIntStateOf(layout.capacity) }
        SideEffect { editor?.capacity = layout.capacity }
        val firstAppPage = if (leadingWidgets == null) 0 else 1
        var lastFirstAppPage by rememberSaveable { mutableIntStateOf(firstAppPage) }
        val libraryIndex = firstAppPage + layout.pageCount
        val hasLibrary = library != null
        val pages = libraryIndex + if (hasLibrary) 1 else 0
        val pager = rememberPagerState(
            initialPage = when {
                showingWidgets && leadingWidgets != null -> 0
                showingLibrary && hasLibrary -> libraryIndex
                else -> firstAppPage + layout.pageFor(anchor?.let { AppKey.parse(it) }, 0)
            },
        ) { pages }
        val widgetsOpen = leadingWidgets != null && pager.settledPage == 0
        BackHandler(enabled = widgetsOpen) { scope.launch { pager.scrollToPage(firstAppPage) } }
        LaunchedEffect(widgetsRequest, firstAppPage) {
            if (widgetsRequest != handledWidgets && firstAppPage > 0) {
                handledWidgets = widgetsRequest
                showingWidgets = true
                pager.scrollToPage(0)
            }
        }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            LaunchedEffect(layout, desktopRequest, hasLibrary, firstAppPage) {
                val target = when {
                    showingWidgets && firstAppPage > 0 -> 0
                    showingLibrary && hasLibrary -> libraryIndex
                    editor?.editing == true && lastCapacity == layout.capacity &&
                        lastFirstAppPage == firstAppPage ->
                        pager.settledPage.coerceIn(0, layout.pageCount - 1)
                    anchor == null -> firstAppPage
                    else -> firstAppPage + layout.pageFor(
                        anchor?.let { AppKey.parse(it) }, pager.settledPage - firstAppPage,
                    )
                }
                lastCapacity = layout.capacity
                lastFirstAppPage = firstAppPage
                pager.scrollToPage(target)
                snapshotFlow { pager.settledPage }.collect { page ->
                    showingLibrary = hasLibrary && page == libraryIndex
                    showingWidgets = firstAppPage > 0 && page == 0
                    if (showingLibrary || showingWidgets) return@collect
                    val pageKeys = layout.keysOn(page - firstAppPage)
                    if (pageKeys.none { it.serialize() == anchor }) {
                        anchor = pageKeys.firstOrNull()?.serialize()
                    }
                }
            }
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f).fillMaxWidth().then(
                    if (editor?.editing == true) {
                        Modifier.simpleReorderGesture(editor, pager, layout, columns, rowHeight)
                    } else Modifier,
                ),
                userScrollEnabled = editor?.dragged == null,
                verticalAlignment = Alignment.Top,
            ) { page ->
                if (page == 0 && leadingWidgets != null) {
                    if (widgetsOpen) leadingWidgets()
                    return@HorizontalPager
                }
                if (page == libraryIndex && library != null) {
                    library()
                    return@HorizontalPager
                }
                Column(
                    Modifier.fillMaxSize().simpleSearchPull(onOpenSearch).then(
                        if (onDoubleTapEmpty != null && editor?.editing != true) {
                            Modifier.pointerInput(onDoubleTapEmpty) {
                                detectTapGestures(onDoubleTap = { onDoubleTapEmpty() })
                            }
                        } else Modifier,
                    ).padding(top = NgSpace.m),
                ) {
                    val start = (page - firstAppPage) * layout.capacity
                    if (apps.isEmpty()) {
                        BasicText(
                            text = stringResource(R.string.simple_home_empty),
                            style = NgType.body.copy(color = NgColors.TextPrimary),
                        )
                    }
                    for (row in 0 until rows) {
                        Row(Modifier.fillMaxWidth().height(rowHeight)) {
                            for (column in 0 until columns) {
                                val app = apps.getOrNull(start + row * columns + column)
                                val held = app != null && editor?.dragged == app.key
                                Box(
                                    Modifier.weight(1f).then(
                                        if (held) Modifier.background(
                                            NgColors.ChromeHighlight, NgRadius.Small,
                                        ) else Modifier,
                                    ),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    if (app != null) {
                                        key(app.key) {
                                            val folder = folders[app.key]
                                            if (folder != null) {
                                                SimpleHomeFolderCell(folder, showLabels, iconLoader) {
                                                    onOpenFolder(folder.folder.id)
                                                }
                                            } else AppCell(
                                                app,
                                                iconLoader,
                                                onLaunch = { key, bounds ->
                                                    if (editor?.editing == true) editor.select(key)
                                                    else onLaunch(key, bounds)
                                                },
                                                onLongPress = onLongPress.takeUnless {
                                                    editor?.editing == true
                                                },
                                                showLabel = showLabels,
                                                badgeCount = badgeCount(app.key),
                                                badgeMode = badgeMode,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val page = pager.currentPage.coerceIn(0, pages - 1)
            fun moveTo(target: Int) {
                scope.launch {
                    if (reduced) pager.scrollToPage(target) else pager.animateScrollToPage(target)
                }
            }
            Row(
                Modifier.height(PageControlsHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { moveTo(page - 1) }, enabled = page > 0) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.simple_home_previous_page),
                    )
                }
                BasicText(
                    stringResource(R.string.simple_home_page_count, page + 1, pages),
                    style = NgType.label.copy(color = NgColors.TextPrimary),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                IconButton(onClick = { moveTo(page + 1) }, enabled = page < pages - 1) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.simple_home_next_page),
                    )
                }
                if (onOpenSearch != null) {
                    IconButton(onClick = onOpenSearch) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.search_hint),
                        )
                    }
                }
            }
        }
    }
}

/** Pull only on the app page body; lists, widget pages and the system edges keep their gestures. */
@Composable
private fun Modifier.simpleSearchPull(onOpen: (() -> Unit)?): Modifier {
    val open by rememberUpdatedState(onOpen)
    if (onOpen == null) return this
    return pointerInput(Unit) {
        val threshold = NgSpace.xxl.toPx()
        var drag = 0f
        var fired = false
        detectVerticalDragGestures(onDragStart = { drag = 0f; fired = false }) { _, amount ->
            drag += amount
            if (!fired && drag > threshold) {
                fired = true
                open?.invoke()
            }
        }
    }
}

/** Quick access to the same widget page, not a second AppWidgetHost surface. */
@Composable
internal fun SimpleHomePanel(
    onOpenWidgets: () -> Unit,
    onOpenSettings: () -> Unit,
    onUseStandardHome: () -> Unit,
    onDismiss: () -> Unit,
) {
    GlassSheet(onDismiss = onDismiss) {
        BasicText(
            text = stringResource(R.string.simple_home_quick_panel),
            style = NgType.title.copy(color = NgColors.TextPrimary),
        )
        SettingsRow(title = stringResource(R.string.menu_widgets), onClick = onOpenWidgets)
        SettingsRow(title = stringResource(R.string.menu_settings), onClick = onOpenSettings)
        SettingsRow(
            title = stringResource(R.string.simple_home_use_standard),
            onClick = onUseStandardHome,
        )
    }
}
