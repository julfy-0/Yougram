@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import app.yougram.core.settings.GlassSettings
import app.yougram.core.ui.glass.BackdropState
import app.yougram.core.ui.rememberReduceMotion
import kotlinx.coroutines.flow.first

/**
 * Полноэкранный плеер поверх экрана: тот же плеер, что в разделе «Музыка» (жест вниз, «Назад» и стрелка сворачивают).
 * Мини-плеера здесь нет: пока [open] == false, на экране ничего не рисуется. Когда пользователь свернул плеер,
 * вызывается [onClose]. Кладите последним слоем в корневой Box экрана.
 *
 * [origin] — прямоугольник нажатой кнопки (в координатах корня): плеер вырастает из него и сворачивается обратно.
 * Без [origin] слой просто проявляется по мере раскрытия.
 */
@Composable
internal fun ChatMusicPlayerOverlay(
    open: Boolean,
    onClose: () -> Unit,
    backdrop: BackdropState,
    glass: GlassSettings,
    origin: Rect? = null,
) {
    val state = remember { MusicPlayerSheetState() }
    val scope = rememberCoroutineScope()
    val reduce = rememberReduceMotion()
    val hasTrack = rememberHasTrack()

    LaunchedEffect(open, hasTrack) {
        when {
            open && hasTrack -> {
                state.settle(scope, expand = true, spec = playerSpatialSpec(expand = true, reduce = reduce))
                // Ждём, пока плеер свернут (жест, стрелка или «Назад»), и только после анимации закрываем слой.
                snapshotFlow { state.target }.first { !it }
                snapshotFlow { state.progress }.first { it <= 0.01f }
                onClose()
            }
            open -> onClose() // трека уже нет
            else -> state.collapseNow()
        }
    }

    MusicPlayerHost(
        state = state,
        sectionVisible = open,
        backdrop = backdrop,
        glass = glass,
        bottomOffset = 0.dp,
        origin = origin,
        // Свёрнутая «таблетка» не показывается: слой проявляется только по мере раскрытия.
        // При раскрытии из кнопки контейнер виден сразу — он и есть растущая кнопка.
        modifier = if (origin != null) Modifier else Modifier.graphicsLayer { alpha = (state.progress / 0.25f).coerceIn(0f, 1f) },
    )
}
