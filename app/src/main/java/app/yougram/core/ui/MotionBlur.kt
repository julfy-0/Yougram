package app.yougram.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import kotlinx.coroutines.channels.Channel
import kotlin.math.abs

private class MotionBlurState {
    // Накопленный за кадр сдвиг (px), пишется из NestedScrollConnection, читается циклом кадров.
    var accX = 0f
    var accY = 0f
    var blurX by mutableFloatStateOf(0f)
    var blurY by mutableFloatStateOf(0f)
    val wake = Channel<Unit>(Channel.CONFLATED)
}

private const val DEAD_ZONE = 5f // px/кадр: медленную прокрутку не размываем
private const val GAIN = 0.3f
private const val MAX_BLUR = 14f // σ в px

/**
 * Моушен-блюр для всего содержимого: ловит прокрутку любого вложенного скролла (списки, пейджеры,
 * обычный scroll, в том числе fling) и размывает слой по направлению движения — вертикально при
 * прокрутке вверх/вниз, горизонтально при листании. Цикл по кадрам живёт только пока есть движение.
 * Отключён на слабых устройствах и при выключенных системных анимациях.
 * Вешать на корневой контейнер в Activity.
 */
@Composable
fun Modifier.globalMotionBlur(): Modifier {
    val fancy = rememberDeviceTier() != DeviceTier.Low && !rememberReduceMotion()
    if (!fancy) return this
    val state = remember { MotionBlurState() }
    val connection = remember(state) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed != Offset.Zero) {
                    state.accX += consumed.x
                    state.accY += consumed.y
                    state.wake.trySend(Unit)
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(state) {
        for (ignored in state.wake) {
            var smoothX = 0f
            var smoothY = 0f
            state.accX = 0f
            state.accY = 0f
            while (true) {
                withFrameNanos { }
                val dx = abs(state.accX)
                val dy = abs(state.accY)
                state.accX = 0f
                state.accY = 0f
                smoothX = smoothX * 0.75f + dx * 0.25f
                smoothY = smoothY * 0.75f + dy * 0.25f
                state.blurX = ((smoothX - DEAD_ZONE) * GAIN).coerceIn(0f, MAX_BLUR)
                state.blurY = ((smoothY - DEAD_ZONE) * GAIN).coerceIn(0f, MAX_BLUR)
                if (smoothX < 0.5f && smoothY < 0.5f) break
            }
            state.blurX = 0f
            state.blurY = 0f
        }
    }
    return this
        .nestedScroll(connection)
        .graphicsLayer {
            val bx = state.blurX
            val by = state.blurY
            renderEffect = if (bx > 0.3f || by > 0.3f) BlurEffect(bx, by, TileMode.Decal) else null
        }
}
