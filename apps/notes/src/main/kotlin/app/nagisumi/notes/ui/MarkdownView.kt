// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.notes.notes.Markdown
import app.nagisumi.notes.notes.MdBlock

private val CodeBg = NgColors.SurfaceHigh

fun inlineAnnotated(
    text: String,
    onWikiLink: ((String) -> Unit)? = null,
    onTag: ((String) -> Unit)? = null,
): AnnotatedString = buildAnnotatedString {
    for (span in Markdown.inline(text)) {
        val style = SpanStyle(
            fontWeight = if (span.bold) FontWeight.SemiBold else null,
            fontStyle = if (span.italic) FontStyle.Italic else null,
            fontFamily = if (span.code) FontFamily.Monospace else null,
            background = if (span.code) CodeBg else Color.Unspecified,
            textDecoration = when {
                span.strike -> TextDecoration.LineThrough
                span.wiki -> TextDecoration.Underline
                else -> null
            },
            color = when {
                span.tag -> NgColors.TextSecondary
                span.wiki || span.link != null -> NgColors.Accent
                else -> Color.Unspecified
            },
        )
        val url = span.link?.takeIf {
            !span.wiki &&
                (it.startsWith("http://") || it.startsWith("https://") || it.startsWith("mailto:"))
        }
        val target = span.link?.takeIf { span.wiki && it.isNotBlank() }
        if (target != null && onWikiLink != null) {
            val linkStyle = TextLinkStyles(
                SpanStyle(color = NgColors.Accent, textDecoration = TextDecoration.Underline),
            )
            withLink(LinkAnnotation.Clickable("wiki:$target", linkStyle) { onWikiLink(target) }) {
                withStyle(style) { append(span.text) }
            }
        } else if (span.tag && onTag != null) {
            val linkStyle = TextLinkStyles(
                SpanStyle(color = NgColors.Accent, textDecoration = TextDecoration.Underline),
            )
            withLink(LinkAnnotation.Clickable("tag:" + span.text, linkStyle) { onTag(span.text) }) {
                append(span.text)
            }
        } else if (url != null) {
            val linkStyle = TextLinkStyles(
                SpanStyle(color = NgColors.Accent, textDecoration = TextDecoration.Underline),
            )
            withLink(LinkAnnotation.Url(url, linkStyle)) {
                withStyle(style) { append(span.text) }
            }
        } else {
            withStyle(style) { append(span.text) }
        }
    }
}

/** Read-only Markdown preview. Plain-text notes render as one paragraph per line. */
@Composable
fun MarkdownView(
    text: String,
    modifier: Modifier = Modifier,
    onWikiLink: ((String) -> Unit)? = null,
    onTag: ((String) -> Unit)? = null,
) {
    val body = MaterialTheme.typography.bodyLarge.copy(color = NgColors.TextPrimary)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(NgSpace.s)) {
        for (block in Markdown.parse(text)) {
            when (block) {
                is MdBlock.FrontMatter -> Text(
                    text = block.text,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = NgColors.TextTertiary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CodeBg, NgRadius.Small)
                        .padding(NgSpace.m),
                )

                is MdBlock.Heading -> Text(
                    text = inlineAnnotated(block.text, onWikiLink, onTag),
                    style = when (block.level) {
                        1 -> MaterialTheme.typography.headlineMedium
                        2 -> MaterialTheme.typography.headlineSmall
                        3 -> MaterialTheme.typography.titleLarge
                        else -> MaterialTheme.typography.titleMedium
                    }.copy(color = NgColors.TextPrimary, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(
                        top = if (block.level <= 2) NgSpace.m else NgSpace.s,
                    ),
                )

                is MdBlock.Paragraph -> Text(inlineAnnotated(block.text, onWikiLink, onTag), style = body)

                is MdBlock.ListItem -> Row(Modifier.padding(start = NgSpace.l * block.indent)) {
                    val mark = when {
                        block.checked == true -> "☑"
                        block.checked == false -> "☐"
                        block.ordered != null -> "${block.ordered}."
                        else -> "•"
                    }
                    Text(
                        text = mark,
                        style = body,
                        color = NgColors.TextSecondary,
                        modifier = Modifier.widthIn(min = NgSpace.xl),
                    )
                    Text(
                        text = inlineAnnotated(block.text, onWikiLink, onTag),
                        style = if (block.checked == true) {
                            body.copy(
                                color = NgColors.TextSecondary,
                                textDecoration = TextDecoration.LineThrough,
                            )
                        } else {
                            body
                        },
                    )
                }

                is MdBlock.Quote -> Row {
                    Box(
                        Modifier
                            .width(NgSpace.xs)
                            .padding(vertical = NgSpace.xs)
                            .background(NgColors.TextTertiary)
                            .padding(vertical = NgSpace.m),
                    )
                    Text(
                        text = inlineAnnotated(block.text, onWikiLink, onTag),
                        style = body.copy(color = NgColors.TextSecondary),
                        modifier = Modifier.padding(start = NgSpace.m),
                    )
                }

                is MdBlock.Code -> Text(
                    text = block.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        color = NgColors.TextPrimary,
                    ),
                    softWrap = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CodeBg, NgRadius.Small)
                        .horizontalScroll(rememberScrollState())
                        .padding(NgSpace.m),
                )

                is MdBlock.Table -> Column(
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .background(CodeBg, NgRadius.Small)
                        .padding(NgSpace.s),
                ) {
                    val columns = maxOf(
                        block.header.size,
                        block.rows.maxOfOrNull { it.size } ?: 0,
                    )
                    (listOf(block.header) + block.rows).forEachIndexed { index, row ->
                        Row {
                            for (column in 0 until columns) {
                                Text(
                                    text = inlineAnnotated(
                                        row.getOrElse(column) { "" }, onWikiLink, onTag,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = NgColors.TextPrimary,
                                        fontWeight = if (index == 0) FontWeight.SemiBold else null,
                                    ),
                                    modifier = Modifier
                                        .widthIn(min = NgSpace.xxl * 2)
                                        .padding(
                                            horizontal = NgSpace.s,
                                            vertical = NgSpace.s,
                                        ),
                                )
                            }
                        }
                        if (index == 0) HorizontalDivider(color = NgColors.TextTertiary)
                    }
                }

                MdBlock.Rule -> HorizontalDivider(
                    modifier = Modifier.padding(vertical = NgSpace.s),
                    color = NgColors.TextTertiary,
                )
            }
        }
    }
}
