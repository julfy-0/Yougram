@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.profile.ui

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.customActions
import app.yougram.core.ui.theme.selectionInk
import app.yougram.core.ui.theme.selectionFill
import app.yougram.core.ui.lazyItemAppear
import app.yougram.core.ui.motionBlurVertical
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.glass.plateColor
import app.yougram.feature.settings.component.segmentShape
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.Block
import app.yougram.feature.chat.data.ProfileGift
import app.yougram.feature.chat.data.ProfileGifts
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import app.yougram.core.i18n.tr
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Folder
import app.yougram.core.ui.component.EmptyPanel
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
import app.yougram.feature.chat.ui.longPressFirst
import app.yougram.feature.chat.ui.MessageScrollGuard
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.input.nestedscroll.nestedScroll
import app.yougram.feature.chat.ui.profileLinkActions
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ChevronRight
import app.yougram.feature.settings.component.SettingIconTile
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import app.yougram.feature.chat.ui.saveToGallery

private enum class ProfileTab(val label: String, val icon: ImageVector, val empty: String) {
    MEDIA("Медиа", Icons.Filled.PhotoLibrary, "Здесь появятся общие фото и видео"),
    FILES("Файлы", Icons.Filled.Folder, "Общих файлов пока нет"),
    MUSIC("Музыка", Icons.Filled.MusicNote, "В переписке пока нет музыки"),
    LINKS("Ссылки", Icons.Filled.Link, "Здесь появятся ссылки из переписки"),
    DELETED("Архив", Icons.Filled.Inbox, "В архиве пока нет сообщений"),
}

private val UrlRegex = Regex("""(https?://|tg://|(?:t|telegram)\.me/|telegram\.dog/)[^\s<>"']+""", RegexOption.IGNORE_CASE)

/** Первая ссылка сообщения: ссылки Telegram в приоритете (откроются прямо в клиенте), затем любая из текста, затем спрятанная за словом. */
private fun primaryUrl(message: MessageItem): String {
    val fromText = UrlRegex.findAll(message.text).map { it.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}', '»', '\u2026') }.toList()
    val hidden = message.links.map { it.url }
    val all = fromText + hidden
    return all.firstOrNull { app.yougram.core.ui.component.isTelegramUrl(app.yougram.core.ui.component.normalizeUrl(it)) }
        ?: all.firstOrNull().orEmpty()
}

private val MediaKinds = setOf(MediaKind.PHOTO, MediaKind.VIDEO, MediaKind.ANIMATION, MediaKind.VIDEO_NOTE)

private val ActionsGap = 2.dp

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
    onOpenMessage: ((Long, Long) -> Unit)? = null,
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
    var tab by androidx.compose.runtime.saveable.rememberSaveable(viewModel) { mutableStateOf(ProfileTab.MEDIA) }
    LaunchedEffect(tab, viewModel) {
        if (tab == ProfileTab.FILES && state.documents.next == null && !state.documents.failed) {
            viewModel.loadDocuments()
        }
    }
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
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose {
        // Голосовое или кружок из чата продолжают играть под мини-плеером.
        if (app.yougram.feature.chat.ui.AudioPlayback.sourceChat == null) app.yougram.feature.chat.ui.AudioPlayback.stop()
    } }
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
    val scrollGuard = remember(listState) { MessageScrollGuard { listState.isScrollInProgress } }
    val selection = remember(viewModel, tab, state.documents.query) { SharedSelection(scrollGuard) }
    val chosen = selection.target
    androidx.activity.compose.BackHandler(enabled = chosen != null) { selection.target = null }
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

    val allActions = if (details == null) emptyList() else actionsFor(
        details, context, onOpenChat, startCall, viewModel::toggleMute, { showEdit = true },
        onAdmin = onOpenAdmin?.let { open -> { open(details.chatId) } },
        onBlock = { if (details.blocked) viewModel.toggleBlock() else confirmBlock = true },
        onLeave = { confirmLeave = true },
    )
    val actions = allActions.filterNot { it.danger || it.icon == Icons.Filled.Block }.take(4)
    val more = if (app.yougram.plugin.PluginUi.PROFILE_ACTIONS in app.yougram.plugin.rememberPluginHiddenSet()) emptyList() else allActions - actions.toSet()
    var menu by remember(viewModel) { mutableStateOf(false) }
    var gallery by remember(viewModel) { mutableStateOf(false) }
    var sendingGift by remember(viewModel) { mutableStateOf(false) }
    if (sendingGift && details?.kind == ProfileKind.USER) {
        app.yougram.feature.settings.telegram.GiftCatalogSheet(
            viewModel.giftRepository, details.id, details.title,
            onBack = { sendingGift = false }, onDismiss = { sendingGift = false },
            onOpenChat = { onOpenChat() },
        )
    }
    if (gallery) AllGifts(state, viewModel) { gallery = false }
    SystemBarsGlass(
        Modifier.fillMaxSize(),
        background = if (overlay) Color.Transparent else MaterialTheme.colorScheme.background,
        overlay = actions@{ backdrop ->
            if (chosen != null && onOpenMessage != null) {
                val scheme = MaterialTheme.colorScheme
                Row(Modifier.fillMaxWidth().padding(top = topInset + 4.dp).padding(horizontal = 12.dp)
                    .background(scheme.surfaceContainerHigh, CircleShape).heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.IconButton(onClick = { selection.target = null }) {
                        Icon(Icons.Filled.Close, tr("Снять выделение"), tint = scheme.onSurface)
                    }
                    Text("1", style = MaterialTheme.typography.titleLarge, color = scheme.selectionInk)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        selection.target = null
                        onOpenMessage(chosen.first, chosen.second)
                    }, modifier = Modifier.padding(end = 4.dp).background(scheme.selectionFill, CircleShape)) {
                        Icon(Icons.Filled.Forum, null, Modifier.size(20.dp), tint = scheme.selectionInk)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Открыть в чате"), color = scheme.selectionInk, maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
                return@actions
            }
            // Кнопка «закрыть профиль» — со стеклом: размывает содержимое профиля под собой.
            val base = LocalGlass.current
            val btnGlass = remember(base) { base.copy(blurRadius = maxOf(base.blurRadius, 24f), opacity = 0.45f) }
            if (details != null) Box(
                Modifier.align(Alignment.TopEnd).padding(top = topInset + 4.dp, end = 8.dp),
            ) {
                Box(Modifier.size(48.dp).glass(backdrop, btnGlass, CircleShape)
                    .clickable { menu = true }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.MoreVert, tr("Ещё"), tint = MaterialTheme.colorScheme.onSurface)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, shape = RoundedCornerShape(22.dp)) {
                    if (details.kind == ProfileKind.USER) {
                        DropdownMenuItem(text = { Text(tr("Отправить подарок")) },
                            onClick = { menu = false; sendingGift = true })
                    }
                    DropdownMenuItem(text = { Text(tr("Скопировать ID")) },
                        onClick = { menu = false; copyText(context, details.id.toString()) })
                    if (state.avatars.isNotEmpty()) DropdownMenuItem(text = { Text(tr("Сохранить аватар")) },
                        onClick = { menu = false; saveAvatar() })
                    more.forEach { action ->
                        val ink = if (action.danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        DropdownMenuItem(text = { Text(action.label, color = ink) },
                            leadingIcon = { Icon(action.icon, null, tint = ink) },
                            onClick = { menu = false; action.onClick() })
                    }
                }
            }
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

            val media = remember(state.shared) { state.shared.filter { it.media?.kind in MediaKinds } }
            val documents = state.documents
            val files = remember(state.shared, documents.files, documents.query) {
                val query = documents.query.trim()
                val recent = state.shared.filter { item ->
                    val mediaItem = item.media
                    mediaItem?.kind == MediaKind.DOCUMENT &&
                        (mediaItem.name.contains(query, ignoreCase = true) || item.text.contains(query, ignoreCase = true))
                }
                mergeDocuments(documents.files, recent)
            }
            // Музыка профиля показывается полоской под кнопками действий, а во вкладке — остальное.
            val pinnedTrack = state.profileMusic.firstOrNull()
            val music = remember(state.shared, state.profileMusic) {
                (state.profileMusic + state.shared.mapNotNull { m -> m.media?.takeIf { it.kind == MediaKind.AUDIO } })
                    .distinctBy { it.fileId }
                    .filter { it.fileId != pinnedTrack?.fileId }
            }
            val links = remember(state.shared, state.sharedLinks) { (state.sharedLinks + state.shared).filter { it.links.isNotEmpty() || UrlRegex.containsMatchIn(it.text) }.distinctBy { it.id }.sortedByDescending { it.id } }
            val pluginHidden = app.yougram.plugin.rememberPluginHiddenSet()

            val openMembers: (() -> Unit)? = if (details.kind == ProfileKind.GROUP || details.kind == ProfileKind.CHANNEL) { { showMembers = true } } else null

            // Фото-баннер «как в TikTok»: на всю ширину, под статус-баром, внизу плавно уходит в фон.
            val ownCustom = LocalOwnCustomBanner.current?.takeIf { it.userId == details.id }
            val heroBanner = if (details.kind == ProfileKind.USER && ownCustom == null) LocalYougramBanners.current[details.id] else null
            val photoRepository = app.yougram.core.cloud.LocalPhotoBannerRepository.current
            val photosEnabled = photoRepository?.showPhotos?.collectAsState()?.value == true
            val ownPhotoId = photoRepository?.ownUserId?.collectAsState()?.value ?: 0L
            val showCloudPhotos = photosEnabled || (ownPhotoId != 0L && details.id == ownPhotoId)
            LaunchedEffect(photoRepository, showCloudPhotos, details.id, heroBanner?.isPhoto) {
                if (showCloudPhotos && heroBanner?.isPhoto == true) photoRepository?.request(details.id)
            }
            val heroPhoto = if (heroBanner?.isPhoto == true) app.yougram.core.cloud.LocalPhotoBanners.current[details.id] else null
            val heroHeight = (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp * 0.95f).coerceAtMost(460.dp)
            val heroSpace: Dp? = if (heroPhoto != null) (heroHeight * 0.72f - (topInset + 56.dp + 8.dp + 144.dp)).coerceAtLeast(0.dp) else null
            if (heroPhoto != null) {
                val fadeTo = MaterialTheme.colorScheme.background
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(heroHeight)
                        .graphicsLayer {
                            // Уезжает вверх медленнее списка и затухает, как шапка.
                            val h = heroHeight.toPx()
                            val offset = if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else h
                            translationY = -offset * 0.6f
                            alpha = 1f - (offset / h).coerceIn(0f, 1f) * 0.7f
                        },
                ) {
                    app.yougram.core.ui.component.PhotoBannerImage(heroPhoto, Modifier.fillMaxSize().fadeInOnce(500), alignment = Alignment.TopCenter)
                    Box(
                        Modifier.fillMaxSize().background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.35f),
                                0.16f to Color.Transparent,
                                0.50f to Color.Transparent,
                                0.80f to fadeTo.copy(alpha = 0.88f),
                                1f to fadeTo,
                            ),
                        ),
                    )
                }
            }

            // Контент не заходит под плавающую кнопку возврата даже с крупным шрифтом.
            LazyColumn(
                Modifier.fillMaxSize().nestedScroll(scrollGuard).padding(top = topInset + 56.dp)
                    .clip(RectangleShape).motionBlurVertical(),
                state = listState,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    bottom = bottomInset + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "header") { Box(Modifier.lazyItemAppear(listState, "header")) { Appear(0, entered.value) { ProfileHeader(details, viewModel, entered.value, onAvatarClick = { if (state.avatars.isNotEmpty()) showAvatars = true }, onAvatarLongClick = saveAvatar, onMembersClick = openMembers, heroSpace = heroSpace) } } }
                if (app.yougram.plugin.PluginUi.PROFILE_ACTIONS !in pluginHidden) {
                    item(key = "actions") { Box(Modifier.lazyItemAppear(listState, "actions")) { Appear(1, entered.value) { ActionsGroup(actions) } } }
                }
                if (details.kind == ProfileKind.USER && details.id > 0L && !details.isSelf) {
                    item(key = "send-gift") {
                        androidx.compose.material3.FilledTonalButton(
                            onClick = { sendingGift = true },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).heightIn(min = 50.dp),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Icon(Icons.Filled.CardGiftcard, null, Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(tr("Отправить подарок"))
                        }
                    }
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
                            Appear(2, entered.value) { GiftsSection(state.gifts, viewModel) { gallery = true } }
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
                    item(key = "tabs") { Box(Modifier.lazyItemAppear(listState, "tabs")) { Appear(3, entered.value) { TabSwitcher(tab, state.deleted.isNotEmpty(), selectTab) } } }
                }
                if (app.yougram.plugin.PluginUi.PROFILE_TABS !in pluginHidden) {
                    when {
                        state.sharedLoading && tab != ProfileTab.DELETED && tab != ProfileTab.FILES -> item(key = "loading") {
                            Box(Modifier.animateItem().fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                TabEnter(0, tabSwitch) { LoadingIndicator(Modifier.size(28.dp)) }
                            }
                        }
                        tab == ProfileTab.MEDIA -> {
                            if (media.isEmpty()) item(key = "empty-${tab.name}") { Box(Modifier.animateItem()) { TabEnter(0, tabSwitch) { EmptyPanel(tab.icon, tab.empty, Modifier.padding(top = 8.dp)) } } }
                            mediaGrid(media, listState, tabSwitch) { message, shape, mod ->
                                val item = message.media!!
                                SharedMessageActions(message, selection, onOpenMessage, mod) {
                                    MediaThumb(
                                        item, viewModel, Modifier.fillMaxSize(), shape = shape,
                                        onClick = { if (item.kind == MediaKind.PHOTO) photoViewer = item else videoViewer = item },
                                    )
                                }
                            }
                        }
                        tab == ProfileTab.FILES -> {
                            item(key = "document-search") {
                                OutlinedTextField(
                                    value = documents.query, onValueChange = viewModel::searchDocuments,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                    singleLine = true, shape = RoundedCornerShape(24.dp),
                                    placeholder = { Text("Поиск по файлам") },
                                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                                    trailingIcon = {
                                        if (documents.query.isNotEmpty()) {
                                            androidx.compose.material3.IconButton(onClick = { viewModel.searchDocuments("") }) {
                                                Icon(Icons.Filled.Close, tr("Очистить поиск"))
                                            }
                                        }
                                    },
                                )
                            }
                            groupItems(files.size, listState, tabSwitch, { "f${files[it].id}" }) {
                                val message = files[it]
                                SharedMessageActions(message, selection, onOpenMessage) {
                                    FileRow(message.media!!, context, viewModel)
                                }
                            }
                            item(key = "document-status") {
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    when {
                                        documents.failed -> TextButton(onClick = viewModel::loadDocuments) {
                                            Text("Не удалось загрузить файлы. Повторить")
                                        }
                                        documents.loading -> LoadingIndicator(Modifier.size(28.dp))
                                        documents.next != 0L -> LaunchedEffect(documents.next) { viewModel.loadDocuments() }
                                        files.isEmpty() -> EmptyPanel(tab.icon, if (documents.query.isBlank()) tab.empty else "Файлы не найдены")
                                    }
                                }
                            }
                        }
                        tab == ProfileTab.MUSIC -> {
                            if (music.isEmpty()) item(key = "empty-${tab.name}") { Box(Modifier.animateItem()) { TabEnter(0, tabSwitch) { EmptyPanel(tab.icon, tab.empty, Modifier.padding(top = 8.dp)) } } }
                            groupItems(music.size, listState, tabSwitch, { "mu${music[it].fileId}" }) {
                                val track = music[it]
                                val message = state.shared.firstOrNull { m -> m.media?.fileId == track.fileId }
                                SharedMessageActions(message, selection, onOpenMessage) { MusicRow(track, viewModel) }
                            }
                        }
                        tab == ProfileTab.LINKS -> {
                            if (links.isEmpty()) item(key = "empty-${tab.name}") { Box(Modifier.animateItem()) { TabEnter(0, tabSwitch) { EmptyPanel(tab.icon, tab.empty, Modifier.padding(top = 8.dp)) } } }
                            groupItems(links.size, listState, tabSwitch, { "l${links[it].id}" }) {
                                val message = links[it]
                                SharedMessageActions(message, selection, onOpenMessage) { LinkRow(message, context) }
                            }
                        }
                        else -> {
                            if (state.deleted.isEmpty()) item(key = "empty-${tab.name}") { Box(Modifier.animateItem()) { TabEnter(0, tabSwitch) { EmptyPanel(tab.icon, tab.empty, Modifier.padding(top = 8.dp)) } } }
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
    val sound = ProfileAction(
        if (details.muted) Icons.Filled.NotificationsOff else Icons.Filled.Notifications,
        tr("Звук"),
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
            ProfileAction(Icons.Filled.Forum, tr("Чат"), onClick = onOpenChat),
            *if (details.kind == ProfileKind.USER) arrayOf(
                ProfileAction(Icons.Filled.Call, tr("Звонок")) { onCall(false) },
                ProfileAction(Icons.Filled.Videocam, tr("Видео")) { onCall(true) },
            ) else emptyArray(),
            sound,
        ) + (if (details.canEdit) listOf(edit) else emptyList()) + ProfileAction(
            Icons.Filled.Block,
            if (details.blocked) tr("Разблокировать") else tr("Заблокировать"),
            danger = !details.blocked,
            onClick = onBlock,
        )
        ProfileKind.GROUP -> listOf(
            ProfileAction(Icons.Filled.Forum, tr("Чат"), onClick = onOpenChat),
            sound,
        ) + (if (details.canEdit) listOf(edit) else emptyList()) + manage +
                ProfileAction(Icons.AutoMirrored.Filled.ExitToApp, tr("Покинуть"), danger = true, onClick = onLeave)
        ProfileKind.CHANNEL -> listOf(
            sound,
            if (details.link != null) ProfileAction(Icons.Filled.Share, tr("Ссылка"), onClick = share)
            else ProfileAction(Icons.Filled.Forum, tr("Чат"), onClick = onOpenChat),
        ) + (if (details.canEdit) listOf(edit) else emptyList()) + manage +
                ProfileAction(Icons.AutoMirrored.Filled.ExitToApp, tr("Покинуть"), danger = true, onClick = onLeave)
        ProfileKind.OTHER -> listOf(ProfileAction(Icons.Filled.Forum, tr("Чат"), onClick = onOpenChat))
    }
}

@Composable
private fun ProfileHeader(
    details: ProfileDetails,
    viewModel: ProfileViewModel,
    entered: Boolean,
    onAvatarClick: () -> Unit,
    onAvatarLongClick: () -> Unit,
    onMembersClick: (() -> Unit)? = null,
    /** Не null — фото-баннер рисуется под всем экраном (hero); это отступ, чтобы аватар и имя легли на его нижнюю часть. */
    heroSpace: Dp? = null,
) {
    var enlarged by remember(details.id) { mutableStateOf(false) }
    val side by animateDpAsState(if (enlarged) 224.dp else 108.dp,
        MaterialTheme.motionScheme.defaultSpatialSpec(), label = "avatarSize")
    val corner by animateDpAsState(if (enlarged) 38.dp else 54.dp,
        MaterialTheme.motionScheme.defaultSpatialSpec(), label = "avatarShape")
    androidx.activity.compose.BackHandler(enlarged) { enlarged = false }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .animateContentSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val banner = if (details.kind == ProfileKind.USER) LocalYougramBanners.current[details.id] else null
        val custom = LocalOwnCustomBanner.current?.takeIf { details.kind == ProfileKind.USER && it.userId == details.id }
        if (heroSpace != null) Spacer(Modifier.height(heroSpace))
        if (heroSpace == null && (banner != null || custom != null)) {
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
                            onClick = { if (enlarged) { enlarged = false; onAvatarClick() } else enlarged = true },
                        ),
                        size = side,
                        borderWidth = 4.dp,
                        borderColor = MaterialTheme.colorScheme.surface,
                    )
                }
            }
        } else {
            Box(
                Modifier.popIn(entered),
                contentAlignment = Alignment.Center,
            ) {
                if (heroSpace == null) {
                    val frame = MaterialShapes.Cookie12Sided.toShape()
                    Box(Modifier.size(side + 22.dp).rotate(-8f).background(MaterialTheme.colorScheme.primaryContainer, frame))
                }
                FileAvatar(
                    title = details.title,
                    fileId = details.avatarFileId,
                    fileState = viewModel::fileState,
                    modifier = Modifier.combinedClickable(
                        onClickLabel = "Открыть аватар",
                        onLongClickLabel = "Сохранить аватар",
                        onLongClick = onAvatarLongClick,
                        onClick = { if (enlarged) { enlarged = false; onAvatarClick() } else enlarged = true },
                    ),
                    size = side,
                    shape = RoundedCornerShape(corner),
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
        if (details.subtitle.isNotBlank()) {
            Text(
                details.subtitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .then(if (onMembersClick != null) Modifier.clickable(onClick = onMembersClick) else Modifier)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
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
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val widths = actions.map { action ->
            val px = measurer.measure(action.label, style, maxLines = 1).size.width
            with(density) { (px.toDp() + 16.dp).coerceAtLeast(58.dp) }
        }
        // Группируем целые кнопки, когда увеличенный шрифт не помещается в одну строку.
        val rows = mutableListOf<MutableList<Int>>()
        var used = 0.dp
        for ((i, width) in widths.withIndex()) {
            if (rows.isEmpty() || used + width > maxWidth) {
                rows.add(mutableListOf())
                used = 0.dp
            }
            rows.last().add(i)
            used += width + ActionsGap
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (row in rows) {
                val extra = (this@BoxWithConstraints.maxWidth - row.fold(0.dp) { total, i -> total + widths[i] } -
                    ActionsGap * (row.size - 1)).coerceAtLeast(0.dp) / row.size
                val only = row.singleOrNull()?.let { actions[it] }
                if (only != null && only.icon == Icons.Filled.Block) {
                    androidx.compose.material3.TextButton(
                        onClick = only.onClick, modifier = Modifier.align(Alignment.CenterHorizontally),
                        colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                            contentColor = if (only.danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        Icon(only.icon, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(only.label)
                    }
                } else ActionsRow(row.map { actions[it] }, row.map { (widths[it] + extra).value })
            }
        }
    }
}

@Composable
private fun ActionsRow(actions: List<ProfileAction>, weights: List<Float>) {
    val scheme = MaterialTheme.colorScheme
    val outer = 28.dp
    val inner = 6.dp
    val pressedCorner = 38.dp
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ActionsGap)) {
        actions.forEachIndexed { index, action ->
            val danger = action.danger
            val first = index == 0
            val last = index == actions.lastIndex
            // Первое (главное) действие — акцентное, остальные — тональные.
            val container = when {
                danger -> scheme.errorContainer.copy(alpha = 0.26f)
                first && actions.size > 1 -> scheme.primaryContainer
                else -> scheme.secondaryContainer
            }
            val content = when {
                danger -> scheme.error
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
                modifier = Modifier.weight(weights[index]).heightIn(min = 76.dp),
                shape = shape,
                color = container,
                contentColor = content,
                interactionSource = source,
            ) {
                Column(
                    Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Icon(action.icon, contentDescription = null, modifier = Modifier.size(24.dp))
                    app.yougram.core.i18n.UiText(action.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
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
            if (hideOwn) add(InfoRowData(app.yougram.core.ui.OWN_PHONE_MASK, "Телефон", Icons.Filled.Phone, false))
            else add(InfoRowData(it, "Телефон", Icons.Filled.Phone, true))
        }
        if (isUser) {
            details.username?.let {
                val label = tr("Имя пользователя") + if (others.isNotEmpty()) tr(" · также {0}", others) else ""
                if (hideOwn) add(InfoRowData(app.yougram.core.ui.OWN_USERNAME_MASK, label, Icons.Filled.AlternateEmail, false))
                else add(InfoRowData("@$it", label, Icons.Filled.AlternateEmail, true))
            }
        } else {
            details.link?.let {
                val label = tr("Ссылка-приглашение") + if (others.isNotEmpty()) tr(" · также {0}", others) else ""
                add(InfoRowData(it, label, Icons.Filled.Link, true))
            }
        }
        add(InfoRowData(details.id.toString(), "ID", Icons.Filled.Tag, true))
    }
    SettingGroup {
        if (isGroupOrChannel && onMembers != null) {
            item {
                SettingRow(
                    title = if (details.kind == ProfileKind.CHANNEL) "Подписчики" else "Участники",
                    subtitle = details.subtitle.takeIf { it.isNotBlank() },
                    icon = Icons.Filled.Group,
                    onClick = onMembers,
                    trailing = { Icon(Icons.Filled.ChevronRight, null) },
                )
            }
        }
        if (details.description.isNotBlank()) {
            item { DescriptionRow(if (isUser) "О себе" else "Описание", details.description) }
        }
        rows.forEach { row ->
            item {
                SettingRow(
                    title = row.value,
                    modifier = if (row.copyable && (row.value.startsWith("@") || row.value == details.link))
                        Modifier.profileLinkActions(row.value) else Modifier,
                    subtitle = row.label,
                    icon = row.icon,
                    onClick = if (row.copyable) ({ copyText(context, row.value) }) else null,
                    trailing = if (row.copyable) ({
                        Icon(Icons.Filled.ContentCopy, tr("Копировать"), Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }) else null,
                )
            }
        }
        if (isUser && details.personalChatTitle != null) {
            item {
                SettingRow(
                    title = details.personalChatTitle,
                    subtitle = "Личный канал",
                    icon = Icons.Filled.Campaign,
                    onClick = onPersonalChat?.let { open -> { open(details.personalChatId) } },
                    trailing = if (onPersonalChat != null) ({ Icon(Icons.Filled.ChevronRight, null) }) else null,
                )
            }
        }
        if (details.kind == ProfileKind.USER) {
            item {
                SettingRow(
                    title = "Досье",
                    subtitle = "Сведения о контакте",
                    icon = Icons.Filled.Badge,
                    onClick = onDossier,
                    trailing = { Icon(Icons.Filled.ChevronRight, null) },
                )
            }
        }
    }
}

@Composable
private fun DescriptionRow(label: String, text: String) {
    val scheme = MaterialTheme.colorScheme
    var expanded by androidx.compose.runtime.saveable.rememberSaveable(text) { mutableStateOf(false) }
    var overflows by remember(text) { mutableStateOf(false) }
    val arrow by animateFloatAsState(
        if (expanded) 180f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "descArrow",
    )
    Row(
        Modifier.fillMaxWidth().animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        SettingIconTile(Icons.Filled.Info)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelLargeEmphasized, color = scheme.primary)
            Spacer(Modifier.height(6.dp))
            app.yougram.feature.chat.ui.LinkedText(
                app.yougram.core.ui.component.rememberLinkified(text, scheme.primary, LocalOpenLink.current,
                    app.yougram.core.ui.component.LocalOpenUsername.current),
                style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface,
                maxLines = if (expanded) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
            )
            if (expanded || overflows) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    onClick = { expanded = !expanded },
                    shape = CircleShape,
                    color = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                ) {
                    Row(
                        Modifier.heightIn(min = 40.dp).padding(start = 16.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Crossfade(expanded, Modifier.weight(1f, fill = false), label = "descLabel") { open ->
                            Text(if (open) "Свернуть" else "Подробнее", style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(20.dp).rotate(arrow))
                    }
                }
            }
        }
    }
}

private class InfoRowData(val value: String, val label: String, val icon: ImageVector, val copyable: Boolean)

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
private fun TabSwitcher(selected: ProfileTab, showDeleted: Boolean, onSelect: (ProfileTab) -> Unit) {
    val tabs = ProfileTab.entries.filter { it != ProfileTab.DELETED || showDeleted || selected == it }
    val scroll = rememberLazyListState()
    LaunchedEffect(selected) {
        val index = tabs.indexOf(selected)
        val info = scroll.layoutInfo
        val row = info.visibleItemsInfo.firstOrNull { it.index == index }
        if (row == null || row.offset < 0 || row.offset + row.size > info.viewportEndOffset) {
            scroll.animateScrollToItem(index)
        }
    }
    LazyRow(Modifier.fillMaxWidth(), state = scroll, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(tabs.size, key = { tabs[it].name }) { index ->
            val tab = tabs[index]
            val active = tab == selected
            val scheme = MaterialTheme.colorScheme
            val shape = if (active) CircleShape else {
                val start = if (index == 0) 24.dp else 8.dp
                val end = if (index == tabs.lastIndex) 24.dp else 8.dp
                RoundedCornerShape(start, end, end, start)
            }
            val ink = if (active) scheme.selectionInk else scheme.onSurfaceVariant
            Row(Modifier.clip(shape)
                .background(if (active) scheme.selectionFill else scheme.surfaceContainerHigh)
                .selectable(active, role = Role.Tab) { onSelect(tab) }
                .heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (active) Icon(tab.icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = ink)
                Text(tab.label, color = ink, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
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
    LaunchedEffect(previewId) { previewId?.let { viewModel.autoDownload(it, 8) } }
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

private class SharedSelection(val scroll: MessageScrollGuard) {
    var target by mutableStateOf<Pair<Long, Long>?>(null)
}

@Composable
private fun SharedMessageActions(
    message: MessageItem?,
    selection: SharedSelection,
    open: ((Long, Long) -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (message == null || open == null) {
        Box(modifier) { content() }
        return
    }
    val target = message.chatId to message.id
    val selected = selection.target == target
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val select = { selection.target = if (selected) null else target }
    Box(modifier.longPressFirst(target, {
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        select()
    }, scroll = selection.scroll).then(Modifier.semantics {
        customActions = listOf(
            androidx.compose.ui.semantics.CustomAccessibilityAction(tr("Открыть в чате")) {
                selection.target = null
                open(message.chatId, message.id)
                true
            })
    })) {
        content()
        if (selection.target != null) {
            val scheme = MaterialTheme.colorScheme
            Box(Modifier.matchParentSize()
                .background(if (selected) scheme.primary.copy(alpha = .19f) else Color.Transparent)
                .selectable(selected, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = select)) {
                if (selected) {
                    Box(Modifier.align(Alignment.TopEnd).padding(10.dp).size(28.dp)
                        .background(scheme.selectionFill, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Check, tr("Выбрано"), Modifier.size(19.dp), tint = scheme.selectionInk)
                    }
                }
            }
        }
    }
}

@Composable
private fun FileRow(media: MediaItem, context: Context, viewModel: ProfileViewModel) {
    val full by remember(media.fileId) { viewModel.fileState(media.fileId) }.collectAsState(FileState())
    var opening by remember(media.fileId) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var playerPath by remember { mutableStateOf<String?>(null) }
    val inApp = app.yougram.feature.chat.ui.isInAppPlayable(media)
    fun open(path: String) {
        if (inApp) playerPath = path
        else app.yougram.feature.chat.ui.openFile(context, path, media.mimeType)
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
        subtitle = when {
            (opening || full.active) && full.total > 0 ->
                tr("Загрузка · {0}%", (full.downloaded * 100 / full.total).coerceIn(0L, 100L))
            opening || full.active -> tr("Загрузка…")
            else -> Formatter.formatShortFileSize(context, media.size)
        },
        icon = Icons.Filled.Description,
        onClick = {
            if (!opening) {
                opening = true
                scope.launch {
                    try {
                        open(viewModel.fileForOpening(media.fileId))
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        Toast.makeText(context, tr("Не удалось загрузить файл. Попробуйте ещё раз"), Toast.LENGTH_SHORT).show()
                    } finally {
                        opening = false
                    }
                }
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
    val url = primaryUrl(message)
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
private fun GiftsSection(gifts: ProfileGifts, viewModel: ProfileViewModel, onOpen: () -> Unit) {
    var selected by remember { mutableStateOf<ProfileGift?>(null) }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Подарки"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(gifts.total.toString(), color = MaterialTheme.colorScheme.primary)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, tr("Все подарки"), tint = MaterialTheme.colorScheme.primary)
        }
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
                itemsIndexed(gifts.items.take(8), key = { index, gift -> "$index:${gift.id}" }) { _, gift ->
                    GiftCard(gift, viewModel, onClick = { selected = gift })
                }
            }
        }
    }
    selected?.let { gift -> GiftDialog(gift, viewModel, onDismiss = { selected = null }) }
}

@Composable
internal fun AllGifts(state: ProfileUiState, viewModel: ProfileViewModel, close: () -> Unit) {
    var selected by remember { mutableStateOf<ProfileGift?>(null) }
    val gifts = state.gifts
    androidx.compose.ui.window.Dialog(
        onDismissRequest = close,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.FilledTonalIconButton(onClick = close) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, tr("Назад"))
                    }
                    Text(tr("Подарки"), Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.headlineSmall)
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(gifts.total.toString(), Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge)
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(96.dp), contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(gifts.items, key = { index, gift -> "$index:${gift.id}" }) { _, gift ->
                        GiftCard(gift, viewModel, Modifier.fillMaxWidth().aspectRatio(.89f)) { selected = gift }
                    }
                    if (gifts.next.isNotBlank()) item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            if (state.giftLoadFailed) {
                                TextButton(onClick = viewModel::loadMoreGifts) { Text(tr("Повторить")) }
                            } else {
                                LaunchedEffect(gifts.next) { viewModel.loadMoreGifts() }
                                LoadingIndicator(Modifier.size(28.dp))
                            }
                        }
                    }
                }
            }
        }
        selected?.let { gift -> GiftDialog(gift, viewModel, onDismiss = { selected = null }) }
    }
}
