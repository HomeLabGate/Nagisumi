// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.settings

import android.content.Intent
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import app.nagisumi.voice.ime.VoiceSettings
import app.nagisumi.voice.ime.VoiceSettingsCodec
import app.nagisumi.voice.ime.VoiceSettingsStore
import app.nagisumi.voice.models.ModelPacks
import app.nagisumi.voice.models.PackLabels
import app.nagisumi.voice.models.PackStatus
import app.nagisumi.voice.models.PackStore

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
