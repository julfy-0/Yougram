package app.yougram.feature.chat.ui

import app.yougram.core.i18n.tr
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.yougram.core.ui.rememberReduceMotion
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.ReactionChoices
import app.yougram.feature.chat.data.reactionKey
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Surface
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.Animatable
import android.view.WindowManager
import android.view.ViewGroup
import android.os.Build
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.rememberDeviceTier
import app.yougram.feature.chat.data.MessageItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val DateFmt = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val TimeFmt = DateTimeFormatter.ofPattern("HH:mm")

private val GroupOuter = 24.dp

private fun stamp(date: Int): String {
    val at = Instant.ofEpochSecond(date.toLong()).atZone(ZoneId.systemDefault())
    val today = LocalDate.now(at.zone)
    val day = when (at.toLocalDate()) {
        today -> "сегодня"
        today.minusDays(1) -> "вчера"
        else -> at.format(DateFmt)
    }
    return "$day, ${at.format(TimeFmt)}"
}

private class MenuAction(
    val icon: ImageVector,
    val label: String,
    val danger: Boolean = false,
    /** Не закрывать меню после нажатия (пункт открывает вложенное меню). */
    val keepOpen: Boolean = false,
    val onClick: () -> Unit,
)

/** Над общей карточкой реакций и команд показываем фрагмент выбранного сообщения. */
@Composable
internal fun MessageMenu(
    message: MessageItem,
    onRetry: (() -> Unit)?,
    isRead: Boolean,
    canEdit: Boolean,
    canSave: Boolean,
    canShadowBan: Boolean,
    canWatchTyping: Boolean,
    watchingTyping: Boolean,
    reactions: List<String>,
    choices: ReactionChoices?,
    emojiRepository: ChatRepository,
    onSelect: () -> Unit,
    onQuote: (() -> Unit)?,
    onReplyElsewhere: (() -> Unit)?,
    onTranslate: (() -> Unit)?,
    onDismiss: () -> Unit,
    onReact: (ReactionPick) -> Unit,
    onReply: () -> Unit,
    onSave: () -> Unit,
    /** Сохранить через системный проводник; null — пункта нет. */
    onExport: (() -> Unit)? = null,
    onForward: () -> Unit,
    isPinned: Boolean = false,
    onPin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShadowBan: () -> Unit,
    onToggleTypingWatch: () -> Unit,
    /** Копировать текст; null — пункта нет (у сообщения нет текста). */
    onCopy: (() -> Unit)? = null,
    /** Копировать ссылку на сообщение; null — пункта нет. */
    onCopyLink: (() -> Unit)? = null,
    /** Пожаловаться; null — пункта нет. */
    onReport: (() -> Unit)? = null,
    /** Личная заметка к сообщению (только на этом устройстве); null — пункта нет. */
    onNote: (() -> Unit)? = null,
    hasNote: Boolean = false,
    /** Статистика сообщения канала; null — пункта нет. */
    onStats: (() -> Unit)? = null,
    secret: Boolean = false,
    receiptAction: Pair<String, () -> Unit>? = null,
    /** Чат сообщения: передаётся пунктам плагинов в событии action. */
    chatId: Long = 0L,
    /** Позиция и содержимое выбранного сообщения в контекстном меню. */
    anchor: MessageAnchor? = null,
) {
    val mine = message.reactions.filter { it.chosen }.map { reactionKey(it.emoji) }.toSet()
    val hasReactions = choices != null && (choices.items.isNotEmpty() || choices.customSets)
    val lowTier = rememberDeviceTier() == DeviceTier.Low
    val reduceMotion = rememberReduceMotion()

    val pluginApi = app.yougram.plugin.LocalPluginApi.current
    val pluginActions = pluginApi?.actions?.collectAsState()?.value.orEmpty().filter { !secret && it.where == "message_menu" }
    val hidden = app.yougram.plugin.rememberPluginHiddenSet()
    // Открыто ли вложенное меню плагинов.
    var pluginsOpen by remember { mutableStateOf(false) }
    val mergePlugins = pluginActions.size >= 2
    // Открыто ли вложенное меню «Ещё».
    var moreOpen by remember { mutableStateOf(false) }
    // Редко нужные пункты складываются в одну кнопку «Ещё» (если их хотя бы два).
    val moreActions = buildList {
        if (onTranslate != null) add(MenuAction(Icons.Filled.Translate, tr("Перевести"), onClick = onTranslate))
        if (!secret && onCopyLink != null) add(MenuAction(Icons.Filled.Link, tr("Копировать ссылку")) { onCopyLink() })
        if (onStats != null) add(MenuAction(Icons.Filled.BarChart, tr("Статистика")) { onStats() })
        if (!secret && onNote != null) add(MenuAction(Icons.Filled.Bookmark, tr(if (hasNote) "Заметка (есть)" else "Добавить заметку")) { onNote() })
    }
    val mergeMore = moreActions.size >= 2
    val mainActions = buildList {
        if (onRetry != null) add(MenuAction(Icons.Filled.Refresh, tr("Повторить отправку"), onClick = onRetry))
        if (app.yougram.plugin.PluginUi.MENU_REPLY !in hidden) add(MenuAction(Icons.AutoMirrored.Filled.Reply, tr("Ответить")) { onReply() })
        if (onQuote != null) add(MenuAction(Icons.Filled.FormatQuote, tr("Цитировать"), onClick = onQuote))
        if (onCopy != null) add(MenuAction(Icons.Filled.ContentCopy, tr("Копировать")) { onCopy() })
        receiptAction?.let { add(MenuAction(Icons.Filled.CheckCircle, it.first, onClick = it.second)) }
        if (onReplyElsewhere != null) add(MenuAction(Icons.AutoMirrored.Filled.Reply, tr("Ответить в другом чате"), onClick = onReplyElsewhere))
        if (!secret) add(MenuAction(Icons.Filled.CheckCircle, tr("Выбрать"), onClick = onSelect))
        if (mergeMore) add(MenuAction(Icons.Filled.MoreHoriz, tr("Ещё"), keepOpen = true) { moreOpen = true })
        else moreActions.forEach { add(it) }
        if (canSave && app.yougram.plugin.PluginUi.MENU_SAVE !in hidden) add(MenuAction(Icons.Filled.Download, tr("Сохранить в галерею")) { onSave() })
        if (canSave && onExport != null && app.yougram.plugin.PluginUi.MENU_EXPORT !in hidden) add(MenuAction(Icons.Filled.FolderOpen, tr("Сохранить в файлы")) { onExport() })
        if (!secret && app.yougram.plugin.PluginUi.MENU_FORWARD !in hidden) add(MenuAction(Icons.AutoMirrored.Filled.Send, tr("Переслать")) { onForward() })
        if (app.yougram.plugin.PluginUi.MENU_PIN !in hidden) add(MenuAction(Icons.Filled.PushPin, if (isPinned) "Открепить" else "Закрепить") { onPin() })
        if (canEdit && app.yougram.plugin.PluginUi.MENU_EDIT !in hidden) add(MenuAction(Icons.Filled.Edit, tr("Изменить")) { onEdit() })
        if (canWatchTyping && app.yougram.plugin.PluginUi.MENU_TYPING_WATCH !in hidden) {
            add(
                MenuAction(
                    Icons.Filled.Visibility,
                    if (watchingTyping) "Не следить за набором" else "Следить за набором",
                ) { onToggleTypingWatch() },
            )
        }
        if (canShadowBan && app.yougram.plugin.PluginUi.MENU_SHADOW_BAN !in hidden) add(MenuAction(Icons.Filled.VisibilityOff, tr("Теневой бан автора")) { onShadowBan() })
        // Пункты плагинов (register_action, where = message_menu): если их несколько — одна кнопка «Плагины»,
        // по нажатию открывается такое же меню, но только с пунктами плагинов.
        if (mergePlugins) {
            add(MenuAction(Icons.Filled.Extension, tr("Плагины"), keepOpen = true) { pluginsOpen = true })
        } else {
            pluginActions.forEach { a ->
                add(MenuAction(app.yougram.plugin.PluginUi.icon(a.icon), a.title) { pluginApi?.invokeAction(a, chatId, message.id) })
            }
        }
        if (onReport != null && !message.isOutgoing) add(MenuAction(Icons.Filled.Report, tr("Пожаловаться")) { onReport() })
        if (app.yougram.plugin.PluginUi.MENU_DELETE !in hidden) add(MenuAction(Icons.Filled.Delete, tr("Удалить"), danger = true) { onDelete() })
    }
    val pluginMenuActions = pluginActions.map { a ->
        MenuAction(app.yougram.plugin.PluginUi.icon(a.icon), a.title) { pluginApi?.invokeAction(a, chatId, message.id) }
    }
    val inPlugins = pluginsOpen && mergePlugins
    val inMore = moreOpen && mergeMore && !inPlugins
    val actions = when {
        inPlugins -> pluginMenuActions
        inMore -> moreActions
        else -> mainActions
    }
    // Назад / тап мимо: из вложенного меню — в основное, из основного — закрыть.
    var expanded by remember(message.id, inPlugins, inMore, hasReactions) { mutableStateOf(false) }
    val dismissOrBack: () -> Unit = {
        when {
            expanded -> expanded = false
            inPlugins -> pluginsOpen = false
            inMore -> moreOpen = false
            else -> onDismiss()
        }
    }

    // Окно на весь экран: всё, что за ним (чат, панели, шапка), размывается; сообщение рисуется поверх чётко.
    val outgoing = message.isOutgoing && !message.channelPost
    val bmp = anchor?.bitmap
    Dialog(
        onDismissRequest = dismissOrBack,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        // В секретных чатах у диалога своё окно: без FLAG_SECURE копия сообщения попала бы в скриншоты.
        app.yougram.core.ui.SecureWindowEffect()
        // Размытие делает сам экран чата (ChatScreen), окно диалога только затемняет.
        DialogWindowBlur(radius = 0.dp, dim = if (lowTier) 0.45f else 0.30f)
        val density = LocalDensity.current
        val prog = remember { Animatable(if (reduceMotion) 1f else 0f) }
        LaunchedEffect(Unit) { prog.animateTo(1f, tween(if (lowTier) 180 else 340, easing = FastOutSlowInEasing)) }
        val popIn = Modifier.graphicsLayer {
            alpha = prog.value
            val k = 0.9f + 0.1f * prog.value
            scaleX = k
            scaleY = k
            transformOrigin = TransformOrigin(if (outgoing) 1f else 0f, 0.5f)
        }
        var origin by remember { mutableStateOf(Offset.Zero) }
        BoxWithConstraints(
            Modifier.fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = dismissOrBack)
                .windowInsetsPadding(WindowInsets.safeDrawing).padding(8.dp)
                .onGloballyPositioned { origin = it.positionOnScreen() },
            contentAlignment = Alignment.Center,
        ) {
            val showReactions = !inPlugins && !inMore && hasReactions
            val width = with(density) { (anchor?.size?.width ?: 0).toDp() }
            val top = with(density) { ((anchor?.position?.y ?: origin.y) - origin.y).toDp() }
            val left = with(density) { ((anchor?.position?.x ?: origin.x) - origin.x).toDp() }
            val gridLimit = reactionGridLimit(maxHeight)
            val scroll = rememberScrollState()
            val margin = (if (outgoing) maxWidth - left - width else left)
                .coerceIn(0.dp, (maxWidth - 324.dp).coerceIn(0.dp, 44.dp))
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll).heightIn(min = maxHeight).padding(
                    start = if (outgoing) 0.dp else margin,
                    end = if (outgoing) margin else 0.dp,
                ),
                verticalArrangement = remember(top) { AboveMessage(top) },
                horizontalAlignment = if (outgoing) Alignment.End else Alignment.Start,
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 324.dp).fillMaxWidth().then(popIn),
                    shape = RoundedCornerShape(GroupOuter),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    BoxWithConstraints {
                        val slots = ((maxWidth - 16.dp) / 44.dp).toInt().coerceIn(2, 8)
                        Column {
                            if (showReactions) {
                                MenuReactions(
                                    reactions, choices, mine, emojiRepository, onReact, gridLimit, slots,
                                    expanded, { expanded = !expanded }, reduceMotion,
                                )
                            }
                            val touchSize = if (actions.size > 8) 44.dp else 48.dp
                            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides touchSize) {
                                ActionsList(actions, onDismiss)
                            }
                        }
                    }
                }
                TimePill(message, isRead, popIn)
                // Единая прокрутка карточки, времени и полного поста. Не запускаем ссылки и
                // кнопки самого сообщения при касании его копии.
                val content = anchor?.content
                if (bmp != null) {
                    Image(
                        bitmap = bmp, contentDescription = null, contentScale = ContentScale.FillWidth,
                        modifier = Modifier.width(width),
                    )
                } else if (content != null) {
                    Box(Modifier.width(width).clearAndSetSemantics { }) {
                        CompositionLocalProvider(LocalChatReactions provides remember { ChatReactions() }) {
                            content()
                        }
                        Box(Modifier.matchParentSize().clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null, onClick = dismissOrBack,
                        ))
                    }
                } else if (message.text.isNotBlank()) {
                    Surface(
                        modifier = Modifier.widthIn(max = 320.dp),
                        shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(message.text, Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}

/** Позиция в окне чата и один из двух способов отрисовки сообщения. */
data class MessageAnchor(
    val position: Offset,
    val size: IntSize,
    val bitmap: ImageBitmap? = null,
    val content: (@Composable () -> Unit)? = null,
)

@Composable
private fun MenuReactions(
    quick: List<String>,
    choices: ReactionChoices,
    chosen: Set<String>,
    repository: ChatRepository,
    onReact: (ReactionPick) -> Unit,
    gridLimit: Dp,
    slots: Int,
    expanded: Boolean,
    toggle: () -> Unit,
    reduceMotion: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val duration = if (reduceMotion) 0 else 190
    val rows = remember(quick, choices, slots) { reactionRows(quick, choices.items, slots, choices.customSets) }
    val more = rows.more.isNotEmpty() || choices.customSets
    // Соединённая группа M3 Expressive: плашки почти вплотную, внешние края круглые, внутренние — с малым радиусом.
    val count = rows.quick.size + if (more) 1 else 0
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(reactionHeaderHeight - 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        rows.quick.forEachIndexed { i, emoji ->
            MenuReaction(emoji, chosen, repository, onReact, groupShape(i, count), Modifier.weight(1f))
        }
        if (more) {
            val angle by animateFloatAsState(if (expanded) 180f else 0f, tween(duration))
            Box(
                Modifier.weight(1f).height(44.dp).clip(groupShape(count - 1, count))
                    .background(scheme.surfaceContainerHighest).clickable(onClick = toggle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.ExpandMore, tr(if (expanded) "Свернуть" else "Все реакции"),
                    Modifier.size(26.dp).graphicsLayer { rotationZ = angle },
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
    }
    AnimatedVisibility(
        visible = expanded && more,
        enter = expandVertically(tween(duration), expandFrom = Alignment.Top),
        exit = shrinkVertically(tween(duration), shrinkTowards = Alignment.Top),
    ) {
        Box(Modifier.fillMaxWidth().heightIn(max = gridLimit)) {
            val extra: LazyGridScope.() -> Unit = {
                items(rows.more, key = { "reaction:$it" }) { emoji ->
                    Box(Modifier.fillMaxWidth().padding(1.dp), contentAlignment = Alignment.Center) {
                        MenuReaction(emoji, chosen, repository, onReact, RoundedCornerShape(14.dp), Modifier.fillMaxWidth())
                    }
                }
            }
            if (choices.customSets) {
                EmojiTab(
                    repository, { _, _ -> }, Modifier.fillMaxWidth(), onlyCustom = true, onReaction = onReact,
                    leadingReactions = extra, hasLeadingItems = rows.more.isNotEmpty(),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(44.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    content = extra,
                )
            }
        }
    }
}

/** Форма плашки в соединённой группе из [count] элементов. */
private fun groupShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 22.dp
    val inner = 6.dp
    val first = index == 0
    val last = index == count - 1
    return RoundedCornerShape(
        topStart = if (first) outer else inner, bottomStart = if (first) outer else inner,
        topEnd = if (last) outer else inner, bottomEnd = if (last) outer else inner,
    )
}

@Composable
private fun MenuReaction(
    emoji: String, chosen: Set<String>, repository: ChatRepository, onReact: (ReactionPick) -> Unit,
    shape: Shape, modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val current = reactionKey(emoji) in chosen
    Box(
        modifier.height(44.dp).clip(shape)
            .background(if (current) scheme.primaryContainer else scheme.surfaceContainerHighest)
            .semantics { selected = current }.reactionChoice(emoji, onReact),
        contentAlignment = Alignment.Center,
    ) {
        ReactionIcon(emoji, repository, 26.dp)
    }
}

@Composable
private fun TimePill(message: MessageItem, isRead: Boolean, modifier: Modifier = Modifier) {
    // Время отправки — отдельная компактная «таблетка».
    Surface(modifier = modifier, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (message.isOutgoing) {
                MessageReceipt(message.delivery, isRead, MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                stamp(message.date),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Связанная группа плашек: узкий зазор, крайние углы крупные, внутренние мелкие. */
private fun plateShape(index: Int, count: Int): RoundedCornerShape {
    val top = if (index == 0) 20.dp else 6.dp
    val bottom = if (index == count - 1) 20.dp else 6.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
private fun ActionsList(actions: List<MenuAction>, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.padding(5.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        actions.forEachIndexed { index, action ->
            MenuItem(action, plateShape(index, actions.size)) {
                if (!action.keepOpen) onDismiss()
                action.onClick()
            }
        }
    }
}

/**
 * Размытие и затемнение всего, что находится за окном диалога (системный blur-behind, Android 12+).
 * Появляется плавно; если устройство не поддерживает размытие окон, остаётся только затемнение.
 */
@Composable
internal fun DialogWindowBlur(radius: Dp, dim: Float) {
    val view = LocalView.current
    val density = LocalDensity.current
    LaunchedEffect(view, radius, dim) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        val blurPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > 0.dp) with(density) { radius.roundToPx() } else 0
        if (blurPx > 0) window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        Animatable(0f).animateTo(1f, tween(220)) {
            val attrs = window.attributes
            attrs.dimAmount = dim * value
            if (blurPx > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) attrs.blurBehindRadius = (blurPx * value).toInt()
            window.attributes = attrs
        }
    }
}

@Composable
private fun MenuItem(action: MenuAction, shape: RoundedCornerShape, onClick: () -> Unit) {
    val container = if (action.danger) MaterialTheme.colorScheme.errorContainer.copy(alpha = .42f) else MaterialTheme.colorScheme.surfaceContainerHighest
    val content = if (action.danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val iconTint = if (action.danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Surface(onClick = onClick, shape = shape, color = container, contentColor = content, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.heightIn(min = LocalMinimumInteractiveComponentSize.current).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(action.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(16.dp))
            Text(action.label, style = MaterialTheme.typography.bodyLarge)
        }
    }
}