// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.provider.Settings
import android.text.format.Formatter
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.NgSwitch
import app.nagisumi.core.design.components.RowDivider
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.components.SegmentedToggle
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.home.R
import app.nagisumi.voice.asr.AuthType
import app.nagisumi.voice.asr.DewtypeProfileImport
import app.nagisumi.voice.asr.ProfileSecrets
import app.nagisumi.voice.asr.UrlPolicy
import app.nagisumi.voice.ime.CustomRewriteStyle
import app.nagisumi.voice.ime.CustomRewriteStyles
import app.nagisumi.voice.ime.RewriteStylesStore
import app.nagisumi.voice.ime.ServerSecretsStore
import app.nagisumi.voice.ime.VoiceEngine
import app.nagisumi.voice.ime.VoiceSettings
import app.nagisumi.voice.ime.VoiceSettingsCodec
import app.nagisumi.voice.ime.VoiceSettingsStore
import app.nagisumi.voice.models.LlmCatalog
import app.nagisumi.voice.models.LlmStore
import app.nagisumi.voice.models.ModelPacks
import app.nagisumi.voice.models.PackLabels
import app.nagisumi.voice.models.PackStatus
import app.nagisumi.voice.models.PackStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val SESSION_LIMITS = listOf(60, 120, 300, 600)

/**
 * Settings → Voice (task 080): keyboard shortcuts, the tinyasr voice pack,
 * input behaviour, text cleanup/dictionary/snippets, and privacy. Every
 * change is written straight to [VoiceSettingsStore]; the IME reloads it
 * on the next input view.
 */
@Composable
fun VoiceSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val store = remember(context) { VoiceSettingsStore(context) }
    val packStore = remember(context) { PackStore.inFilesDir(context.filesDir) }
    var settings by remember { mutableStateOf(store.load()) }
    val packStatus by packStore.status.collectAsStateWithLifecycle()
    var dictionaryText by remember {
        mutableStateOf(VoiceSettingsCodec.formatTerms(settings.dictionaryTerms))
    }
    var snippetsText by remember {
        mutableStateOf(VoiceSettingsCodec.formatSnippets(settings.snippets))
    }
    val secretsStore = remember(context) { ServerSecretsStore(context) }
    var secrets by remember { mutableStateOf(secretsStore.load()) }
    // Custom rewrite styles + chosen model (task 089, DataStore).
    val rewriteStore = remember(context) { RewriteStylesStore(context) }
    val llmStore = remember(context) { LlmStore.inFilesDir(context.filesDir) }
    val scope = rememberCoroutineScope()
    var customStyles by remember { mutableStateOf<List<CustomRewriteStyle>>(emptyList()) }
    var chosenModelId by remember { mutableStateOf<String?>(null) }
    var editingStyle by remember { mutableStateOf<Int?>(null) }
    var styleName by remember { mutableStateOf("") }
    var styleInstruction by remember { mutableStateOf("") }
    var modelTick by remember { mutableStateOf(0) }
    var downloadingModel by remember { mutableStateOf<String?>(null) }
    var downloadFraction by remember { mutableStateOf(0f) }
    LaunchedEffect(rewriteStore) {
        customStyles = rewriteStore.styles.first()
        chosenModelId = rewriteStore.modelId.first()
    }
    fun saveStyles(styles: List<CustomRewriteStyle>) {
        customStyles = CustomRewriteStyles.normalize(styles)
        scope.launch { rewriteStore.saveStyles(customStyles) }
    }
    fun saveChosenModel(modelId: String?) {
        chosenModelId = modelId
        scope.launch { rewriteStore.saveModelId(modelId) }
    }
    fun editSecrets(transform: (ProfileSecrets) -> ProfileSecrets) {
        secrets = transform(secrets)
        secretsStore.save(secrets)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
            }.getOrNull()
            val message = when (val result = text?.let { DewtypeProfileImport.parse(it) }) {
                is DewtypeProfileImport.Result.Ok -> {
                    settings = settings.copy(
                        engine = VoiceEngine.SERVER,
                        serverProfile = result.profile,
                    )
                    store.save(settings)
                    resources.getString(R.string.voice_server_imported, result.profile.name)
                }
                is DewtypeProfileImport.Result.Rejected -> result.reason
                null -> resources.getString(R.string.voice_server_import_failed)
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()
    val title = stringResource(R.string.voice_title)

    fun edit(transform: (VoiceSettings) -> VoiceSettings) {
        settings = transform(settings)
        store.save(settings)
    }

    val imm = remember(context) {
        context.getSystemService(InputMethodManager::class.java)
    }
    val keyboardEnabled = remember(context) {
        imm?.enabledInputMethodList?.any { it.packageName == context.packageName } == true
    }
    val keyboardSelected = remember(context) {
        Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD,
        )?.startsWith(context.packageName) == true
    }

    GlassScreen(title = title, collapsed = collapsed, onBack = onBack) { contentModifier ->
        LazyColumn(
            modifier = contentModifier,
            state = listState,
            contentPadding = PaddingValues(bottom = NgSpace.xxl),
        ) {
            item { LargeTitle(title = title) }
            item {
                SectionCard(title = stringResource(R.string.voice_section_keyboard)) {
                    SettingsRow(
                        title = stringResource(R.string.voice_keyboard_enable),
                        subtitle = stringResource(
                            if (keyboardEnabled) {
                                R.string.voice_keyboard_enabled
                            } else {
                                R.string.voice_keyboard_not_enabled
                            },
                        ),
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_INPUT_METHOD_SETTINGS),
                                )
                            }
                        },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.voice_keyboard_picker),
                        subtitle = stringResource(
                            if (keyboardSelected) {
                                R.string.voice_keyboard_selected
                            } else {
                                R.string.voice_keyboard_not_selected
                            },
                        ),
                        onClick = { imm?.showInputMethodPicker() },
                    )
                }
            }
            item {
                SectionCard(title = stringResource(R.string.voice_section_engine)) {
                    SettingsRow(
                        title = stringResource(R.string.voice_engine),
                        subtitle = stringResource(R.string.voice_engine_summary),
                        trailing = {
                            SegmentedToggle(
                                options = listOf(
                                    stringResource(R.string.voice_engine_on_device),
                                    stringResource(R.string.voice_engine_server),
                                ),
                                selected = if (settings.engine == VoiceEngine.SERVER) 1 else 0,
                                onSelect = { index ->
                                    edit {
                                        it.copy(
                                            engine = if (index == 1) {
                                                VoiceEngine.SERVER
                                            } else {
                                                VoiceEngine.ON_DEVICE
                                            },
                                        )
                                    }
                                },
                            )
                        },
                    )
                    if (settings.engine == VoiceEngine.SERVER) {
                        val profile = settings.serverProfile
                        RowDivider()
                        VoiceTextField(
                            label = stringResource(R.string.voice_server_url),
                            value = profile.baseUrl,
                            hint = profile.preset.urlPlaceholder,
                            onChange = { value ->
                                edit {
                                    it.copy(
                                        serverProfile = it.serverProfile.copy(
                                            baseUrl = value,
                                        ),
                                    )
                                }
                            },
                        )
                        val urlError = if (profile.baseUrl.isBlank()) {
                            null
                        } else {
                            runCatching { UrlPolicy.validateUrl(profile.baseUrl) }
                                .exceptionOrNull()?.message
                        }
                        if (urlError != null) {
                            SettingsRow(
                                title = stringResource(R.string.voice_server_url_invalid),
                                subtitle = urlError,
                            )
                        }
                        RowDivider()
                        SettingsRow(
                            title = stringResource(R.string.voice_server_auth),
                            trailing = {
                                SegmentedToggle(
                                    options = AuthType.entries.map { it.label },
                                    selected = AuthType.entries.indexOf(profile.authType),
                                    onSelect = { index ->
                                        edit {
                                            it.copy(
                                                serverProfile = it.serverProfile.copy(
                                                    authType = AuthType.entries[index],
                                                ),
                                            )
                                        }
                                    },
                                )
                            },
                        )
                        when (profile.authType) {
                            AuthType.NONE -> Unit
                            AuthType.BEARER -> VoiceTextField(
                                label = stringResource(R.string.voice_server_bearer),
                                value = secrets.bearerToken,
                                secret = true,
                                onChange = { value ->
                                    editSecrets { it.copy(bearerToken = value) }
                                },
                            )
                            AuthType.BASIC -> {
                                VoiceTextField(
                                    label = stringResource(R.string.voice_server_username),
                                    value = secrets.basicUsername,
                                    onChange = { value ->
                                        editSecrets { it.copy(basicUsername = value) }
                                    },
                                )
                                VoiceTextField(
                                    label = stringResource(R.string.voice_server_password),
                                    value = secrets.basicPassword,
                                    secret = true,
                                    onChange = { value ->
                                        editSecrets { it.copy(basicPassword = value) }
                                    },
                                )
                            }
                            AuthType.CUSTOM_HEADER -> {
                                VoiceTextField(
                                    label = stringResource(R.string.voice_server_header_name),
                                    value = profile.customHeaderName,
                                    onChange = { value ->
                                        edit {
                                            it.copy(
                                                serverProfile = it.serverProfile.copy(
                                                    customHeaderName = value,
                                                ),
                                            )
                                        }
                                    },
                                )
                                VoiceTextField(
                                    label = stringResource(R.string.voice_server_header_value),
                                    value = secrets.customHeaderValue,
                                    secret = true,
                                    onChange = { value ->
                                        editSecrets { it.copy(customHeaderValue = value) }
                                    },
                                )
                            }
                        }
                        VoiceTextField(
                            label = stringResource(R.string.voice_server_model),
                            value = profile.sttModel,
                            onChange = { value ->
                                edit {
                                    it.copy(
                                        serverProfile = it.serverProfile.copy(
                                            sttModel = value,
                                        ),
                                    )
                                }
                            },
                        )
                        RowDivider()
                        SettingsRow(
                            title = stringResource(R.string.voice_server_trust_ca),
                            subtitle = stringResource(R.string.voice_server_trust_ca_summary),
                            trailing = {
                                NgSwitch(
                                    checked = profile.trustUserCa,
                                    onChange = { on ->
                                        edit {
                                            it.copy(
                                                serverProfile = it.serverProfile.copy(
                                                    trustUserCa = on,
                                                ),
                                            )
                                        }
                                    },
                                )
                            },
                        )
                        RowDivider()
                        SettingsRow(
                            title = stringResource(R.string.voice_server_import),
                            subtitle = stringResource(R.string.voice_server_import_summary),
                            onClick = {
                                importLauncher.launch(arrayOf("application/json", "text/*"))
                            },
                        )
                    }
                }
            }
            item {
                SectionCard(title = stringResource(R.string.voice_section_pack)) {
                    ModelPacks.english.forEachIndexed { index, pack ->
                        if (index > 0) RowDivider()
                        val status = packStatus[pack.id] ?: PackStatus.NotInstalled
                        val isDefault = settings.packId == pack.id
                        SettingsRow(
                            title = PackLabels.title(pack),
                            subtitle = listOf(
                                PackLabels.subtitle(pack),
                                when (status) {
                                    PackStatus.Installed ->
                                        stringResource(R.string.voice_pack_installed)
                                    is PackStatus.Downloading -> stringResource(
                                        R.string.voice_pack_downloading,
                                        (status.fraction * 100).toInt(),
                                    )
                                    is PackStatus.Failed -> status.message
                                    PackStatus.NotInstalled ->
                                        stringResource(R.string.voice_pack_not_installed)
                                },
                                if (isDefault) {
                                    stringResource(R.string.voice_pack_default)
                                } else {
                                    null
                                },
                            ).filterNotNull().joinToString(" · "),
                            onClick = { edit { it.copy(packId = pack.id) } },
                            trailing = {
                                when (status) {
                                    PackStatus.Installed -> GlassPill(
                                        text = stringResource(R.string.voice_pack_delete),
                                        selected = false,
                                        onClick = { packStore.delete(pack) },
                                    )
                                    is PackStatus.Downloading -> GlassPill(
                                        text = stringResource(R.string.voice_pack_cancel),
                                        selected = false,
                                        onClick = { packStore.cancel(pack) },
                                    )
                                    else -> GlassPill(
                                        text = stringResource(R.string.voice_pack_download),
                                        selected = true,
                                        onClick = {
                                            edit { it.copy(packId = pack.id) }
                                            packStore.download(pack)
                                        },
                                    )
                                }
                            },
                        )
                    }
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.voice_pack_storage),
                        subtitle = Formatter.formatShortFileSize(
                            context,
                            packStore.usedBytes(),
                        ),
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.voice_pack_licence_title),
                        subtitle = stringResource(R.string.voice_pack_licence_body),
                    )
                }
            }
            item {
                SectionCard(title = stringResource(R.string.voice_section_input)) {
                    SettingsRow(
                        title = stringResource(R.string.voice_input_mode),
                        subtitle = stringResource(R.string.voice_input_mode_summary),
                        trailing = {
                            SegmentedToggle(
                                options = listOf(
                                    stringResource(R.string.voice_input_tap),
                                    stringResource(R.string.voice_input_hold),
                                ),
                                selected = if (settings.holdToTalk) 1 else 0,
                                onSelect = { index ->
                                    edit { it.copy(holdToTalk = index == 1) }
                                },
                            )
                        },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.voice_auto_stop),
                        subtitle = stringResource(R.string.voice_auto_stop_summary),
                        trailing = {
                            NgSwitch(
                                checked = settings.autoStopOnSilence,
                                onChange = { on -> edit { it.copy(autoStopOnSilence = on) } },
                            )
                        },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.voice_session_limit),
                        trailing = {
                            SegmentedToggle(
                                options = SESSION_LIMITS.map {
                                    stringResource(R.string.voice_session_limit_minutes, it / 60)
                                },
                                selected = SESSION_LIMITS.indexOf(
                                    settings.sessionLimitSeconds,
                                ).coerceAtLeast(0),
                                onSelect = { index ->
                                    edit {
                                        it.copy(sessionLimitSeconds = SESSION_LIMITS[index])
                                    }
                                },
                            )
                        },
                    )
                }
            }
            item {
                SectionCard(title = stringResource(R.string.voice_section_text)) {
                    SettingsRow(
                        title = stringResource(R.string.voice_cleanup_correction),
                        trailing = {
                            NgSwitch(
                                checked = settings.cleanupSelfCorrection,
                                onChange = { on ->
                                    edit { it.copy(cleanupSelfCorrection = on) }
                                },
                            )
                        },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.voice_cleanup_punctuation),
                        trailing = {
                            NgSwitch(
                                checked = settings.cleanupSpokenPunctuation,
                                onChange = { on ->
                                    edit { it.copy(cleanupSpokenPunctuation = on) }
                                },
                            )
                        },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.voice_cleanup_lists),
                        trailing = {
                            NgSwitch(
                                checked = settings.cleanupNumberedLists,
                                onChange = { on ->
                                    edit { it.copy(cleanupNumberedLists = on) }
                                },
                            )
                        },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.voice_dictionary),
                        subtitle = stringResource(R.string.voice_dictionary_summary),
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = NgSpace.l, vertical = NgSpace.s),
                    ) {
                        OutlinedTextField(
                            value = dictionaryText,
                            onValueChange = { text ->
                                dictionaryText = text
                                edit {
                                    it.copy(
                                        dictionaryTerms = VoiceSettingsCodec.parseTerms(text),
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(stringResource(R.string.voice_dictionary_hint))
                            },
                        )
                    }
                    SettingsRow(
                        title = stringResource(R.string.voice_snippets),
                        subtitle = stringResource(R.string.voice_snippets_summary),
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = NgSpace.l, vertical = NgSpace.s),
                    ) {
                        OutlinedTextField(
                            value = snippetsText,
                            onValueChange = { text ->
                                snippetsText = text
                                edit {
                                    it.copy(
                                        snippets = VoiceSettingsCodec.parseSnippets(text),
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(stringResource(R.string.voice_snippets_hint))
                            },
                        )
                    }
                }
            }
            item {
                SectionCard(title = stringResource(R.string.voice_section_rewrite_styles)) {
                    SettingsRow(
                        title = stringResource(R.string.voice_rewrite_styles_summary),
                        subtitle = stringResource(
                            R.string.voice_rewrite_styles_count,
                            customStyles.size,
                            CustomRewriteStyle.MAX_STYLES,
                        ),
                    )
                    customStyles.forEachIndexed { index, style ->
                        RowDivider()
                        SettingsRow(
                            title = style.name,
                            subtitle = style.instruction,
                            onClick = {
                                editingStyle = index
                                styleName = style.name
                                styleInstruction = style.instruction
                            },
                            trailing = {
                                Row {
                                    GlassPill(
                                        text = stringResource(R.string.voice_style_up),
                                        selected = false,
                                        onClick = {
                                            saveStyles(
                                                CustomRewriteStyles.move(
                                                    customStyles, index, -1,
                                                ),
                                            )
                                        },
                                    )
                                    GlassPill(
                                        text = stringResource(R.string.voice_style_down),
                                        selected = false,
                                        onClick = {
                                            saveStyles(
                                                CustomRewriteStyles.move(
                                                    customStyles, index, 1,
                                                ),
                                            )
                                        },
                                    )
                                    GlassPill(
                                        text = stringResource(R.string.voice_style_delete),
                                        selected = false,
                                        onClick = {
                                            if (editingStyle == index) editingStyle = null
                                            saveStyles(
                                                customStyles.filterIndexed { i, _ ->
                                                    i != index
                                                },
                                            )
                                        },
                                    )
                                }
                            },
                        )
                    }
                    RowDivider()
                    VoiceTextField(
                        label = stringResource(R.string.voice_style_name),
                        value = styleName,
                        hint = stringResource(R.string.voice_style_name_hint),
                        onChange = { styleName = it },
                    )
                    VoiceTextField(
                        label = stringResource(R.string.voice_style_instruction),
                        value = styleInstruction,
                        hint = stringResource(R.string.voice_style_instruction_hint),
                        onChange = { styleInstruction = it },
                    )
                    val draft = CustomRewriteStyle(styleName, styleInstruction).sanitized()
                    val canSave = draft != null &&
                        (editingStyle != null ||
                            customStyles.size < CustomRewriteStyle.MAX_STYLES)
                    SettingsRow(
                        title = stringResource(
                            if (editingStyle != null) {
                                R.string.voice_style_save
                            } else {
                                R.string.voice_style_add
                            },
                        ),
                        subtitle = if (canSave) {
                            stringResource(R.string.voice_rewrite_styles_summary)
                        } else {
                            stringResource(R.string.voice_style_add_hint)
                        },
                        trailing = {
                            GlassPill(
                                text = stringResource(
                                    if (editingStyle != null) {
                                        R.string.voice_style_save
                                    } else {
                                        R.string.voice_style_add
                                    },
                                ),
                                selected = canSave,
                                onClick = {
                                    if (draft != null && canSave) {
                                        val editing = editingStyle
                                        saveStyles(
                                            if (editing != null) {
                                                customStyles.mapIndexed { i, style ->
                                                    if (i == editing) draft else style
                                                }
                                            } else {
                                                customStyles + draft
                                            },
                                        )
                                        editingStyle = null
                                        styleName = ""
                                        styleInstruction = ""
                                    }
                                },
                            )
                        },
                    )
                }
            }
            item {
                SectionCard(title = stringResource(R.string.voice_section_rewrite_model)) {
                    // modelTick re-reads installed state after download/delete.
                    val tick = modelTick
                    LlmCatalog.all.forEachIndexed { index, model ->
                        if (index > 0) RowDivider()
                        val installed = tick >= 0 && llmStore.isInstalled(model)
                        val downloading = downloadingModel == model.id
                        SettingsRow(
                            title = model.name,
                            subtitle = listOf(
                                Formatter.formatShortFileSize(
                                    context,
                                    model.downloadBytes,
                                ),
                                when {
                                    downloading -> stringResource(
                                        R.string.voice_pack_downloading,
                                        (downloadFraction * 100).toInt(),
                                    )
                                    installed ->
                                        stringResource(R.string.voice_pack_installed)
                                    else ->
                                        stringResource(R.string.voice_pack_not_installed)
                                },
                                if (chosenModelId == model.id) {
                                    stringResource(R.string.voice_pack_default)
                                } else {
                                    null
                                },
                            ).filterNotNull().joinToString(" · "),
                            onClick = { saveChosenModel(model.id) },
                            trailing = {
                                when {
                                    downloading -> GlassPill(
                                        text = stringResource(
                                            R.string.voice_pack_downloading,
                                            (downloadFraction * 100).toInt(),
                                        ),
                                        selected = true,
                                        onClick = {},
                                    )
                                    installed -> GlassPill(
                                        text = stringResource(R.string.voice_pack_delete),
                                        selected = false,
                                        onClick = {
                                            llmStore.delete(model)
                                            if (chosenModelId == model.id) {
                                                saveChosenModel(null)
                                            }
                                            modelTick++
                                        },
                                    )
                                    else -> GlassPill(
                                        text = stringResource(R.string.voice_pack_download),
                                        selected = true,
                                        onClick = {
                                            saveChosenModel(model.id)
                                            downloadingModel = model.id
                                            downloadFraction = 0f
                                            scope.launch {
                                                runCatching {
                                                    llmStore.install(model) { done ->
                                                        downloadFraction =
                                                            done.toFloat() /
                                                                model.downloadBytes
                                                                    .coerceAtLeast(1)
                                                    }
                                                }
                                                downloadingModel = null
                                                modelTick++
                                            }
                                        },
                                    )
                                }
                            },
                        )
                    }
                }
            }
            item {
                SectionCard(title = stringResource(R.string.voice_section_privacy)) {
                    SettingsRow(
                        title = stringResource(R.string.voice_history),
                        subtitle = stringResource(R.string.voice_history_summary),
                        trailing = {
                            NgSwitch(
                                checked = settings.localHistory,
                                onChange = { on -> edit { it.copy(localHistory = on) } },
                            )
                        },
                    )
                }
            }
        }
    }
}

/** One labelled text field in the server profile form. */
@Composable
private fun VoiceTextField(
    label: String,
    value: String,
    hint: String? = null,
    secret: Boolean = false,
    onChange: (String) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = NgSpace.l, vertical = NgSpace.s),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            placeholder = hint?.let { { Text(it) } },
            singleLine = true,
            visualTransformation = if (secret) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (secret) KeyboardType.Password else KeyboardType.Text,
            ),
        )
    }
}
