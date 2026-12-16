// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import android.app.Activity
import android.app.SearchManager
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.theme.NgMotion
import app.nagisumi.home.system.HomeRole
import app.nagisumi.home.system.HomeBadgeListener
import app.nagisumi.home.system.HomeLock
import app.nagisumi.home.system.countFor
import app.nagisumi.launcher.core.NotificationBadgeMode
import app.nagisumi.home.system.StatusBar
import app.nagisumi.home.system.WindowBlurEffect
import app.nagisumi.home.system.rememberCrossWindowBlurEnabled
import app.nagisumi.home.ui.common.AppIcon
import app.nagisumi.home.ui.drawer.DrawerSheet
import app.nagisumi.home.ui.drawer.drawerDraggable
import app.nagisumi.home.ui.drawer.rememberDrawerState
import app.nagisumi.home.ui.menu.AppMenu
import app.nagisumi.home.ui.menu.AppMenuActions
import app.nagisumi.home.R
import app.nagisumi.home.ui.menu.HomeMenu
import app.nagisumi.home.ui.menu.HomeMenuItem
import app.nagisumi.home.ui.menu.MenuTarget
import app.nagisumi.home.ui.menu.RenameDialog
import app.nagisumi.home.ui.wallpaper.WallpaperPicker
import app.nagisumi.home.ui.widgets.WidgetPicker
import app.nagisumi.home.ui.widgets.WidgetResizeDialog
import app.nagisumi.home.ui.widgets.verticalBounds
import app.nagisumi.home.ui.widgets.WidgetsPage
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.DockAssignment
import app.nagisumi.launcher.core.DockSurface
import app.nagisumi.launcher.core.SimpleAppOrder
import app.nagisumi.launcher.core.SimpleHomeGrid
import app.nagisumi.launcher.core.simpleHomeGrid
import app.nagisumi.launcher.core.simpleLibrary
import app.nagisumi.launcher.core.planDockAssignment
import java.io.IOException
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch

private const val SCRIM_ALPHA_BLURRED = 0.35f
private const val SCRIM_ALPHA_SOLID = 0.85f
private const val HOME_SHRINK = 0.06f
private const val PAGE_COUNT = 2

/** Home page plus the drawer, sharing one drag state. */
@Composable
fun HomeRoot(
    viewModel: HomeViewModel,
    desktopRequest: Long,
    onClockClick: () -> Unit,
    onAlarmClick: () -> Unit,
    onOpenHiddenApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVoiceSettings: () -> Unit,
) {
    val clock by viewModel.clock.collectAsStateWithLifecycle()
    val apps by viewModel.visibleApps.collectAsStateWithLifecycle()
    val dockAvailability by viewModel.dockAvailability.collectAsStateWithLifecycle()
    val glance by viewModel.glance.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val roleDefaults by viewModel.roleDefaults.collectAsStateWithLifecycle()
    var quickPanelOpen by rememberSaveable { mutableStateOf(false) }
    var widgetsRequest by rememberSaveable { mutableLongStateOf(0L) }
    var simpleSearchOpen by rememberSaveable { mutableStateOf(false) }
    val editor = rememberSimpleOrderEditor()
    var openFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var editFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var folderSeed by rememberSaveable { mutableStateOf<String?>(null) }
    var openSaved by rememberSaveable { mutableStateOf(false) }
    val drawer = rememberDrawerState(initiallyOpen = openSaved)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var badgeAccess by remember(context) { mutableStateOf(HomeBadgeListener.hasAccess(context)) }
    val badgeMode = settings.notificationBadges.takeIf { badgeAccess } ?: NotificationBadgeMode.OFF
    val badgeCounts = if (badgeMode == NotificationBadgeMode.OFF) emptyMap() else {
        HomeBadgeListener.activeCounts.collectAsStateWithLifecycle().value
    }
    var isHome by remember { mutableStateOf(HomeRole.isHeld(context)) }
    // The role can change while we are away (system dialog or Settings), so re-check on resume.
    LifecycleResumeEffect(Unit) {
        isHome = HomeRole.isHeld(context)
        badgeAccess = HomeBadgeListener.hasAccess(context)
        onPauseOrDispose {}
    }
    val roleRequest = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { isHome = HomeRole.isHeld(context) }
    var pickSlot by rememberSaveable { mutableStateOf<Int?>(null) }
    var pickForSimple by rememberSaveable { mutableStateOf(false) }
    var pendingDockApp by rememberSaveable { mutableStateOf<String?>(null) }
    var writingDock by remember { mutableStateOf(false) }
    // rememberPagerState is saveable, so the current page survives rotation.
    val pagerState = rememberPagerState { PAGE_COUNT }
    val activity = context as Activity
    var pickingWidget by remember { mutableStateOf(false) }
    var widgetMenu by remember { mutableStateOf<Pair<Int, IntOffset>?>(null) }
    var resizingWidget by rememberSaveable { mutableStateOf<Int?>(null) }
    val widgetDensity = LocalDensity.current.density
    val bindRequest = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        viewModel.widgetController.onBindResult(activity, result.resultCode == Activity.RESULT_OK)
    }
    var homeMenuAt by remember { mutableStateOf<IntOffset?>(null) }
    var pickingWallpaper by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<MenuTarget?>(null) }
    var menu by remember { mutableStateOf<MenuTarget?>(null) }
    var handledDesktopRequest by rememberSaveable { mutableLongStateOf(0L) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(desktopRequest) {
        if (desktopRequest == handledDesktopRequest) return@LaunchedEffect
        handledDesktopRequest = desktopRequest
        quickPanelOpen = false
        simpleSearchOpen = false
        editor.cancel()
        openFolderId = null
        editFolderId = null
        folderSeed = null
        pickSlot = null
        pendingDockApp = null
        pickingWidget = false
        widgetMenu = null
        resizingWidget = null
        homeMenuAt = null
        pickingWallpaper = false
        renaming = null
        menu = null
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        openSaved = false
        pagerState.requestScrollToPage(0)
        drawer.snapClosed()
    }
    fun launchApp(key: AppKey, bounds: Rect?): Boolean {
        val launched = viewModel.launch(key, bounds)
        if (!launched) {
            Toast.makeText(context, R.string.launch_failed, Toast.LENGTH_SHORT).show()
        }
        return launched
    }

    val dockSurface = if (settings.simpleHome) DockSurface.Simple else DockSurface.Standard
    val activeDock = settings.dockFor(dockSurface)
    val grid = remember(settings, apps) {
        if (settings.simpleHome) settings.simpleHomeGrid(apps)
        else SimpleHomeGrid(emptyList(), emptyMap())
    }
    val gridApps = grid.tiles
    val availableKeys = remember(gridApps) { gridApps.map { it.key } }
    val orderedKeys = availableKeys
    LaunchedEffect(availableKeys) { editor.sync(availableKeys) }
    BackHandler(
        enabled = settings.simpleHome && editor.editing && editor.selected == null &&
            openFolderId == null && editFolderId == null,
    ) {
        editor.cancel()
    }
    val dockLabels = remember(apps, settings.renamed) {
        apps.associate { it.key to it.label } + settings.renamed
    }
    fun chooseDockSlot(slot: Int, simple: Boolean) {
        pickForSimple = simple
        pickSlot = slot
        pendingDockApp = null
        if (!simple) scope.launch { drawer.open() }
    }
    fun closeSimpleSearch() {
        simpleSearchOpen = false
        focusManager.clearFocus(force = true)
        keyboard?.hide()
    }
    fun webSearch(query: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_WEB_SEARCH)
                    .putExtra(SearchManager.QUERY, query)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            Toast.makeText(context, R.string.web_failed, Toast.LENGTH_SHORT).show()
        }
    }
    val lockGesture = remember(context) { { HomeLock.lock(context) } }
    val pendingDockEntry = pendingDockApp?.let { saved ->
        val key = AppKey.parse(saved)
        apps.firstOrNull { it.key == key }
    }
    val dockPreview = pendingDockEntry?.let { entry ->
        pickSlot?.takeIf { pickForSimple == settings.simpleHome }?.let { slot ->
            settings.planDockAssignment(slot, entry.key, dockSurface)
        }
    }?.takeIf { it.requiresConfirmation }

    // A removed/hidden app or an invalidated destination must not retain a stale dialog.
    LaunchedEffect(pendingDockApp, dockPreview) {
        if (dockPreview == null) pendingDockApp = null
    }

    fun applyDockAssignment(assignment: DockAssignment) {
        if (writingDock) return
        writingDock = true
        scope.launch {
            try {
                if (viewModel.applyDockAssignment(assignment)) {
                    pendingDockApp = null
                    pickSlot = null
                    if (assignment.surface == DockSurface.Standard) drawer.close()
                } else {
                    pendingDockApp = null
                    Toast.makeText(context, R.string.dock_assignment_changed, Toast.LENGTH_SHORT)
                        .show()
                }
            } catch (_: IOException) {
                Toast.makeText(context, R.string.dock_assignment_failed, Toast.LENGTH_SHORT).show()
            } finally {
                writingDock = false
            }
        }
    }

    val chooseDockApp: (AppKey) -> Unit = choose@ { key ->
        val slot = pickSlot ?: return@choose
        if (pickForSimple != settings.simpleHome || writingDock || pendingDockApp != null) return@choose
        val plan = settings.planDockAssignment(slot, key, dockSurface) ?: return@choose
        if (plan.requiresConfirmation) {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            pendingDockApp = key.serialize()
        } else {
            applyDockAssignment(plan)
        }
    }

    val canAddToDock = activeDock.any { it == null }
    val menuActions = remember(viewModel, dockSurface, activeDock, canAddToDock, orderedKeys) {
        AppMenuActions(
            shortcuts = viewModel::shortcuts,
            onShortcut = viewModel::startShortcut,
            onAppInfo = { viewModel.showAppInfo(it.key, it.bounds) },
            onUninstall = { target ->
                val uri = Uri.parse("package:${target.key.packageName}")
                val intent = Intent(Intent.ACTION_DELETE, uri)
                    .putExtra(Intent.EXTRA_USER, viewModel.userHandle(target.key))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            },
            onHide = { target -> viewModel.edit { it.withHidden(target.key, true) } },
            onRename = { renaming = it },
            onToggleDock = { target ->
                viewModel.edit {
                    if (target.inDock) it.withDockRemove(target.key, dockSurface)
                    else it.withDockAdd(target.key, dockSurface)
                }
            },
            onHiddenApps = onOpenHiddenApps,
            isSystemApp = viewModel::isSystemApp,
            canAddToDock = canAddToDock,
            onEditHome = if (dockSurface == DockSurface.Simple) ({ editor.begin(orderedKeys) })
            else null,
            onCreateFolder = if (dockSurface == DockSurface.Simple) ({ target ->
                folderSeed = target.key.serialize()
                editFolderId = ""
            }) else null,
            onRemovePageShortcut = if (dockSurface == DockSurface.Simple) ({ target ->
                viewModel.setSimplePageShortcut(target.key, show = false)
            }) else null,
            onReplaceDock = if (dockSurface == DockSurface.Simple) ({ target ->
                activeDock.indexOf(target.key).takeIf { it >= 0 }?.let { chooseDockSlot(it, true) }
            }) else null,
        )
    }

    LaunchedEffect(drawer.draggable.settledValue) {
        openSaved = drawer.isOpen
        if (drawer.isClosed && !pickForSimple) {
            pickSlot = null
            pendingDockApp = null
        }
    }
    val drawerVisible by remember(drawer) { derivedStateOf { drawer.visible } }
    BackHandler(enabled = drawerVisible && !settings.simpleHome) {
        if (!writingDock) scope.launch { drawer.close() }
    }

    val reducedMotion = NgMotion.rememberReduced()
    val blurEnabled = rememberCrossWindowBlurEnabled() && !reducedMotion
    // One window transaction per settled state, not for every frame of the drag.
    WindowBlurEffect(enabled = blurEnabled && drawer.isOpen && !settings.simpleHome)
    LaunchedEffect(settings.simpleHome) {
        if (settings.simpleHome && drawer.visible) drawer.close()
        if (!settings.simpleHome) {
            quickPanelOpen = false
            simpleSearchOpen = false
            editor.cancel()
            openFolderId = null
            editFolderId = null
            folderSeed = null
        }
    }
    LaunchedEffect(settings.simpleHome, settings.dockInitialized) {
        if (settings.simpleHome && settings.dockInitialized && settings.simpleDock == null) {
            viewModel.edit { it.withInitialSimpleDock() }
        }
        if (pickSlot != null && pickForSimple != settings.simpleHome) {
            pickSlot = null
            pendingDockApp = null
        }
    }
    val banner: (@Composable () -> Unit)? = if (isHome || settings.homePromptDismissed) {
        null
    } else {
        {
            DefaultHomeCard(
                onSetDefault = { roleRequest.launch(HomeRole.requestIntent(context)) },
                onDismiss = { viewModel.edit { it.copy(homePromptDismissed = true) } },
            )
        }
    }

    val gestureSurface = homeGestureSurface(
        pagerState.currentPage, pagerState.settledPage, drawerVisible,
    )
    Box(
        Modifier.fillMaxSize().then(
            if (settings.simpleHome) Modifier else {
                Modifier.drawerDraggable(
                    state = drawer,
                    enabled = gestureSurface != HomeGestureSurface.Widgets,
                )
            },
        ),
    ) {
        if (settings.simpleHome) {
            val draft = if (editor.editing) editor.order else orderedKeys
            val pageApps = remember(gridApps, draft) {
                val entries = gridApps.associateBy { it.key }
                SimpleAppOrder.visible(draft, entries.keys.toList()).mapNotNull(entries::get)
            }
            val library = remember(settings, apps) {
                settings.simpleLibrary(apps, Locale.getDefault())
            }
            val opened = grid.folders.entries.firstOrNull { it.value.folder.id == openFolderId }
            val folderVisible = opened != null && editFolderId == null
            SimpleHomeScreen(
                showLabels = settings.simpleHomeLabels,
                badgeMode = badgeMode,
                badgeCount = badgeCounts::countFor,
                apps = pageApps,
                desktopRequest = desktopRequest,
                iconLoader = viewModel.iconLoader,
                onLaunch = { key, bounds -> launchApp(key, bounds) },
                onLongPress = { app, bounds ->
                    menu = MenuTarget(app.key, app.label, bounds, inDock = false)
                },
                onOpenPanel = { quickPanelOpen = true },
                onDoubleTapEmpty = lockGesture.takeIf {
                    settings.doubleTapLock && !quickPanelOpen && !simpleSearchOpen && !folderVisible
                },
                banner = banner,
                onOpenSearch = if (editor.editing) null else ({ simpleSearchOpen = true }),
                editor = editor,
                folders = grid.folders,
                leadingWidgets = if (editor.editing) null else ({
                    WidgetsPage(
                        ids = settings.widgets,
                        controller = viewModel.widgetController,
                        onAdd = { pickingWidget = true },
                        onLongPress = { id, anchor -> widgetMenu = id to anchor },
                        heights = settings.widgetHeights,
                    )
                }),
                widgetsRequest = widgetsRequest,
                library = if (editor.editing) null else ({
                    SimpleHomeLibrary(
                        entries = library,
                        iconLoader = viewModel.iconLoader,
                        onLaunch = { key, bounds -> launchApp(key, bounds) },
                        onShowShortcut = viewModel::setSimplePageShortcut,
                    )
                }),
                onOpenFolder = { openFolderId = it },
                editToolbar = if (editor.editing) ({
                    SimpleOrderToolbar(
                        canUndo = editor.canUndo,
                        undo = { editor.undo(availableKeys) },
                        cancel = editor::cancel,
                        done = {
                            editor.endDrag(commit = true)
                            viewModel.saveSimpleAppOrder(editor.order)
                            editor.cancel()
                        },
                    )
                }) else null,
                modifier = Modifier.semantics {
                    if (simpleSearchOpen || folderVisible) hideFromAccessibility()
                },
                dock = {
                    Dock(
                        dock = activeDock,
                        labels = dockLabels,
                        availability = dockAvailability,
                        icon = { key ->
                            AppIcon(key, viewModel.iconLoader,
                                badgeCount = badgeCounts.countFor(key), badgeMode = badgeMode)
                        },
                        onClick = { key, bounds ->
                            if (!editor.editing) launchApp(key, bounds)
                        },
                        onLongClick = { key, bounds ->
                            if (!editor.editing) {
                                menu = MenuTarget(
                                    key, dockLabels[key] ?: key.packageName, bounds, inDock = true,
                                )
                            }
                        },
                        onEmptyClick = { if (!editor.editing) chooseDockSlot(it, true) },
                        modifier = Modifier.semantics {
                            if (editor.editing) hideFromAccessibility()
                        },
                        opaque = !blurEnabled,
                        replaceUnavailable = true,
                    )
                },
            )
            if (editor.editing) SimpleMoveSheet(editor, pageApps)
            LaunchedEffect(openFolderId, opened, editFolderId) {
                if (openFolderId != null && opened == null && editFolderId == null) {
                    openFolderId = null
                }
            }
            if (opened != null && editFolderId == null) {
                SimpleHomeOpenFolder(
                    entry = opened.value,
                    iconLoader = viewModel.iconLoader,
                    onLaunch = if (editor.editing) null else ({ key, bounds ->
                        if (launchApp(key, bounds)) openFolderId = null
                    }),
                    onEdit = { editFolderId = opened.value.folder.id },
                    onMove = if (editor.editing) ({
                        openFolderId = null
                        editor.select(opened.key)
                    }) else null,
                    onDismiss = { openFolderId = null },
                )
            }
            editFolderId?.let { id ->
                val existing = settings.simpleHomeFolders.firstOrNull { it.id == id }
                val blocked = remember(settings.simpleHomeFolders, id, activeDock) {
                    settings.simpleHomeFolders.filterNot { it.id == id }.flatMap { it.members }
                        .toSet() + activeDock.filterNotNull()
                }
                val choices = remember(apps, blocked) { apps.filterNot { it.key in blocked } }
                if (id.isEmpty() || existing != null) {
                    SimpleHomeFolderEditor(
                        existing = existing,
                        seed = folderSeed?.let(AppKey::parse),
                        apps = choices,
                        onSave = { name, edited, members, hide ->
                            viewModel.saveSimpleFolder(
                                existing?.id ?: UUID.randomUUID().toString(),
                                name, edited, members, hide,
                            )
                            editFolderId = null
                            folderSeed = null
                        },
                        onDissolve = {
                            if (existing != null) viewModel.dissolveSimpleFolder(existing.id)
                            openFolderId = null
                            editFolderId = null
                        },
                        onDismiss = { editFolderId = null; folderSeed = null },
                    )
                }
            }

            pickSlot?.takeIf { pickForSimple && dockPreview == null }?.let { slot ->
                SimpleDockPicker(
                    slot = slot,
                    apps = apps,
                    dock = activeDock,
                    iconLoader = viewModel.iconLoader,
                    enabled = !writingDock,
                    onPick = chooseDockApp,
                    onDismiss = {
                        if (!writingDock) {
                            pickSlot = null
                            pendingDockApp = null
                        }
                    },
                )
            }
            if (simpleSearchOpen) {
                SimpleHomeSearch(
                    apps = apps,
                    roleDefaults = roleDefaults,
                    iconLoader = viewModel.iconLoader,
                    onLaunch = { key, bounds ->
                        if (launchApp(key, bounds)) closeSimpleSearch()
                    },
                    onWebSearch = ::webSearch,
                    onOpenVoiceSettings = {
                        closeSimpleSearch()
                        onOpenVoiceSettings()
                    },
                    onDismiss = ::closeSimpleSearch,
                )
            }
            if (quickPanelOpen && !pickingWidget) {
                SimpleHomePanel(
                    onOpenWidgets = {
                        quickPanelOpen = false
                        widgetsRequest++
                    },
                    onOpenSettings = {
                        quickPanelOpen = false
                        onOpenSettings()
                    },
                    onUseStandardHome = {
                        quickPanelOpen = false
                        viewModel.edit { it.copy(simpleHome = false) }
                    },
                    onDismiss = { quickPanelOpen = false },
                )
            }
        } else {
            // Without blur the scrim does the dimming alone, so it gets stronger.
            val scrimAlpha = if (blurEnabled) SCRIM_ALPHA_BLURRED else SCRIM_ALPHA_SOLID
            Box(
                Modifier.fillMaxSize().drawBehind {
                    drawRect(Color.Black, alpha = scrimAlpha * drawer.fraction)
                },
            )
            HomeScreen(
                modifier = Modifier.semantics {
                    if (drawerVisible) hideFromAccessibility()
                }.graphicsLayer {
                    // Home recedes as the drawer rises: shrinks to 94% and fades out.
                    // Reduced motion keeps only the fade (task 099).
                    val fraction = drawer.fraction
                    val shrink = if (reducedMotion) 0f else HOME_SHRINK
                    scaleX = 1f - shrink * fraction
                    scaleY = 1f - shrink * fraction
                    alpha = 1f - fraction
                },
                clock = clock,
                onClockClick = onClockClick,
                dock = settings.dock,
                dockAvailability = dockAvailability,
                dockLabels = apps.associate { it.key to it.label },
                dockIcon = { key ->
                    AppIcon(key, viewModel.iconLoader,
                        badgeCount = badgeCounts.countFor(key), badgeMode = badgeMode)
                },
                onDockClick = { key, bounds -> launchApp(key, bounds) },
                onDockLongClick = { key, bounds ->
                    val label = apps.firstOrNull { it.key == key }?.label ?: key.packageName
                    menu = MenuTarget(key, label, bounds, inDock = true)
                },
                canSwipeDown = {
                    homeGestureSurface(
                        pagerState.currentPage, pagerState.settledPage, drawer.visible,
                    ) == HomeGestureSurface.Desktop
                },
                onSwipeDown = { StatusBar.expandNotifications(context) },
                onPinchIn = onOpenSettings,
                onLongPressEmpty = { point -> homeMenuAt = point },
                onDoubleTapEmpty = lockGesture.takeIf {
                    settings.doubleTapLock && gestureSurface == HomeGestureSurface.Desktop
                },
                glance = glance,
                onAlarmClick = onAlarmClick,
                onBatteryClick = {
                    val intent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(intent) }
                },
                pagerState = pagerState,
                widgetsPage = {
                    WidgetsPage(
                        ids = settings.widgets,
                        controller = viewModel.widgetController,
                        onAdd = { pickingWidget = true },
                        onLongPress = { id, anchor -> widgetMenu = id to anchor },
                        heights = settings.widgetHeights,
                    )
                },
                banner = banner,
                onEmptySlotClick = { chooseDockSlot(it, false) },
            )
            DrawerSheet(
                state = drawer,
                desktopRequest = desktopRequest,
                apps = apps,
                columns = settings.drawerColumns,
                iconLoader = viewModel.iconLoader,
                openKeyboardOnDrawer = settings.openKeyboardOnDrawer,
                showSuiteApps = settings.showSuiteAppsInDrawer,
                pickSlot = pickSlot,
                dock = if (pickSlot != null) settings.dock else emptyList(),
                roleDefaults = roleDefaults,
                translucent = blurEnabled,
                onLaunch = { key, bounds ->
                    if (pickSlot != null) {
                        chooseDockApp(key)
                        false // A pick never launches the app.
                    } else {
                        launchApp(key, bounds)
                    }
                },
                onLongPress = { app, bounds ->
                    menu = MenuTarget(app.key, app.label, bounds, inDock = app.key in settings.dock)
                },
                onOpenSettings = onOpenSettings,
                onOpenVoiceSettings = onOpenVoiceSettings,
                onWebSearch = ::webSearch,
            )
        }
        if (dockPreview != null) {
            val displaced = dockPreview.displaced
            val displacedLabel = displaced?.let { key ->
                apps.firstOrNull { it.key == key }?.label
                    ?: settings.renamed[key]
                    ?: stringResource(R.string.dock_existing_pin)
            }
            DockAssignmentDialog(
                assignment = dockPreview,
                appLabel = pendingDockEntry.label,
                displacedLabel = displacedLabel,
                writing = writingDock,
                onCancel = { pendingDockApp = null },
                onConfirm = { applyDockAssignment(dockPreview) },
            )
        }
        if (pickingWidget) {
            WidgetPicker(
                providers = viewModel.widgetController::installedProviders,
                onPick = { provider ->
                    // A non-null intent means the system must ask the user to allow binding.
                    viewModel.widgetController.begin(activity, provider)?.let { intent ->
                        runCatching { bindRequest.launch(intent) }.onFailure {
                            viewModel.widgetController.onBindResult(activity, ok = false)
                        }
                    }
                },
                onDismiss = { pickingWidget = false },
            )
        }
        widgetMenu?.let { (id, anchor) ->
            val resize = viewModel.widgetController.info(id)?.verticalBounds(widgetDensity)
            HomeMenu(
                anchor = anchor,
                items = buildList {
                    if (resize != null) add(HomeMenuItem(stringResource(R.string.widget_resize)) {
                        resizingWidget = id
                    })
                    add(HomeMenuItem(stringResource(R.string.widget_remove)) {
                        viewModel.removeWidget(id)
                    })
                },
                onDismiss = { widgetMenu = null },
            )
        }
        resizingWidget?.let { id ->
            val bounds = viewModel.widgetController.info(id)?.verticalBounds(widgetDensity)
            if (bounds != null && id in settings.widgets) {
                WidgetResizeDialog(
                    id = id,
                    bounds = bounds,
                    savedHeight = settings.widgetHeights[id],
                    onApply = { height ->
                        viewModel.edit { it.withWidgetHeight(id, bounds.clamp(height)) }
                        resizingWidget = null
                    },
                    onDismiss = { resizingWidget = null },
                )
            }
        }
        homeMenuAt?.let { point ->
            HomeMenu(
                anchor = point,
                items = listOf(
                    HomeMenuItem(stringResource(R.string.menu_settings), onOpenSettings),
                    HomeMenuItem(stringResource(R.string.menu_widgets)) {
                        scope.launch { pagerState.animateScrollToPage(1) }
                    },
                    HomeMenuItem(stringResource(R.string.menu_wallpaper)) {
                        pickingWallpaper = true
                    },
                ),
                onDismiss = { homeMenuAt = null },
            )
        }
        if (pickingWallpaper) {
            WallpaperPicker(onDismiss = { pickingWallpaper = false })
        }
        renaming?.let { target ->
            RenameDialog(
                currentName = settings.renamed[target.key].orEmpty(),
                originalLabel = viewModel.originalLabel(target.key),
                onSave = { name ->
                    viewModel.edit { it.withRename(target.key, name) }
                    renaming = null
                },
                onReset = {
                    viewModel.edit { it.withRename(target.key, null) }
                    renaming = null
                },
                onDismiss = { renaming = null },
            )
        }
        menu?.let { target ->
            AppMenu(target, menuActions, onDismiss = { menu = null })
        }
    }
}
