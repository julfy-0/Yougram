@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.settings.GlassSettings
import app.yougram.core.ui.glass.BackdropState
import app.yougram.core.ui.glass.glass
import app.yougram.core.ui.rememberReduceMotion
import app.yougram.feature.main.ui.BottomBarHeight
import app.yougram.feature.main.ui.BottomBarMargin
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import androidx.compose.ui.graphics.lerp as lerpColor

/** Во сколько раз название и исполнитель в мини-плеере меньше, чем на полном экране (16sp из 24sp и 12sp из 16sp). */
private const val MiniTitleScale = 2f / 3f
private const val MiniArtistScale = 0.75f

/** Слоты единого Layout плеера. Порядок объявления в content — порядок по Z. */
private enum class Slot {
    Bg, Gesture, Cover, Title, Artist,
    MiniProgress, MiniPlay, MiniNext, MiniError,
    FullCollapse, FullMenu, FullLike, FullError, FullSeek,
    FullShuffle, FullPrev, FullPlay, FullNext, FullRepeat, FullSpeed, FullFormat,
}

/**
 * Хост плеера: один слой поверх экрана, внутри которого мини-плеер плавно превращается в полный экран.
 *
 * Общий для всех экранов раздела «Музыка». Вставляется поверх содержимого и под всплывающими панелями.
 * [sectionVisible] — открыта ли страница раздела; если нет (или трека нет), плеер сворачивается и не рисуется.
 * [bottomOffset] — нижний системный отступ; над ним Host сам оставляет место под панель раздела
 * ([BottomBarMargin] + [BottomBarHeight]) и [MiniPlayerGap].
 * [origin] — если задан, плеер раскрывается не из мини-плеера, а из этого прямоугольника (в координатах хоста),
 * например из кнопки в верхней панели: контейнер растёт из кнопки и сворачивается обратно в неё.
 */
@Composable
internal fun MusicPlayerHost(
    state: MusicPlayerSheetState,
    sectionVisible: Boolean,
    backdrop: BackdropState,
    glass: GlassSettings,
    bottomOffset: Dp,
    modifier: Modifier = Modifier,
    collapsedMaxWidth: Dp = Dp.Unspecified,
    horizontalMargin: Dp = MiniPlayerMargin,
    origin: Rect? = null,
) {
    val hasTrack = rememberHasTrack()
    val shown = hasTrack && sectionVisible

    // Нет трека или раздел закрыт: сворачиваем сразу, чтобы при возвращении не открыться на весь экран.
    LaunchedEffect(shown) { if (!shown) state.collapseNow() }

    // «Назад» на экранах раздела отключается, пока плеер раскрыт (см. BackHandler на экранах).
    val expanded = shown && state.target
    LaunchedEffect(expanded) { MusicUi.playerExpanded = expanded }
    DisposableEffect(Unit) { onDispose { MusicUi.playerExpanded = false } }

    // Появление и уход мини-плеера: короткий подъём с проявлением (без анимаций — только проявление).
    // Прогресс читается в graphicsLayer, то есть в фазе рисования: рекомпозиции на кадрах нет.
    val reduce = rememberReduceMotion()
    val appearSpec: FiniteAnimationSpec<Float> =
        if (reduce) tween(160, easing = FastOutSlowInEasing) else MaterialTheme.motionScheme.defaultEffectsSpec()
    val appear = remember { Animatable(if (shown) 1f else 0f) }
    var rendered by remember { mutableStateOf(shown) }
    LaunchedEffect(shown) {
        if (shown) {
            rendered = true
            if (origin != null) appear.snapTo(1f) else appear.animateTo(1f, appearSpec)
        } else {
            if (origin != null) appear.snapTo(0f) else appear.animateTo(0f, appearSpec)
            rendered = false
        }
    }

    if (shown || rendered) {
        val lift = with(LocalDensity.current) { MiniAppearLift.toPx() }
        MusicPlayerLayer(
            state, backdrop, glass, bottomOffset, collapsedMaxWidth, horizontalMargin, origin,
            modifier.graphicsLayer {
                val a = appear.value.coerceIn(0f, 1f)
                alpha = a
                if (!reduce && origin == null) translationY = (1f - a) * lift
            },
        )
    }
}

/** На сколько мини-плеер «подъезжает» снизу при появлении. */
private val MiniAppearLift = 16.dp

/** Форма контейнера: от «таблетки» мини-плеера до прямоугольного полного экрана. Прогресс пишет measure. */
private class ContainerShape(private val defaultMiniRadius: Dp) : Shape {
    var progress = 0f

    /** Радиус свёрнутого вида, px; 0 — взять радиус мини-плеера по умолчанию. Для раскрытия из кнопки — половина её размера. */
    var miniRadiusPx = 0f

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val mini = if (miniRadiusPx > 0f) miniRadiusPx else with(density) { defaultMiniRadius.toPx() }
        val r = (lerp(mini, 0f, progress)).coerceIn(0f, minOf(size.width, size.height) / 2f)
        return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r)))
    }
}

/** Трек вместе с его местом в очереди: по индексам AnimatedContent выбирает направление смены. */
private data class PlayerTrack(val track: MusicTrack, val index: Int)

/** Данные для жеста, которые считает measure: расстояние перетаскивания и зона слайдера (в координатах узла жеста). */
private class GestureInfo {
    var travel = 1f
    var seek: Rect = Rect.Zero
}

/**
 * Жест раскрытия: перетаскивание вверх раскрывает, вниз сворачивает, тап по мини-плееру раскрывает.
 * Узел неподвижен, пока идёт жест (его размер меняет только намерение, а не прогресс), поэтому локальные
 * координаты не «плывут». Зона слайдера исключена. Отмена жеста на полпути доводит плеер до ближайшего края.
 */
private fun Modifier.playerGesture(
    state: MusicPlayerSheetState,
    info: GestureInfo,
    scope: CoroutineScope,
    reduce: State<Boolean>,
): Modifier = pointerInput(state) {
    val flingThreshold = 600.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        if (state.target && info.seek.contains(down.position)) return@awaitEachGesture
        val travel = info.travel
        val tracker = VelocityTracker()
        tracker.addPointerInputChange(down)
        var p = state.progress
        val first = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
            change.consume()
            p = (p - over / travel).coerceIn(0f, 1f)
            state.snapTo(p)
        }
        if (first == null) {
            // Палец поднят без сдвига — это тап; отмена жеста тапом не считается.
            val up = currentEvent.changes.firstOrNull { it.id == down.id }
            if (up != null && !up.pressed && !up.isConsumed && !state.target) {
                state.settle(scope, expand = true, spec = playerSpatialSpec(true, reduce.value))
            }
            return@awaitEachGesture
        }
        tracker.addPointerInputChange(first)
        val completed = verticalDrag(first.id) { change ->
            p = (p - change.positionChange().y / travel).coerceIn(0f, 1f)
            state.snapTo(p)
            tracker.addPointerInputChange(change)
            change.consume()
        }
        // Отмена на полпути: скорости нет, решает только положение.
        val vy = if (completed) tracker.calculateVelocity().y else 0f
        val expand = if (abs(vy) > flingThreshold) vy < 0f else p > 0.5f
        state.settle(scope, expand = expand, spec = playerSpatialSpec(expand, reduce.value), velocity = -vy / travel)
    }
}

/** Последняя посчитанная геометрия: пока вход тот же (все кадры перехода), заново не считаем. */
private class GeometryCache {
    private var input: PlayerGeometryInput? = null
    private var value: PlayerGeometry? = null

    fun get(i: PlayerGeometryInput): PlayerGeometry {
        val cached = value
        if (cached != null && i == input) return cached
        return computePlayerGeometry(i).also { input = i; value = it }
    }
}

@Composable
private fun MusicPlayerLayer(
    state: MusicPlayerSheetState,
    backdrop: BackdropState,
    glass: GlassSettings,
    bottomOffset: Dp,
    collapsedMaxWidth: Dp,
    horizontalMargin: Dp,
    origin: Rect?,
    modifier: Modifier,
) {
    val current by MusicPlayer.current.collectAsState()
    val track = current ?: return
    val scheme = MaterialTheme.colorScheme
    val reduce = rememberReduceMotion()
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val cache = remember { GeometryCache() }
    val shape = remember { ContainerShape(MiniPlayerHeight / 2) }
    val error by MusicPlayer.error.collectAsState()
    // Полноэкранные элементы существуют, только пока плеер хоть немного раскрыт: в свёрнутом виде
    // слайдер и кнопки не компонуются и не пересчитываются на каждый тик позиции.
    val fullComposed by remember(state) { derivedStateOf { state.progress > 0.001f } }
    val scope = rememberCoroutineScope()
    val reduceState = rememberUpdatedState(reduce)
    val collapse = { state.settle(scope, expand = false, spec = playerSpatialSpec(false, reduce)) }
    val expand = { state.settle(scope, expand = true, spec = playerSpatialSpec(true, reduce)) }
    val gestureInfo = remember { GestureInfo() }
    val expandLabel = tr("Развернуть плеер")
    val expandedIntent = state.target

    // Смена трека: новый въезжает с той стороны, куда ушёл индекс (следующий — справа, предыдущий — слева).
    // Без анимаций — короткое растворение.
    val index by MusicPlayer.index.collectAsState()
    val playerTrack = PlayerTrack(track, index)
    val motion = MaterialTheme.motionScheme
    val effectsSpec = motion.defaultEffectsSpec<Float>()
    val slideSpec = motion.defaultSpatialSpec<IntOffset>()
    val trackTransition: AnimatedContentTransitionScope<PlayerTrack>.() -> ContentTransform = {
        if (reduce) {
            fadeIn(tween(120)) togetherWith fadeOut(tween(90))
        } else {
            val dir = if (targetState.index >= initialState.index) 1 else -1
            (fadeIn(effectsSpec) + slideInHorizontally(slideSpec) { it / 4 * dir })
                .togetherWith(fadeOut(effectsSpec) + slideOutHorizontally(slideSpec) { -it / 4 * dir })
        }
    }

    // «Назад» при раскрытом плеере: за жестом плеер сжимается до половины пути, подтверждение сворачивает,
    // отмена возвращает полный экран. Без предиктивного «назад» поток пуст и «Назад» просто сворачивает.
    PredictiveBackHandler(enabled = expandedIntent) { events ->
        try {
            events.collect { event -> state.snapTo(1f - 0.5f * event.progress) }
            state.settle(scope, expand = false, spec = playerSpatialSpec(false, reduceState.value))
        } catch (cancelled: CancellationException) {
            state.settle(scope, expand = true, spec = playerSpatialSpec(true, reduceState.value))
            throw cancelled
        }
    }

    // Фон: стекло с лёгкой подкраской; при «убрать анимации» и на слабом железе — сплошной.
    val bgModifier = if (reduce) {
        Modifier.clip(shape).background(scheme.surfaceContainerHigh)
    } else {
        Modifier.glass(backdrop, glass, shape, tint = lerpColor(scheme.surface, Color.White, 0.10f))
    }

    Layout(
        modifier = modifier.fillMaxSize(),
        content = {
            Box(Modifier.layoutId(Slot.Bg).then(bgModifier))
            Box(
                Modifier
                    .layoutId(Slot.Gesture)
                    .playerGesture(state, gestureInfo, scope, reduceState)
                    .then(
                        if (expandedIntent) Modifier else Modifier.semantics {
                            role = Role.Button
                            onClick(label = expandLabel) { expand(); true }
                        },
                    ),
            )
            Box(Modifier.layoutId(Slot.Cover)) {
                AnimatedContent(
                    targetState = playerTrack,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = trackTransition,
                    contentKey = { it.track.id },
                    label = "playerCover",
                ) { pt ->
                    TrackCover(pt.track, Modifier.fillMaxSize(), RectangleShape, iconSize = 88.dp)
                }
            }
            Box(Modifier.layoutId(Slot.Title).clipToBounds()) {
                AnimatedContent(
                    targetState = playerTrack,
                    transitionSpec = trackTransition,
                    contentKey = { it.track.id },
                    label = "playerTitle",
                ) { pt ->
                    Text(
                        pt.track.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(Modifier.layoutId(Slot.Artist).clipToBounds()) {
                AnimatedContent(
                    targetState = playerTrack,
                    transitionSpec = trackTransition,
                    contentKey = { it.track.id },
                    label = "playerArtist",
                ) { pt ->
                    Text(
                        pt.track.artistLabel(),
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(Modifier.layoutId(Slot.MiniPlay)) { MiniPlayButton(Modifier.fillMaxSize()) }
            Box(Modifier.layoutId(Slot.MiniNext)) { MiniNextButton(Modifier.fillMaxSize()) }
            val err = error
            if (err != null) Box(Modifier.layoutId(Slot.MiniError)) { MiniErrorText(err) }
            if (fullComposed) {
                Box(Modifier.layoutId(Slot.FullCollapse)) {
                    IconButton(onClick = collapse, modifier = Modifier.fillMaxSize()) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = tr("Свернуть плеер"))
                    }
                }
                Box(Modifier.layoutId(Slot.FullMenu)) { PlayerMenuButton(track, Modifier.fillMaxSize()) }
                Box(Modifier.layoutId(Slot.FullLike)) { PlayerLikeButton(track, Modifier.fillMaxSize()) }
                Box(Modifier.layoutId(Slot.FullError)) { PlayerErrorText(Modifier.fillMaxWidth()) }
                Box(Modifier.layoutId(Slot.FullSeek)) { PlayerSeekBar(Modifier.fillMaxSize()) }
                Box(Modifier.layoutId(Slot.FullShuffle)) { PlayerShuffleButton(Modifier.fillMaxSize()) }
                Box(Modifier.layoutId(Slot.FullPrev)) { PlayerPrevButton(Modifier.fillMaxSize()) }
                Box(Modifier.layoutId(Slot.FullPlay)) { PlayerPlayButton(Modifier.fillMaxSize()) }
                Box(Modifier.layoutId(Slot.FullNext)) { PlayerNextButton(Modifier.fillMaxSize()) }
                Box(Modifier.layoutId(Slot.FullRepeat)) { PlayerRepeatButton(Modifier.fillMaxSize()) }
                Box(Modifier.layoutId(Slot.FullSpeed)) { PlayerSpeedChip(Modifier.fillMaxSize()) }
                Box(Modifier.layoutId(Slot.FullFormat)) { PlayerFormatLabel(track, Modifier.fillMaxSize()) }
            }
        },
    ) { measurables, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val rtl = layoutDirection == LayoutDirection.Rtl
        val insetLeft = insets.getLeft(this, layoutDirection)
        val insetRight = insets.getRight(this, layoutDirection)
        val baseG = cache.get(
            PlayerGeometryInput(
                width = w.toFloat(),
                height = h.toFloat(),
                insetStart = (if (rtl) insetRight else insetLeft).toFloat(),
                insetTop = insets.getTop(this).toFloat(),
                insetEnd = (if (rtl) insetLeft else insetRight).toFloat(),
                insetBottom = insets.getBottom(this).toFloat(),
                density = density,
                collapsedMaxWidth = if (collapsedMaxWidth == Dp.Unspecified) Float.MAX_VALUE else collapsedMaxWidth.toPx(),
                horizontalMargin = horizontalMargin.toPx(),
                miniBottom = (bottomOffset + BottomBarMargin + BottomBarHeight + MiniPlayerGap).toPx(),
            ),
        )

        // Раскрытие из кнопки: «свёрнутый» прямоугольник — сама кнопка, мини-плеера и его элементов нет.
        val g = if (origin == null) baseG else baseG.withMini(
            mini = origin,
            miniCover = Rect(0f, 0f, origin.width, origin.height),
        )
        val fromOrigin = origin != null

        // Единственное чтение прогресса: фаза measure. Рекомпозиции на кадрах перехода нет.
        val p = state.progress
        shape.progress = p
        shape.miniRadiusPx = if (fromOrigin) minOf(origin!!.width, origin.height) / 2f else 0f

        gestureInfo.travel = g.mini.top.coerceAtLeast(1f)
        gestureInfo.seek = if (rtl) Rect(w - g.seek.right, g.seek.top, w - g.seek.left, g.seek.bottom) else g.seek

        val slots = arrayOfNulls<Measurable>(Slot.entries.size)
        for (m in measurables) (m.layoutId as? Slot)?.let { slots[it.ordinal] = m }
        fun slot(s: Slot) = slots[s.ordinal]

        // Контейнер: от свёрнутого прямоугольника к размеру хоста.
        val cl = lerp(g.mini.left, 0f, p)
        val ct = lerp(g.mini.top, 0f, p)
        val cw = (lerp(g.mini.right, w.toFloat(), p) - cl).roundToInt().coerceAtLeast(0)
        val ch = (lerp(g.mini.bottom, h.toFloat(), p) - ct).roundToInt().coerceAtLeast(0)
        val bg = slot(Slot.Bg)?.measure(Constraints.fixed(cw, ch))

        // Узел жеста неподвижен, пока идёт жест: размер зависит от намерения (target), а не от прогресса.
        val gestureFull = state.target
        val gw = if (gestureFull) w else g.mini.width.roundToInt()
        val gh = if (gestureFull) h else g.mini.height.roundToInt()
        val gx = if (gestureFull) 0 else g.mini.left.roundToInt()
        val gy = if (gestureFull) 0 else g.mini.top.roundToInt()
        val gesture = slot(Slot.Gesture)?.measure(Constraints.fixed(gw, gh))

        // Обложка всегда измеряется в полный размер и масштабируется слоем (без перезагрузки картинки).
        val cover = slot(Slot.Cover)?.measure(
            Constraints.fixed(g.cover.width.roundToInt().coerceAtLeast(1), g.cover.height.roundToInt().coerceAtLeast(1)),
        )
        val coverScale = lerp(g.miniCover.width / g.cover.width, 1f, p)
        val coverX = lerp(g.mini.left + g.miniCover.left, g.cover.left, p).roundToInt()
        val coverY = lerp(g.mini.top + g.miniCover.top, g.cover.top, p).roundToInt()

        // Текст: ширина — визуальная, поделённая на масштаб (слой потом сожмёт её обратно).
        val sTitle = lerp(MiniTitleScale, 1f, p)
        val sArtist = lerp(MiniArtistScale, 1f, p)
        val textWidth = lerp(g.miniTextWidth, g.title.width, p)
        val title = slot(Slot.Title)?.measure(Constraints(maxWidth = (textWidth / sTitle).roundToInt().coerceAtLeast(0)))
        val artist = slot(Slot.Artist)?.measure(Constraints(maxWidth = (textWidth / sArtist).roundToInt().coerceAtLeast(0)))
        val miniTitleTop = g.mini.top + (g.mini.height - (g.title.height * MiniTitleScale + g.artist.height * MiniArtistScale)) / 2f
        val miniArtistTop = miniTitleTop + g.title.height * MiniTitleScale
        val textX = lerp(g.mini.left + g.miniTextLeft, g.title.left, p).roundToInt()
        val titleY = lerp(miniTitleTop, g.title.top, p).roundToInt()
        val artistY = lerp(miniArtistTop, g.artist.top, p).roundToInt()

        // Элементы мини-плеера гаснут за первую треть раскрытия и после этого не размещаются совсем.
        val miniAlpha = if (fromOrigin) 0f else 1f - (p / 0.35f).coerceIn(0f, 1f)
        fun miniFixed(s: Slot, r: Rect) =
            slot(s)?.measure(Constraints.fixed(r.width.roundToInt().coerceAtLeast(0), r.height.roundToInt().coerceAtLeast(0)))
        val miniProgress = if (miniAlpha > 0f) miniFixed(Slot.MiniProgress, g.miniProgress) else null
        val miniPlay = if (miniAlpha > 0f) miniFixed(Slot.MiniPlay, g.miniPlay) else null
        val miniNext = if (miniAlpha > 0f) miniFixed(Slot.MiniNext, g.miniNext) else null

        // Ошибка в мини-плеере занимает место исполнителя: исполнитель при ошибке остаётся только на полном экране.
        val fullAlpha = ((p - 0.55f) / 0.45f).coerceIn(0f, 1f)
        val artistAlpha = if (error != null || fromOrigin) fullAlpha else 1f
        val titleAlpha = if (fromOrigin) fullAlpha else 1f
        val miniError = if (error != null && miniAlpha > 0f) {
            slot(Slot.MiniError)?.measure(Constraints(maxWidth = g.miniTextWidth.roundToInt().coerceAtLeast(0)))
        } else null

        // Полноэкранные элементы проявляются во второй половине раскрытия и не размещаются, пока невидимы.
        fun fullFixed(s: Slot, r: Rect) = if (p > 0.4f) miniFixed(s, r) else null
        val fCollapse = fullFixed(Slot.FullCollapse, g.collapse)
        val fMenu = fullFixed(Slot.FullMenu, g.menu)
        val fLike = fullFixed(Slot.FullLike, g.like)
        val fError = fullFixed(Slot.FullError, g.error)
        val fSeek = fullFixed(Slot.FullSeek, g.seek)
        val fShuffle = fullFixed(Slot.FullShuffle, g.shuffle)
        val fPrev = fullFixed(Slot.FullPrev, g.prev)
        val fPlay = fullFixed(Slot.FullPlay, g.play)
        val fNext = fullFixed(Slot.FullNext, g.next)
        val fRepeat = fullFixed(Slot.FullRepeat, g.repeat)
        val fSpeed = fullFixed(Slot.FullSpeed, g.speed)
        val fFormat = fullFixed(Slot.FullFormat, g.format)

        // В RTL placeRelative зеркалит по ширине неподвижного узла, поэтому масштаб идёт от правого верхнего угла.
        val scaleOrigin = TransformOrigin(if (rtl) 1f else 0f, 0f)

        layout(w, h) {
            bg?.placeRelative(cl.roundToInt(), ct.roundToInt())
            gesture?.placeRelative(gx, gy)
            cover?.placeRelativeWithLayer(coverX, coverY) {
                scaleX = coverScale
                scaleY = coverScale
                transformOrigin = scaleOrigin
                // Обложка круглая в мини-плеере и плавно становится скруглённым квадратом на полном экране.
                // Радиус считаем в размере полной обложки: после масштабирования до мини-размера это ровно круг.
                val full = minOf(g.cover.width, g.cover.height) / 2f
                val rFull = lerp(full, 32.dp.toPx(), p)
                this.shape = RoundedCornerShape(CornerSize(rFull))
                this.clip = true
            }
            title?.placeRelativeWithLayer(textX, titleY) {
                scaleX = sTitle
                scaleY = sTitle
                alpha = titleAlpha
                transformOrigin = scaleOrigin
            }
            artist?.placeRelativeWithLayer(textX, artistY) {
                scaleX = sArtist
                scaleY = sArtist
                alpha = artistAlpha
                transformOrigin = scaleOrigin
            }
            fun placeMini(pl: Placeable?, r: Rect) {
                pl?.placeRelativeWithLayer((g.mini.left + r.left).roundToInt(), (g.mini.top + r.top).roundToInt()) { alpha = miniAlpha }
            }
            placeMini(miniProgress, g.miniProgress)
            placeMini(miniPlay, g.miniPlay)
            placeMini(miniNext, g.miniNext)
            miniError?.placeRelativeWithLayer((g.mini.left + g.miniTextLeft).roundToInt(), miniArtistTop.roundToInt()) { alpha = miniAlpha }
            // Expressive: элементы появляются по очереди (шапка → слайдер → кнопки → скорость/формат),
            // каждый проявляется и «вырастает» из 75% размера; на пружине раскрытия масштаб слегка перелетает.
            fun placeFull(pl: Placeable?, r: Rect, start: Float) {
                val a = ((p - start) / (1f - start)).coerceIn(0f, 1f)
                pl?.placeRelativeWithLayer(r.left.roundToInt(), r.top.roundToInt()) {
                    alpha = a
                    val sc = 0.75f + 0.25f * a
                    scaleX = sc
                    scaleY = sc
                }
            }
            placeFull(fCollapse, g.collapse, 0.40f)
            placeFull(fMenu, g.menu, 0.40f)
            placeFull(fLike, g.like, 0.50f)
            placeFull(fError, g.error, 0.55f)
            placeFull(fSeek, g.seek, 0.52f)
            placeFull(fShuffle, g.shuffle, 0.62f)
            placeFull(fPrev, g.prev, 0.58f)
            placeFull(fPlay, g.play, 0.54f)
            placeFull(fNext, g.next, 0.58f)
            placeFull(fRepeat, g.repeat, 0.62f)
            placeFull(fSpeed, g.speed, 0.66f)
            placeFull(fFormat, g.format, 0.66f)
        }
    }
}
