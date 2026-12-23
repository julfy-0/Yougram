package app.yougram.feature.stories.ui

import app.yougram.core.i18n.tr
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import app.yougram.core.ui.component.alignLabel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Visibility
import app.yougram.core.ui.dustOnClear
import app.yougram.core.ui.component.LoadingIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import app.yougram.core.i18n.Text
import app.yougram.core.ui.component.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.yougram.core.ui.component.Avatar
import app.yougram.core.ui.component.rememberCookieAvatarShape
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.core.ui.glass.LocalGlass
import app.yougram.core.ui.glass.backdropSource
import app.yougram.core.ui.glass.glass
import app.yougram.core.ui.glass.rememberBackdropState
import app.yougram.feature.stories.data.StoryRef
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val QuickReactions = listOf("❤️", "🔥", "👍", "😂", "😮", "😢", "🎉", "👎")

internal fun List<StoryRef>.onlyStoryComposer() = singleOrNull()?.let { it.isOwn && !it.hasStories } == true

/**
 * Фиксированная высота [h] с привязкой к верху родителя. В отличие от requiredHeight, не центрирует содержимое:
 * при росте/сжатии контейнера оно остаётся на месте, а лишнее просто выходит за нижнюю границу.
 */
internal fun Modifier.topAnchoredHeight(h: Dp): Modifier = layout { measurable, constraints ->
    val hp = h.roundToPx()
    val placeable = measurable.measure(constraints.copy(minHeight = hp, maxHeight = hp))
    layout(placeable.width, constraints.constrainHeight(hp)) { placeable.place(0, 0) }
}

/** Строка выше своего места на [up]: размер как у обычной, а содержимое выступает вверх (для вылета из заголовка). */
private fun Modifier.extendUp(rowHeight: Dp, up: Dp): Modifier = layout { measurable, constraints ->
    val rowPx = rowHeight.roundToPx()
    val upPx = up.roundToPx()
    val placeable = measurable.measure(constraints.copy(minHeight = rowPx + upPx, maxHeight = rowPx + upPx))
    layout(placeable.width, rowPx) { placeable.place(0, -upPx) }
}

private val StoryRowHeight = 88.dp
/** Запас вверх: пока истории «раскрываются», плитки вылетают из аватарок в заголовке. */
private val StoryUnfoldReach = 96.dp
private const val StoryStagger = 0.12f
private const val StoryStaggerSlots = 5

/**
 * Лента историй для верхней панели: «Моя история» и круги авторов; непросмотренные — с цветным кольцом.
 * [fraction] 0..1 — степень раскрытия: плитки вылетают из превью-аватарок ([anchor], координаты в корне)
 * по очереди, растут и раскладываются по своим местам. Назад — схлопываются обратно в аватарки.
 */
@Composable
fun StoriesBar(
    stories: List<StoryRef>,
    onOpen: (Long, Int) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    fraction: () -> Float = { 1f },
    anchor: () -> Offset = { Offset.Unspecified },
    visibility: () -> Float = { 1f },
) {
    if (stories.onlyStoryComposer()) {
        val me = stories.single()
        val scheme = MaterialTheme.colorScheme
        Box(
            modifier.fillMaxWidth().padding(horizontal = 12.dp)
                .graphicsLayer {
                    val f = FastOutSlowInEasing.transform(fraction().coerceIn(0f, 1f))
                    alpha = f * visibility()
                    scaleX = 0.6f + 0.4f * f
                    scaleY = 0.6f + 0.4f * f
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(Modifier.fillMaxWidth().height(48.dp)
                .clip(RoundedCornerShape(24.dp)).background(scheme.secondaryContainer.copy(alpha = .64f))
                .clickable(onClick = onAdd).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (me.avatarPath != null) {
                    Avatar(title = me.title, path = me.avatarPath, size = 32.dp, shape = CircleShape)
                } else {
                    Box(Modifier.size(32.dp).background(scheme.primary, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, null, Modifier.size(21.dp), tint = scheme.onPrimary)
                    }
                }
                Text("Добавить историю", Modifier.weight(1f), color = scheme.onSurface,
                    style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (me.avatarPath != null) Icon(Icons.Default.Add, null, Modifier.size(24.dp), tint = scheme.primary)
            }
        }
        return
    }
    // Пока идёт раскрытие, LazyRow (он клипает по своим границам) вытягивается вверх под заголовок,
    // иначе плитки обрезались бы по верхнему краю ленты. В покое — обычная высота, ничего не перекрывает.
    val unfolding by remember(fraction) { derivedStateOf { fraction() in 0.001f..0.999f } }
    val reach = if (unfolding) StoryUnfoldReach else 0.dp
    Box(modifier.fillMaxWidth()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().extendUp(StoryRowHeight, reach),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = reach),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(stories, key = { _, it -> if (it.isOwn) "own" else "u${it.chatId}" }) { index, ref ->
                val order = index.coerceAtMost(StoryStaggerSlots)
                StoryTile(
                    title = ref.title.ifBlank { "История" },
                    avatarPath = ref.avatarPath,
                    unread = ref.unread,
                    hasStories = ref.hasStories,
                    own = ref.isOwn,
                    onClick = {
                        if (ref.isOwn && !ref.hasStories) onAdd() else onOpen(ref.chatId, ref.storyId)
                    },
                    onAdd = onAdd,
                    unfold = {
                        // Очередь: плитки стартуют с задержкой, к fraction = 1 все на месте.
                        val span = 1f + StoryStagger * StoryStaggerSlots
                        (fraction() * span - StoryStagger * order).coerceIn(0f, 1f)
                    },
                    anchor = anchor,
                    visibility = visibility,
                )
            }
        }
    }
}

@Composable
private fun StoryTile(
    title: String,
    avatarPath: String?,
    unread: Boolean,
    hasStories: Boolean,
    own: Boolean,
    onClick: () -> Unit,
    onAdd: () -> Unit,
    unfold: () -> Float,
    anchor: () -> Offset,
    visibility: () -> Float,
) {
    val scheme = MaterialTheme.colorScheme
    // Непросмотренные истории: «цветочная» форма аватарки и кольца, остальные — круг.
    val cookie = rememberCookieAvatarShape()
    val shape = if (unread) cookie else CircleShape
    // Моушен-блюр: только Android 12+, не на слабом железе и не при «уменьшении движения».
    val blurOn = android.os.Build.VERSION.SDK_INT >= 31 &&
        app.yougram.core.ui.rememberDeviceTier() != app.yougram.core.ui.DeviceTier.Low &&
        !app.yougram.core.ui.rememberReduceMotion()
    // Центр плитки в корне — считается снаружи graphicsLayer, поэтому не зависит от её трансформаций.
    var center by remember { mutableStateOf(Offset.Unspecified) }
    Box(
        Modifier
            .onGloballyPositioned { c ->
                center = c.positionInRoot() + Offset(c.size.width / 2f, c.size.height / 2f)
            }
            .graphicsLayer {
                val p = unfold()
                val e = FastOutSlowInEasing.transform(p)
                val a = anchor()
                val c = center
                var dx = 0f
                var dy = 0f
                if (a.isSpecified && c.isSpecified) {
                    dx = (a.x - c.x) * (1f - e)
                    dy = (a.y - c.y) * (1f - e)
                    translationX = dx
                    translationY = dy
                }
                // Масштаб слегка перелетает единицу и возвращается: «пружинистое» раскрытие.
                val t = e - 1f
                val s = 0.5f + 0.5f * (t * t * t * 2.2f + t * t * 1.2f + 1f)
                scaleX = s
                scaleY = s
                alpha = visibility() * (p * 3f).coerceAtMost(1f)
                // Размытие вдоль движения: пик в середине пути, на старте и в покое — ноль.
                if (blurOn) {
                    val bell = 4f * e * (1f - e)
                    val len = kotlin.math.abs(dx) + kotlin.math.abs(dy)
                    if (bell > 0.02f && len > 1f) {
                        val max = 14.dp.toPx() * bell
                        val rx = max * kotlin.math.abs(dx) / len
                        val ry = max * kotlin.math.abs(dy) / len
                        renderEffect = if (rx > 0.5f || ry > 0.5f) {
                            androidx.compose.ui.graphics.BlurEffect(
                                rx.coerceAtLeast(0.01f), ry.coerceAtLeast(0.01f),
                                androidx.compose.ui.graphics.TileMode.Decal,
                            )
                        } else null
                    } else renderEffect = null
                }
            },
    ) {
        Column(
            Modifier.width(if (own) 84.dp else 64.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                StoryPortrait(title, avatarPath, unread, hasStories, shape, 58.dp, 48.dp, 2.dp)
                if (own) {
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(20.dp).clip(CircleShape)
                            .background(scheme.primary).border(1.5.dp, scheme.surface, CircleShape)
                            .clickable(onClick = onAdd),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Default.Add, tr("Опубликовать историю"), tint = scheme.onPrimary, modifier = Modifier.size(14.dp)) }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                title,
                Modifier.graphicsLayer { alpha = ((unfold() - 0.5f) * 2f).coerceIn(0f, 1f) },
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun ago(date: Int): String {
    val d = (System.currentTimeMillis() / 1000 - date).coerceAtLeast(0)
    return when {
        d < 60 -> "только что"
        d < 3600 -> tr("{0} мин. назад", d / 60)
        d < 86400 -> tr("{0} ч. назад", d / 3600)
        else -> tr("{0} дн. назад", d / 86400)
    }
}

/**
 * Полноэкранный просмотр историй: полосы прогресса, тап вперёд/назад, удержание — пауза,
 * свайп вниз — закрыть, реакции, ответ, для своих историй — просмотры и удаление.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoriesScreen(viewModel: StoryViewerViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val st by viewModel.state.collectAsState()
    val message by viewModel.message.collectAsState()
    var closing by remember { mutableStateOf(false) }
    val close: () -> Unit = { if (!closing) { closing = true; onBack() } }
    BackHandler { close() }

    LaunchedEffect(message) {
        message?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); viewModel.consumeMessage() }
    }

    val s = st
    if (s == null) {
        LaunchedEffect(Unit) { close() }
        Box(Modifier.fillMaxSize().background(Color.Black))
        return
    }

    val item = s.item
    var held by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var statsOpen by remember { mutableStateOf(false) }
    var viewersOpen by remember { mutableStateOf(false) }
    var replyFocused by remember { mutableStateOf(false) }
    var reply by remember(s.key) { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var videoMs by remember(s.key) { mutableIntStateOf(0) }
    var dragY by remember { mutableStateOf(0f) }
    val progress = remember(s.key) { Animatable(0f) }
    // Фон для размытия под полем ответа: записывается из слоя с медиа истории.
    val backdrop = rememberBackdropState()
    val storyShade = lerp(Color.Black, MaterialTheme.colorScheme.primary, 0.12f)
    val glass = LocalGlass.current
    val replyShape = RoundedCornerShape(24.dp)

    val ready = item != null && (!item.supported || item.mediaPath != null)
    val holding = app.yougram.feature.chat.ui.LocalLinkMenuVisible.current || held || menuOpen || confirmDelete || statsOpen || viewersOpen || replyFocused || !ready
    val durationMs = when {
        item == null -> 5000
        item.isVideo -> if (videoMs > 0) videoMs else (item.durationSec * 1000).toInt().coerceAtLeast(3000)
        else -> 5000
    }

    LaunchedEffect(s.key, ready, holding, durationMs) {
        if (!ready || holding) return@LaunchedEffect
        val left = ((1f - progress.value) * durationMs).toInt().coerceAtLeast(1)
        progress.animateTo(1f, tween(left, easing = LinearEasing))
        if (!viewModel.next()) close()
    }
    // Не поддерживаемый/битый тип — пропускаем через секунду-две.
    LaunchedEffect(s.key, s.failed, item?.supported) {
        if (s.failed || item?.supported == false) {
            kotlinx.coroutines.delay(1500)
            if (!viewModel.next()) close()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = dragY
                alpha = (1f - dragY / 900f).coerceIn(0.3f, 1f)
            }
            .background(Color.Black),
    ) {
        // Медиа.
        Box(Modifier.fillMaxSize().backdropSource(backdrop)) {
            if (item != null && item.supported && item.mediaPath != null) {
                if (item.isVideo) {
                    // key: без него при переходе к следующей видео-истории VideoView переиспользуется и крутит старое видео.
                    androidx.compose.runtime.key(s.key, item.mediaPath) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoPath(item.mediaPath)
                                    setOnPreparedListener { mp -> mp.isLooping = false; videoMs = mp.duration }
                                }
                            },
                            update = { v ->
                                if (holding) { if (v.isPlaying) v.pause() } else if (!v.isPlaying) v.start()
                            },
                            onRelease = { v -> v.stopPlayback() },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    val bitmap = rememberFileBitmap(item.mediaPath, 1920)
                    if (bitmap != null) {
                        Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    }
                }
            }
        }
        if (!ready && !s.failed) {
            LoadingIndicator(Modifier.align(Alignment.Center), color = Color.White)
        }
        if (s.failed) {
            Text("История недоступна", color = Color.White, modifier = Modifier.align(Alignment.Center))
        } else if (item?.supported == false) {
            Text("Этот тип истории пока не поддерживается", color = Color.White, modifier = Modifier.align(Alignment.Center))
        }

        // Жесты: тап слева — назад, иначе вперёд; удержание — пауза; свайп вниз — закрыть.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(s.key) {
                    detectTapGestures(
                        onPress = { held = true; try { tryAwaitRelease() } finally { held = false } },
                        onTap = { pos ->
                            if (replyFocused) { focus.clearFocus(); return@detectTapGestures }
                            if (pos.x < size.width * 0.33f) {
                                if (!viewModel.prev()) scope.launch { progress.snapTo(0f) }
                            } else if (!viewModel.next()) close()
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { held = true },
                        onDragEnd = {
                            held = false
                            if (dragY > 220f) close() else dragY = 0f
                        },
                        onDragCancel = { held = false; dragY = 0f },
                        onVerticalDrag = { _, dy -> dragY = (dragY + dy).coerceAtLeast(0f) },
                    )
                },
        )

        // Верх: прогресс + шапка.
        Column(
            Modifier.fillMaxWidth().statusBarsPadding()
                .background(Brush.verticalGradient(listOf(storyShade.copy(alpha = 0.42f), storyShade.copy(alpha = 0f))))
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (i in 0 until s.total) {
                    Box(
                        Modifier.weight(1f).height(2.5.dp).clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.35f))
                            .drawBehind {
                                val f = when {
                                    i < s.index -> 1f
                                    i == s.index -> progress.value
                                    else -> 0f
                                }
                                drawRect(Color.White, size = Size(size.width * f, size.height))
                            },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(title = s.ref.title.ifBlank { "?" }, path = s.ref.avatarPath, size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        s.ref.title.ifBlank { "История" },
                        color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item != null) {
                        val sub = buildString {
                            append(if (item.pending) "публикуется…" else ago(item.date))
                            if (item.closeFriends) append(tr(" · близкие друзья"))
                        }
                        Text(sub, color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (item?.canDelete == true) {
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Default.MoreVert, tr("Меню"), tint = Color.White) }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Статистика") },
                                leadingIcon = { Icon(Icons.Default.BarChart, null) },
                                onClick = { menuOpen = false; statsOpen = true },
                            )
                            DropdownMenuItem(
                                text = { Text("Удалить") },
                                leadingIcon = { Icon(Icons.Default.Delete, null) },
                                onClick = { menuOpen = false; confirmDelete = true },
                            )
                        }
                    }
                }
                IconButton(onClick = close) { Icon(Icons.Default.Close, tr("Закрыть"), tint = Color.White) }
            }
        }

        // Низ: подпись + (просмотры | ответ и реакции).
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(storyShade.copy(alpha = 0f), storyShade.copy(alpha = 0.52f))))
                .navigationBarsPadding().imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (item != null && item.caption.isNotBlank()) {
                var expanded by remember(s.key) { mutableStateOf(false) }
                app.yougram.feature.chat.ui.LinkedText(
                    app.yougram.core.ui.component.rememberLinkified(item.caption, Color(0xff9edaff),
                        app.yougram.core.ui.component.LocalOpenLink.current, links = item.links),
                    color = Color.White,
                    maxLines = if (expanded) 20 else 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(bottom = 10.dp),
                )
            }
            if (item != null && item.isOwn) {
                Row(
                    Modifier.clip(RoundedCornerShape(20.dp))
                        .clickable { viewersOpen = true; viewModel.loadViewers() }
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Visibility, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${item.viewCount}", color = Color.White)
                    if (item.reactionCount > 0) {
                        Spacer(Modifier.width(12.dp))
                        Icon(Icons.Default.Favorite, null, tint = Color(0xFFFF4D6D), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${item.reactionCount}", color = Color.White)
                    }
                }
            } else if (item != null && item.canReply) {
                if (replyFocused) {
                    LazyRow(
                        Modifier.padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(QuickReactions) { e ->
                            Box(
                                Modifier.size(42.dp).clip(CircleShape)
                                    .background(if (item.myReaction == e) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.14f))
                                    .clickable { viewModel.react(e) },
                                contentAlignment = Alignment.Center,
                            ) { Text(e, fontSize = 22.sp) }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val replyStyle = androidx.compose.material3.MaterialTheme.typography.bodyLarge.copy(color = Color.White)
                    BasicTextField(
                        value = reply,
                        onValueChange = { reply = it },
                        textStyle = replyStyle,
                        cursorBrush = SolidColor(Color.White),
                        maxLines = 4,
                        modifier = Modifier.weight(1f).onFocusChanged { replyFocused = it.isFocused }.dustOnClear(reply),
                        decorationBox = { inner ->
                            Box(
                                Modifier
                                    .glass(backdrop, glass, replyShape, tint = Color.Black)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                if (reply.isEmpty()) Text("Ответить на историю…", style = replyStyle, color = Color.White.copy(alpha = 0.6f))
                                Box(Modifier.alignLabel(replyStyle)) { inner() }
                            }
                        },
                    )
                    Spacer(Modifier.width(6.dp))
                    if (reply.isNotBlank()) {
                        IconButton(
                            enabled = !sending,
                            onClick = {
                                sending = true
                                viewModel.reply(reply) { ok ->
                                    sending = false
                                    if (ok) {
                                        reply = ""
                                        focus.clearFocus()
                                        Toast.makeText(context, tr("Ответ отправлен"), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                        ) { Icon(Icons.AutoMirrored.Filled.Send, tr("Отправить"), tint = Color.White) }
                    } else {
                        IconButton(onClick = { viewModel.react("❤️") }) {
                            val liked = item.myReaction != null
                            Icon(
                                if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                "Реакция",
                                tint = if (liked) Color(0xFFFF4D6D) else Color.White,
                            )
                        }
                    }
                }
            }
        }
    }

    if (statsOpen) {
        val storyId = if (item != null) item.id else 0
        if (storyId == 0) statsOpen = false else app.yougram.feature.groupadmin.ui.ContentStatsDialog(
            chatId = s.ref.chatId, storyId = storyId, onDismiss = { statsOpen = false },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить историю?") },
            text = { Text("Она исчезнет у всех, кто её видит.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    if (!viewModel.deleteCurrent()) close()
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Отмена") } },
        )
    }

    if (viewersOpen) {
        val viewers by viewModel.viewers.collectAsState()
        ModalBottomSheet(onDismissRequest = { viewersOpen = false }) {
            Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    "Просмотры",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                when {
                    viewers.loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        LoadingIndicator(contained = true)
                    }
                    viewers.error != null -> Text(viewers.error!!, modifier = Modifier.padding(20.dp))
                    viewers.list.isEmpty() -> Text("Пока никто не посмотрел", modifier = Modifier.padding(20.dp))
                    else -> LazyColumn {
                        items(viewers.list) { v ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Avatar(title = v.name.ifBlank { "?" }, path = null, size = 40.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(v.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        ago(v.date),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                v.reaction?.let { Text(it, fontSize = 22.sp) }
                            }
                        }
                    }
                }
            }
        }
    }
}