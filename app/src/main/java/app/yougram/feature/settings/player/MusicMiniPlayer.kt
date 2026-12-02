@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.rememberReduceMotion

private enum class PlayVisual { Loading, Playing, Paused }

/**
 * Значок «пауза/играть». При смене состояния — AnimatedContent (масштаб + растворение), при загрузке — индикатор.
 * На слабом устройстве или без анимаций: только растворение, а вместо бесконечного индикатора — статичные песочные часы.
 */
@Composable
internal fun PlayPauseGlyph(iconSize: Dp, modifier: Modifier = Modifier) {
    val playing by MusicPlayer.playing.collectAsState()
    val loading by MusicPlayer.loading.collectAsState()
    val reduce = rememberReduceMotion()
    val motion = MaterialTheme.motionScheme
    val visual = when {
        loading -> PlayVisual.Loading
        playing -> PlayVisual.Playing
        else -> PlayVisual.Paused
    }
    AnimatedContent(
        targetState = visual,
        modifier = modifier,
        transitionSpec = {
            if (reduce) {
                fadeIn(tween(120)) togetherWith fadeOut(tween(90))
            } else {
                (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.6f))
                    .togetherWith(fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.6f))
            }
        },
        contentAlignment = Alignment.Center,
        label = "playPauseGlyph",
    ) { v ->
        when (v) {
            PlayVisual.Loading -> if (reduce) {
                Icon(Icons.Filled.HourglassEmpty, contentDescription = tr("Загрузка"), modifier = Modifier.size(iconSize * 0.8f))
            } else {
                CircularProgressIndicator(Modifier.size(iconSize * 0.8f), strokeWidth = 3.dp)
            }
            PlayVisual.Playing -> Icon(Icons.Filled.Pause, contentDescription = tr("Пауза"), modifier = Modifier.size(iconSize))
            PlayVisual.Paused -> Icon(Icons.Filled.PlayArrow, contentDescription = tr("Играть"), modifier = Modifier.size(iconSize))
        }
    }
}

/**
 * Кнопка «пауза/играть» мини-плеера с кольцом прогресса вокруг неё. Позиция читается только в draw-лямбде:
 * пока трек играет, перерисовывается одно кольцо, а не мини-плеер и не экран.
 */
@Composable
internal fun MiniPlayButton(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val position by MusicPlayer.position.collectAsState()
    val duration by MusicPlayer.duration.collectAsState()
    val trackColor = scheme.onSurface.copy(alpha = 0.12f)
    val ringColor = scheme.primary
    Box(
        modifier.drawBehind {
            val stroke = 3.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(trackColor, 0f, 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
            val fraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
            if (fraction > 0f) {
                drawArc(
                    ringColor, -90f, 360f * fraction, useCenter = false, topLeft = topLeft, size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        },
    ) {
        FilledIconButton(
            onClick = MusicPlayer::toggle,
            modifier = Modifier.fillMaxSize().padding(5.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer,
            ),
        ) {
            PlayPauseGlyph(iconSize = 22.dp)
        }
    }
}

/** Кнопка «следующий» мини-плеера. */
@Composable
internal fun MiniNextButton(modifier: Modifier = Modifier) {
    IconButton(onClick = { MusicPlayer.next() }, modifier = modifier) {
        Icon(Icons.Filled.SkipNext, contentDescription = tr("Следующий"), modifier = Modifier.size(26.dp))
    }
}

/** Текст ошибки мини-плеера: показывается вместо исполнителя. */
@Composable
internal fun MiniErrorText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
