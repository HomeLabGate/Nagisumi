// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.web

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import kotlinx.coroutines.CancellationException
import org.mozilla.geckoview.GeckoView

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // No saved browsing data or ACTION_VIEW handler in this preview.
        setContent { NagisumiTheme { BrowserScreen() } }
    }
}

@Composable
private fun BrowserScreen() {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var openAttempt by remember { mutableIntStateOf(0) }
    var tab by remember { mutableStateOf<BrowserTab?>(null) }
    var startupFailed by remember { mutableStateOf(false) }
    var shownAddress by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    var invalid by remember { mutableStateOf(false) }
    LaunchedEffect(openAttempt) {
        tab = null
        startupFailed = false
        try {
            tab = openBrowserTab(context)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            startupFailed = true
        } catch (_: UnsatisfiedLinkError) {
            startupFailed = true
        }
    }
    val active = tab
    LaunchedEffect(active?.location, editing) {
        if (!editing) active?.location?.let { shownAddress = it }
    }
    DisposableEffect(active) {
        onDispose { active?.close() }
    }
    if (active != null) {
        LifecycleResumeEffect(active) {
            if (active.session.isOpen) active.session.setActive(true)
            onPauseOrDispose {
                if (active.session.isOpen) active.session.setActive(false)
            }
        }
    }
    val submit = {
        when (val address = resolveWebAddress(shownAddress)) {
            WebAddress.Empty -> Unit
            WebAddress.Invalid -> invalid = true
            is WebAddress.Navigation -> {
                if (active != null) {
                    invalid = false
                    active.navigate(address.url)
                    shownAddress = address.url
                    focus.clearFocus()
                    keyboard?.hide()
                }
            }
        }
    }
    BackHandler(enabled = !editing && active?.canGoBack == true) { active?.back() }

    Column(
        Modifier.fillMaxSize()
            .background(NgColors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        AddressBar(
            address = shownAddress,
            invalid = invalid,
            ready = active != null,
            onAddress = { new -> shownAddress = new; invalid = false },
            onEditing = { editing = it },
            onSubmit = submit,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            NavButton(Icons.AutoMirrored.Outlined.ArrowBack, R.string.web_back,
                active?.canGoBack == true) { active?.back() }
            NavButton(Icons.AutoMirrored.Outlined.ArrowForward, R.string.web_forward,
                active?.canGoForward == true) { active?.forward() }
            val loading = active?.loading == true
            NavButton(
                if (loading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                if (loading) R.string.web_stop else R.string.web_reload,
                active != null && (loading || active.location != null),
            ) { active?.stopOrReload() }
        }
        if (active?.loading == true) LinearProgressIndicator(Modifier.fillMaxWidth())
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (active != null) {
                // Keep one Android view/session attached while error and start overlays change.
                AndroidView(
                    factory = { viewContext ->
                        GeckoView(viewContext).apply { setSession(active.session) }
                    },
                    modifier = Modifier.fillMaxSize(),
                    onRelease = { if (it.session != null) it.releaseSession() },
                )
            }
            val message = active?.message
            if (startupFailed || active == null || active.dismissedPage ||
                (active.location == null && !active.loading)
            ) {
                BrowserHint(
                    message = when {
                        startupFailed -> R.string.web_engine_error
                        active == null -> R.string.web_initializing
                        message != null -> message
                        else -> R.string.web_tagline
                    },
                    modifier = Modifier.fillMaxSize(),
                    retry = when {
                        startupFailed || message == R.string.web_engine_error -> {
                            { openAttempt += 1 }
                        }
                        message == R.string.web_failed -> {
                            active::stopOrReload
                        }
                        else -> null
                    },
                )
            } else if (message != null) {
                Text(
                    stringResource(message),
                    modifier = Modifier.align(Alignment.TopCenter)
                        .fillMaxWidth().background(NgColors.ChromeSurface).padding(NgSpace.m),
                    color = NgColors.TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun AddressBar(
    address: String,
    invalid: Boolean,
    ready: Boolean,
    onAddress: (String) -> Unit,
    onEditing: (Boolean) -> Unit,
    onSubmit: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = NgSpace.s, vertical = NgSpace.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = address,
            onValueChange = onAddress,
            label = { Text(stringResource(R.string.web_address)) },
            modifier = Modifier.weight(1f).onFocusChanged { onEditing(it.isFocused) },
            isError = invalid,
            supportingText = if (invalid) {
                { Text(stringResource(R.string.web_invalid_address)) }
            } else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = { onSubmit() }),
        )
        TextButton(onClick = onSubmit, enabled = ready && address.isNotBlank()) {
            Text(stringResource(R.string.web_go))
        }
    }
}

@Composable
private fun NavButton(
    icon: ImageVector,
    @StringRes label: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(enabled = enabled, onClick = onClick) {
        Icon(icon, contentDescription = stringResource(label))
    }
}

@Composable
private fun BrowserHint(@StringRes message: Int, modifier: Modifier, retry: (() -> Unit)?) {
    Column(
        modifier = modifier.background(NgColors.Background).padding(NgSpace.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NgSpace.s, Alignment.CenterVertically),
    ) {
        Text(
            stringResource(message),
            textAlign = TextAlign.Center,
            color = NgColors.TextPrimary,
            style = NgType.body,
        )
        if (retry != null) TextButton(onClick = retry) { Text(stringResource(R.string.web_retry)) }
    }
}
