@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.profile.ui

import app.yougram.core.ui.lazyItemAppear
import app.yougram.core.ui.motionBlurVertical
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.glass.plateColor
import app.yougram.feature.settings.component.segmentShape
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.PushPin
import app.yougram.feature.chat.data.ProfileGift
import app.yougram.feature.chat.data.ProfileGifts
import app.yougram.feature.chat.data.StickerFmt
import app.yougram.feature.chat.ui.LoopingVideo
import app.yougram.feature.chat.ui.TgsSticker
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import app.yougram.core.i18n.tr
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import app.yougram.core.ui.component.LoadingIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.yougram.core.i18n.Text
import androidx.compose.material3.toShape
import app.yougram.core.ui.component.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.yougram.core.ui.component.CustomBannerImage
import app.yougram.core.ui.component.FileAvatar
import app.yougram.core.ui.component.LocalOpenLink
import app.yougram.core.ui.component.LocalOwnCustomBanner
import app.yougram.core.ui.component.ProfileBanner
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.core.ui.glass.BackdropState
import app.yougram.core.ui.glass.LocalGlass
import app.yougram.core.ui.glass.SystemBarsGlass
import app.yougram.core.ui.glass.glass
import androidx.compose.ui.graphics.RectangleShape
import app.yougram.feature.badge.ui.LocalYougramBanners
import app.yougram.feature.badge.ui.YougramBadge
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.MediaItem
import app.yougram.feature.chat.data.MediaKind
import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.data.ProfileDetails
import app.yougram.feature.chat.data.ProfileKind
import app.yougram.feature.settings.component.ConnectedChoiceGroup
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingIconTile
import app.yougram.feature.settings.component.SettingRow
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import app.yougram.feature.chat.ui.saveToGallery

private enum class ProfileTab(val label: String) {
    MEDIA("Медиа"),
    FILES("Файлы"),
    MUSIC("Музыка"),
    LINKS("Ссылки"),
    DELETED("Удалённые"),
}

private val UrlRegex = Regex("""(https?://|t\.me/)\S+""", RegexOption.IGNORE_CASE)

private val MediaKinds = setOf(MediaKind.PHOTO, MediaKind.VIDEO, MediaKind.ANIMATION, MediaKind.VIDEO_NOTE)

private class ProfileAction(val icon: ImageVector, val label: String, val danger: Boolean = false, val onClick: () -> Unit)

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
    onLeft: () -> Unit,
    onCall: (userId: Long, video: Boolean) -> Unit,
    /** Открыть управление группой/каналом (журнал, заявки, ссылки, медленный режим); null — недоступно. */
    onOpenAdmin: ((chatId: Long) -> Unit)? = null,
    /** Открыть профиль другого пользователя (например, при клике на участника). */
    onOpenProfile: ((userId: Long) -> Unit)? = null,
    /** Открыть личный канал, показанный в профиле пользователя; null — строка не кликабельна. */
    onOpenPersonalChat: ((chatId: Long) -> Unit)? = null,
    /** Профиль открыт поверх чата: фон — размытая копия чата из этого backdrop; null — обычный экран. */
    overlayBackdrop: BackdropState? = null,
) {
    val overlay = overlayBackdrop != null
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Долгое нажатие на аватар: сразу сохранить текущую (самую новую) аватарку в галерею.
    val saveAvatar: () -> Unit = save@{
        val media = state.avatars.firstOrNull() ?: return@save
        scope.launch {
            val path = viewModel.fileState(media.fileId).first().path
            if (path == null) {
                viewModel.download(media.fileId, 32)
                Toast.makeText(context, tr("Фото ещё загружается, попробуйте позже"), Toast.LENGTH_SHORT).show()
            } else {
                val ok = saveToGallery(context, path, media.name, media.mimeType, media.kind)
                Toast.makeText(context, if (ok) tr("Сохранено в галерею") else tr("Не удалось сохранить"), Toast.LENGTH_SHORT).show()
            }
        }
    }
    var tab by remember { mutableStateOf(ProfileTab.MEDIA) }
    // [0] — момент последней смены вкладки, [1] — направление (1 — вправо, -1 — влево).
    val tabSwitch = remember { longArrayOf(0L, 1L) }
    val selectTab: (ProfileTab) -> Unit = { next ->
        if (next != tab) {
            tabSwitch[0] = System.currentTimeMillis()
            tabSwitch[1] = if (next.ordinal > tab.ordinal) 1L else -1L
            tab = next
        }
    }
    var confirmLeave by remember { mutableStateOf(false) }
    var confirmBlock by remember { mutableStateOf(false) }
    var showDossier by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showMembers by remember { mutableStateOf(false) }
    var photoViewer by remember { mutableStateOf<MediaItem?>(null) }
    var videoViewer by remember { mutableStateOf<MediaItem?>(null) }
    var showAvatars by remember { mutableStateOf(false) }
    var pendingVideo by remember { mutableStateOf(false) }
    val callPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val userId = state.details?.id
        if (userId != null && result[Manifest.permission.RECORD_AUDIO] != false) onCall(userId, pendingVideo)
        else Toast.makeText(context, tr("Нужен доступ к микрофону"), Toast.LENGTH_SHORT).show()
    }
    val startCall: (Boolean) -> Unit = { video ->
        val userId = state.details?.id
        if (userId != null) {
            val needed = buildList {
                add(Manifest.permission.RECORD_AUDIO)
                if (video) add(Manifest.permission.CAMERA)
            }.toTypedArray()
            if (needed.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) {
                onCall(userId, video)
            } else {
                pendingVideo = video
                callPermissions.launch(needed)
            }
        }
    }

    LaunchedEffect(state.left) { if (state.left) onLeft() }
    // Трек не должен играть после выхода из профиля.
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { app.yougram.feature.chat.ui.AudioPlayback.stop() } }
    LaunchedEffect(state.error) {
        state.error?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.dismissError()
        }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val details = state.details
    val listState = rememberLazyListState()
    // Вход секций проигрывается один раз; при возврате прокруткой элементы появляются сразу.
    val entered = remember { mutableStateOf(false) }
    LaunchedEffect(details != null) {
        if (details != null) {
            delay(900)
            entered.value = true
        }
    }

    photoViewer?.let { opened ->
        val gallery = remember(state.shared) {
            state.shared.mapNotNull { it.media }.filter { it.kind == MediaKind.PHOTO && !it.locked }
        }
        val start = gallery.indexOfFirst { it.fileId == opened.fileId }
        app.yougram.feature.chat.ui.PhotoViewer(
            items = if (start >= 0) gallery else listOf(opened),
            startIndex = start.coerceAtLeast(0),
            fileState = { viewModel.fileState(it) },
            download = { id, priority -> viewModel.download(id, priority) },
            onDismiss = { photoViewer = null },
        )
    }
    videoViewer?.let { opened ->
        ProfileVideoDialog(opened, viewModel) { videoViewer = null }
    }
    if (showAvatars && state.avatars.isNotEmpty()) {
        app.yougram.feature.chat.ui.PhotoViewer(
            items = state.avatars,
            startIndex = 0,
            fileState = { viewModel.fileState(it) },
            download = { id, priority -> viewModel.download(id, priority) },
            onDismiss = { showAvatars = false },
            allowSave = true,
        )
    }

    SystemBarsGlass(
        Modifier.fillMaxSize(),
        background = if (overlay) Color.Transparent else MaterialTheme.colorScheme.background,
        overlay = { backdrop ->
            // Кнопка «закрыть профиль» — со стеклом: размывает содержимое профиля под собой.
            val base = LocalGlass.current
            val btnGlass = remember(base) { base.copy(blurRadius = maxOf(base.blurRadius, 24f), opacity = 0.45f) }
            Box(
                Modifier
                    .padding(top = topInset + 4.dp, start = 8.dp)
                    .size(48.dp)
                    .glass(backdrop, btnGlass, CircleShape)
                    .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (overlay) Icons.Filled.KeyboardArrowUp else Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = tr("Назад"),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
        // Размытый чат рисуем внутри источника баров: статус-бар и навбар блюрят его вместе с содержимым профиля.
        backgroundContent = overlayBackdrop?.let { chat ->
            {
                val base = LocalGlass.current
                val panel = remember(base) { base.copy(blurRadius = maxOf(base.blurRadius, 32f), opacity = 0.6f) }
                Box(Modifier.fillMaxSize().glass(chat, panel, RectangleShape, tint = MaterialTheme.colorScheme.surface))
            }
        },
    ) {
        if (details == null) {
            if (state.loading) LoadingIndicator(Modifier.align(Alignment.Center), contained = true)
        } else {
            val actions = actionsFor(details, context, onOpenChat, startCall, viewModel::toggleMute, { showEdit = true }, onAdmin = onOpenAdmin?.let { open -> { open(details.chatId) } }, onBlock = { if (details.blocked) viewModel.toggleBlock() else confirmBlock = true }, onLeave = { confirmLeave = true })
            val media = remember(state.shared) { state.shared.filter { it.media?.kind in MediaKinds } }
            val files = remember(state.shared) { state.shared.filter { it.media?.kind == MediaKind.DOCUMENT } }
            // Музыка профиля показывается полоской под кнопками действий, а во вкладке — остальное.
            val pinnedTrack = state.profileMusic.firstOrNull()
            val music = remember(state.shared, state.profileMusic) {
                (state.profileMusic + state.shared.mapNotNull { m -> m.media?.takeIf { it.kind == MediaKind.AUDIO } })
                    .distinctBy { it.fileId }
                    .filter { it.fileId != pinnedTrack?.fileId }
            }
            val links = remember(state.shared) { state.shared.filter { UrlRegex.containsMatchIn(it.text) } }
            val pluginHidden = app.yougram.plugin.rememberPluginHiddenSet()

            val openMembers: (() -> Unit)? = if (details.kind == ProfileKind.GROUP || details.kind == ProfileKind.CHANNEL) { { showMembers = true } } else null

            LazyColumn(
                Modifier.fillMaxSize().motionBlurVertical(),
                state = listState,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = topInset + 56.dp,
                    bottom = bottomInset + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "header") { Box(Modifier.lazyItemAppear(listState, "header")) { Appear(0, entered.value) { ProfileHeader(details, viewModel, listState, entered.value, onAvatarClick = { if (state.avatars.isNotEmpty()) showAvatars = true }, onAvatarLongClick = saveAvatar, onMembersClick = openMembers) } } }
                if (app.yougram.plugin.PluginUi.PROFILE_ACTIONS !in pluginHidden) {
                    item(key = "actions") { Box(Modifier.lazyItemAppear(listState, "actions")) { Appear(1, entered.value) { ActionsGroup(actions) } } }
                }
                if (pinnedTrack != null) {
                    item(key = "pinned-music") {
                        Box(Modifier.lazyItemAppear(listState, "pinned-music")) {
                            Appear(1, entered.value) {
                                ProfileMusicStrip(pinnedTrack, viewModel, onOpenAll = { selectTab(ProfileTab.MUSIC) })
                            }
                        }
                    }
                }
                if (app.yougram.plugin.PluginUi.PROFILE_INFO !in pluginHidden) {
                    item(key = "info") {
                        Box(Modifier.lazyItemAppear(listState, "info")) {
                            Appear(2, entered.value) {
                                InfoGroup(details, context, onDossier = { viewModel.loadDossier(); showDossier = true }, onMembers = openMembers, onPersonalChat = onOpenPersonalChat)
                            }
                        }
                    }
                }
                if (state.gifts.items.isNotEmpty()) {
                    item(key = "gifts") {
                        Box(Modifier.lazyItemAppear(listState, "gifts")) {
                            Appear(2, entered.value) { GiftsSection(state.gifts, viewModel) }
                        }
                    }
                }
                item(key = "plugin-slot") {
                    app.yougram.plugin.PluginSlot(
                        app.yougram.plugin.PluginUi.PROFILE,
                        Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        layout = app.yougram.plugin.PluginSlotLayout.Column,
                    )
                }
                if (app.yougram.plugin.PluginUi.PROFILE_TABS !in pluginHidden) {
                    item(key = "tabs") { Box(Modifier.lazyItemAppear(listState, "tabs")) { Appear(3, entered.value) { TabSwitcher(tab, selectTab) } } }
                }
                if (app.yougram.plugin.PluginUi.PROFILE_TABS !in pluginHidden) {
                    when {
                        state.sharedLoading && tab != ProfileTab.DELETED -> item(key = "loading") {
                            Box(Modifier.animateItem().fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                TabEnter(0, tabSwitch) { LoadingIndicator(Modifier.size(28.dp)) }
                            }
                        }
                        tab == ProfileTab.MEDIA -> {
                            if (media.isEmpty()) item(key = "empty-${tab.name}") { Box(Modifier.animateItem()) { TabEnter(0, tabSwitch) { EmptyHint() } } }
                            mediaGrid(media, listState, tabSwitch) { message, shape, mod ->
                                val item = message.media!!
                                MediaThumb(
                                    item,
                                    viewModel,
                                    mod,
                                    shape = shape,
                                    onClick = { if (item.kind == MediaKind.PHOTO) photoViewer = item else videoViewer = item },
                                )
                            }
                        }
                        tab == ProfileTab.FILES -> {
                            if (files.isEmpty()) item(key = "empty-${tab.name}") { Box(Modifier.animateItem()) { TabEnter(0, tabSwitch) { EmptyHint() } } }
                            groupItems(files.size, listState, tabSwitch, { "f${files[it].id}" }) { FileRow(files[it].media!!, context, viewModel) }
                        }
                        tab == ProfileTab.MUSIC -> {
                            if (music.isEmpty()) item(key = "empty-${tab.name}") { Box(Modifier.animateItem()) { TabEnter(0, tabSwitch) { EmptyHint() } } }
                            groupItems(music.size, listState, tabSwitch, { "mu${music[it].fileId}" }) { MusicRow(music[it], viewModel) }
                        }
                        tab == ProfileTab.LINKS -> {
                            if (links.isEmpty()) item(key = "empty-${tab.name}") { Box(Modifier.animateItem()) { TabEnter(0, tabSwitch) { EmptyHint() } } }
                            groupItems(links.size, listState, tabSwitch, { "l${links[it].id}" }) { LinkRow(links[it], context) }
                        }
                        else -> {
                            if (state.deleted.isEmpty()) item(key = "empty-${tab.name}") { Box(Modifier.animateItem()) { TabEnter(0, tabSwitch) { EmptyHint() } } }
                            else item(key = "deleted") { Box(Modifier.animateItem()) { TabEnter(0, tabSwitch) { DeletedGroup(state.deleted) } } }
                        }
                    }
                }
            }
        }
    }

    if (showEdit) {
        state.details?.let { EditChatDialog(it, viewModel) { showEdit = false } }
    }

    if (showDossier) {
        DossierSheet(viewModel, onDismiss = { showDossier = false })
    }

    if (confirmLeave) {
        val title = state.details?.title.orEmpty()
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(tr("Покинуть «{0}»?", title)) },
            text = { Text("Вы перестанете получать сообщения из этого чата.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmLeave = false
                    viewModel.leave()
                }) { Text("Покинуть") }
            },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Отмена") } },
        )
    }

    if (confirmBlock) {
        val title = state.details?.title.orEmpty()
        AlertDialog(
            onDismissRequest = { confirmBlock = false },
            title = { Text(tr("Заблокировать «{0}»?", title)) },
            text = { Text("Пользователь не сможет писать вам и звонить. Разблокировать можно в любой момент.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmBlock = false
                    viewModel.toggleBlock()
                }) { Text("Заблокировать") }
            },
            dismissButton = { TextButton(onClick = { confirmBlock = false }) { Text("Отмена") } },
        )
    }

    if (showMembers) {
        GroupMembersSheet(
            viewModel = viewModel,
            onOpenUser = { userId ->
                showMembers = false
                onOpenProfile?.invoke(userId)
            },
            onDismiss = { showMembers = false },
        )
    }
}

private val GridOuter = 28.dp
private val GridInner = 6.dp

/** Прижимает элемент к следующему: из зазора LazyColumn (8 dp) остаётся 2 dp, как между сегментами группы. */
private fun Modifier.pullUp(by: Dp = 6.dp): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val cut = by.roundToPx().coerceAtMost(p.height)
    layout(p.width, p.height - cut) { p.place(0, 0) }
}

/** Сегмент общей группы: форма зависит от места (крайние углы крупные, внутренние мелкие), зазор между сегментами 2 dp. */
@Composable
private fun GroupSegment(index: Int, count: Int, content: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().then(if (index == count - 1) Modifier else Modifier.pullUp()),
        shape = segmentShape(index, count),
        color = plateColor(PlateArea.Settings),
    ) { content() }
}

/** Строки вкладки одной соединённой группой; каждая появляется при прокрутке так же, как строки чатов. */
private fun LazyListScope.groupItems(
    count: Int,
    listState: LazyListState,
    tabSwitch: LongArray,
    key: (Int) -> String,
    content: @Composable (Int) -> Unit,
) {
    repeat(count) { i ->
        item(key = key(i)) {
            Box(Modifier.lazyItemAppear(listState, key(i)).animateItem()) {
                TabEnter(i, tabSwitch) { GroupSegment(i, count) { content(i) } }
            }
        }
    }
}

private fun gridShape(row: Int, col: Int, rowSize: Int, rows: Int, lastRowSize: Int): RoundedCornerShape {
    val startMost = col == 0
    val endMost = col == 2 || col == rowSize - 1
    val top = row == 0
    // Плитка над неполным последним рядом тоже «нижняя» в своей колонке.
    val bottomMost = row == rows - 1 || (row == rows - 2 && col >= lastRowSize)
    return RoundedCornerShape(
        topStart = if (top && startMost) GridOuter else GridInner,
        topEnd = if (top && endMost) GridOuter else GridInner,
        bottomStart = if (bottomMost && startMost) GridOuter else GridInner,
        bottomEnd = if (bottomMost && endMost) GridOuter else GridInner,
    )
}

/** Сетка медиа по три в ряд как одна соединённая группа: зазоры 2 dp, крупные скругления только по внешнему контуру. */
private fun LazyListScope.mediaGrid(
    list: List<MessageItem>,
    listState: LazyListState,
    tabSwitch: LongArray,
    tile: @Composable (MessageItem, Shape, Modifier) -> Unit,
) {
    val rows = list.chunked(3)
    rows.forEachIndexed { r, chunk ->
        val k = "m${chunk.first().id}"
        item(key = k) {
            Box(
                Modifier
                    .lazyItemAppear(listState, k)
                    .animateItem()
                    .then(if (r == rows.lastIndex) Modifier else Modifier.pullUp()),
            ) {
                TabEnter(r, tabSwitch) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        chunk.forEachIndexed { c, message ->
                            tile(message, gridShape(r, c, chunk.size, rows.size, rows.last().size), Modifier.weight(1f).aspectRatio(1f))
                        }
                        repeat(3 - chunk.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

private fun actionsFor(
    details: ProfileDetails,
    context: Context,
    onOpenChat: () -> Unit,
    onCall: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onEdit: () -> Unit,
    onAdmin: (() -> Unit)? = null,
    onBlock: () -> Unit,
    onLeave: () -> Unit,
): List<ProfileAction> {
    val edit = ProfileAction(Icons.Filled.Edit, tr("Изменить"), onClick = onEdit)
    val manage = if (onAdmin != null && details.canEdit) {
        listOf(ProfileAction(Icons.Filled.AdminPanelSettings, tr("Управление"), onClick = onAdmin))
    } else emptyList()
    val dial = {
        val phone = details.phone
        if (phone == null) {
            Toast.makeText(context, tr("Номер телефона скрыт"), Toast.LENGTH_SHORT).show()
        } else {
            try {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, tr("Нет приложения для звонков"), Toast.LENGTH_SHORT).show()
            }
        }
    }
    val sound = ProfileAction(
        if (details.muted) Icons.Filled.NotificationsOff else Icons.Filled.Notifications,
        "Звук",
        onClick = onToggleMute,
    )
    val share = {
        details.link?.let { link ->
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "https://$link")
            context.startActivity(Intent.createChooser(send, null))
        } ?: Toast.makeText(context, tr("У канала нет публичной ссылки"), Toast.LENGTH_SHORT).show()
    }
    return when (details.kind) {
        ProfileKind.USER, ProfileKind.BOT -> if (details.isSelf) listOf(
            ProfileAction(Icons.Filled.Bookmark, tr("Заметки"), onClick = onOpenChat),
            edit,
        ) else listOf(
            ProfileAction(Icons.Filled.ChatBubble, tr("Чат"), onClick = onOpenChat),
            ProfileAction(Icons.Filled.Call, tr("Звонок")) { if (details.kind == ProfileKind.BOT) dial() else onCall(false) },
            ProfileAction(Icons.Filled.Videocam, tr("Видео")) { if (details.kind == ProfileKind.BOT) dial() else onCall(true) },
            sound,
        ) + (if (details.canEdit) listOf(edit) else emptyList()) + ProfileAction(
            Icons.Filled.Block,
            if (details.blocked) tr("Разблокировать") else tr("Заблокировать"),
            danger = !details.blocked,
            onClick = onBlock,
        )
        ProfileKind.GROUP -> listOf(
            ProfileAction(Icons.Filled.ChatBubble, tr("Чат"), onClick = onOpenChat),
            sound,
        ) + (if (details.canEdit) listOf(edit) else emptyList()) + manage +
                ProfileAction(Icons.AutoMirrored.Filled.ExitToApp, tr("Покинуть"), danger = true, onClick = onLeave)
        ProfileKind.CHANNEL -> listOf(
            sound,
            ProfileAction(Icons.Filled.Share, tr("Ссылка"), onClick = share),
        ) + (if (details.canEdit) listOf(edit) else emptyList()) + manage +
                ProfileAction(Icons.AutoMirrored.Filled.ExitToApp, tr("Покинуть"), danger = true, onClick = onLeave)
        ProfileKind.OTHER -> listOf(ProfileAction(Icons.Filled.ChatBubble, tr("Чат"), onClick = onOpenChat))
    }
}

@Composable
private fun ProfileHeader(
    details: ProfileDetails,
    viewModel: ProfileViewModel,
    listState: LazyListState,
    entered: Boolean,
    onAvatarClick: () -> Unit,
    onAvatarLongClick: () -> Unit,
    onMembersClick: (() -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .animateContentSize()
            // Параллакс: при прокрутке шапка уходит медленнее и затухает.
            .graphicsLayer {
                val offset = if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 600f
                val progress = (offset / 500f).coerceIn(0f, 1f)
                alpha = 1f - progress * 0.85f
                scaleX = 1f - progress * 0.08f
                scaleY = 1f - progress * 0.08f
                translationY = offset * 0.35f
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val banner = if (details.kind == ProfileKind.USER) LocalYougramBanners.current[details.id] else null
        val custom = LocalOwnCustomBanner.current?.takeIf { details.kind == ProfileKind.USER && it.userId == details.id }
        if (banner != null || custom != null) {
            // Баннер видят только пользователи Yougram; аватар наполовину заходит на него.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                if (custom != null) {
                    CustomBannerImage(custom.version, Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(28.dp)).fadeInOnce(500))
                } else if (banner != null) {
                    ProfileBanner(banner, Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(28.dp)).fadeInOnce(500))
                }
                Box(
                    Modifier
                        .padding(top = 90.dp)
                        .popIn(entered),
                ) {
                    FileAvatar(
                        title = details.title,
                        fileId = details.avatarFileId,
                        fileState = viewModel::fileState,
                        modifier = Modifier.combinedClickable(
                            onClickLabel = "Открыть аватар",
                            onLongClickLabel = "Сохранить аватар",
                            onLongClick = onAvatarLongClick,
                            onClick = onAvatarClick,
                        ),
                        size = 108.dp,
                        borderWidth = 4.dp,
                        borderColor = MaterialTheme.colorScheme.surface,
                    )
                }
            }
        } else {
            // Без баннера: аватар в «цветочном» ореоле контейнера primary.
            Box(
                Modifier.popIn(entered),
                contentAlignment = Alignment.Center,
            ) {
                // Аватар целиком заполняет «звезду», без ореола вокруг.
                FileAvatar(
                    title = details.title,
                    fileId = details.avatarFileId,
                    fileState = viewModel::fileState,
                    modifier = Modifier.combinedClickable(
                        onClickLabel = "Открыть аватар",
                        onLongClickLabel = "Сохранить аватар",
                        onLongClick = onAvatarLongClick,
                        onClick = onAvatarClick,
                    ),
                    size = 132.dp,
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(
                details.title,
                style = MaterialTheme.typography.headlineMediumEmphasized.copy(
                    fontFamily = app.yougram.core.ui.theme.roundedFamilyFor(details.title),
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            YougramBadge(details.chatId, Modifier.padding(start = 6.dp), size = 20.dp)
        }
        // Статус («в сети», «был(а) недавно») плавно сменяется без скачка.
        // Статус — тональная пилюля: для групп/каналов нажимаемая (открывает участников).
        Crossfade(details.subtitle, label = "subtitle") { subtitle ->
            if (subtitle.isNotEmpty()) {
                val clickable = onMembersClick != null
                Surface(
                    onClick = { onMembersClick?.invoke() },
                    enabled = clickable,
                    shape = CircleShape,
                    color = if (clickable) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (clickable) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

/**
 * Действия: связанная группа кнопок (M3 Expressive connected button group) — плитки «иконка + подпись»
 * стыкуются в один ряд: внешние углы крупные, внутренние (между соседями) маленькие, зазор 2dp.
 * «Покинуть» подсвечено как опасное.
 */
@Composable
private fun ActionsGroup(actions: List<ProfileAction>) {
    val scheme = MaterialTheme.colorScheme
    val outer = 28.dp
    val inner = 6.dp
    val pressedCorner = 36.dp
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        actions.forEachIndexed { index, action ->
            val danger = action.danger
            val first = index == 0
            val last = index == actions.lastIndex
            // Первое (главное) действие — акцентное, остальные — тональные.
            val container = when {
                danger -> scheme.errorContainer
                first && actions.size > 1 -> scheme.primaryContainer
                else -> scheme.secondaryContainer
            }
            val content = when {
                danger -> scheme.onErrorContainer
                first && actions.size > 1 -> scheme.onPrimaryContainer
                else -> scheme.onSecondaryContainer
            }
            // Expressive: при нажатии плитка «округляется» пружиной и возвращается обратно.
            val source = remember { MutableInteractionSource() }
            val pressed by source.collectIsPressedAsState()
            val start by animateDpAsState(if (pressed) pressedCorner else if (first) outer else inner, spec, label = "corner-start")
            val end by animateDpAsState(if (pressed) pressedCorner else if (last) outer else inner, spec, label = "corner-end")
            val shape = RoundedCornerShape(
                topStart = start.coerceAtLeast(0.dp),
                bottomStart = start.coerceAtLeast(0.dp),
                topEnd = end.coerceAtLeast(0.dp),
                bottomEnd = end.coerceAtLeast(0.dp),
            )
            Surface(
                onClick = action.onClick,
                modifier = Modifier.weight(1f).heightIn(min = 80.dp),
                shape = shape,
                color = container,
                contentColor = content,
                interactionSource = source,
            ) {
                Column(
                    Modifier.padding(horizontal = 4.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                ) {
                    Icon(action.icon, contentDescription = null, modifier = Modifier.size(26.dp))
                    Text(action.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun InfoGroup(
    details: ProfileDetails,
    context: Context,
    onDossier: () -> Unit,
    onMembers: (() -> Unit)? = null,
    onPersonalChat: ((chatId: Long) -> Unit)? = null,
) {
    val isUser = details.kind == ProfileKind.USER || details.kind == ProfileKind.BOT
    val hideOwn = details.isSelf && app.yougram.core.ui.rememberOwnContactsHidden()
    val others = if (hideOwn) "" else details.otherUsernames.joinToString(", ") { "@$it" }
    val isGroupOrChannel = details.kind == ProfileKind.GROUP || details.kind == ProfileKind.CHANNEL
    val rows = buildList {
        details.phone?.let {
            if (hideOwn) add(InfoRowData(app.yougram.core.ui.OWN_PHONE_MASK, "Телефон", Icons.Filled.Phone, null, false))
            else add(InfoRowData(it, "Телефон", Icons.Filled.Phone, null, true))
        }
        if (isUser) {
            details.username?.let {
                val label = tr("Имя пользователя") + if (others.isNotEmpty()) tr(" · также {0}", others) else ""
                if (hideOwn) add(InfoRowData(app.yougram.core.ui.OWN_USERNAME_MASK, label, Icons.Filled.AlternateEmail, null, false))
                else add(InfoRowData("@$it", label, Icons.Filled.AlternateEmail, Icons.Filled.QrCode2, true))
            }
        } else {
            details.link?.let {
                val label = tr("Ссылка-приглашение") + if (others.isNotEmpty()) tr(" · также {0}", others) else ""
                add(InfoRowData(it, label, Icons.Filled.Link, Icons.Filled.QrCode2, true))
            }
        }
        add(InfoRowData(details.id.toString(), "ID", Icons.Filled.Tag, null, true))
    }
    val showDossierRow = details.kind == ProfileKind.USER
    SectionLabel(if (isUser) "О пользователе" else "Информация")
    SettingGroup {
        if (isGroupOrChannel && onMembers != null) {
            item {
                SettingRow(
                    title = tr("Участники"),
                    subtitle = details.subtitle,
                    icon = Icons.Filled.Group,
                    onClick = onMembers,
                )
            }
        }
        if (details.description.isNotEmpty()) {
            item { DescriptionRow(label = if (isUser) "О себе" else "Описание", text = details.description) }
        }
        rows.forEach { row ->
            item {
                SettingRow(
                    title = row.value,
                    subtitle = row.label,
                    icon = row.icon,
                    onClick = if (row.copyable) ({ copyText(context, row.value) }) else null,
                    trailing = row.trailing?.let { icon ->
                        { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    },
                )
            }
        }
        if (isUser && details.personalChatTitle != null) {
            item {
                SettingRow(
                    title = details.personalChatTitle,
                    subtitle = tr("Личный канал"),
                    icon = Icons.Filled.Campaign,
                    onClick = onPersonalChat?.let { open -> { open(details.personalChatId) } },
                )
            }
        }
        if (showDossierRow) {
            item { SettingRow(title = "Досье", subtitle = "Всё, что известно клиенту об этом контакте", icon = Icons.Filled.Badge, onClick = onDossier) }
        }
    }
}

/**
 * Описание: сначала кратко (3 строки), если текст длиннее — пилюля «Подробнее». Текст раскрывается плавно
 * (пружина по высоте), стрелка в пилюле поворачивается, подпись меняется «Подробнее» ⇄ «Свернуть».
 */
@Composable
private fun DescriptionRow(label: String, text: String) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember(text) { mutableStateOf(false) }
    // Переполнение определяем в свёрнутом виде и запоминаем, чтобы кнопка не пропадала после раскрытия.
    var overflows by remember(text) { mutableStateOf(false) }
    val arrow by animateFloatAsState(
        if (expanded) 180f else 0f,
        MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "descArrow",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        SettingIconTile(Icons.Filled.Info)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                tr(label),
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = scheme.primary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
            )
            if (overflows) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    onClick = { expanded = !expanded },
                    shape = CircleShape,
                    color = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                ) {
                    Row(
                        Modifier.padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Crossfade(expanded, label = "descLabel") { open ->
                            Text(
                                if (open) tr("Свернуть") else tr("Подробнее"),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        Icon(
                            Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.padding(start = 2.dp).size(20.dp).rotate(arrow),
                        )
                    }
                }
            }
        }
    }
}

private class InfoRowData(val value: String, val label: String, val icon: ImageVector, val trailing: ImageVector?, val copyable: Boolean)

/** Удалённые сообщения из архива шпиона. */
@Composable
private fun DeletedGroup(messages: List<MessageItem>) {
    val format = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    SettingGroup {
        messages.take(100).forEach { message ->
            item {
                SettingRow(
                    title = message.text.ifEmpty { message.summary }.ifEmpty { "Сообщение" },
                    subtitle = format.format(Date(message.date * 1000L)) + if (message.isOutgoing) " · вы" else "",
                )
            }
        }
    }
}

/** Вкладки общих материалов: «Медиа / Файлы / Ссылки / Удалённые» в связанной группе кнопок. */
@Composable
private fun TabSwitcher(selected: ProfileTab, onSelect: (ProfileTab) -> Unit) {
    ConnectedChoiceGroup(
        options = ProfileTab.entries,
        selected = selected,
        label = { it.label },
        onSelect = onSelect,
    )
}

@Composable
private fun EmptyHint(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(72.dp)
                .clip(MaterialShapes.Cookie6Sided.toShape())
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Inbox,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(32.dp),
            )
        }
        Text("Пока ничего нет", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MediaThumb(
    media: MediaItem,
    viewModel: ProfileViewModel,
    modifier: Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    onClick: () -> Unit,
) {
    val previewId = media.previewFileId
    val preview by remember(previewId) {
        previewId?.let(viewModel::fileState) ?: flowOf(FileState())
    }.collectAsState(FileState())
    LaunchedEffect(previewId) { previewId?.let { viewModel.download(it, 8) } }
    val mini = remember(media.miniThumb) {
        media.miniThumb?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    val bitmap = rememberFileBitmap(preview.path, 512)
    val bitmapAlpha by animateFloatAsState(if (bitmap != null) 1f else 0f, tween(300), label = "thumbAlpha")
    Box(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        mini?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        bitmap?.let { Image(it, null, Modifier.fillMaxSize().graphicsLayer { alpha = bitmapAlpha }, contentScale = ContentScale.Crop) }
        if (media.kind != MediaKind.PHOTO) {
            Box(
                Modifier.size(32.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/**
 * Появление элемента вкладки после её смены: выезжает по направлению переключения, проявляется и чуть
 * увеличивается; ряды идут каскадом. Элементы, что попали в композицию позже (прокрутка), стоят сразу.
 * [switch]: [0] — момент смены вкладки, [1] — направление.
 */
@Composable
private fun TabEnter(index: Int, switch: LongArray, content: @Composable () -> Unit) {
    val fresh = remember { System.currentTimeMillis() - switch[0] < 600L }
    val dir = remember { switch[1].toFloat() }
    val progress = remember { Animatable(if (fresh) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(minOf(index, 8) * 35L)
            progress.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
        }
    }
    Box(
        Modifier.graphicsLayer {
            val p = progress.value
            alpha = p.coerceIn(0f, 1f)
            translationX = (1f - p) * dir * 48.dp.toPx()
            val scale = 0.94f + 0.06f * p
            scaleX = scale
            scaleY = scale
        },
    ) { content() }
}

/** Секция выезжает снизу с затуханием; [index] задаёт каскад. При [skip] показывается сразу. */
@Composable
private fun Appear(index: Int, skip: Boolean, content: @Composable () -> Unit) {
    val progress = remember { Animatable(if (skip) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(index * 60L)
            progress.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow))
        }
    }
    Box(
        Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 32.dp.toPx()
        },
    ) { content() }
}

/** Пружинное «вылетание» аватара из уменьшенного состояния. */
@Composable
private fun Modifier.popIn(skip: Boolean): Modifier {
    val scale = remember { Animatable(if (skip) 1f else 0.6f) }
    LaunchedEffect(Unit) {
        if (scale.value < 1f) scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
    }
    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        alpha = ((scale.value - 0.6f) / 0.25f).coerceIn(0f, 1f)
    }
}

/** Один раз плавно проявляет элемент при первом появлении. */
@Composable
private fun Modifier.fadeInOnce(durationMs: Int): Modifier {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) { alpha.animateTo(1f, tween(durationMs)) }
    return this.graphicsLayer { this.alpha = alpha.value }
}

private fun Modifier.clip4(): Modifier = this.then(Modifier.clip(RoundedCornerShape(16.dp)))

@Composable
private fun FileRow(media: MediaItem, context: Context, viewModel: ProfileViewModel) {
    val full by remember(media.fileId) { viewModel.fileState(media.fileId) }.collectAsState(FileState())
    var pendingOpen by remember { mutableStateOf(false) }
    var playerPath by remember { mutableStateOf<String?>(null) }
    val inApp = app.yougram.feature.chat.ui.isInAppPlayable(media)
    fun open(path: String) {
        if (inApp) playerPath = path
        else app.yougram.feature.chat.ui.openFile(context, path, media.mimeType)
    }
    LaunchedEffect(pendingOpen, full.path) {
        val path = full.path
        if (pendingOpen && path != null) {
            pendingOpen = false
            open(path)
        }
    }
    playerPath?.let { p ->
        app.yougram.feature.chat.ui.VideoViewerDialog(
            path = p,
            onDismiss = { playerPath = null },
            onError = {
                playerPath = null
                app.yougram.feature.chat.ui.openFile(context, p, media.mimeType)
            },
        )
    }
    SettingRow(
        title = media.name.ifEmpty { media.kind.label },
        subtitle = if (full.active) "Загрузка…" else Formatter.formatShortFileSize(context, media.size),
        icon = Icons.Filled.Description,
        onClick = {
            val path = full.path
            if (path != null) {
                open(path)
            } else {
                pendingOpen = true
                if (!full.active) viewModel.download(media.fileId, 16)
            }
        },
    )
}

/** Полоска с музыкой профиля под кнопками: тап — играть/пауза, стрелка — вкладка «Музыка». */
@Composable
private fun ProfileMusicStrip(media: MediaItem, viewModel: ProfileViewModel, onOpenAll: () -> Unit) {
    val full by remember(media.fileId) { viewModel.fileState(media.fileId) }.collectAsState(FileState())
    val current by app.yougram.feature.chat.ui.AudioPlayback.current.collectAsState()
    val playing by app.yougram.feature.chat.ui.AudioPlayback.playing.collectAsState()
    val isPlaying = current == media.fileId && playing
    val scheme = MaterialTheme.colorScheme
    val title = listOf(media.name.ifBlank { "Аудио" }, media.artist).filter { it.isNotBlank() }.joinToString(" — ")

    Surface(
        onClick = {
            val path = full.path
            when {
                path != null -> app.yougram.feature.chat.ui.AudioPlayback.toggle(media.fileId, path)
                !full.active -> viewModel.download(media.fileId, 16)
            }
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = scheme.tertiaryContainer,
        contentColor = scheme.onTertiaryContainer,
    ) {
        Row(
            Modifier.padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Иконка в «цветочной» плитке; при игре форма меняется (в духе Expressive).
            Box(
                Modifier
                    .size(44.dp)
                    .clip((if (isPlaying) MaterialShapes.Cookie9Sided else MaterialShapes.Cookie6Sided).toShape())
                    .background(scheme.tertiary),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    full.active -> LoadingIndicator(Modifier.size(22.dp))
                    else -> Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.MusicNote,
                        contentDescription = if (isPlaying) "Пауза" else "Музыка профиля",
                        tint = scheme.onTertiary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onOpenAll) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = tr("Вся музыка"))
            }
        }
    }
}

@Composable
private fun MusicRow(media: MediaItem, viewModel: ProfileViewModel) {
    val full by remember(media.fileId) { viewModel.fileState(media.fileId) }.collectAsState(FileState())
    app.yougram.feature.chat.ui.AudioFileRow(media, full, Modifier.fillMaxWidth()) {
        viewModel.download(media.fileId, 16)
    }
}

@Composable
private fun LinkRow(message: MessageItem, context: Context) {
    val openLink = LocalOpenLink.current
    val url = UrlRegex.find(message.text)?.value.orEmpty()
    val rest = message.text.replace(url, "").trim()
    SettingRow(
        title = url,
        subtitle = rest.ifEmpty { null },
        onClick = { openLink(url) },
    )
}

private fun copyText(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("", text))
    Toast.makeText(context, tr("Скопировано"), Toast.LENGTH_SHORT).show()
}

private fun openUrl(context: Context, url: String) {
    val full = if (url.startsWith("http", ignoreCase = true)) url else "https://$url"
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(full)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, tr("Нет приложения для открытия ссылки"), Toast.LENGTH_SHORT).show()
    }
}

/** Видео из профиля: скачивает файл и открывает во встроенном проигрывателе. */
@Composable
private fun ProfileVideoDialog(media: MediaItem, viewModel: ProfileViewModel, onDismiss: () -> Unit) {
    val full by remember(media.fileId) { viewModel.fileState(media.fileId) }.collectAsState(FileState())
    LaunchedEffect(media.fileId) { viewModel.download(media.fileId, 32) }
    val path = full.path
    if (path != null) {
        app.yougram.feature.chat.ui.VideoViewerDialog(path, onDismiss)
    } else {
        androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
            Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) { LoadingIndicator(contained = true) }
        }
    }
}

/** Подарки профиля: горизонтальная лента карточек; тап по карточке — подробности. */
@Composable
private fun GiftsSection(gifts: ProfileGifts, viewModel: ProfileViewModel) {
    var selected by remember { mutableStateOf<ProfileGift?>(null) }
    SectionLabel(tr("Подарки · {0}", gifts.total))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = plateColor(PlateArea.Settings),
    ) {
        LazyRow(
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // receivedGiftId в TDLib может быть пустым (чужие профили, каналы) — ключ должен быть уникальным в любом случае.
            itemsIndexed(gifts.items, key = { index, gift -> "$index:${gift.id}" }) { _, gift ->
                GiftCard(gift, viewModel, onClick = { selected = gift })
            }
        }
    }
    selected?.let { gift -> GiftDialog(gift, onDismiss = { selected = null }) }
}

@Composable
private fun GiftCard(gift: ProfileGift, viewModel: ProfileViewModel, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val hasBackdrop = gift.backdropCenter != 0 || gift.backdropEdge != 0
    val center = Color(0xFF000000.toInt() or gift.backdropCenter)
    val edge = Color(0xFF000000.toInt() or gift.backdropEdge)
    val onBackdrop = if (hasBackdrop) (if (center.luminance() < 0.5f) Color.White else Color.Black) else scheme.onSurface
    Box(
        Modifier
            .size(width = 104.dp, height = 124.dp)
            .clip(shape)
            .background(
                if (hasBackdrop) Brush.radialGradient(listOf(center, edge))
                else Brush.linearGradient(listOf(scheme.surfaceContainerHighest, scheme.surfaceContainerHighest)),
            )
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
    ) {
        GiftSticker(gift, viewModel, Modifier.align(Alignment.TopCenter).padding(top = 10.dp).size(72.dp))
        if (gift.pinned) {
            Icon(
                Icons.Filled.PushPin,
                contentDescription = null,
                tint = onBackdrop.copy(alpha = 0.8f),
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp).size(14.dp),
            )
        }
        Text(
            when {
                gift.isUpgraded && gift.number > 0 -> "#${gift.number}"
                gift.starCount > 0 -> "★ ${gift.starCount}"
                else -> ""
            },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = onBackdrop,
            maxLines = 1,
        )
    }
}

/** Стикер подарка: анимированный (.tgs / .webm), статичный или миниатюра, пока файл не скачан. */
@Composable
private fun GiftSticker(gift: ProfileGift, viewModel: ProfileViewModel, modifier: Modifier) {
    val sticker = gift.sticker
    val full by remember(sticker.fileId) { viewModel.fileState(sticker.fileId) }.collectAsState(FileState())
    val thumbId = sticker.thumbFileId
    val thumb by remember(thumbId) { thumbId?.let(viewModel::fileState) ?: kotlinx.coroutines.flow.flowOf(FileState()) }.collectAsState(FileState())
    LaunchedEffect(sticker.fileId) { viewModel.download(sticker.fileId, 8) }
    LaunchedEffect(thumbId) { thumbId?.let { viewModel.download(it, 8) } }
    val lowTier = app.yougram.core.ui.rememberDeviceTier() == app.yougram.core.ui.DeviceTier.Low
    val path = full.path
    val thumbBitmap = rememberFileBitmap(thumb.path, 256)
    val staticBitmap = if (sticker.format == StickerFmt.STATIC) rememberFileBitmap(path, 256) else null
    var animReady by remember(path) { mutableStateOf(false) }
    Box(modifier, contentAlignment = Alignment.Center) {
        val fallback = staticBitmap ?: thumbBitmap
        when {
            path != null && sticker.format == StickerFmt.TGS && !lowTier -> {
                if (!animReady) fallback?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                TgsSticker(path, Modifier.fillMaxSize(), onReady = { animReady = true })
            }
            path != null && sticker.format == StickerFmt.WEBM && !lowTier -> {
                if (!animReady) fallback?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                LoopingVideo(path, Modifier.fillMaxSize(), crop = false, onReady = { animReady = true })
            }
            fallback != null -> Image(fallback, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            else -> LoadingIndicator(Modifier.size(24.dp))
        }
    }
}

@Composable
private fun GiftDialog(gift: ProfileGift, onDismiss: () -> Unit) {
    val format = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val lines = buildList {
        if (gift.isUpgraded && gift.number > 0) {
            add(if (gift.totalCount > 0) tr("Номер: {0} из {1}", gift.number, gift.totalCount) else tr("Номер: {0}", gift.number))
        }
        if (gift.starCount > 0) add(tr("Стоимость: {0} ★", gift.starCount))
        if (gift.date > 0) add(tr("Получен: {0}", format.format(Date(gift.date * 1000L))))
        if (gift.text.isNotBlank()) add("«${gift.text}»")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(gift.title.ifBlank { tr("Подарок") }) },
        text = { Text(lines.joinToString("\n")) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )
}