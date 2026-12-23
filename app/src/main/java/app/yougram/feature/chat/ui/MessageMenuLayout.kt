package app.yougram.feature.chat.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.yougram.feature.chat.data.reactionKey

internal val reactionHeaderHeight = 57.dp // 44 dp + отступы и разделитель

// Текст рисуется целиком. Снимок нужен только для медиа, чтобы не запускать второй плеер.
internal fun canCaptureMedia(width: Int, height: Int): Boolean =
    width in 1..4096 && height in 1..4096 && width.toLong() * height <= 1_500_000L

/** Первая строка — карточка команд. Используем её реальную высоту с учётом шрифта и сетки. */
internal class AboveMessage(private val bubbleTop: Dp) : Arrangement.Vertical {
    override val spacing = 8.dp

    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        if (sizes.isEmpty()) return
        val gap = spacing.roundToPx()
        val blockHeight = sizes.sum() + gap * (sizes.size - 1)
        val desired = bubbleTop.roundToPx() - (blockHeight - sizes.last())
        var y = desired.coerceIn(0, (totalSize - blockHeight).coerceAtLeast(0))
        sizes.forEachIndexed { index, size ->
            outPositions[index] = y
            y += size + gap
        }
    }
}

/** Прокрутка реакций не должна вытеснять список действий даже в альбомной ориентации. */
internal fun reactionGridLimit(panelHeight: Dp): Dp {
    val free = (panelHeight - reactionHeaderHeight).coerceAtLeast(0.dp)
    val actions = minOf(168.dp, maxOf(54.dp, free * .44f))
    return (free - actions).coerceIn(0.dp, 232.dp)
}

internal data class ReactionRows(val quick: List<String>, val more: List<String>)

internal fun reactionRows(quick: List<String>, allowed: List<String>, slots: Int, customSets: Boolean): ReactionRows {
    val keys = allowed.mapTo(hashSetOf(), ::reactionKey)
    val ordered = (quick.filter { reactionKey(it) in keys } + allowed).distinctBy(::reactionKey)
    val reserveArrow = customSets || ordered.size > slots
    val count = (slots - if (reserveArrow) 1 else 0).coerceAtLeast(0)
    return ReactionRows(ordered.take(count), ordered.drop(count))
}
