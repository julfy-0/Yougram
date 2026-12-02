package app.yougram.core.ui

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.composed
import androidx.compose.foundation.gestures.Orientation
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
    // Накопленный за кадр сдвиг (px) по оси скролла, пишется из NestedScrollConnection, читается циклом кадров.
    var acc = 0f
    var blur by mutableFloatStateOf(0f)
    val wake = Channel<Unit>(Channel.CONFLATED)
}

// Значения при интенсивности 100 %; сила и предел размытия умножаются на неё.
private const val DEAD_ZONE = 4f // px/кадр: медленную прокрутку не размываем
private const val GAIN = 0.45f
private const val MAX_BLUR = 22f // радиус в px

/** Интенсивность моушен-блюра из настроек: 0 — выключен, 1 — стандартная, [MAX] — вдвое сильнее. */
object MotionBlurIntensity {
    const val DEFAULT = 1f
    const val MAX = 2f
    var value by mutableFloatStateOf(DEFAULT)
}

/**
 * Моушен-блюр только для прокручиваемого содержимого: вешается на модификатор самого скролла
 * (LazyColumn, LazyRow, сетки, пейджеры, verticalScroll/horizontalScroll) и размывает только его слой,
 * поэтому панели, шапки и всё неподвижное вокруг остаются чёткими. Реагирует только на прокрутку
 * по своей оси: вертикальный скролл — размытие по вертикали, горизонтальный — по горизонтали.
 * Цикл по кадрам живёт только пока есть движение. Отключён на слабых устройствах и при выключенных
 * системных анимациях, а также при интенсивности 0 в настройках. Модификатор должен стоять ДО самого скролла в цепочке (снаружи от него).
 */
fun Modifier.motionBlurVertical(): Modifier = motionBlur(Orientation.Vertical)

fun Modifier.motionBlurHorizontal(): Modifier = motionBlur(Orientation.Horizontal)

private fun Modifier.motionBlur(axis: Orientation): Modifier = composed {
    val fancy = rememberDeviceTier() != DeviceTier.Low && !rememberReduceMotion()
    // derivedStateOf: пока двигают ползунок, списки перекомпонуются только при включении и выключении.
    val off by remember { derivedStateOf { MotionBlurIntensity.value <= 0f } }
    if (!fancy || off) return@composed Modifier
    val state = remember { MotionBlurState() }
    val connection = remember(state, axis) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val d = if (axis == Orientation.Vertical) consumed.y else consumed.x
                if (d != 0f) {
                    state.acc += d
                    state.wake.trySend(Unit)
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(state) {
        for (ignored in state.wake) {
            var smooth = 0f
            state.acc = 0f
            while (true) {
                withFrameNanos { }
                val d = abs(state.acc)
                state.acc = 0f
                smooth = smooth * 0.75f + d * 0.25f
                state.blur = ((smooth - DEAD_ZONE) * GAIN).coerceIn(0f, MAX_BLUR) * MotionBlurIntensity.value
                if (smooth < 0.5f) break
            }
            state.blur = 0f
        }
    }
    Modifier
        .nestedScroll(connection)
        .graphicsLayer {
            val b = state.blur
            renderEffect = if (b > 0.3f) {
                if (axis == Orientation.Vertical) BlurEffect(0f, b, TileMode.Decal) else BlurEffect(b, 0f, TileMode.Decal)
            } else null
        }
}
