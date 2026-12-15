// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import app.nagisumi.core.design.components.NagisumiNavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.nagisumi.core.crash.feature.settings.CrashLogScreen
import app.nagisumi.core.design.components.LicenseText
import app.nagisumi.core.design.components.OpenSourceLicensesScreen
import app.nagisumi.home.LauncherEntry
import app.nagisumi.home.LauncherEntryRequest
import app.nagisumi.home.NagisumiApp
import app.nagisumi.home.R
import app.nagisumi.home.system.HomeRole
import app.nagisumi.home.ui.home.HomeRoot
import app.nagisumi.home.ui.apps.SuiteAppsScreen
import app.nagisumi.home.ui.apps.SuiteAppsViewModel
import app.nagisumi.home.ui.home.HomeViewModel
import app.nagisumi.home.ui.onboarding.OnboardingScreen
import app.nagisumi.home.ui.settings.DefaultAppsScreen
import app.nagisumi.home.ui.settings.HiddenAppsScreen
import app.nagisumi.home.ui.settings.LauncherLookScreen
import app.nagisumi.home.ui.settings.ServersSettingsScreen
import app.nagisumi.home.ui.settings.SettingsScreen
import app.nagisumi.home.ui.settings.UpdatesSection
import app.nagisumi.home.ui.settings.VoiceSettingsScreen
import app.nagisumi.home.ui.settings.rememberVoiceProfilePicker
import app.nagisumi.home.data.IconPackInfo
import app.nagisumi.launcher.core.BackupError
import app.nagisumi.launcher.core.Outcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val LICENCES = "settings/licences"
    const val CRASH = "settings/crash"
    const val HIDDEN = "settings/hidden"
    const val DEFAULT_APPS = "settings/default-apps"
    const val SUITE_APPS = "settings/apps"
    const val SERVERS = "settings/servers"
    const val VOICE = "settings/voice"
    const val LOOK = "settings/look"
}

/** Home is the start destination; every other screen is one back press away. */
@Composable
internal fun AppNav(
    viewModel: HomeViewModel,
    onClockClick: () -> Unit,
    onAlarmClick: () -> Unit,
    entryRequest: LauncherEntryRequest?,
    onEntryHandled: (LauncherEntryRequest) -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
    // Capture the Activity owner before NavHost provides destination-specific owners.
    // Obtain the same queue lazily from all three entry points.
    if (!settingsLoaded) return
    val suiteOwner = checkNotNull(LocalViewModelStoreOwner.current)
    if (!settings.onboardingDone) {
        val suiteAppsViewModel: SuiteAppsViewModel = viewModel(viewModelStoreOwner = suiteOwner)
        OnboardingScreen(
            viewModel = suiteAppsViewModel,
            onFinish = { viewModel.edit { it.withOnboardingDone() } },
        )
        return
    }
    val nav = rememberNavController()
    var desktopRequest by rememberSaveable { mutableLongStateOf(0L) }
    LaunchedEffect(entryRequest) {
        val request = entryRequest ?: return@LaunchedEffect
        when (request.entry) {
            LauncherEntry.Desktop -> {
                nav.popBackStack(Routes.HOME, inclusive = false)
                desktopRequest += 1
            }
            LauncherEntry.Voice -> nav.navigate(Routes.VOICE) { launchSingleTop = true }
            LauncherEntry.Look -> nav.navigate(Routes.LOOK) { launchSingleTop = true }
        }
        onEntryHandled(request)
    }

    // A Home intent can pop Settings before an external document result arrives.
    val documentContext = LocalContext.current
    val scope = rememberCoroutineScope()
    fun toast(message: Int) = Toast.makeText(documentContext, message, Toast.LENGTH_SHORT).show()
    val exportPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                toast(
                    if (viewModel.exportSettings(uri)) {
                        R.string.backup_exported
                    } else {
                        R.string.backup_export_failed
                    },
                )
            }
        }
    }
    val restorePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                toast(
                    when (val result = viewModel.restoreSettings(uri)) {
                        is Outcome.Success -> R.string.backup_restored
                        is Outcome.Failure -> when (result.reason) {
                            BackupError.TooBig -> R.string.backup_too_big
                            BackupError.NotJson -> R.string.backup_not_json
                            BackupError.WrongFormat -> R.string.backup_wrong_format
                            BackupError.NewerSchema -> R.string.backup_newer
                        }
                    },
                )
            }
        }
    }
    var importedProfileVersion by rememberSaveable { mutableIntStateOf(0) }
    val importVoiceProfile = rememberVoiceProfilePicker { importedProfileVersion += 1 }
    NagisumiNavHost(
        navController = nav,
        startDestination = Routes.HOME,
    ) {
        composable(Routes.HOME) {
            HomeRoot(
                viewModel = viewModel,
                desktopRequest = desktopRequest,
                onClockClick = onClockClick,
                onAlarmClick = onAlarmClick,
                onOpenHiddenApps = { nav.navigate(Routes.HIDDEN) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onOpenVoiceSettings = { nav.navigate(Routes.VOICE) },
            )
        }
        composable(Routes.SETTINGS) {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val context = LocalContext.current
            var isDefault by remember { mutableStateOf(HomeRole.isHeld(context)) }
            val roleRequest = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult(),
            ) { isDefault = HomeRole.isHeld(context) }
            val backupFileName = stringResource(R.string.settings_backup_file)
            val suiteAppsViewModel: SuiteAppsViewModel = viewModel(viewModelStoreOwner = suiteOwner)
            val iconPacks = rememberInstalledIconPacks(context)
            SettingsScreen(
                settings = settings,
                iconPacks = iconPacks,
                isDefaultHome = isDefault,
                versionName = remember { versionName(context) },
                onEdit = viewModel::edit,
                onSetDefaultHome = { roleRequest.launch(HomeRole.requestIntent(context)) },
                onOpenHiddenApps = { nav.navigate(Routes.HIDDEN) },
                onOpenDefaultApps = { nav.navigate(Routes.DEFAULT_APPS) },
                onOpenSuiteApps = { nav.navigate(Routes.SUITE_APPS) },
                onOpenServers = { nav.navigate(Routes.SERVERS) },
                onOpenVoice = { nav.navigate(Routes.VOICE) },
                onExport = {
                    exportPicker.launch(backupFileName)
                },
                onRestore = { restorePicker.launch(arrayOf("application/json", "text/*")) },
                onOpenSource = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(intent) }
                },
                onOpenLicences = { nav.navigate(Routes.LICENCES) },
                onOpenCrashLog = { nav.navigate(Routes.CRASH) },
                onBack = { nav.popBackStack() },
                updatesSection = { UpdatesSection(suiteAppsViewModel) },
            )
        }
        composable(Routes.LOOK) {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            LauncherLookScreen(
                settings = settings,
                iconPacks = rememberInstalledIconPacks(LocalContext.current),
                onEdit = viewModel::edit,
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.SUITE_APPS) {
            val suiteAppsViewModel: SuiteAppsViewModel = viewModel(viewModelStoreOwner = suiteOwner)
            SuiteAppsScreen(
                viewModel = suiteAppsViewModel,
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.SERVERS) {
            val context = LocalContext.current
            val container = remember(context) {
                (context.applicationContext as NagisumiApp).container
            }
            ServersSettingsScreen(
                container = container,
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.VOICE) {
            VoiceSettingsScreen(
                onBack = { nav.popBackStack() },
                onImportProfile = importVoiceProfile,
                importedProfileVersion = importedProfileVersion,
            )
        }
        composable(Routes.LICENCES) {
            val context = LocalContext.current.applicationContext
            val assets by produceState<Pair<String, String>?>(null, context) {
                value = loadLicenceAssets { path -> readAsset(context, path) }
            }
            val texts = assets?.let { (gpl, notices) ->
                listOf(
                    LicenseText(
                        title = stringResource(R.string.licences_gpl_title),
                        summary = stringResource(R.string.licences_gpl_summary),
                        text = gpl,
                    ),
                    LicenseText(
                        title = stringResource(R.string.licences_third_party_title),
                        summary = stringResource(R.string.licences_third_party_summary),
                        text = notices,
                    ),
                )
            }.orEmpty()
            OpenSourceLicensesScreen(
                title = stringResource(R.string.licences_title),
                intro = stringResource(
                    if (assets == null) R.string.licences_loading else R.string.licences_intro,
                ),
                texts = texts,
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.CRASH) {
            val context = LocalContext.current
            val store = remember(context) {
                (context.applicationContext as NagisumiApp).container.crashLog
            }
            CrashLogScreen(store = store, onBack = { nav.popBackStack() })
        }
        composable(Routes.DEFAULT_APPS) {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val choices by viewModel.roleChoices.collectAsStateWithLifecycle()
            DefaultAppsScreen(
                choices = choices,
                userChoices = settings.defaultApps,
                onPick = { role, pkg -> viewModel.edit { it.withDefaultApp(role, pkg) } },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.HIDDEN) {
            val hidden by viewModel.hiddenApps.collectAsStateWithLifecycle()
            HiddenAppsScreen(
                apps = hidden,
                iconLoader = viewModel.iconLoader,
                onUnhide = { key -> viewModel.edit { it.withHidden(key, false) } },
                onBack = { nav.popBackStack() },
            )
        }
    }
}

private const val REPO_URL = "https://github.com/HomeLabGate/Nagisumi"

private fun readAsset(context: Context, path: String): String =
    runCatching { context.assets.open(path).bufferedReader().use { it.readText() } }
        .getOrDefault("")

private fun versionName(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrNull().orEmpty()


/** Provider discovery is read-only and off the main thread. */
@Composable
private fun rememberInstalledIconPacks(context: Context): List<IconPackInfo> {
    val packs by produceState<List<IconPackInfo>>(emptyList(), context) {
        value = withContext(Dispatchers.IO) {
            (context.applicationContext as NagisumiApp).container.iconPacks.installedPacks()
        }
    }
    return packs
}
