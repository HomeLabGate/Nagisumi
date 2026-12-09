// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.nagisumi.core.crash.feature.settings.CrashLogScreen
import app.nagisumi.core.design.components.LicenseText
import app.nagisumi.core.design.components.OpenSourceLicensesScreen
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
import app.nagisumi.home.ui.settings.ServersSettingsScreen
import app.nagisumi.home.ui.settings.SettingsScreen
import app.nagisumi.home.ui.settings.UpdatesSection
import app.nagisumi.home.ui.settings.VoiceSettingsScreen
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
}

/** Home is the start destination; every other screen is one back press away. */
@Composable
fun AppNav(
    viewModel: HomeViewModel,
    onClockClick: () -> Unit,
    onAlarmClick: () -> Unit,
    initialRoute: String? = null,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
    // First run only, and only once stored settings are known, so existing
    // installs never see a flash of onboarding. The suite view model is
    // activity-scoped, so queued installs keep running after finishing.
    if (settingsLoaded && !settings.onboardingDone) {
        val suiteAppsViewModel: SuiteAppsViewModel = viewModel()
        OnboardingScreen(
            viewModel = suiteAppsViewModel,
            onFinish = { viewModel.edit { it.withOnboardingDone() } },
        )
        return
    }
    val nav = rememberNavController()
    // Deep link from the voice IME (task 080): open Settings → Voice.
    LaunchedEffect(initialRoute) {
        if (initialRoute == Routes.VOICE) nav.navigate(Routes.VOICE)
    }
    NavHost(
        navController = nav,
        startDestination = Routes.HOME,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { fadeOut() },
    ) {
        composable(Routes.HOME) {
            HomeRoot(
                viewModel = viewModel,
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
            val scope = rememberCoroutineScope()
            fun toast(message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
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
            val backupFileName = stringResource(R.string.settings_backup_file)
            // Activity-scoped, shared with Settings → Apps; creating it does
            // not fetch anything, Updates checks only on tap.
            val suiteAppsViewModel: SuiteAppsViewModel = viewModel()
            // Installed icon packs for Settings → Look, discovered off-thread.
            val iconPacks by produceState<List<IconPackInfo>>(emptyList()) {
                value = withContext(Dispatchers.IO) {
                    val container = (context.applicationContext as NagisumiApp).container
                    container.iconPacks.installedPacks()
                }
            }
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
        composable(Routes.SUITE_APPS) {
            val suiteAppsViewModel: SuiteAppsViewModel = viewModel()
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
            VoiceSettingsScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.LICENCES) {
            val context = LocalContext.current
            val gplText = remember(context) { readAsset(context, "licenses/GPL-3.0.txt") }
            val noticesText = remember(context) { readAsset(context, "licenses/third-party.md") }
            val texts = listOf(
                LicenseText(
                    title = stringResource(R.string.licences_gpl_title),
                    summary = stringResource(R.string.licences_gpl_summary),
                    text = gplText,
                ),
                LicenseText(
                    title = stringResource(R.string.licences_third_party_title),
                    summary = stringResource(R.string.licences_third_party_summary),
                    text = noticesText,
                ),
            )
            OpenSourceLicensesScreen(
                title = stringResource(R.string.licences_title),
                intro = stringResource(R.string.licences_intro),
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
            val context = LocalContext.current
            val resolver = remember(context) {
                (context.applicationContext as NagisumiApp).container.defaultApps
            }
            // Re-resolve when the user's picks change so the list shows the
            // app now serving each role.
            val choices = remember(settings.defaultApps) {
                resolver.roleChoices(settings.defaultApps)
            }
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

private const val REPO_URL = "https://github.com/PouryaFA81/Nagisumi-v2"

private fun readAsset(context: Context, path: String): String =
    runCatching { context.assets.open(path).bufferedReader().use { it.readText() } }
        .getOrDefault("")

private fun versionName(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrNull().orEmpty()
