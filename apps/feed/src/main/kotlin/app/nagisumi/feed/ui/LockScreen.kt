// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import android.view.Window
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.nagisumi.core.design.components.GlassIconButton
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgMotion
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.media.core.security.PinHasher
import app.nagisumi.feed.AppContainer
import app.nagisumi.feed.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
internal fun FeedRoot(container: AppContainer, window: Window) {
    val model: FeedModel = viewModel { FeedModel(container) }
    val privacy by model.privacy.collectAsStateWithLifecycle()
    val session by model.session.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    val savedScreens = rememberSaveableStateHolder()
    DisposableEffect(owner, model) {
        val watcher = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> model.foregrounded()
                Lifecycle.Event.ON_STOP -> model.backgrounded()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(watcher)
        onDispose { owner.lifecycle.removeObserver(watcher) }
    }
    val settings = privacy
    val locked = settings != null && settings.hasPin && settings.requirePinOnLaunch &&
        !session.appUnlocked
    SideEffect {
        val secure = settings?.secureScreen == true || locked
        window.setFlags(
            if (secure) WindowManager.LayoutParams.FLAG_SECURE else 0,
            WindowManager.LayoutParams.FLAG_SECURE,
        )
    }
    when {
        settings == null -> Box(Modifier.fillMaxSize().background(NgColors.Background))
        locked -> LockScreen(model::verifyPin, model::unlock)
        else -> savedScreens.SaveableStateProvider("feed") { FeedNav(model) }
    }
}

@Composable
internal fun showHiddenItems(model: FeedModel): Boolean {
    val settings by model.privacy.collectAsStateWithLifecycle()
    val session by model.session.collectAsStateWithLifecycle()
    return settings?.hasPin == false || session.hiddenRevealed
}

/** Passcode dots and keypad. PIN input stays in memory only while this screen is composed. */
@Composable
private fun LockScreen(verify: suspend (String) -> Boolean, onUnlocked: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val context = LocalContext.current
    fun check(explicit: Boolean) {
        if (checking || !PinHasher.isValidPin(pin)) return
        val entered = pin
        checking = true
        scope.launch {
            try {
                if (verify(entered)) {
                    haptics.confirm()
                    onUnlocked()
                } else if (explicit || pin.length == 8) {
                    haptics.reject()
                    error = true
                    if (!NgMotion.reduced(context)) {
                        for (offset in listOf(18f, -12f, 6f, 0f)) {
                            shake.animateTo(offset, NgMotion.gentle())
                        }
                    }
                    pin = ""
                }
            } finally {
                checking = false
            }
        }
    }

    Box(
        Modifier.fillMaxSize().background(NgColors.Background).safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(NgSpace.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NgSpace.l),
        ) {
            Icon(Icons.Outlined.Lock, null, Modifier.size(NgSpace.xxl))
            Text(
                stringResource(R.string.feed_enter_pin),
                style = MaterialTheme.typography.titleLarge,
            )
            Row(
                Modifier.offset { IntOffset(shake.value.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(NgSpace.m),
            ) {
                repeat(maxOf(4, pin.length)) { index ->
                    Box(
                        Modifier.size(NgSpace.m).clip(NgRadius.Pill).background(
                            if (index < pin.length) NgColors.TextPrimary else NgColors.GlassFill,
                        ),
                    )
                }
            }
            if (error) Text(stringResource(R.string.feed_wrong_pin), color = NgColors.Danger)
            fun digit(value: String) {
                if (!checking && pin.length < 8) {
                    haptics.press()
                    pin += value
                    error = false
                    check(explicit = false)
                }
            }
            repeat(3) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(NgSpace.m)) {
                    repeat(3) { column ->
                        val value = (row * 3 + column + 1).toString()
                        PinKey(value, !checking) { digit(value) }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NgSpace.m),
            ) {
                PinKey(
                    stringResource(android.R.string.ok),
                    enabled = !checking && PinHasher.isValidPin(pin),
                    onClick = { check(explicit = true) },
                )
                PinKey("0", !checking) { digit("0") }
                GlassIconButton(
                    Icons.AutoMirrored.Outlined.Backspace,
                    stringResource(R.string.feed_delete_digit),
                    onClick = { if (!checking) pin = pin.dropLast(1) },
                    size = NgSpace.xxl * 2,
                )
            }
        }
    }
}

@Composable
private fun PinKey(digit: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(NgSpace.xxl * 2).clip(NgRadius.Pill)
            .chromeGlass(NgRadius.Pill)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            digit,
            color = if (enabled) NgColors.TextPrimary else NgColors.TextTertiary,
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
internal fun PinPrompt(
    title: Int,
    verify: suspend (String) -> Boolean,
    onAccepted: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            PinField(
                pin,
                { pin = it; error = false },
                R.string.feed_enter_pin,
                enabled = !checking,
                error = if (error) R.string.feed_wrong_pin else null,
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val entered = pin
                    checking = true
                    scope.launch {
                        try {
                            error = !verify(entered)
                            if (!error) {
                                onDismiss()
                                onAccepted()
                            }
                        } finally {
                            checking = false
                        }
                    }
                },
                enabled = !checking && PinHasher.isValidPin(pin),
            ) { Text(stringResource(android.R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

@Composable
internal fun SetPinDialog(model: FeedModel, onDismiss: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val valid = PinHasher.isValidPin(pin) && pin == repeated
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.feed_set_pin)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(NgSpace.s)) {
                Text(stringResource(R.string.feed_pin_length))
                PinField(pin, { pin = it }, R.string.feed_new_pin, enabled = !saving)
                PinField(
                    repeated,
                    { repeated = it },
                    R.string.feed_confirm_pin,
                    enabled = !saving,
                    error = if (repeated.isNotEmpty() && repeated != pin) {
                        R.string.feed_pins_differ
                    } else null,
                )
                if (failed) Text(
                    stringResource(R.string.feed_pin_save_error),
                    color = NgColors.Danger,
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                saving = true
                scope.launch {
                    try {
                        model.setPin(pin)
                        onDismiss()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        failed = true
                    } finally {
                        saving = false
                    }
                }
            }, enabled = valid && !saving) { Text(stringResource(R.string.feed_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun PinField(
    value: String,
    onValue: (String) -> Unit,
    label: Int,
    enabled: Boolean,
    error: Int? = null,
) {
    OutlinedTextField(
        value,
        { input ->
            onValue(input.mapNotNull(Char::digitToIntOrNull).take(8).joinToString(""))
        },
        label = { Text(stringResource(label)) },
        supportingText = if (error != null) ({ Text(stringResource(error)) }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        visualTransformation = PasswordVisualTransformation(),
        enabled = enabled,
        isError = error != null,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
}
