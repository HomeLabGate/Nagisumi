// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.nagisumi.core.common.Outcome
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.voice.asr.SpeechEngine
import app.nagisumi.voice.audio.AudioRecorder
import app.nagisumi.voice.models.ModelPacks
import app.nagisumi.voice.core.CleanupOptions
import app.nagisumi.voice.core.PipelineConfig
import app.nagisumi.voice.models.LlmCatalog
import app.nagisumi.voice.models.LlmStore
import app.nagisumi.voice.models.PackStore
import app.nagisumi.voice.rewrite.RewriteEngine
import app.nagisumi.voice.rewrite.RewriteStyle
import app.nagisumi.voice.rewrite.llm.LlmRewriteEngine
import app.nagisumi.voice.rewrite.rules.RuleRewriteEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Nagisumi Voice keyboard: tap the mic, speak, words appear live in the
 * field and finished chunks are cleaned and committed (task 079). Hold-to-
 * talk, auto-stop and sensitive-field refusal are task 079a.
 *
 * Compose inside an IME needs the lifecycle, saved-state and view-model
 * owners Compose normally finds on an activity, so the service provides
 * them and installs them on the input window's decor view. All dictation
 * logic lives in [DictationSession]; this class only wires Android.
 */
class NagisumiVoiceService :
    InputMethodService(),
    LifecycleOwner,
    SavedStateRegistryOwner,
    ViewModelStoreOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    override val viewModelStore: ViewModelStore = ViewModelStore()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val recorder = AudioRecorder()
    private val store by lazy { PackStore.inFilesDir(filesDir) }
    private val settingsStore by lazy { VoiceSettingsStore(this) }

    /** Behaviour knobs from Settings → Voice; reloaded per input view. */
    private var settings by mutableStateOf(VoiceSettings())
    private lateinit var engine: SpeechEngine

    // State-backed so the panel recomposes onto a fresh session when the
    // chosen pack changes in Settings → Voice.
    private var sessionState by mutableStateOf<DictationSession?>(null)
    private var session: DictationSession
        get() = checkNotNull(sessionState)
        set(value) {
            sessionState = value
        }

    private fun newSession() = DictationSession(
        scope = scope,
        engine = engine,
        frames = { recorder.frames() },
        sink = sink,
        config = {
            PipelineConfig(
                cleanupOptions = CleanupOptions(
                    selfCorrection = settings.cleanupSelfCorrection,
                    spokenPunctuation = settings.cleanupSpokenPunctuation,
                    numberedLists = settings.cleanupNumberedLists,
                ),
                dictionaryTerms = settings.dictionaryTerms,
                snippets = settings.snippets,
            )
        },
        settings = { settings },
        onCommand = ::onCommand,
    )

    /** Picks up Settings → Voice edits; engine changes get a fresh engine. */
    private fun reloadSettings() {
        val loaded = settingsStore.load()
        val engineChanged = loaded.engine != settings.engine ||
            loaded.packId != settings.packId ||
            loaded.serverProfile != settings.serverProfile
        if (engineChanged && session.state.value == DictationSession.State.Idle) {
            engine.release()
            engine = createVoiceEngine(this, loaded, store)
            settings = loaded
            session = newSession()
        } else {
            settings = loaded
        }
    }

    /** What the mic tap does; refreshed whenever the input view starts. */
    private var panelAction by mutableStateOf(VoicePanelAction.Dictate)

    // Rewrite chips (task 087): running style, one-shot undo, panel note.
    private var runningStyle by mutableStateOf<RewriteStyle?>(null)
    // Custom styles (task 089), reloaded from DataStore per input view.
    private val rewriteStylesStore by lazy { RewriteStylesStore(this) }
    private var customStyles by mutableStateOf<List<CustomRewriteStyle>>(emptyList())
    private var runningCustomStyle by mutableStateOf<CustomRewriteStyle?>(null)
    private var chosenModelId: String? = null
    private var rewriteNote by mutableStateOf<String?>(null)
    private var undo by mutableStateOf<UndoRewrite?>(null)
    private var rewriteJob: Job? = null
    private val ruleEngine = RuleRewriteEngine()
    private var llmEngine: LlmRewriteEngine? = null
    private var llmModelId: String? = null

    private data class UndoRewrite(val original: String, val replacement: String)

    private val sink = object : DictationSink {
        override fun textBeforeCursor(): String? =
            currentInputConnection?.getTextBeforeCursor(BEFORE_CURSOR_CHARS, 0)?.toString()

        override fun setComposing(text: String) {
            currentInputConnection?.setComposingText(text, 1)
        }

        override fun commit(text: String) {
            currentInputConnection?.commitText(text, 1)
        }

        override fun clearComposing() {
            currentInputConnection?.finishComposingText()
        }
    }

    override fun onCreate() {
        savedStateController.performRestore(null)
        super.onCreate()
        settings = settingsStore.load()
        engine = createVoiceEngine(this, settings, store)
        session = newSession()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onCreateInputView(): View {
        // The decor view is what Compose walks up to find its owners.
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
        }
        return ComposeView(this).apply {
            setContent {
                NagisumiTheme {
                    val state by session.state.collectAsState()
                    val transcript by session.transcript.collectAsState()
                    val error by session.error.collectAsState()
                    val lastCommitted by session.lastCommitted.collectAsState()
                    val editingSelection by session.editingSelection.collectAsState()
                    VoicePanel(
                        state = state,
                        transcript = transcript,
                        message = rewriteNote ?: error,
                        action = panelAction,
                        holdToTalk = settings.holdToTalk,
                        onMicClick = ::onMicClick,
                        onHoldStart = ::onHoldStart,
                        onHoldRelease = ::onHoldRelease,
                        onSwitchKeyboard = ::switchKeyboard,
                        editingSelection = editingSelection,
                        showRewriteChips = state == DictationSession.State.Idle &&
                            lastCommitted.isNotBlank() &&
                            panelAction != VoicePanelAction.SensitiveField,
                        runningStyle = runningStyle,
                        customStyles = customStyles,
                        runningCustomStyle = runningCustomStyle,
                        undoAvailable = undo != null,
                        onRewriteChip = ::onRewriteChip,
                        onCustomRewriteChip = ::onCustomRewriteChip,
                        onUndoRewrite = ::onUndoRewrite,
                    )
                }
            }
        }
    }

    override fun onStartInput(info: EditorInfo?, restarting: Boolean) {
        super.onStartInput(info, restarting)
        if (!restarting || SensitiveFieldPolicy.isSensitive(info)) clearFieldState()
        panelAction = currentAction(info)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        reloadSettings()
        // Custom styles + chosen model live in DataStore (task 089).
        scope.launch {
            customStyles = rewriteStylesStore.styles.first()
            chosenModelId = rewriteStylesStore.modelId.first()
        }
        if (SensitiveFieldPolicy.isSensitive(info)) clearFieldState()
        panelAction = currentAction(info)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    private fun clearFieldState() {
        cancelRewrite()
        session.cancel()
        session.clearLastCommitted()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        clearFieldState()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        cancelRewrite()
        llmEngine?.close()
        session.cancel()
        engine.release()
        scope.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        viewModelStore.clear()
        super.onDestroy()
    }

    private fun onMicClick() {
        if (session.state.value != DictationSession.State.Idle) {
            session.toggle()
            return
        }
        panelAction = currentAction(currentInputEditorInfo)
        when (panelAction) {
            VoicePanelAction.Dictate -> {
                cancelRewrite()
                session.toggle(selectedText())
            }
            VoicePanelAction.AllowMicrophone -> startActivity(
                Intent(this, MicPermissionActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            VoicePanelAction.DownloadPack -> openVoiceSettings()
            VoicePanelAction.SensitiveField -> Unit
        }
    }

    /** Hold-to-talk press: same gates as a tap, then start. */
    private fun onHoldStart() {
        if (session.state.value != DictationSession.State.Idle) return
        panelAction = currentAction(currentInputEditorInfo)
        if (panelAction == VoicePanelAction.Dictate) {
            cancelRewrite()
            session.start(selectedText())
        }
    }

    private fun onHoldRelease() {
        if (session.state.value == DictationSession.State.Listening) session.stop()
    }

    /** Text selected in the field right now, for command mode (task 088). */
    private fun selectedText(): String? =
        currentInputConnection?.getSelectedText(0)?.toString()?.takeIf { it.isNotEmpty() }

    /**
     * Command mode (task 088): the spoken instruction rewrites the
     * selection via RewriteStyle.CUSTOM on the LLM engine. The selection
     * is only replaced if it is still selected when the rewrite lands;
     * Undo then restores it once, like the chips.
     */
    private fun onCommand(selection: String, instruction: String) {
        if (instruction.isBlank()) {
            rewriteNote = getString(R.string.voice_panel_no_instruction)
            return
        }
        val engine = llmEngineOrNull() ?: run {
            rewriteNote = getString(R.string.voice_panel_download_rewrite_model)
            return
        }
        rewriteNote = getString(R.string.voice_panel_rewriting_selection)
        runningStyle = RewriteStyle.CUSTOM
        rewriteJob = scope.launch {
            when (val result = engine.rewrite(
                selection,
                RewriteStyle.CUSTOM,
                instruction,
            )) {
                is Outcome.Ok -> {
                    val replacement = result.value.trim()
                    val connection = currentInputConnection
                    if (replacement.isNotEmpty() && connection != null &&
                        connection.getSelectedText(0)?.toString() == selection
                    ) {
                        connection.beginBatchEdit()
                        try {
                            if (!connection.commitText(replacement, 1)) {
                                rewriteNote = getString(R.string.voice_panel_rewrite_failed)
                                return@launch finishRewrite()
                            }
                        } finally {
                            connection.endBatchEdit()
                        }
                        undo = UndoRewrite(selection, replacement)
                        session.replaceLastCommitted(replacement)
                        rewriteNote = null
                    } else {
                        rewriteNote = getString(R.string.voice_panel_rewrite_failed)
                    }
                }
                is Outcome.Err ->
                    rewriteNote = getString(R.string.voice_panel_rewrite_failed)
            }
            finishRewrite()
        }
    }

    /**
     * Chip tap: rewrite the just-dictated span in place. Fix/List run on
     * rules instantly; the rest need an installed LLM model.
     */
    private fun onRewriteChip(style: RewriteStyle) {
        if (runningStyle != null || runningCustomStyle != null) return
        val engine = when (style) {
            RewriteStyle.FIX, RewriteStyle.LIST -> ruleEngine
            else -> llmEngineOrNull() ?: run {
                rewriteNote = getString(R.string.voice_panel_download_rewrite_model)
                return
            }
        }
        runningStyle = style
        runChipRewrite(engine, style, instruction = null)
    }

    /** Custom chip (task 089): the user's instruction on the LLM engine. */
    private fun onCustomRewriteChip(custom: CustomRewriteStyle) {
        if (runningStyle != null || runningCustomStyle != null) return
        val engine = llmEngineOrNull() ?: run {
            rewriteNote = getString(R.string.voice_panel_download_rewrite_model)
            return
        }
        runningCustomStyle = custom
        runChipRewrite(engine, RewriteStyle.CUSTOM, custom.instruction)
    }

    /** Rewrites the just-dictated span in place; Undo restores it once. */
    private fun runChipRewrite(
        engine: RewriteEngine,
        style: RewriteStyle,
        instruction: String?,
    ) {
        val committed = session.lastCommitted.value
        if (committed.isBlank()) {
            runningStyle = null
            runningCustomStyle = null
            return
        }
        rewriteNote = null
        rewriteJob = scope.launch {
            val (prefix, core) = RewriteSpan.splitPrefix(committed)
            when (val result = engine.rewrite(core, style, instruction)) {
                is Outcome.Ok -> {
                    val replacement = prefix + result.value.trim()
                    if (replacement.isNotBlank() && replaceSpan(committed, replacement)) {
                        undo = UndoRewrite(committed, replacement)
                        session.replaceLastCommitted(replacement)
                    } else {
                        rewriteNote = getString(R.string.voice_panel_rewrite_failed)
                    }
                }
                is Outcome.Err ->
                    rewriteNote = getString(R.string.voice_panel_rewrite_failed)
            }
            runningStyle = null
            runningCustomStyle = null
            rewriteJob = null
        }
    }

    /** Undo restores the pre-rewrite text once. */
    private fun onUndoRewrite() {
        val pending = undo ?: return
        if (replaceSpan(pending.replacement, pending.original)) {
            session.replaceLastCommitted(pending.original)
        }
        undo = null
    }

    /** Selects the span holding [expected] and commits [replacement] over it. */
    private fun replaceSpan(expected: String, replacement: String): Boolean {
        val connection = currentInputConnection ?: return false
        val extracted = connection.getExtractedText(ExtractedTextRequest(), 0)
            ?: return false
        val span = RewriteSpan.locate(
            extracted.text.toString(),
            extracted.selectionStart,
            extracted.selectionEnd,
            expected,
        ) ?: return false
        connection.beginBatchEdit()
        try {
            // Extracted text can be a window into a longer document.
            val offset = extracted.startOffset
            if (!connection.setSelection(offset + span.start, offset + span.end)) return false
            return connection.commitText(replacement, 1)
        } finally {
            connection.endBatchEdit()
        }
    }

    private fun llmEngineOrNull(): LlmRewriteEngine? {
        val store = LlmStore.inFilesDir(filesDir)
        // The model chosen in Settings → Voice → Rewrite model wins when
        // installed; otherwise the first installed catalog model (089).
        val model = LlmCatalog.all.firstOrNull {
            it.id == chosenModelId && store.isInstalled(it)
        } ?: LlmCatalog.all.firstOrNull { store.isInstalled(it) } ?: return null
        if (llmModelId != model.id) {
            llmEngine?.close()
            llmEngine = LlmRewriteEngine(store.modelDir(model))
            llmModelId = model.id
        }
        return llmEngine
    }

    private fun finishRewrite() {
        runningStyle = null
        rewriteJob = null
    }

    private fun cancelRewrite() {
        rewriteJob?.cancel()
        rewriteJob = null
        runningStyle = null
        runningCustomStyle = null
        rewriteNote = null
        undo = null
    }

    private fun currentAction(info: EditorInfo?): VoicePanelAction = when {
        SensitiveFieldPolicy.isSensitive(info) -> VoicePanelAction.SensitiveField
        checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED -> VoicePanelAction.AllowMicrophone
        !packInstalled() -> VoicePanelAction.DownloadPack
        else -> VoicePanelAction.Dictate
    }

    private fun packInstalled(): Boolean {
        val pack = ModelPacks.all.firstOrNull { it.id == settings.packId }
        return pack != null && store.isInstalled(pack)
    }

    /** Settings -> Voice in the launcher (task 080). */
    private fun openVoiceSettings() {
        val intent = Intent()
            .setClassName(packageName, "app.nagisumi.home.MainActivity")
            .putExtra(EXTRA_OPEN_ROUTE, ROUTE_VOICE_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }
    }

    private fun switchKeyboard() {
        cancelRewrite()
        session.cancel()
        session.clearLastCommitted()
        if (!switchToPreviousInputMethod()) {
            val imm = getSystemService(InputMethodManager::class.java)
            imm?.showInputMethodPicker()
        }
    }

    private companion object {
        const val BEFORE_CURSOR_CHARS = 64
        const val EXTRA_OPEN_ROUTE = "app.nagisumi.extra.OPEN_ROUTE"
        const val ROUTE_VOICE_SETTINGS = "settings/voice"
    }
}
