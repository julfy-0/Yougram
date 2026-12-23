package app.yougram.feature.chatlist.ui

import app.yougram.core.ui.theme.selectionInk
import app.yougram.core.ui.theme.selectionFill
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.component.TextButton
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.yougram.core.ui.motionBlurVertical
import app.yougram.core.i18n.tr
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import app.yougram.core.ui.component.EmptyPanel
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Forum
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
import app.yougram.core.ui.dustVanish
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.component.Avatar
import app.yougram.core.ui.component.avatarBaseColor
import app.yougram.core.ui.chatplate.ChatPlateImage
import app.yougram.core.ui.chatplate.ChatPlateStore
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.glass.LocalPlates
import app.yougram.core.ui.glass.plateColor
import app.yougram.core.ui.rememberDeviceTier
import app.yougram.feature.chat.data.ChatItem
import app.yougram.feature.chat.data.PreviewAuthor
import app.yougram.feature.chat.data.shortPreviewName
import app.yougram.core.ui.ChatTime

internal val ChatListSideInset = 12.dp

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
    onOpenProfile: (Long) -> Unit,
    active: Boolean = true,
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
    val hiddenIds by viewModel.hiddenIds.collectAsState()
    val all = remember(allChats, hiddenIds) { if (hiddenIds.isEmpty()) allChats else allChats.filter { it.id !in hiddenIds } }
    val folders by viewModel.folders.collectAsState()
    val selection by viewModel.selected.collectAsState()
    val vanishing by viewModel.vanishing.collectAsState()
    val archived by viewModel.archivedChats.collectAsState()

    // Папка могла исчезнуть, пока страница ещё на экране: тогда показываем общий список.
    val key = folderId?.takeIf { id -> folders.any { it.id == id } }
    val statuses by viewModel.listStatus.collectAsState()
    val status = statuses[key] ?: ListLoad.Loading
    LifecycleResumeEffect(viewModel, key) {
        viewModel.onResume(key)
        onPauseOrDispose { }
    }
    val matchingChats = remember(all, key, query) {
        val q = query.trim()
        val matching = all.filter { c -> c.inFolder(key) && (q.isEmpty() || c.title.contains(q, ignoreCase = true)) }
        if (key == null) matching else matching.sortedByDescending { it.folderOrders[key] }
    }

    val archivedCount = remember(archived, hiddenIds) { archived.count { it.id !in hiddenIds } }
    val showArchive = onOpenArchive != null && key == null && query.isBlank()

    var unreadOnly by rememberSaveable(key) { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = active && unreadOnly && showArchive && selection.isEmpty()) {
        unreadOnly = false
    }
    val unreadCount = remember(matchingChats) { matchingChats.count { it.unreadCount > 0 } }
    val filtered = showArchive && unreadOnly
    val chats = remember(matchingChats, filtered) {
        if (filtered) matchingChats.filter { it.unreadCount > 0 } else matchingChats
    }
    val listState = rememberLazyListState()
    LaunchedEffect(filtered) { if (filtered) listState.scrollToItem(0) }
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
    LaunchedEffect(nearEnd, chats.size, key, filtered, status, active) {
        if (active && nearEnd && !filtered && status == ListLoad.More) {
            // Let the background sort publish the completed page before checking the viewport.
            kotlinx.coroutines.delay(100)
            viewModel.loadMore(key)
        }
    }
    LaunchedEffect(active, key) { if (active) viewModel.loadMore(key) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().motionBlurVertical(),
            state = listState,
            contentPadding = PaddingValues(
                start = ChatListSideInset,
                end = ChatListSideInset,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (showArchive) {
                item(key = "archive-entry") {
                    ChatShortcuts(archivedCount, unreadCount, filtered,
                        Modifier.padding(bottom = 6.dp).lazyItemAppear(listState, "archive-entry"),
                        onOpenArchive!!, onFilter = { unreadOnly = !unreadOnly })
                }
            }
            item(key = "plugin-header") {
                app.yougram.plugin.PluginSlot(
                    app.yougram.plugin.PluginUi.CHAT_LIST_HEADER,
                    Modifier.padding(bottom = 6.dp),
                )
            }
            if (chats.isEmpty()) {
                item(key = "empty") {
                    if (status == ListLoad.Loading || (!filtered && status == ListLoad.More)) {
                        Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                            LoadingIndicator(contained = true)
                        }
                    } else {
                        val failed = status == ListLoad.Failed
                        val more = filtered && status == ListLoad.More
                        EmptyPanel(
                            icon = if (filtered) Icons.Filled.DoneAll else Icons.Filled.Forum,
                            title = when {
                                failed -> "Не удалось загрузить чаты"
                                more -> "В загруженных чатах всё прочитано"
                                filtered -> "Всё прочитано"
                                key != null -> "В папке пока нет чатов"
                                else -> "Чатов пока нет"
                            },
                            modifier = Modifier.padding(vertical = 14.dp),
                            description = when {
                                failed -> "Проверьте подключение и повторите попытку."
                                filtered -> null
                                key != null -> "Добавить чаты можно в настройках папок."
                                else -> "Найдите собеседника по имени или @username в поиске."
                            },
                            error = failed,
                            actionLabel = when {
                                failed -> "Повторить"
                                more -> "Загрузить ещё"
                                filtered -> "Все чаты"
                                else -> "Обновить"
                            },
                            onAction = {
                                when {
                                    failed -> viewModel.retry(key)
                                    more -> viewModel.loadMore(key)
                                    filtered -> unreadOnly = false
                                    else -> viewModel.retry(key)
                                }
                            },
                        )
                    }
                }
            }
            itemsIndexed(chats, key = { _, c -> c.id }) { index, chat ->
                // Строка на экране — чат просматривается: подгружаем его превью (остальные чаты не трогаем).
                LaunchedEffect(chat.id, chat.avatarFileId) { viewModel.chatShown(chat.id) }
                val haptics = app.yougram.core.ui.rememberHaptics()
                val selected = chat.id in selection
                val highlighted = selected || chat.id == selectedChatId
                val pinned = (key ?: 0) in chat.pinnedLists
                val startGroup = index == 0 || ((key ?: 0) in chats[index - 1].pinnedLists) != pinned
                val endGroup = index == chats.lastIndex || ((key ?: 0) in chats[index + 1].pinnedLists) != pinned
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
                        .padding(top = if (index > 0 && startGroup) 6.dp else 0.dp)
                        // Удаление чата: строка рассыпается «пылью», как сообщения.
                        .dustVanish(chat.id in vanishing)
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
                    shape = roundedRowShape(startGroup, endGroup, round),
                    color = container,
                ) {
                    val plateStamp = plateStamps[chat.id]
                    Box {
                        if (plateStamp != null) {
                            ChatPlateImage(chat.id, plateStamp, Modifier.matchParentSize())
                        }
                        val selectChat = {
                            haptics(app.yougram.core.ui.Haptics.Kind.Click)
                            viewModel.toggleSelected(chat.id)
                        }
                        ChatRow(
                            chat = chat,
                            loadName = viewModel::previewName,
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
                                onLongClick = selectChat,
                            ),
                            avatarModifier = if (selection.isNotEmpty()) Modifier else Modifier.combinedClickable(
                                onClickLabel = tr("Открыть профиль"),
                                onClick = { onOpenProfile(chat.id) },
                                onLongClick = selectChat,
                            ),
                        )
                    }
                }
            }
            if (chats.isNotEmpty() && (status == ListLoad.Failed || (filtered && status != ListLoad.Complete))) {
                item(key = "unread-next") {
                    Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                        if (status == ListLoad.Loading) LoadingIndicator(contained = true)
                        else TextButton(onClick = { if (status == ListLoad.Failed) viewModel.retry(key) else viewModel.loadMore(key) }) {
                            Text(if (status == ListLoad.Failed) "Повторить" else "Загрузить ещё")
                        }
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
private fun ChatShortcuts(
    archived: Int, unread: Int, filtered: Boolean, modifier: Modifier,
    onArchive: () -> Unit, onFilter: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val showFilter = filtered || unread > 0
    val inner = if (showFilter) 9.dp else 28.dp
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(onClick = onArchive, modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(28.dp, inner, inner, 28.dp), color = plateColor(PlateArea.Chats)) {
            Row(Modifier.heightIn(min = 60.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).background(colors.secondaryContainer, MaterialShapes.Cookie9Sided.toShape()),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Archive, null, Modifier.size(22.dp), tint = colors.onSecondaryContainer)
                }
                Text("Архив", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (archived > 0) Text(if (archived > 999) "999+" else archived.toString(),
                    color = colors.onSecondaryContainer, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.background(colors.secondaryContainer, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
        if (showFilter) Surface(
            onClick = onFilter, modifier = Modifier.semantics { selected = filtered },
            shape = RoundedCornerShape(9.dp, 28.dp, 28.dp, 9.dp),
            color = if (filtered) colors.selectionFill else colors.surfaceContainerHigh,
            contentColor = if (filtered) colors.selectionInk else colors.onSurfaceVariant,
        ) {
            Row(Modifier.heightIn(min = 60.dp).widthIn(min = 88.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(if (filtered) Icons.Filled.Close else Icons.Filled.MarkChatUnread,
                    tr(if (filtered) "Показать все чаты" else "Только непрочитанные"), Modifier.size(22.dp))
                Text(if (unread > 999) "999+" else unread.toString(), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

private val RowOuterCorner = 28.dp
private val RowInnerCorner = 8.dp
private val RowMaxCorner = 100.dp

/** Форма сегмента списка; [round] от 0 до 1 доводит углы до максимального скругления. */
private fun roundedRowShape(first: Boolean, last: Boolean, round: Float): RoundedCornerShape {
    val t = round.coerceIn(0f, 1f)
    val top = lerp(if (first) RowOuterCorner else RowInnerCorner, RowMaxCorner, t)
    val bottom = lerp(if (last) RowOuterCorner else RowInnerCorner, RowMaxCorner, t)
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
internal fun ChatRow(
    chat: ChatItem,
    loadName: suspend (Long) -> String,
    lines: Int,
    selected: Boolean,
    highlighted: Boolean,
    pinned: Boolean,
    horizontalPadding: Dp,
    modifier: Modifier,
    avatarModifier: Modifier,
    withImage: Boolean = false,
) {
    // На подсвеченной строке (primaryContainer) вторичный текст берём из onPrimaryContainer, чтобы контраст не терялся.
    val secondary = if (withImage) Color.White.copy(alpha = 0.8f)
    else if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
    else MaterialTheme.colorScheme.onSurfaceVariant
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
            val key = chat.id.toString()
            Avatar(title = chat.title, path = chat.avatarPath, shape = avatarShape, size = 52.dp, avatarKey = key,
                modifier = avatarModifier, enablePressScale = false)
            if (chat.muted) {
                val base = avatarBaseColor(key)
                val shift = if (base.luminance() < 0.28f) 0.30f else -0.18f
                val fill = Color((base.red + shift).coerceIn(0f, 1f), (base.green + shift).coerceIn(0f, 1f),
                    (base.blue + shift).coerceIn(0f, 1f))
                val badge = MaterialShapes.Cookie9Sided.toShape()
                Box(
                    Modifier.align(Alignment.BottomStart).size(21.dp)
                        .background(MaterialTheme.colorScheme.background, badge)
                        .padding(1.8.dp).background(fill, badge),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.NotificationsOff, tr("Без звука"), Modifier.size(11.dp),
                        tint = if (fill.luminance() > 0.5f) Color(0xFF15181C) else Color.White)
                }
            }
            if (selected) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.selectionFill,
                    contentColor = MaterialTheme.colorScheme.selectionInk,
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
            Text(
                chat.title, color = if (withImage) Color.White else Color.Unspecified,
                style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val previewText = if (draft.isNotEmpty()) buildAnnotatedString {
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.error)) { append(tr("Черновик: ")) }
                append(draft)
            } else {
                val name = when (val author = chat.previewAuthor) {
                    PreviewAuthor.Self -> tr("Вы")
                    is PreviewAuthor.Peer -> androidx.compose.runtime.key(author.key) {
                        val label by androidx.compose.runtime.produceState("") {
                            value = shortPreviewName(loadName(author.key))
                        }
                        label
                    }
                    null -> ""
                }
                val authorColor = when {
                    withImage -> Color.White
                    highlighted -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.primary
                }
                buildAnnotatedString {
                    if (name.isNotEmpty()) {
                        withStyle(SpanStyle(color = authorColor, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)) {
                            append(name)
                            append(": ")
                        }
                    }
                    append(chat.lastMessage)
                }
            }
            Text(
                previewText, style = MaterialTheme.typography.bodyMedium, color = secondary,
                maxLines = if (lines >= 3) 2 else 1, overflow = TextOverflow.Ellipsis,
            )
        }
        val scheme = MaterialTheme.colorScheme
        val time = remember(chat.lastMessageDate, LocalConfiguration.current) { ChatTime.preview(chat.lastMessageDate) }
        Column(
            Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (time.isNotEmpty()) {
                Text(time, style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.background(
                        if (withImage) Color.Black.copy(alpha = .46f) else scheme.onSurface.copy(alpha = .065f),
                        CircleShape).padding(horizontal = 8.dp, vertical = 3.dp),
                    color = if (withImage) Color.White else secondary,
                    maxLines = 1, softWrap = false)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                if (pinned) Icon(Icons.Filled.PushPin, tr("Закреплён"), Modifier.size(15.dp), tint = secondary)
                if (chat.unreadCount > 0) {
                    val dark = scheme.surface.luminance() < 0.5f
                    ChatUnreadBubble(
                        chat.unreadCount,
                        fill = when {
                            !chat.muted -> scheme.primary
                            dark -> Color(0xFFAAAAAA)
                            else -> Color(0xFF686868)
                        },
                        ink = when {
                            !chat.muted -> scheme.onPrimary
                            dark -> Color(0xFF171717)
                            else -> Color.White
                        },
                    )
                } else if (chat.lastOutgoing) {
                    Box(Modifier.background(scheme.primary.copy(alpha = 0.12f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Icon(if (chat.lastRead) Icons.Filled.DoneAll else Icons.Filled.Done,
                            tr(if (chat.lastRead) "Прочитано" else "Отправлено"), Modifier.size(14.dp),
                            tint = if (withImage) Color.White else scheme.primary)
                    }
                }
            }
        }
    }
}
