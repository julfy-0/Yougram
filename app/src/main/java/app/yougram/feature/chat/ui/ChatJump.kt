package app.yougram.feature.chat.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sign

/** true, пока лента сообщений быстро прокручивается. */
internal val LocalListFlinging = staticCompositionLocalOf<State<Boolean>> { mutableStateOf(false) }

/** Сдвиг, после которого сообщение [index] встанет по центру; null, если оно ещё не размещено. */
private fun LazyListState.centerDelta(index: Int): Float? {
    val layout = layoutInfo
    val item = layout.visibleItemsInfo.firstOrNull { it.index == index } ?: return null
    val height = layout.viewportEndOffset - layout.afterContentPadding
    // Высокое сообщение выравниваем по верхнему краю, чтобы было видно начало.
    val wanted = if (item.size < height) (height - item.size) / 2 else height - item.size
    return (item.offset - wanted).toFloat()
}

/**
 * Прыжок к сообщению без перелёта и отката назад. animateScrollToItem не знает высоты
 * ещё не измеренных сообщений, поэтому проскакивал цель и возвращался.
 */
internal suspend fun LazyListState.jumpToMessage(index: Int, instant: Boolean) {
    val visible = centerDelta(index)
    if (visible != null) {
        if (instant) scrollBy(visible) else animateScrollBy(visible, tween(260))
        return
    }
    val older = index > firstVisibleItemIndex
    scrollToItem(index)
    val delta = centerDelta(index) ?: return
    scrollBy(delta)
    if (instant) return
    // Короткий доезд с той стороны, откуда пришли: направление прыжка остаётся понятным.
    val run = layoutInfo.viewportSize.height / 8f * (if (older) 1f else -1f)
    val moved = scrollBy(-run)
    if (abs(moved) > 1f) animateScrollBy(abs(moved) * sign(run), tween(220))
}

/** Вспышка подсветки: запускается заново при каждом изменении [tick]. */
@Composable
internal fun Modifier.jumpFlash(tick: Int, color: Color): Modifier {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(tick) {
        alpha.snapTo(0f)
        alpha.animateTo(0.22f, tween(160))
        alpha.animateTo(0.13f, tween(220))
        delay(1300)
        alpha.animateTo(0f, tween(450))
    }
    return drawBehind {
        drawRoundRect(color.copy(alpha = alpha.value), cornerRadius = CornerRadius(16.dp.toPx()))
    }
}
