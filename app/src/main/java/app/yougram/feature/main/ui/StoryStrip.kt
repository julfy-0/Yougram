package app.yougram.feature.main.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlin.math.sign

/** Положительная дельта списка доходит сюда только после возврата к первой строке. */
internal class StoryStrip(private val heightPx: Float, private val scope: CoroutineScope? = null) : NestedScrollConnection {
    private var settling: Job? = null
    var fraction by mutableFloatStateOf(0f)
        private set
    /** Центр превью-аватарок в заголовке (координаты в корне): точка, откуда раскрываются истории. */
    var anchor by mutableStateOf(Offset.Unspecified)
    /** true, пока лента доезжает до края (не при перетаскивании пальцем): по нему список чатов размывается в движении. */
    var moving by mutableStateOf(false)
        private set
    var tracking = false
        private set
    private var start = 0f
    private var direction = 0f

    private companion object {
        const val SETTLE_MILLIS = 750
        const val MIN_SETTLE_MILLIS = 450
        /** Мягкий разгон и очень плавное торможение (emphasized из Material 3). */
        val SETTLE_EASING = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)
    }

    fun toggle() = settle(fraction < 0.5f)

    private fun settle(expand: Boolean) {
        tracking = false
        direction = 0f
        settling?.cancel()
        moving = false
        val target = if (expand) 1f else 0f
        if (scope == null || fraction == target) {
            fraction = target
        } else {
            settling = scope.launch {
                moving = true
                try {
                // Плавно и не быстро: ~0,75 с на полный ход, короче, если лента уже почти доехала.
                val millis = (SETTLE_MILLIS * kotlin.math.abs(target - fraction)).toInt().coerceAtLeast(MIN_SETTLE_MILLIS)
                animate(fraction, target, animationSpec = tween(millis, easing = SETTLE_EASING)) { value, _ -> fraction = value.coerceIn(0f, 1f) }
                } finally { moving = false }
            }
        }
    }

    private fun move(delta: Float): Float {
        if (delta == 0f) return 0f
        val old = fraction
        val next = (old + delta / heightPx).coerceIn(0f, 1f)
        if (old == next) return 0f
        if (!tracking) {
            settling?.cancel()
            start = old
        }
        tracking = true
        fraction = next
        return (next - old) * heightPx
    }

    // За сам заголовок можно тянуть и вверх, и вниз. Обратный ход отменяет жест.
    fun dragHeader(delta: Float) {
        if (direction == 0f) direction = delta.sign * if (fraction < 0.5f) 1f else -1f
        move(delta * direction)
    }

    fun release() {
        direction = 0f
        if (!tracking) return
        settle(if (start < 0.5f) fraction >= 0.42f else fraction > 0.58f)
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y >= 0f || fraction == 0f) return Offset.Zero
        return Offset(0f, move(available.y).coerceIn(available.y, 0f))
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
        return Offset(0f, move(available.y).coerceIn(0f, available.y))
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (!tracking) return Velocity.Zero
        val keepAtTop = available.y > 0f || fraction > 0f
        release()
        return if (keepAtTop) Velocity(0f, available.y) else Velocity.Zero
    }
}

@Composable
internal fun Modifier.storyDrag(strip: StoryStrip?): Modifier {
    if (strip == null) return this
    return draggable(
        state = rememberDraggableState(strip::dragHeader),
        orientation = Orientation.Vertical,
        onDragStopped = { strip.release() },
    )
}
