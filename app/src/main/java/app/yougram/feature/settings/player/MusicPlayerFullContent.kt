@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.yougram.feature.settings.player

import app.yougram.core.ui.theme.selectionInk
import app.yougram.core.ui.theme.selectionFill
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.rememberReduceMotion
import kotlin.math.roundToInt

/** Форма и масштаб кнопки, которые пружинят, пока её держат нажатой. */
private class PressMorph(val shape: Shape, val modifier: Modifier)

/**
 * Анимация нажатия для кнопок полного экрана: кнопка «проседает» и на отпускании пружинно возвращается,
 * а её скругление плавно переходит между [restPercent] и [pressedPercent] (проценты от меньшей стороны, 50 = круг).
 * Без анимаций (reduce motion) масштаб не меняется.
 */
@Composable
private fun rememberPressMorph(
    source: MutableInteractionSource,
    restPercent: Int,
    pressedPercent: Int,
    pressedScale: Float = 0.9f,
): PressMorph {
    val reduce = rememberReduceMotion()
    val pressed by source.collectIsPressedAsState()
    val percent by animateFloatAsState(
        if (pressed) pressedPercent.toFloat() else restPercent.toFloat(),
        MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "pressPercent",
    )
    val scale by animateFloatAsState(
        if (pressed && !reduce) pressedScale else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    return PressMorph(
        RoundedCornerShape(percent.roundToInt().coerceIn(0, 50)),
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    )
}

/**
 * Слайдер перемотки с временем. Лист: позицию и длительность читает только он, поэтому раз в
 * тик перекомпонуется один этот блок, а не весь полноэкранный плеер.
 *
 * Пока палец на слайдере, показывается положение пальца, а перемотка применяется один раз при отпускании.
 */
@Composable
internal fun PlayerSeekBar(modifier: Modifier = Modifier) {
    val position by MusicPlayer.position.collectAsState()
    val duration by MusicPlayer.duration.collectAsState()
    val loading by MusicPlayer.loading.collectAsState()
    val hasTrack = rememberHasTrack()
    var dragging by remember { mutableStateOf<Float?>(null) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    val fraction = (dragging ?: if (duration > 0) position.toFloat() / duration else 0f).coerceIn(0f, 1f)
    Column(modifier) {
        Slider(
            value = fraction,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { MusicPlayer.seekTo(it) }
                dragging = null
            },
            enabled = hasTrack && duration > 0 && !loading,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            val shownPos = if (dragging != null) (duration * fraction).toInt() else position
            Text(formatDuration(shownPos), style = MaterialTheme.typography.labelMedium, color = muted)
            Spacer(Modifier.weight(1f))
            Text(formatDuration(duration), style = MaterialTheme.typography.labelMedium, color = muted)
        }
    }
}

/**
 * Кнопка «Нравится». При добавлении в избранное значок «выпрыгивает» пружиной; при смене трека
 * (даже если новый уже в избранном) и без анимаций пружина не играет. Масштаб читается в graphicsLayer,
 * то есть кадры пружины не вызывают рекомпозицию.
 */
@Composable
internal fun PlayerLikeButton(track: MusicTrack, modifier: Modifier = Modifier) {
    val favorites by MusicPlayer.favorites.collectAsState()
    val reduce = rememberReduceMotion()
    val scheme = MaterialTheme.colorScheme
    val fav = track.id in favorites
    val scale = remember { Animatable(1f) }
    // Что было в избранном на момент появления этого трека: пружина только на переход «нет → да» у того же трека.
    var wasFav by remember(track.id) { mutableStateOf(fav) }
    LaunchedEffect(track.id, fav) {
        if (fav && !wasFav && !reduce) {
            scale.snapTo(0.6f)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium))
        } else {
            scale.snapTo(1f)
        }
        wasFav = fav
    }
    val source = remember { MutableInteractionSource() }
    val press = rememberPressMorph(source, 50, 50, pressedScale = 0.82f)
    IconButton(onClick = { MusicPlayer.toggleFavorite(track.id) }, modifier = modifier.then(press.modifier), interactionSource = source) {
        Icon(
            if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = tr("Нравится"),
            tint = if (fav) scheme.primary else scheme.onSurface,
            modifier = Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
        )
    }
}

/** Текст ошибки полного экрана (до двух строк). Если ошибки нет — ничего не рисует, место под неё резервирует геометрия. */
@Composable
internal fun PlayerErrorText(modifier: Modifier = Modifier) {
    val error by MusicPlayer.error.collectAsState()
    error?.let {
        Text(
            it,
            modifier = modifier,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** «Перемешать»: переключатель, во включённом состоянии подсвечен. */
@Composable
internal fun PlayerShuffleButton(modifier: Modifier = Modifier) {
    val shuffle by MusicPlayer.shuffle.collectAsState()
    val source = remember { MutableInteractionSource() }
    // Включённый «Перемешать» — скруглённый квадрат, выключенный — круг; при нажатии форма сжимается.
    val press = rememberPressMorph(source, if (shuffle) 30 else 50, 22)
    FilledTonalIconToggleButton(
        colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconToggleButtonColors(
            checkedContainerColor = MaterialTheme.colorScheme.selectionFill,
            checkedContentColor = MaterialTheme.colorScheme.selectionInk,
        ),
        checked = shuffle,
        onCheckedChange = { MusicPlayer.toggleShuffle() },
        modifier = modifier.then(press.modifier),
        shape = press.shape,
        interactionSource = source,
    ) {
        Icon(Icons.Filled.Shuffle, contentDescription = tr("Перемешать"))
    }
}

/** «Повтор»: выключен / весь список / один трек (значок RepeatOne). Включён — любой режим, кроме OFF. */
@Composable
internal fun PlayerRepeatButton(modifier: Modifier = Modifier) {
    val repeat by MusicPlayer.repeat.collectAsState()
    val source = remember { MutableInteractionSource() }
    val press = rememberPressMorph(source, if (repeat != RepeatMode.OFF) 30 else 50, 22)
    FilledTonalIconToggleButton(
        colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconToggleButtonColors(
            checkedContainerColor = MaterialTheme.colorScheme.selectionFill,
            checkedContentColor = MaterialTheme.colorScheme.selectionInk,
        ),
        checked = repeat != RepeatMode.OFF,
        onCheckedChange = { MusicPlayer.cycleRepeat() },
        modifier = modifier.then(press.modifier),
        shape = press.shape,
        interactionSource = source,
    ) {
        Icon(
            if (repeat == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
            contentDescription = tr("Повтор"),
        )
    }
}

/** «Предыдущий». */
@Composable
internal fun PlayerPrevButton(modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPressMorph(source, 50, 28, pressedScale = 0.86f)
    FilledTonalIconButton(onClick = { MusicPlayer.prev() }, modifier = modifier.then(press.modifier), shape = press.shape, interactionSource = source) {
        Icon(Icons.Filled.SkipPrevious, contentDescription = tr("Предыдущий"), modifier = Modifier.size(28.dp))
    }
}

/** «Следующий». */
@Composable
internal fun PlayerNextButton(modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPressMorph(source, 50, 28, pressedScale = 0.86f)
    FilledTonalIconButton(onClick = { MusicPlayer.next() }, modifier = modifier.then(press.modifier), shape = press.shape, interactionSource = source) {
        Icon(Icons.Filled.SkipNext, contentDescription = tr("Следующий"), modifier = Modifier.size(28.dp))
    }
}

/**
 * Главная кнопка «играть/пауза» полного экрана; значок и загрузка — общий [PlayPauseGlyph].
 * Музыка остановлена — скруглённый квадрат, играет — круг; форма перетекает пружиной, а при нажатии кнопка сжимается.
 */
@Composable
internal fun PlayerPlayButton(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val playing by MusicPlayer.playing.collectAsState()
    val source = remember { MutableInteractionSource() }
    val press = rememberPressMorph(source, if (playing) 50 else 28, if (playing) 36 else 16, pressedScale = 0.92f)
    FilledIconButton(
        onClick = MusicPlayer::toggle,
        modifier = modifier.then(press.modifier),
        shape = press.shape,
        interactionSource = source,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer,
        ),
    ) {
        PlayPauseGlyph(iconSize = 40.dp)
    }
}

/** Чип скорости: по нажатию — следующая из [MusicPlayer.SPEEDS]. */
@Composable
internal fun PlayerSpeedChip(modifier: Modifier = Modifier) {
    val speed by MusicPlayer.speed.collectAsState()
    val source = remember { MutableInteractionSource() }
    val press = rememberPressMorph(source, 50, 26, pressedScale = 0.92f)
    OutlinedButton(
        onClick = MusicPlayer::cycleSpeed,
        modifier = modifier.then(press.modifier),
        shape = press.shape,
        interactionSource = source,
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Text(speedLabel(speed))
    }
}

/** Формат файла (MP3, FLAC…), по правому краю слота. Для трека без формата ничего не рисует. */
@Composable
internal fun PlayerFormatLabel(track: MusicTrack, modifier: Modifier = Modifier) {
    if (track.format.isBlank()) return
    Box(modifier, contentAlignment = Alignment.CenterEnd) {
        Text(track.format, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Кнопка «Ещё» с меню трека. Состояние шторки хранит сама кнопка, поэтому Host о меню не знает. */
@Composable
internal fun PlayerMenuButton(track: MusicTrack, modifier: Modifier = Modifier) {
    var menu by remember { mutableStateOf<MusicTrack?>(null) }
    val source = remember { MutableInteractionSource() }
    val press = rememberPressMorph(source, 50, 50, pressedScale = 0.82f)
    IconButton(onClick = { menu = track }, modifier = modifier.then(press.modifier), interactionSource = source) {
        Icon(Icons.Filled.MoreVert, contentDescription = tr("Ещё"))
    }
    menu?.let { TrackMenuSheet(it, playlistId = null, onDismiss = { menu = null }) }
}
