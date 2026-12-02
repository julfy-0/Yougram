package app.yougram.feature.chatlist.ui

import app.yougram.core.ui.motionBlurVertical
import app.yougram.core.i18n.tr
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import app.yougram.core.ui.lazyItemAppear
import app.yougram.core.settings.SwipeAction
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.unit.lerp
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.filled.Archive
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.material3.Surface
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import app.yougram.core.settings.DraftStore
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.component.Avatar
import app.yougram.core.ui.chatplate.ChatPlateImage
import app.yougram.core.ui.chatplate.ChatPlateStore
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.glass.LocalPlates
import app.yougram.core.ui.glass.plateColor
import app.yougram.core.ui.rememberDeviceTier
import app.yougram.feature.chat.data.ChatItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Список чатов одной вкладки: «Все» ([folderId] = null) или выбранной папки.
 * Каждая страница горизонтального пейджера в MainScreen — отдельный экземпляр этого списка.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatListScreen(
    viewModel: ChatListViewModel,
    query: String,
    contentPadding: PaddingValues,
    onOpenChat: (Long) -> Unit,
    lines: Int = 2,
    selectedChatId: Long? = null,
    folderId: Int? = null,
    swipeAction: SwipeAction = SwipeAction.Off,
    onSwipeAction: (SwipeAction) -> Unit = {},
    /** Открыть архив; строка «Архив» показывается сверху только во вкладке «Все» и без поискового запроса. null — строки нет. */
    onOpenArchive: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val allChats by viewModel.chats.collectAsState()
    val hiddenIds by app.yougram.feature.extras.HiddenChatsStore.get(context).ids.collectAsState()
    val all = remember(allChats, hiddenIds) { if (hiddenIds.isEmpty()) allChats else allChats.filter { it.id !in hiddenIds } }
    val folders by viewModel.folders.collectAsState()
    val selection by viewModel.selected.collectAsState()
    val error by viewModel.error.collectAsState()

    // Папка могла исчезнуть, пока страница ещё на экране: тогда показываем общий список.
    val key = folderId?.takeIf { id -> folders.any { it.id == id } }
    val chats = remember(all, key, query) {
        val q = query.trim()
        all.asSequence()
            .filter { c -> if (key == null) c.order != 0L && c.archiveOrder == 0L else (c.folderOrders[key] ?: 0L) != 0L }
            .filter { c -> q.isEmpty() || c.title.contains(q, ignoreCase = true) }
            .sortedByDescending { c -> if (key == null) c.order else c.folderOrders[key] ?: 0L }
            .toList()
    }

    LaunchedEffect(error) { error?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() } }

    val archivedCount = remember(all) { all.count { it.archiveOrder != 0L } }
    val showArchive = onOpenArchive != null && key == null && query.isBlank()

    val listState = rememberLazyListState()
    val motion = MaterialTheme.motionScheme
    val lowTier = rememberDeviceTier() == DeviceTier.Low
    val plates = LocalPlates.current
    val plateStamps by ChatPlateStore.get(context).stamps.collectAsState()
    // Подгружаем следующую порцию, когда дошли почти до конца списка (или он короткий и всё влезло).
    val nearEnd by remember(listState, chats.size) {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            last >= chats.size - 8
        }
    }
    LaunchedEffect(nearEnd, chats.size, key) { if (nearEnd) viewModel.loadMore(key) }

    Box(Modifier.fillMaxSize()) {
        if (chats.isEmpty()) {
            EmptyChats(Modifier.align(Alignment.Center).padding(contentPadding))
        }
        LazyColumn(
            Modifier.fillMaxSize().motionBlurVertical(),
            state = listState,
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (showArchive) {
                item(key = "archive-entry") {
                    // Нижний отступ сверх зазора списка (2 dp) отделяет архив от чатов.
                    ArchiveEntry(archivedCount, Modifier.padding(bottom = 8.dp).lazyItemAppear(listState, "archive-entry"), onOpenArchive!!)
                }
            }
            item(key = "plugin-header") {
                app.yougram.plugin.PluginSlot(
                    app.yougram.plugin.PluginUi.CHAT_LIST_HEADER,
                    Modifier.padding(bottom = 6.dp),
                )
            }
            itemsIndexed(chats, key = { _, c -> c.id }) { index, chat ->
                // Строка на экране — чат просматривается: подгружаем его превью (остальные чаты не трогаем).
                LaunchedEffect(chat.id) { viewModel.chatShown(chat.id) }
                val haptics = app.yougram.core.ui.rememberHaptics()
                val selected = chat.id in selection
                val highlighted = selected || chat.id == selectedChatId
                val pinned = (key ?: 0) in chat.pinnedLists
                // Закреплённые чаты выделены контейнером secondaryContainer (с учётом прозрачности подложек), а не только иконкой.
                val container = when {
                    highlighted -> MaterialTheme.colorScheme.primaryContainer
                    pinned -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 1f - plates.of(PlateArea.Chats))
                    else -> plateColor(PlateArea.Chats)
                }
                // Пока чат зажат, выбран или открыт в правой панели (планшет), углы строки плавно скругляются до максимума.
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val round by animateFloatAsState(
                    targetValue = if (pressed || highlighted) 1f else 0f,
                    animationSpec = motion.fastSpatialSpec(),
                    label = "rowRound",
                )
                // Зажать чат и быстро смахнуть влево — действие из настроек (после долгого нажатия строка «выбрана»).
                var dragX by remember { mutableFloatStateOf(0f) }
                val shownX by animateFloatAsState(dragX, if (dragX == 0f) spring() else snap(), label = "rowSwipe")
                val armed by rememberUpdatedState(selected && swipeAction != SwipeAction.Off)
                val swipeNow by rememberUpdatedState(swipeAction)
                val swipeHandler by rememberUpdatedState(onSwipeAction)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Появление строки при прокрутке.
                        .lazyItemAppear(listState, chat.id)
                        .graphicsLayer { translationX = shownX }
                        .swipeAfterLongPress(
                            armed = { armed },
                            onDrag = { dragX = it },
                            onSwipe = {
                                haptics(app.yougram.core.ui.Haptics.Kind.Heavy)
                                swipeHandler(swipeNow)
                            },
                        )
                        .then(
                            if (lowTier) Modifier else Modifier.animateItem(
                                fadeInSpec = motion.defaultEffectsSpec(),
                                placementSpec = motion.defaultSpatialSpec(),
                                fadeOutSpec = motion.fastEffectsSpec(),
                            ),
                        ),
                    shape = roundedRowShape(index, chats.size, round),
                    color = container,
                ) {
                    val plateStamp = plateStamps[chat.id]
                    Box {
                        if (plateStamp != null) {
                            ChatPlateImage(chat.id, plateStamp, Modifier.matchParentSize())
                        }
                        ChatRow(
                            chat = chat,
                            withImage = plateStamp != null,
                            lines = lines,
                            selected = selected,
                            highlighted = highlighted,
                            pinned = pinned,
                            // У скруглённой строки края — полукруги, поэтому аватар и дату отодвигаем от края.
                            horizontalPadding = lerp(16.dp, 26.dp, round),
                            modifier = Modifier.combinedClickable(
                                interactionSource = interaction,
                                onClick = {
                                    if (selection.isNotEmpty()) viewModel.toggleSelected(chat.id) else onOpenChat(chat.id)
                                },
                                onLongClick = {
                                    haptics(app.yougram.core.ui.Haptics.Kind.Click)
                                    viewModel.toggleSelected(chat.id)
                                },
                            ),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Жест «зажал и смахнул влево»: работает, только пока строка «выбрана» долгим нажатием ([armed]),
 * поэтому обычная прокрутка и листание вкладок не затрагиваются. События после долгого нажатия
 * поглощаются, чтобы пейджер не листал вкладки.
 */
private fun Modifier.swipeAfterLongPress(
    armed: () -> Boolean,
    onDrag: (Float) -> Unit,
    onSwipe: () -> Unit,
): Modifier = pointerInput(Unit) {
    val threshold = 72.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var dx = 0f
        var moved = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            if (armed()) {
                val delta = change.positionChange().x
                if (delta != 0f) {
                    dx = (dx + delta).coerceAtMost(0f)
                    moved = true
                    change.consume()
                    onDrag(dx)
                }
            }
        }
        onDrag(0f)
        if (moved && armed() && dx <= -threshold) onSwipe()
    }
}

/** Строка «Архив» над списком чатов: отдельная плитка с иконкой и числом архивных чатов. */
@Composable
private fun ArchiveEntry(count: Int, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RowOuterCorner),
        color = plateColor(PlateArea.Chats),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Archive, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Архив"), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                if (count > 0) {
                    Text(
                        tr("Чатов: {0}", count),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private val RowOuterCorner = 28.dp
private val RowInnerCorner = 8.dp
private val RowMaxCorner = 100.dp

/** Форма сегмента списка; [round] от 0 до 1 доводит углы до максимального скругления. */
private fun roundedRowShape(index: Int, count: Int, round: Float): RoundedCornerShape {
    val t = round.coerceIn(0f, 1f)
    val top = lerp(if (index == 0) RowOuterCorner else RowInnerCorner, RowMaxCorner, t)
    val bottom = lerp(if (index == count - 1) RowOuterCorner else RowInnerCorner, RowMaxCorner, t)
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/** Пустое состояние: «цветочная» форма Expressive с иконкой, крупный заголовок и пояснение. */
@Composable
private fun EmptyChats(modifier: Modifier = Modifier) {
    val shape = MaterialShapes.Cookie9Sided.toShape()
    Column(modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(112.dp).clip(shape).background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.ChatBubbleOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(48.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text("Чатов нет", style = MaterialTheme.typography.headlineSmallEmphasized, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ChatRow(
    chat: ChatItem,
    lines: Int,
    selected: Boolean,
    highlighted: Boolean,
    pinned: Boolean,
    horizontalPadding: Dp,
    modifier: Modifier,
    withImage: Boolean = false,
) {
    // На подсвеченной строке (primaryContainer) вторичный текст берём из onPrimaryContainer, чтобы контраст не терялся.
    val secondary = if (withImage) Color.White.copy(alpha = 0.8f)
    else if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
    else MaterialTheme.colorScheme.onSurfaceVariant
    // У каждого чата своя случайная форма аватарки; выбранный чат становится скруглённым квадратом с галочкой.
    val avatarShape = if (selected) RoundedCornerShape(14.dp) else CircleShape
    // Черновик основного чата показываем вместо последнего сообщения, как в Telegram.
    val draftContext = LocalContext.current
    val draftRev by DraftStore.changes.collectAsState()
    val draft = remember(chat.id, draftRev) { DraftStore.get(draftContext, chat.id, 0, 0L).trim().replace('\n', ' ') }
    Row(
        modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Avatar(title = chat.title, path = chat.avatarPath, shape = avatarShape)
            if (selected) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.align(Alignment.BottomEnd).size(20.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Check, contentDescription = tr("Выбрано"), modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Название с иконкой «без звука» занимает всё свободное место, поэтому дата всегда прижата к правому краю.
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        chat.title,
                        color = if (withImage) Color.White else Color.Unspecified,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (chat.muted) {
                        Icon(
                            Icons.Filled.NotificationsOff,
                            contentDescription = tr("Без звука"),
                            tint = secondary,
                            modifier = Modifier.padding(start = 4.dp).size(14.dp),
                        )
                    }
                }
                if (chat.lastOutgoing) {
                    Icon(
                        if (chat.lastRead) Icons.Filled.DoneAll else Icons.Filled.Done,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 6.dp).size(16.dp),
                    )
                }
                val time = remember(chat.lastMessageDate) { formatChatTime(chat.lastMessageDate) }
                if (time.isNotEmpty()) {
                    // Дата в такой же «пилюле», как бейдж непрочитанных: тот же минимум высоты и скругление.
                    Surface(
                        shape = CircleShape,
                        // Чуть светлее подложки строки, какой бы она ни была (обычная, закреплённая, выбранная).
                        color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color.White.copy(alpha = 0.09f)
                        else Color.White.copy(alpha = 0.65f),
                        contentColor = secondary,
                        modifier = Modifier.defaultMinSize(minWidth = 22.dp, minHeight = 22.dp),
                    ) {
                        Box(Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                time,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.Top) {
                val previewText = if (draft.isNotEmpty()) buildAnnotatedString {
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.error)) { append(tr("Черновик: ")) }
                    append(draft)
                } else androidx.compose.ui.text.AnnotatedString(chat.lastMessage)
                Text(
                    previewText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondary,
                    maxLines = if (lines >= 3) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (chat.unreadCount > 0) {
                    // Бейдж непрочитанного: pill-контейнер минимум 22 dp (одна цифра — круг), у заглушенных нейтральный.
                    Surface(
                        shape = CircleShape,
                        color = if (chat.muted) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.primary,
                        contentColor = if (chat.muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(start = 8.dp).defaultMinSize(minWidth = 22.dp, minHeight = 22.dp),
                    ) {
                        Box(Modifier.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                            Text(
                                if (chat.unreadCount > 999) "999+" else chat.unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmallEmphasized,
                            )
                        }
                    }
                } else if (pinned) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = tr("Закреплён"),
                        tint = secondary,
                        modifier = Modifier.padding(start = 8.dp).size(16.dp),
                    )
                }
            }
        }
    }
}

private fun formatChatTime(date: Int): String {
    if (date == 0) return ""
    val ms = date * 1000L
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = ms }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val pattern = when {
        sameDay -> "HH:mm"
        now.get(Calendar.YEAR) == then.get(Calendar.YEAR) -> "dd.MM"
        else -> "dd.MM.yy"
    }
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ms))
}