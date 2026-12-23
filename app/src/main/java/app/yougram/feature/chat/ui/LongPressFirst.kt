package app.yougram.feature.chat.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Долгий тап, который срабатывает даже поверх дочерних элементов с собственными тапами
 * (ClickableText, цитата ответа, медиа, кнопка комментариев).
 *
 * Слушает событие в проходе Initial (раньше детей), ничего не потребляет, пока тап короткий,
 * а после срабатывания съедает остаток жеста — чтобы ребёнок не открыл ссылку/медиа при отпускании.
 */
@Composable
internal fun Modifier.longPressFirst(
    key: Any?,
    onLongPress: (Offset) -> Unit,
    scroll: MessageScrollGuard? = null,
    exclude: (androidx.compose.ui.geometry.Offset) -> Boolean = { false },
): Modifier {
    val excluded = rememberUpdatedState(exclude)
    val current = rememberUpdatedState(onLongPress)
    val cfg = LocalViewConfiguration.current
    return this.pointerInput(key, cfg, scroll) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (down.isConsumed || scroll?.stopsScroll(down.uptimeMillis) == true || excluded.value(down.position)) return@awaitEachGesture
            val slop = cfg.touchSlop
            val ended = withTimeoutOrNull(cfg.longPressTimeoutMillis) {
                do {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    val ch = ev.changes.firstOrNull { it.id == down.id }
                    // On a slow frame the UP event may arrive before the timeout coroutine runs.
                    if (ch != null && !ch.pressed && !ch.isConsumed && ev.changes.size == 1 &&
                        ch.uptimeMillis - down.uptimeMillis >= cfg.longPressTimeoutMillis &&
                        (ch.position - down.position).getDistance() <= slop
                    ) {
                        ch.consume()
                        current.value(down.position)
                        return@withTimeoutOrNull true
                    }
                    val stop = ev.changes.size != 1 || ch == null || !ch.pressed || ch.isConsumed ||
                        (ch.position - down.position).getDistance() > slop ||
                        (ch.position != ch.previousPosition && awaitPointerEvent(PointerEventPass.Final)
                            .changes.any { it.isConsumed })
                } while (!stop)
                true
            }
            if (ended == null) {
                current.value(down.position)
                do {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    ev.changes.forEach { it.consume() }
                } while (ev.changes.any { it.pressed })
            }
        }
    }
}

/** A DOWN can arrive just after the list cancelled its fling. Decide before starting the timer. */
internal class MessageScrollGuard(private val scrolling: () -> Boolean) : NestedScrollConnection {
    private var lastMovement = 0L

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (consumed.y != 0f) recordMovement(android.os.SystemClock.uptimeMillis())
        return Offset.Zero
    }

    internal fun recordMovement(time: Long) { lastMovement = time }

    internal fun stopsScroll(down: Long): Boolean =
        scrolling() || (lastMovement != 0L && down - lastMovement <= 250L)
}
