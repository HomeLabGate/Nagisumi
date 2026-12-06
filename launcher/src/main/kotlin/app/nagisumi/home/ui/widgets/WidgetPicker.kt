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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import app.nagisumi.core.design.components.GlassSheet
import app.nagisumi.core.design.theme.NgColors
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
    val preview: ImageBitmap?,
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
    val choices by produceState(emptyList<WidgetChoice>()) {
        value = withContext(Dispatchers.IO) { loadChoices(context, providers()) }
    }
    GlassSheet(onDismiss = onDismiss) { close ->
        BasicText(
            text = stringResource(R.string.widgets_add),
            style = NgType.title.copy(color = NgColors.TextPrimary),
            modifier = Modifier.padding(vertical = NgSpace.m),
        )
        val groups = choices.groupBy { it.appLabel }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
            groups.forEach { (app, entries) ->
                item(key = "h:$app") {
                    BasicText(
                        text = app,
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
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = NgSpace.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NgSpace.l),
    ) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            choice.preview?.let { Image(bitmap = it, contentDescription = null) }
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
        val preview = runCatching {
            info.loadPreviewImage(context, 0)?.let { drawable ->
                val w = drawable.intrinsicWidth.coerceIn(1, PREVIEW_MAX_PX)
                val h = drawable.intrinsicHeight.coerceIn(1, PREVIEW_MAX_PX)
                drawable.toBitmap(w, h).asImageBitmap()
            }
        }.getOrNull()
        WidgetChoice(info, info.loadLabel(packageManager), appLabel, preview)
    }.sortedWith(
        compareBy<WidgetChoice, String>(collator) { it.appLabel }.thenBy(collator) { it.label },
    )
}
