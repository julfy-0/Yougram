@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.yougram.feature.settings.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.material3.Surface
import app.yougram.core.ui.component.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.glass.plateColor
import app.yougram.core.ui.motionBlurHorizontal

/** Состояние раздела «Музыка», общее для экранов и верхней панели (как PluginStoreSearch у магазина плагинов). */
object MusicUi {
    var query by mutableStateOf("")

    /** Открыт каталог магазина музыки. */
    var showStore by mutableStateOf(false)

    /** Каталог магазина уже загружен в этом запуске: при возврате на «Главную» его не качаем заново. */
    var storeSynced by mutableStateOf(false)

    /** Главная: id открытого плейлиста ([FAVORITES_ID] — «Понравившиеся»); null — корень страницы. */
    var homePlaylist by mutableStateOf<String?>(null)

    /** Библиотека: открытая категория; null — список категорий. */
    var libraryView by mutableStateOf<LibraryView?>(null)

    /** Библиотека: id открытого плейлиста внутри категории; null — список категории. */
    var openedPlaylist by mutableStateOf<String?>(null)

    /** Библиотека: ключ открытого альбома; null — список категории. */
    var openedAlbum by mutableStateOf<String?>(null)

    /**
     * Плеер развёрнут на весь экран. Пишет только MusicPlayerHost (из состояния раскрытия), читают экраны,
     * чтобы их BackHandler не перехватывал «Назад», пока плеер раскрыт. Не сбрасывается в [reset]:
     * хост сам сворачивает плеер, когда раздел закрыт.
     */
    var playerExpanded by mutableStateOf(false)

    fun reset() {
        query = ""
        resetNav()
    }

    /** Возвращает обе страницы раздела к их корню. */
    fun resetNav() {
        showStore = false
        homePlaylist = null
        libraryView = null
        openedPlaylist = null
        openedAlbum = null
    }
}

/** Категории «Библиотеки». */
enum class LibraryView { Liked, Playlists, Albums, Viewed, Listened }

const val FAVORITES_ID = "favorites"

val MusicSearchHeight = 64.dp
val MusicChipsHeight = 48.dp

/**
 * Высота содержимого верхней панели раздела: поиск; в «Библиотеке» на списке категорий панели нет.
 */
fun musicBarHeight(library: Boolean): Dp =
    if (library && MusicUi.libraryView == null) 0.dp else MusicSearchHeight

/** Поиск — содержимое верхней панели под заголовком. */
@Composable
fun MusicTopBar(playlists: Boolean) {
    // «playlists» — это страница «Библиотека». На списке её категорий поиска нет.
    if (playlists && MusicUi.libraryView == null) return
    Column(Modifier.fillMaxWidth()) {
        TextField(
            value = MusicUi.query,
            onValueChange = { MusicUi.query = it },
            placeholder = {
                Text(
                    when {
                        !playlists -> "Поиск музыки"
                        MusicUi.libraryView == LibraryView.Playlists && MusicUi.openedPlaylist == null -> "Поиск плейлистов"
                        MusicUi.libraryView == LibraryView.Albums && MusicUi.openedAlbum == null -> "Поиск альбомов"
                        else -> "Поиск музыки"
                    },
                )
            },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                AnimatedVisibility(
                    visible = MusicUi.query.isNotEmpty(),
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut(),
                ) {
                    IconButton(onClick = { MusicUi.query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Очистить поиск"))
                    }
                }
            },
            singleLine = true,
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        )
    }
}

/** Заголовок секции: выразительный заголовок и «таблетка» со счётчиком. */
@Composable
internal fun MusicSectionHeader(title: String, count: Int? = null, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMediumEmphasized, color = MaterialTheme.colorScheme.primary)
        if (count != null) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(start = 10.dp),
            ) {
                Text(
                    count.toString(), style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
    }
}

/**
 * Обложка трека: у активного трека она превращается в «печенье» (Cookie 9-sided), а пока трек играет —
 * медленно вращается, как пластинка; на паузе останавливается там, где была.
 */
@Composable
internal fun MusicTrackDisc(track: MusicTrack, active: Boolean, playing: Boolean, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val spinning = active && playing
    val angle = remember { Animatable(0f) }
    LaunchedEffect(spinning) {
        if (spinning) {
            while (true) {
                angle.animateTo(angle.value + 360f, tween(16000, easing = LinearEasing))
                angle.snapTo(angle.value % 360f)
            }
        }
    }
    val shape: Shape = if (active) MaterialShapes.Cookie9Sided.toShape() else RoundedCornerShape(16.dp)
    TrackCover(
        track,
        modifier.size(size).graphicsLayer { rotationZ = if (active) angle.value else 0f },
        shape,
        iconSize = 24.dp,
    )
}

internal fun formatDuration(ms: Int): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s % 3600 / 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

internal fun MusicTrack.matches(query: String): Boolean =
    query.isBlank() || title.contains(query.trim(), true) || artist.contains(query.trim(), true)

/** Переход «список → вложенный экран» и обратно: тот же сдвиг с растворением, что между страницами настроек. */
@Composable
internal fun <T> MusicDrill(target: T, isRoot: (T) -> Boolean, content: @Composable (T) -> Unit) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = target,
        transitionSpec = {
            val open = !isRoot(targetState)
            val spec = (
                    slideInHorizontally(motion.defaultSpatialSpec()) { if (open) it else -it / 3 } +
                            fadeIn(motion.defaultEffectsSpec())
                    ).togetherWith(
                    slideOutHorizontally(motion.defaultSpatialSpec()) { if (open) -it / 3 else it } +
                            fadeOut(motion.fastEffectsSpec()),
                )
            spec.targetContentZIndex = if (open) 1f else -1f
            spec
        },
        label = "musicDrill",
    ) { content(it) }
}

/** Как [MusicDrill], но для нескольких уровней вложенности: направление сдвига выбирает [depth]. */
@Composable
internal fun <T> MusicDrillDeep(target: T, depth: (T) -> Int, content: @Composable (T) -> Unit) {
    val motion = MaterialTheme.motionScheme
    // Те же параметры, что у перехода между экранами в MainScreen (на слабых устройствах — tween 320 мс).
    val lowTier = app.yougram.core.ui.rememberDeviceTier() == app.yougram.core.ui.DeviceTier.Low
    val slide: androidx.compose.animation.core.FiniteAnimationSpec<androidx.compose.ui.unit.IntOffset> =
        if (lowTier) androidx.compose.animation.core.tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing)
        else motion.defaultSpatialSpec()
    val fade: androidx.compose.animation.core.FiniteAnimationSpec<Float> =
        if (lowTier) androidx.compose.animation.core.tween(320) else motion.defaultEffectsSpec()
    val fastFade: androidx.compose.animation.core.FiniteAnimationSpec<Float> =
        if (lowTier) androidx.compose.animation.core.tween(100) else motion.fastEffectsSpec()
    AnimatedContent(
        targetState = target,
        transitionSpec = {
            val open = depth(targetState) >= depth(initialState)
            val spec = (
                    slideInHorizontally(slide) { if (open) it else -it / 3 } + fadeIn(fade)
                    ).togetherWith(
                    slideOutHorizontally(slide) { if (open) -it / 3 else it } + fadeOut(fastFade),
                )
            spec.targetContentZIndex = if (open) 1f else -1f
            spec
        },
        label = "musicDrillDeep",
    ) { content(it) }
}

/** Строка трека в связанной группе: те же плашки и скругления, что у карточек магазина плагинов. */
@Composable
internal fun MusicTrackCard(
    track: MusicTrack,
    shape: Shape,
    active: Boolean,
    playing: Boolean,
    onClick: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val container by animateColorAsState(
        if (active) scheme.primaryContainer else plateColor(PlateArea.Settings),
        motion.defaultEffectsSpec(),
        label = "trackContainer",
    )
    val content by animateColorAsState(
        if (active) scheme.onPrimaryContainer else scheme.onSurface,
        motion.defaultEffectsSpec(),
        label = "trackContent",
    )
    Surface(onClick = onClick, shape = shape, color = container, contentColor = content, modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MusicTrackDisc(track, active, playing, 52.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    track.title, style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (active) FontWeight.Bold else null,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val sub = listOf(track.artist, track.format).filter { it.isNotBlank() }.joinToString(" · ")
                if (sub.isNotBlank()) {
                    Text(
                        sub, style = MaterialTheme.typography.bodySmall,
                        color = content.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            AnimatedContent(
                targetState = active && playing,
                transitionSpec = {
                    (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.6f))
                        .togetherWith(fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.6f))
                },
                contentAlignment = Alignment.CenterEnd,
                label = "trackState",
            ) { isPlaying ->
                if (isPlaying) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(22.dp))
                } else if (track.durationMs > 0) {
                    Text(formatDuration(track.durationMs), style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.75f))
                }
            }
            IconButton(onClick = onMore) {
                Icon(Icons.Filled.MoreVert, contentDescription = tr("Ещё"))
            }
        }
    }
}

/** Пункт нижней шторки. */
@Composable
internal fun SheetAction(
    title: String,
    icon: ImageVector,
    shape: Shape,
    onClick: () -> Unit,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Surface(onClick = onClick, shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            trailing?.invoke()
        }
    }
}

internal val SheetGap: Dp = 2.dp
internal fun Modifier.sheetContent(): Modifier = fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding()
