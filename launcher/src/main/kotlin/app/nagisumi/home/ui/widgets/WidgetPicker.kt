// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.widgets

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import app.nagisumi.core.design.components.GlassSheet
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import java.text.Collator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class WidgetChoice(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appLabel: String,
)

private const val PREVIEW_MAX_PX = 240

/** Glass sheet of installed widget providers, grouped by app, with preview images. */
@Composable
fun WidgetPicker(
    providers: () -> List<AppWidgetProviderInfo>,
    onPick: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val choices by produceState<List<WidgetChoice>?>(null, context) {
        value = withContext(Dispatchers.IO) {
            runCatching { loadChoices(context, providers()) }.getOrDefault(emptyList())
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    val groups = remember(choices, query) {
        val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        choices.orEmpty()
            .filter { choice ->
                words.all { word ->
                    choice.label.contains(word, ignoreCase = true) ||
                        choice.appLabel.contains(word, ignoreCase = true)
                }
            }
            .groupBy { choice -> choice.info.provider.packageName }
    }
    GlassSheet(onDismiss = onDismiss) { close ->
        BasicText(
            text = stringResource(R.string.widgets_add),
            style = NgType.title.copy(color = NgColors.TextPrimary),
            modifier = Modifier.padding(vertical = NgSpace.m),
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.widgets_search)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            shape = NgRadius.Pill,
            modifier = Modifier.fillMaxWidth(),
        )
        val status = when {
            choices == null -> R.string.widgets_loading
            choices.orEmpty().isEmpty() -> R.string.widgets_no_providers
            groups.isEmpty() -> R.string.widgets_no_matches
            else -> null
        }
        if (status != null) {
            BasicText(
                text = stringResource(status),
                style = NgType.body.copy(color = NgColors.TextSecondary),
                modifier = Modifier.padding(vertical = NgSpace.xl),
            )
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
            groups.forEach { (pkg, entries) ->
                item(key = "h:$pkg") {
                    BasicText(
                        text = entries.first().appLabel,
                        style = NgType.label.copy(color = NgColors.TextSecondary),
                        modifier = Modifier.padding(top = NgSpace.l, bottom = NgSpace.xs),
                    )
                }
                items(entries, key = { it.info.provider.flattenToString() }) { choice ->
                    ChoiceRow(choice) {
                        close()
                        onPick(choice.info)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceRow(choice: WidgetChoice, onClick: () -> Unit) {
    val context = LocalContext.current
    // Most providers are offscreen. Avoid decoding every bitmap before the first frame.
    val preview by produceState<ImageBitmap?>(null, context, choice.info) {
        value = withContext(Dispatchers.IO) { loadPreview(context, choice.info) }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = NgSpace.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NgSpace.l),
    ) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            preview?.let { Image(bitmap = it, contentDescription = null) }
        }
        BasicText(choice.label, style = NgType.body.copy(color = NgColors.TextPrimary))
    }
}

private fun loadChoices(
    context: Context,
    providers: List<AppWidgetProviderInfo>,
): List<WidgetChoice> {
    val packageManager = context.packageManager
    val collator = Collator.getInstance()
    return providers.map { info ->
        val appLabel = runCatching {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(info.provider.packageName, 0),
            ).toString()
        }.getOrDefault(info.provider.packageName)
        val label = runCatching { info.loadLabel(packageManager) }.getOrDefault(appLabel)
        WidgetChoice(info, label, appLabel)
    }.sortedWith(
        compareBy<WidgetChoice, String>(collator) { it.appLabel }.thenBy(collator) { it.label },
    )
}

private fun loadPreview(context: Context, info: AppWidgetProviderInfo): ImageBitmap? =
    runCatching {
        val drawable = info.loadPreviewImage(context, 0) ?: info.loadIcon(context, 0)
        drawable?.let {
            val width = it.intrinsicWidth.coerceAtLeast(1)
            val height = it.intrinsicHeight.coerceAtLeast(1)
            val scale = (PREVIEW_MAX_PX.toFloat() / maxOf(width, height)).coerceAtMost(1f)
            it.toBitmap(
                (width * scale).toInt().coerceAtLeast(1),
                (height * scale).toInt().coerceAtLeast(1),
            ).asImageBitmap()
        }
    }.getOrNull()
