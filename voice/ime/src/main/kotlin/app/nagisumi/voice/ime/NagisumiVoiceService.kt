// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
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
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.voice.asr.SpeechEngine
import app.nagisumi.voice.audio.AudioRecorder
import app.nagisumi.voice.models.ModelPacks
import app.nagisumi.voice.core.CleanupOptions
import app.nagisumi.voice.core.PipelineConfig
import app.nagisumi.voice.models.PackStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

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
                    VoicePanel(
                        state = state,
                        transcript = transcript,
                        message = error,
                        action = panelAction,
                        holdToTalk = settings.holdToTalk,
                        onMicClick = ::onMicClick,
                        onHoldStart = ::onHoldStart,
                        onHoldRelease = ::onHoldRelease,
                        onSwitchKeyboard = ::switchKeyboard,
                    )
                }
            }
        }
    }

    override fun onStartInput(info: EditorInfo?, restarting: Boolean) {
        super.onStartInput(info, restarting)
        if (SensitiveFieldPolicy.isSensitive(info)) session.cancel()
        panelAction = currentAction(info)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        reloadSettings()
        if (SensitiveFieldPolicy.isSensitive(info)) session.cancel()
        panelAction = currentAction(info)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        session.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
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
            VoicePanelAction.Dictate -> session.toggle()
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
        if (panelAction == VoicePanelAction.Dictate) session.start()
    }

    private fun onHoldRelease() {
        if (session.state.value == DictationSession.State.Listening) session.stop()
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
        session.cancel()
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
