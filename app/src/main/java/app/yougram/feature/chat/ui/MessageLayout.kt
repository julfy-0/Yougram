package app.yougram.feature.chat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.Text

// The reference design uses a 412 dp phone canvas. Leave tablet and split-pane densities alone.
internal fun messageScale(smallestWidth: Int) =
    if (smallestWidth in 1..599) (smallestWidth / 412f).coerceIn(.85f, 1.15f) else 1f

internal fun messageWidth(channel: Boolean, paneWidth: Int): Int {
    val phone = if (channel) 340 else 300
    return if (paneWidth < 600) phone else (paneWidth * .62f).toInt().coerceIn(phone, 520)
}

internal fun sameMessageRun(
    first: app.yougram.feature.chat.data.MessageItem,
    second: app.yougram.feature.chat.data.MessageItem,
): Boolean = !first.isService && !second.isService && first.isOutgoing == second.isOutgoing &&
    first.senderKey == second.senderKey && (first.date == 0 || second.date == 0 ||
        kotlin.math.abs(first.date.toLong() - second.date) <= 300)

/** Высота последней строки и ширина отметки зависят от шрифта, масштаба и статуса доставки. */
internal fun stampFits(space: Float, lineHeight: Float, width: Int, height: Int, gap: Int) =
    space >= width + gap && lineHeight >= height

// Keep the timestamp with the final word, including its non-breaking spaces.
internal fun messageTail(time: String, outgoing: Boolean, edited: Boolean, views: Int, effect: Boolean): String =
    buildString {
        append('\u00a0')
        repeat(((time.length * 3 + 4) / 5).coerceAtLeast(1)) { append('\u2007') }
        append('\u00a0')
        if (edited) repeat(6) { append('\u2007') }
        if (views > 0) repeat((views.toString().length + 7) * 7 / 10) { append('\u2007') }
        if (outgoing) repeat(2) { append('\u2007') }
        if (effect) repeat(3) { append('\u2007') }
    }

@Composable
internal fun wrappedMessageWidth(text: AnnotatedString, style: TextStyle, cap: Dp): Modifier {
    // The usual short messages need no extra text measurement.
    if (text.length < 16 && '\n' !in text.text) return Modifier
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    return remember(text, style, cap, density, measurer) {
        val maximum = with(density) { cap.roundToPx() }
        val result = measurer.measure(text, style, constraints = Constraints(maxWidth = maximum))
        if (result.lineCount <= 1) Modifier else {
            val width = (0 until result.lineCount).maxOf { result.getLineRight(it) - result.getLineLeft(it) }
            Modifier.width(with(density) { kotlin.math.ceil(width).toInt().coerceIn(1, maximum).toDp() })
        }
    }
}

private class LastLayout { var value: TextLayoutResult? = null }

@Composable
internal fun TextWithStamp(
    tailLength: Int = 0,
    body: @Composable ((TextLayoutResult) -> Unit) -> Unit,
    stamp: @Composable () -> Unit,
) {
    // Читаем результат в том же проходе измерения, без дополнительной рекомпозиции.
    val last = remember { LastLayout() }
    Layout(content = {
        Box { body { last.value = it } }
        Box { stamp() }
    }) { children, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val meta = children[1].measure(loose)
        val paragraph = children[0].measure(loose)
        val gap = (if (tailLength == 0) 6.dp else 2.dp).roundToPx()
        val width = constraints.constrainWidth(if (tailLength > 0) maxOf(paragraph.width, meta.width)
            else paragraph.width + gap + meta.width)
        val layout = last.value
        val rtl = layoutDirection == LayoutDirection.Rtl
        val fits = if (layout == null) false else {
            val end = layout.lineCount - 1
            val space = when {
                tailLength > 0 -> {
                    val offset = (layout.layoutInput.text.length - tailLength).coerceAtLeast(0)
                    if (offset <= layout.getLineStart(end)) width.toFloat()
                    else width - layout.getHorizontalPosition(offset, usePrimaryDirection = true)
                }
                rtl -> width - paragraph.width + layout.getLineLeft(end)
                else -> width - layout.getLineRight(end)
            }
            stampFits(space, layout.getLineBottom(end) - layout.getLineTop(end), meta.width, meta.height, gap)
        }
        val height = constraints.constrainHeight(paragraph.height + if (fits) 0 else meta.height)
        val metaY = height - meta.height
        layout(width, height) {
            paragraph.placeRelative(0, 0)
            meta.placeRelative(width - meta.width, metaY)
        }
    }
}

internal fun firstUnreadEntry(entries: List<ChatEntry>, after: Long?, deleted: Set<Long> = emptySet()): Long? {
    if (after == null) return null
    // Порядок обратный. Альбом отображается как одно сообщение.
    return entries.lastOrNull { entry ->
        !entry.message.isOutgoing && !entry.message.isService && entry.ids.any { it > after && it !in deleted }
    }?.key
}

@Composable
internal fun UnreadDivider() {
    val accent = MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        val line = Modifier.weight(1f).height(1.dp).background(accent.copy(alpha = 0.35f))
        Box(line)
        Text("Непрочитанные сообщения", Modifier.padding(horizontal = 10.dp), fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold, color = accent)
        Box(line)
    }
}

// Use UTF-16 offsets so custom emoji entities keep their Telegram IDs.
internal fun standaloneEmoji(text: String): List<IntRange> {
    if (text.isEmpty() || text.length > 1024) return emptyList()
    val pieces = emojiRanges(text)
    if (pieces.size !in 1..60) return emptyList()
    var end = 0
    for (piece in pieces) {
        while (end < piece.first) if (!text[end++].isWhitespace()) return emptyList()
        end = piece.last + 1
    }
    while (end < text.length) if (!text[end++].isWhitespace()) return emptyList()
    return pieces
}

@Composable
internal fun LargeEmojiRow(
    message: app.yougram.feature.chat.data.MessageItem, ranges: List<IntRange>, viewModel: ChatViewModel,
) {
    val size = when (ranges.size) {
        1 -> 92
        2 -> 69
        3 -> 55
        4 -> 48
        5 -> 41
        else -> 25
    }
    val font = with(androidx.compose.ui.platform.LocalDensity.current) { (size * .92f).dp.toSp() }
    FlowRow(
        Modifier.widthIn(max = 300.dp),
        horizontalArrangement = Arrangement.spacedBy(if (size > 30) 4.dp else 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (range in ranges) {
            val custom = message.emojis.firstOrNull { it.offset == range.first }
            Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
                if (custom == null) {
                    androidx.compose.material3.Text(
                        message.text.substring(range), fontSize = font, lineHeight = font,
                        softWrap = false, maxLines = 1, style = androidx.compose.ui.text.TextStyle.Default,
                    )
                } else {
                    val animated = ranges.size <= 5 && !app.yougram.core.ui.rememberReduceMotion()
                    CustomEmojiView(custom.id, viewModel, animated, animated, font)
                }
            }
        }
    }
}
