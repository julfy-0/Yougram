package app.yougram.feature.chat.ui

import android.media.MediaMetadataRetriever
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min

@Composable
internal fun rememberVideoPoster(path: String?): ImageBitmap? = key(path) {
    produceState<ImageBitmap?>(null, path) {
        if (path == null) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val reader = MediaMetadataRetriever()
                try {
                    reader.setDataSource(path)
                    val w = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                    val h = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                    if (w <= 0 || h <= 0) return@runCatching null
                    val factor = min(1f, 960f / maxOf(w, h))
                    reader.getScaledFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        (w * factor).toInt().coerceAtLeast(1), (h * factor).toInt().coerceAtLeast(1))?.asImageBitmap()
                } finally {
                    reader.release()
                }
            }.getOrNull()
        }
    }.value
}

internal fun clampViewerPan(size: IntSize, aspect: Float, zoom: Float, pan: Offset): Offset {
    if (zoom <= 1f || size.width == 0 || size.height == 0) return Offset.Zero
    val ratio = if (aspect > 0) aspect else size.width.toFloat() / size.height
    val width = min(size.width.toFloat(), size.height * ratio)
    val x = ((width * zoom - size.width) / 2f).coerceAtLeast(0f)
    val y = ((width / ratio * zoom - size.height) / 2f).coerceAtLeast(0f)
    return Offset(pan.x.coerceIn(-x, x), pan.y.coerceIn(-y, y))
}

@Stable
internal class ViewerMotion(private val scope: CoroutineScope) {
    private var zoom by mutableFloatStateOf(1f)
    private var pan by mutableStateOf(Offset.Zero)
    private var drag by mutableFloatStateOf(0f)
    private var movement: Job? = null
    val zoomed get() = zoom > 1.01f
    val moving get() = abs(drag) > 1f

    fun doubleTap(point: Offset, size: IntSize, aspect: Float, targetZoom: Float = 2.5f) {
        movement?.cancel()
        val start = zoom
        val from = pan
        val end = if (zoomed) 1f else targetZoom
        val center = Offset(size.width / 2f, size.height / 2f)
        val target = clampViewerPan(size, aspect, end, (center - point) * (end - 1f))
        movement = scope.launch {
            animate(0f, 1f, animationSpec = tween(260)) { progress, _ ->
                zoom = start + (end - start) * progress
                pan = from + (target - from) * progress
            }
        }
    }

    fun away(density: androidx.compose.ui.unit.Density): Float =
        (abs(drag) / with(density) { 420.dp.toPx() }).coerceIn(0f, 1f)

    fun layer() = Modifier.graphicsLayer {
        val away = away(this)
        scaleX = zoom * (1f - .16f * away)
        scaleY = scaleX
        translationX = pan.x
        translationY = pan.y + drag
        alpha = 1f - away * .6f
    }

    fun input(aspect: Float, dismiss: () -> Unit) = Modifier.pointerInput(this, aspect) {
        awaitEachGesture {
            val first = awaitFirstDown(requireUnconsumed = false)
            movement?.cancel()
            var transforming = zoomed
            var vertical = false
            var cancelled = false
            do {
                val event = awaitPointerEvent()
                val finger = event.changes.first()
                if (event.changes.any { it.isConsumed && it.positionChanged() }) {
                    cancelled = true
                    break
                }
                if (event.changes.count { it.pressed } > 1) {
                    transforming = true
                    vertical = false
                    drag = 0f
                }
                if (transforming) {
                    val before = event.calculateCentroid(useCurrent = false)
                    if (before.x.isFinite() && before.y.isFinite()) {
                        val next = (zoom * event.calculateZoom()).coerceIn(1f, 6f)
                        val focus = before - Offset(size.width / 2f, size.height / 2f)
                        pan = clampViewerPan(size, aspect, next,
                            focus + (pan - focus) * (next / zoom) + event.calculatePan())
                        zoom = next
                    }
                } else {
                    val delta = finger.position - first.position
                    if (!vertical && delta.getDistance() > viewConfiguration.touchSlop) {
                        if (abs(delta.x) >= abs(delta.y)) break // HorizontalPager
                        vertical = true
                    }
                    if (vertical) drag = delta.y
                }
                if (transforming || vertical) event.changes.forEach { if (it.positionChanged()) it.consume() }
            } while (event.changes.any { it.pressed })
            if (!cancelled && abs(drag) >= 120.dp.toPx()) dismiss()
            else if (drag != 0f) movement = scope.launch { animate(drag, 0f) { value, _ -> drag = value } }
        }
    }
}

@Composable
internal fun rememberViewerMotion(): ViewerMotion {
    val scope = rememberCoroutineScope()
    return remember(scope) { ViewerMotion(scope) }
}
