package app.yougram.feature.chat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.tr
import app.yougram.feature.chat.data.MessageFormat
import app.yougram.feature.chat.data.TextEffect

internal fun AnnotatedString.formatted(formats: List<MessageFormat>): AnnotatedString {
    if (formats.isEmpty()) return this
    return buildAnnotatedString {
        append(this@formatted)
        formats.forEach {
            if (it.start < 0 || it.end > length || it.start >= it.end) return@forEach
            val span = when (it.effect) {
                TextEffect.Bold -> SpanStyle(fontWeight = FontWeight.Bold)
                TextEffect.Italic -> SpanStyle(fontStyle = FontStyle.Italic)
                TextEffect.Strike -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                TextEffect.Underline -> SpanStyle(textDecoration = TextDecoration.Underline)
                TextEffect.Code -> SpanStyle(fontFamily = FontFamily.Monospace)
                else -> return@forEach
            }
            addStyle(span, it.start, it.end)
        }
    }
}

@Composable
internal fun QuotedPost(
    text: AnnotatedString,
    formats: List<MessageFormat>,
    style: TextStyle,
    inline: Map<String, InlineTextContent>,
    linkTargets: MessageLinkTargets,
) {
    val accent = MaterialTheme.colorScheme.primary
    var cursor = 0
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (range in formats.filter { it.quote }.sortedBy { it.start }) {
            if (range.start < cursor || range.end > text.length || range.end <= range.start) continue
            val end = if (range.start > cursor && text[range.start - 1] == '\n') range.start - 1 else range.start
            if (end > cursor) LinkedText(text.subSequence(cursor, end), registry = linkTargets, style = style, inlineContent = inline)
            val quote = text.subSequence(range.start, range.end)
            val collapsible = range.effect == TextEffect.ExpandableQuote
            var expanded by remember(quote.text) { mutableStateOf(false) }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(accent.copy(alpha = .11f))
                .then(if (collapsible) Modifier.clickable { expanded = !expanded } else Modifier)
                .height(IntrinsicSize.Min)) {
                Spacer(Modifier.width(3.dp).fillMaxHeight().background(accent))
                Column(Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 7.dp)) {
                    LinkedText(quote, registry = linkTargets, style = style, inlineContent = inline,
                        maxLines = if (collapsible && !expanded) 3 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
                    if (collapsible) Text(tr(if (expanded) "Свернуть" else "Подробнее"),
                        style = MaterialTheme.typography.labelLarge, color = accent)
                }
            }
            cursor = range.end
            if (cursor < text.length && text[cursor] == '\n') cursor++
        }
        if (cursor < text.length) LinkedText(text.subSequence(cursor, text.length), registry = linkTargets, style = style, inlineContent = inline)
    }
}
