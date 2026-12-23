@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package app.yougram.feature.chat.ui

import app.yougram.core.ui.theme.ChatPalette
import app.yougram.core.ui.wallpaper.LocalWallpaperStore
import app.yougram.core.ui.wallpaper.WallpaperStore
import app.yougram.core.ui.wallpaper.DoodleDesign
import app.yougram.core.ui.wallpaper.WallpaperKind
import app.yougram.feature.chat.data.SecretState
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import app.yougram.core.ui.theme.messageColors
import app.yougram.core.ui.motionBlurHorizontal
import app.yougram.core.ui.motionBlurVertical
import app.yougram.core.ui.lazyItemAppear
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.text.BasicTextField
import app.yougram.core.ui.component.alignLabel
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import app.yougram.feature.miniapp.ui.LocalOpenMiniApp
import app.yougram.feature.miniapp.ui.MiniAppRequest
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Surface
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import app.yougram.core.ui.component.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.blur
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.animateFloatAsState
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.rememberDeviceTier
import app.yougram.core.ui.rememberReduceMotion
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import app.yougram.feature.chat.location.LocationDialog
import app.yougram.feature.chat.location.LocationMessage
import androidx.compose.ui.platform.LocalDensity
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.di.AppContainer
import app.yougram.core.settings.SettingsRepository
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.Haptics
import app.yougram.core.ui.component.ChatWallpaper
import app.yougram.core.ui.component.FileAvatar
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.component.LocalOpenLink
import app.yougram.core.ui.component.LocalOpenUsername
import app.yougram.core.ui.component.rememberLinkified
import app.yougram.core.ui.glass.LocalGlass
import app.yougram.core.ui.glass.backdropSource
import app.yougram.core.ui.glass.glass
import app.yougram.core.ui.glass.glassTopBar
import app.yougram.core.ui.glass.rememberBackdropState
import app.yougram.core.ui.rememberHaptics
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.foundation.lazy.LazyRow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import androidx.compose.ui.layout.onSizeChanged
import app.yougram.core.i18n.Localization
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ChatBubble
import app.yougram.feature.chat.data.EffectData
import app.yougram.feature.chat.data.GifItem
import app.yougram.feature.chat.data.MediaItem
import app.yougram.feature.chat.data.MediaKind
import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.data.MessageQuote
import app.yougram.feature.chat.data.PreviewSettings
import app.yougram.feature.chat.data.ReactionChoices
import app.yougram.feature.chat.data.reactionStrip
import app.yougram.feature.chat.data.ReplyRef
import app.yougram.feature.chat.data.SendSchedule
import app.yougram.core.ui.component.previewUrls
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import app.yougram.feature.chat.data.StickerItem
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import app.yougram.core.ui.ChatTime
import java.util.Locale
import kotlin.math.roundToInt


/** Что сейчас делает поле ввода помимо обычной отправки. */
private enum class ComposerButtonKind { Voice, Round, Send, Confirm }

/** Высота одной строки ввода и примыкающей к ней кнопки отправки. */
private val ComposerHeight = 54.dp

private sealed interface ComposerMode {
    data object Idle : ComposerMode
    data class Reply(val message: MessageItem, val quote: MessageQuote? = null) : ComposerMode
    data class Edit(val message: MessageItem) : ComposerMode
}

@Composable
private fun ChatSurface(
    prefs: app.yougram.core.settings.ChatPrefs,
    blurRadius: androidx.compose.ui.unit.Dp,
    overlay: @Composable () -> Unit,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    ChatPalette(prefs = prefs) {
        Box(
            Modifier.fillMaxSize().blur(blurRadius).background(MaterialTheme.colorScheme.surface).imePadding(),
            content = content,
        )
        overlay()
    }
}

/**
 * Экран чата в Material 3 Expressive.
 *
 * Верхняя панель — две стеклянные капсулы с профилем и действиями, пузыри — тональные контейнеры M3
 * (исходящие — primaryContainer, входящие — surfaceContainerHigh) с большим внешним
 * и малым «хвостовым» скруглением. Внизу поле ввода и кнопка записи или отправки.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onBack: () -> Unit,
    onOpenChatProfile: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    container: AppContainer? = null,
    settings: SettingsRepository? = container?.settings,
    onCall: (Long, Boolean) -> Unit = { _, _ -> },
    onOpenComments: (Long, Long) -> Unit = { _, _ -> },
    showBack: Boolean = true,
    /** Свой заголовок/подзаголовок (например, «Комментарии» и число ответов). */
    titleOverride: String? = null,
    subtitleOverride: String? = null,
    /** Ветка комментариев: без звонков и без профиля чата в шапке. */
    threadMode: Boolean = false,
    onOpenMessage: (Long, Long) -> Unit,
) {
    requireNotNull(settings) { "ChatScreen: нужен container или settings" }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val state by viewModel.state.collectAsState()
    androidx.lifecycle.compose.LifecycleStartEffect(viewModel) {
        viewModel.setChatVisible(true)
        AudioPlayback.chatShown(viewModel.chatId)
        onStopOrDispose {
            viewModel.setChatVisible(false)
            AudioPlayback.chatHidden(viewModel.chatId)
        }
    }
    // Секретный чат: пока он открыт, окна приложения защищены от скриншотов и записи экрана.
    val secretChat = state.isSecret || (state.loading && !viewModel.emojiRepository.ordinary(viewModel.chatId))
    val secretInfo = rememberSecretInfo(viewModel, state)
    var secretDialog by remember(viewModel) { mutableStateOf(false) }
    var wallpaperDialog by remember(viewModel) { mutableStateOf(false) }
    val localWall = remember(viewModel) {
        WallpaperStore.forChat(context, viewModel.emojiRepository.emojiHistoryKey, viewModel.chatId)
    }
    val wallConfig by localWall.config.collectAsState()
    val chosenWall = localWall.takeIf { wallConfig.chosen }
    if (wallpaperDialog) ChatWallpaperOptions(viewModel, localWall) { wallpaperDialog = false }
    if (secretDialog) SecretDialog(viewModel, secretInfo, { onOpenMessage(it, 0L) }) { secretDialog = false }
    DisposableEffect(secretChat) {
        if (secretChat) app.yougram.core.ui.SecureScreen.enter()
        onDispose { if (secretChat) app.yougram.core.ui.SecureScreen.leave() }
    }
    val prefs by settings.chatPrefs.collectAsState()
    val senders by viewModel.senders.collectAsState()
    val replies by viewModel.replies.collectAsState()
    val pendingJump by viewModel.pendingJump.collectAsState()

    var searchActive by remember { mutableStateOf(false) }
    val searchState by viewModel.search.collectAsState()
    BackHandler(enabled = searchActive) {
        searchActive = false
        viewModel.clearSearch()
    }

    val listState = rememberLazyListState()
    val entryCache = remember { HashMap<Long, ChatEntry>() }
    val entries = remember(state.messages) {
        state.messages.groupAlbums(entryCache).also { list ->
            entryCache.clear()
            list.forEach { entryCache[it.key] = it }
        }
    }

    var mode by remember(viewModel) { mutableStateOf<ComposerMode>(ComposerMode.Idle) }
    val input = remember(viewModel) { ChatDraft() }
    var menuFor by remember { mutableStateOf<ChatEntry?>(null) }
    val reactionUi = remember(viewModel) { ChatReactions() }
    val reducedEffects = rememberReduceMotion()
    var forwardOf by remember(viewModel) { mutableStateOf<List<Long>?>(null) }
    var selected by remember(viewModel) { mutableStateOf(emptySet<Long>()) }
    var confirmDelete by remember(viewModel) { mutableStateOf(false) }
    var quotedTarget by remember(viewModel) { mutableStateOf<ReplyRef?>(null) }
    var highlight by remember(viewModel) { mutableStateOf<ReplyRef?>(null) }
    // Номер прыжка: повторный тап по тому же сообщению снова запускает подсветку.
    var flashTick by remember(viewModel) { mutableIntStateOf(0) }
    // true на время программной прокрутки: анимацию появления в этот момент не проигрываем.
    val jumping = remember(viewModel) { BooleanArray(1) }
    var pinIndex by remember(viewModel) { mutableIntStateOf(0) }
    LaunchedEffect(highlight, flashTick) {
        if (highlight != null) {
            delay(2200)
            highlight = null
        }
    }
    var quoteFor by remember(viewModel) { mutableStateOf<MessageItem?>(null) }
    var translateId by remember(viewModel) { mutableStateOf<Long?>(null) }
    var replyElsewhere by remember(viewModel) { mutableStateOf<MessageItem?>(null) }
    var replyTarget by remember(viewModel) { mutableStateOf<Pair<Long, String>?>(null) }
    var preview by remember(viewModel) { mutableStateOf<PreviewSettings?>(null) }
    var previewOpen by remember(viewModel) { mutableStateOf(false) }
    LaunchedEffect(entries, state.deletedIds) {
        if (selected.isNotEmpty()) {
            selected = selected.intersect(state.messages.map { it.id }.toSet()) - state.deletedIds
            if (selected.isEmpty()) confirmDelete = false
        }
    }
    fun toggleSelection(entry: ChatEntry) {
        val ids = entry.ids - state.deletedIds
        if (ids.isEmpty()) return
        val next = if (selected.containsAll(ids)) selected - ids else selected + ids
        if (next.size <= 100) selected = next
        else Toast.makeText(context, tr("Можно выбрать до 100 сообщений"), Toast.LENGTH_SHORT).show()
    }
    var noteFor by remember { mutableStateOf<MessageItem?>(null) }
    var statsFor by remember { mutableStateOf<Long?>(null) }
    var menuAnchor by remember { mutableStateOf<MessageAnchor?>(null) }
    LaunchedEffect(menuFor) { if (menuFor == null) menuAnchor = null }
    var attachOpen by remember { mutableStateOf(false) }
    // Панель эмодзи / стикеров / GIF.
    var pickerOpen by remember { mutableStateOf(false) }
    var pickerTab by remember { mutableStateOf(PickerTab.Emoji) }
    var stickerQuery by remember { mutableStateOf("") }
    val replyKeys = remember(state.messages, secretChat, threadMode) {
        if (secretChat || threadMode) null else activeReplyKeyboard(state.messages)
    }
    val keyboardMessage = replyKeys?.second
    var closedKeyboard by androidx.compose.runtime.saveable.rememberSaveable(viewModel.chatId) { mutableStateOf<Long?>(null) }
    val showKeys = replyKeys != null && keyboardMessage != closedKeyboard && !pickerOpen && !attachOpen &&
        mode !is ComposerMode.Edit && !searchActive && state.canSendMessages &&
        WindowInsets.ime.getBottom(LocalDensity.current) == 0
    BackHandler(enabled = showKeys) { closedKeyboard = keyboardMessage }
    BackHandler(enabled = pickerOpen || attachOpen) { pickerOpen = false; attachOpen = false }
    BackHandler(enabled = selected.isNotEmpty()) { selected = emptySet() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var pollOpen by remember { mutableStateOf(false) }
    var articleOpen by remember { mutableStateOf(false) }
    var checklistOpen by remember { mutableStateOf(false) }
    var scheduleOpen by remember { mutableStateOf(false) }
    var voiceChatOpen by remember { mutableStateOf(false) }
    var sendOptionsOpen by remember { mutableStateOf(false) }
    var effectOpen by remember { mutableStateOf(false) }
    // Эффект, который сейчас проигрывается поверх чата (второе значение: рисовать у правого края).
    var playingEffect by remember { mutableStateOf<Pair<EffectData, Boolean>?>(null) }
    // Несколько фото, ожидающих отправки альбомом (личные чаты, чтобы можно было добавить эффект).
    var albumPaths by remember { mutableStateOf<List<String>?>(null) }
    // Стикер из панели, для которого выбирают эффект (долгое нажатие).
    var stickerEffect by remember { mutableStateOf<StickerItem?>(null) }
    // GIF из панели, для которого выбирают эффект (долгое нажатие).
    var gifEffect by remember { mutableStateOf<GifItem?>(null) }
    // Выбранные файлы, ожидающие отправки с подписью и эффектом (личные чаты).
    var pendingFiles by remember { mutableStateOf<List<String>?>(null) }
    var paidFor by remember { mutableStateOf<Long?>(null) }
    var scheduledSheetOpen by remember { mutableStateOf(false) }
    val scheduled by viewModel.scheduled.collectAsState()
    var locationOpen by remember { mutableStateOf(false) }
    val locationContext = LocalContext.current
    LaunchedEffect(Unit) { viewModel.ensureLiveLocation(locationContext) }
    var overflowOpen by remember { mutableStateOf(false) }
    var deleteChatConfirm by remember { mutableStateOf(false) }
    var blockConfirm by remember { mutableStateOf(false) }
    val openMiniAppFromBar = LocalOpenMiniApp.current
    var viewer by remember(viewModel) { mutableStateOf<ChatGallery?>(null) }
    var pendingMedia by remember { mutableStateOf<PendingMedia?>(null) }
    var stickerSet by remember { mutableLongStateOf(0L) }

    // ── Голосовые: зажатие микрофона, свайп вверх — закреп, влево — отмена ──
    val voiceRecorder = remember { VoiceRecorder(context) }
    var voiceHold by remember { mutableStateOf(HOLD_NONE) } // HOLD_ACTIVE при удержании, HOLD_LOCKED после свайпа вверх
    var voiceSeconds by remember { mutableIntStateOf(0) }
    // Голосовое, запущенное кнопкой в панели вложений: не привязано к пальцу, Pill сразу с кнопками.
    var voiceTapMode by remember { mutableStateOf(false) }
    val voiceDragging = voiceHold == HOLD_ACTIVE || voiceHold == HOLD_LOCKED || voiceHold == HOLD_CANCELLED

    // ── Кружки: полноэкранная запись (разрешения камеры и микрофона запрошены до показа) ──
    var roundOpen by remember { mutableStateOf(false) }
    var roundHold by remember { mutableStateOf(HOLD_NONE) } // зажатие кнопки кружка
    var roundAuto by remember { mutableStateOf(false) } // окно открыто зажатием: запись стартует сама
    val cameraPrefs by settings.camera.collectAsState()

    /** Завершение записи: `send` — отправить результат, иначе отменить и удалить файл. */
    val finishVoice = { send: Boolean ->
        if (voiceHold != HOLD_NONE) {
            val hold = voiceHold
            voiceHold = HOLD_NONE
            voiceTapMode = false
            if (hold != HOLD_CANCELLED && send) {
                voiceRecorder.stop()?.let { (path, seconds) ->
                    scope.launch { viewModel.sendVoice(path, seconds) }
                    haptics(Haptics.Kind.Confirm)
                }
            } else voiceRecorder.cancel()
        }
    }

    var startVoiceRef: () -> Unit = {}
    val voicePermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            // После выдачи разрешения пальца уже нет: пойдёт запись с Pill-кнопками (как из панели вложений).
            voiceTapMode = true
            startVoiceRef.invoke()
        } else {
            Toast.makeText(context, tr("Нужен доступ к микрофону"), Toast.LENGTH_SHORT).show()
        }
    }

    // Нажатие на микрофон: старт записи. Если запись уже идёт — ничего не делаем (Pill ею управляет).
    val startVoiceTap = {
        if (voiceHold == HOLD_NONE) {
            val mic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (!mic) {
                voicePermissions.launch(Manifest.permission.RECORD_AUDIO)
            } else if (voiceRecorder.start()) {
                focusManager.clearFocus()
                keyboard?.hide()
                voiceSeconds = 0
                voiceHold = HOLD_ACTIVE
                haptics(Haptics.Kind.Tick)
            }
        }
    }
    startVoiceRef = startVoiceTap

    val roundPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.RECORD_AUDIO] != false && result[Manifest.permission.CAMERA] != false) {
            roundOpen = true
        } else {
            Toast.makeText(context, tr("Нужны доступ к камере и микрофону"), Toast.LENGTH_SHORT).show()
        }
    }
    // Открыть запись кружка, сначала запросив CAMERA и RECORD_AUDIO.
    val openRound = {
        val needed = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        val granted = needed.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        roundAuto = false
        roundHold = HOLD_NONE
        if (granted) roundOpen = true else roundPermissions.launch(needed)
    }
    // Зажатие кнопки кружка: сразу открываем окно и пишем. Если разрешений нет — просим, дальше обычное окно.
    val onRoundHoldStart = {
        val needed = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        val granted = needed.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        if (granted) {
            focusManager.clearFocus()
            keyboard?.hide()
            roundAuto = true
            roundHold = HOLD_ACTIVE
            roundOpen = true
            haptics(Haptics.Kind.Tick)
        } else {
            roundAuto = false
            roundHold = HOLD_NONE
            roundPermissions.launch(needed)
        }
    }
    val onRoundHoldDrag = { dx: Float, dy: Float ->
        if (roundHold == HOLD_ACTIVE) {
            when {
                dy < -(48 * context.resources.displayMetrics.density) -> { roundHold = HOLD_LOCKED; haptics(Haptics.Kind.Confirm) }
                dx < -(96 * context.resources.displayMetrics.density) -> { roundHold = HOLD_CANCELLED; haptics(Haptics.Kind.Reject) }
            }
        }
    }
    val onRoundHoldRelease = {
        if (roundHold == HOLD_ACTIVE) roundHold = HOLD_RELEASED
    }

    LaunchedEffect(voiceDragging) { // таймер и автоотправка на пределе длины (60 с)
        if (voiceDragging) {
            while (voiceHold != HOLD_NONE && voiceHold != HOLD_CANCELLED) {
                kotlinx.coroutines.delay(1000)
                voiceSeconds++
                if (voiceSeconds >= 60) finishVoice(true)
            }
        }
    }

    val isDirect = !threadMode && !state.isGroup && !state.isChannel && !state.isSecret && viewModel.chatId > 0L
    val isSavedChat by viewModel.isSavedMessages.collectAsState()
    var giftOpen by remember(viewModel) { mutableStateOf(false) }
    var canGift by remember(viewModel) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(isDirect, viewModel) {
        if (isDirect && canGift == null) {
            canGift = !viewModel.emojiRepository.isBotChat(viewModel.chatId)
        }
    }
    if (giftOpen && isDirect && canGift == true) {
        app.yougram.feature.settings.telegram.GiftCatalogSheet(
            viewModel.emojiRepository, viewModel.chatId, state.title,
            onBack = { giftOpen = false }, onDismiss = { giftOpen = false },
            onOpenChat = { giftOpen = false },
        )
    }
    var topBarPx by remember { mutableIntStateOf(0) }
    var bottomBarPx by remember { mutableIntStateOf(0) }
    val unreadKey = remember(entries, state.unreadAfter, state.deletedIds) {
        firstUnreadEntry(entries, state.unreadAfter, state.deletedIds)
    }
    val barsMeasured = topBarPx > 0 && bottomBarPx > 0
    val positionReady = channelPositionReady(
        viewModel, state, entries, listState, unreadKey, barsMeasured, pendingJump != null,
    )
    val atBottom by remember(listState) { derivedStateOf { !listState.canScrollBackward } }

    // Эффекты сообщений: выбор при отправке и проигрывание (свои — сразу после отправки, входящие — при появлении).
    val effectPicker = remember(viewModel) { EffectPicker(load = { viewModel.messageEffects() }, premium = { viewModel.isPremium() }) }
    val playEffect: (Long, Boolean) -> Unit = { id, alignEnd ->
        if (playingEffect == null) scope.launch { viewModel.effectData(id)?.let { playingEffect = it to alignEnd } }
    }
    fun submit(silent: Boolean = false, schedule: SendSchedule? = null, effectId: Long = 0L) {
        val original = input.text
        val text = original.trim()
        if (text.isEmpty()) return
        val originalMode = mode
        val originalEmojis = input.emojis
        val originalMentions = input.mentions
        val mentions = trimmedMentions(original, originalMentions)
        val emojis = trimmedEmojis(original, originalEmojis)
        val originalPreview = preview?.takeIf { it.url in previewUrls(text) }
        input.replace("")
        preview = null
        mode = ComposerMode.Idle
        val restore = {
            if (input.text.isEmpty() && mode == ComposerMode.Idle) {
                input.replace(original, originalEmojis, originalMentions)
                preview = originalPreview
                mode = originalMode
            }
        }
        if (originalMode is ComposerMode.Edit) {
            viewModel.edit(originalMode.message.id, text, mentions, emojis, onRejected = restore)
        } else {
            val reply = originalMode as? ComposerMode.Reply
            viewModel.send(
                text, replyToId = reply?.message?.id, mentions = mentions, emojis = emojis,
                silent = silent, schedule = schedule, effectId = effectId, quote = reply?.quote,
                preview = originalPreview,
                onRejected = restore,
            )
            if (effectId != 0L) playEffect(effectId, true)
        }
        haptics(Haptics.Kind.Confirm)
    }
    val effectUi = remember(viewModel) {
        MessageEffectUi(
            play = { id -> if (playingEffect == null) scope.launch { viewModel.effectData(id)?.let { playingEffect = it to false } } },
            resolve = { id -> viewModel.effectData(id) },
        )
    }
    val effectBaseline = remember { longArrayOf(-1L) }
    val effectSeen = remember { HashSet<Long>() }
    LaunchedEffect(state.messages, state.loading) {
        if (state.loading) return@LaunchedEffect
        if (effectBaseline[0] < 0L) { // всё, что уже лежало в чате при открытии, не проигрываем
            effectBaseline[0] = state.messages.maxOfOrNull { it.id } ?: 0L
            return@LaunchedEffect
        }
        val fresh = state.messages.filter { !it.isOutgoing && it.effectId != 0L && it.id > effectBaseline[0] && effectSeen.add(it.id) }
        fresh.maxByOrNull { it.id }?.let { playEffect(it.effectId, false) }
    }

    // Прыжок к сообщению (из поиска, ответа, закрепа).
    LaunchedEffect(pendingJump, entries, barsMeasured) {
        if (!barsMeasured) return@LaunchedEffect
        val target = pendingJump ?: return@LaunchedEffect
        val index = entries.indexOfFirst { target in it.ids }
        if (index >= 0) {
            jumping[0] = true
            try {
                listState.jumpToMessage(index, instant = state.openingLink)
            } finally {
                jumping[0] = false
            }
            highlight = quotedTarget?.takeIf { it.messageId == target } ?: ReplyRef(viewModel.chatId, target)
            flashTick++
            quotedTarget = null
            viewModel.reactionShown(target)
            viewModel.consumeJump()
        }
    }

    // Подгрузка старой истории, когда долистали до конца.
    LaunchedEffect(listState, entries.size, positionReady) {
        if (!positionReady) return@LaunchedEffect
        snapshotFlow {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= entries.size - 6
        }.collect { nearTop -> if (nearTop && entries.isNotEmpty()) viewModel.loadOlder() }
    }

    // Снимок до измерения нового списка. После вставки поста прежнее нижнее сообщение уже имеет индекс 1.
    val latest = entries.firstOrNull()
    val wasAtBottom = remember(viewModel, latest?.key) { !listState.canScrollBackward }
    val previousHead = remember(viewModel) { longArrayOf(0L) }
    LaunchedEffect(latest?.key, positionReady) {
        val previous = previousHead[0]
        previousHead[0] = latest?.key ?: 0L
        if (positionReady && latest != null && previous != 0L && latest.key > previous &&
            pendingJump == null && !searchActive && (wasAtBottom || latest.message.isOutgoing)
        ) listState.scrollToItem(0)
    }

    // Файлы: можно выбрать сразу несколько — уходят вместе (альбомами документов по 10).
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val paths = uris.mapNotNull { copyToCache(context, it)?.path }
            if (paths.isEmpty()) return@launch
            if (isDirect) pendingFiles = paths else viewModel.sendDocuments(paths)
        }
    }
    // Фото и видео: одно — через редактор с подписью, несколько — сразу альбомом.
    val handlePickedMedia: (List<Uri>) -> Unit = handler@{ uris ->
        if (uris.isEmpty()) return@handler
        scope.launch {
            if (uris.size == 1) {
                val uri = uris.first()
                val copy = copyToCache(context, uri) ?: return@launch
                val mime = context.contentResolver.getType(uri).orEmpty()
                when {
                    mime == "image/gif" -> pendingMedia = PendingMedia(copy.path, PendingKind.GIF)
                    mime.startsWith("video/") -> pendingMedia = PendingMedia(copy.path, PendingKind.VIDEO)
                    else -> pendingMedia = PendingMedia(copy.path, PendingKind.PHOTO)
                }
            } else {
                val gifs = mutableListOf<String>()
                val photos = mutableListOf<String>()
                val videos = mutableListOf<String>()
                uris.forEach { uri ->
                    val path = copyToCache(context, uri)?.path ?: return@forEach
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    when {
                        mime == "image/gif" -> gifs += path
                        mime.startsWith("video/") -> videos += path
                        else -> photos += path
                    }
                }
                if (photos.size >= 2 && isDirect) albumPaths = photos
                else if (photos.isNotEmpty()) viewModel.sendPhotos(photos)
                // Видео уходят так же, как и одиночное: файлом-документом.
                if (videos.isNotEmpty()) viewModel.sendDocuments(videos)
                if (gifs.isNotEmpty()) viewModel.sendAnimations(gifs)
            }
        }
    }
    // Выбор GIF (панель стикеров/GIF) — только картинки.
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        handlePickedMedia(uris)
    }
    // Кнопка «Фото и видео»: системный пикер, где можно выбрать и фото, и видео (до 10 штук).
    val pickPhotoVideo = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        handlePickedMedia(uris)
    }
    // Музыка: аудиофайлы, можно несколько.
    val pickAudio = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val paths = uris.mapNotNull { copyToCache(context, it)?.path }
            if (paths.isNotEmpty()) viewModel.sendAudios(paths)
        }
    }
    // Контакт: системный выбор контакта (разрешение на всю книгу не нужно).
    val pickContact = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val c = readPickedContact(context, uri) ?: return@launch
            viewModel.sendContact(c.phone, c.firstName, c.lastName)
        }
    }

    fun sendStickerReply(
        target: ComposerMode.Reply?,
        send: (ReplyRef?, () -> Unit) -> Unit,
    ) {
        // Consume only the selected reply, leaving typed text and newer replies untouched.
        val ref = target?.let { ReplyRef(it.message.chatId, it.message.id, it.quote) }
        if (target != null && mode === target) mode = ComposerMode.Idle
        pickerOpen = false
        send(ref) {
            if (target != null && mode == ComposerMode.Idle) mode = target
        }
    }

    val pickStickerFile = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val reply = mode as? ComposerMode.Reply
        scope.launch {
            val copy = copyToCache(context, uri) ?: return@launch
            sendStickerReply(reply) { ref, restore -> viewModel.sendStickerFile(copy.path, ref, restore) }
        }
    }

    val backdrop = rememberBackdropState()
    val wallBackdrop = rememberPillBackdrop()
    val glass = LocalGlass.current
    val density = LocalDensity.current

    // Пороги свайпов записи в пикселях: вверх — 48.dp (закреп), влево — 96.dp (отмена).
    val voiceLockPx = with(density) { 48.dp.toPx() }
    val voiceCancelPx = with(density) { 96.dp.toPx() }
    // Свайп во время записи: вверх — закрепить (палец можно убрать), влево — подготовить отмену.
    val onVoiceDrag = { dx: Float, dy: Float ->
        if (voiceHold == HOLD_ACTIVE) {
            when {
                dy < -voiceLockPx -> {
                    voiceHold = HOLD_LOCKED
                    haptics(Haptics.Kind.Confirm)
                }
                dx < -voiceCancelPx -> {
                    voiceHold = HOLD_CANCELLED
                    haptics(Haptics.Kind.Reject)
                }
            }
        }
    }
    // Палец отпущен: обычное удержание — отправить, закреплённое — продолжаем, отмена — скрыть и удалить.
    val onVoiceRelease = {
        when (voiceHold) {
            HOLD_ACTIVE -> finishVoice(true)
            HOLD_CANCELLED -> finishVoice(false)
            else -> Unit // после закрепа запись продолжается: завершает Pill или повторное нажатие микрофона
        }
    }
    // Высота выдвижных панелей (эмодзи / вложения): список едет вместе с ними через translationY, без перекомпоновки.
    var panelPx by remember { mutableIntStateOf(0) }

    // Размытие чата, пока открыто меню сообщения (внутри приложения — не зависит от системного blur окон).
    val allowMenuBlur = rememberDeviceTier() != DeviceTier.Low && !reducedEffects
    val menuBlur by androidx.compose.animation.core.animateDpAsState(
        targetValue = when {
            !allowMenuBlur -> 0.dp
            reactionUi.peek != null -> 22.dp
            menuFor != null -> 16.dp
            else -> 0.dp
        },
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "menuBlur",
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalWallpaperStore provides chosenWall) {
    ChatSurface(prefs, menuBlur, overlay = {
        ReactionFlightLayer(reactionUi, viewModel.emojiRepository)
        reactionUi.peek?.let { peek ->
            val item = state.messages.firstOrNull { it.id == peek.id }?.reactions
                ?.firstOrNull { it.emoji == peek.emoji }
            if (item == null) {
                LaunchedEffect(peek) { reactionUi.peek = null }
            } else {
                ReactionPreview(peek, item, state.isChannel, viewModel,
                    onProfile = { viewModel.openSender(it, onOpenProfile) },
                    onDismiss = { reactionUi.peek = null })
            }
        }
    }) {
        // Источник размытия: фон, обои и список. Панели внутрь класть нельзя — они лежат сверху отдельными слоями.
        // Фон должен быть внутри источника (после backdropSource): иначе размытая копия прозрачная и под панелями виден чёткий список.
        Box(Modifier.fillMaxSize().backdropSource(backdrop, glass).background(MaterialTheme.colorScheme.surface)) {
            Box(Modifier.fillMaxSize().pillSource(wallBackdrop)) {
                ChatWallpaper(version = prefs.wallpaper, modifier = Modifier.fillMaxSize())
            }

            Box(Modifier.fillMaxSize()) {
                when {
                    state.loading ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            LoadingIndicator(contained = true)
                        }

                    entries.isEmpty() -> EmptyConversation(
                        modifier = Modifier.fillMaxSize().padding(
                            top = with(density) { topBarPx.toDp() },
                            bottom = with(density) { bottomBarPx.toDp() },
                        ),
                        input = input,
                        canGreet = isDirect && mode == ComposerMode.Idle && state.canSendMessages &&
                            !state.savedReadOnly && !searchActive && state.botCommands.isEmpty() &&
                            state.error == null && state.paidMessageStars == 0L,
                    )

                    else -> androidx.compose.runtime.CompositionLocalProvider(LocalChatReactions provides reactionUi, LocalMessageEffects provides effectUi, LocalPillBackdrop provides wallBackdrop) { MessageList(
                        positionReady = positionReady,
                        unreadKey = unreadKey,
                        topPad = with(density) { topBarPx.toDp() },
                        bottomPad = with(density) { (bottomBarPx - panelPx).coerceAtLeast(0).toDp() },
                        bottomShift = { panelPx.toFloat() },
                        entries = entries,
                        listState = listState,
                        state = state,
                        textSize = prefs.textSize,
                        bubbleRadius = prefs.bubbleRadius,
                        viewModel = viewModel,
                        senders = senders,
                        replies = replies,
                        onOpenMedia = { entry, index -> viewer = chatGallery(entries, entry, index, state.deletedIds) },
                        // Автор-пользователь: сначала создаём личный чат, иначе кнопка «Чат» в профиле даёт «Chat not found».
                        onOpenProfile = { key -> viewModel.openSender(key, onOpenProfile) },
                        onWrite = { key -> viewModel.openSender(key) { onOpenMessage(it, 0L) } },
                        onOpenComments = onOpenComments,
                        onLongPress = { e, a -> menuAnchor = a; menuFor = e },
                        onReact = { id, emoji -> if (emoji == app.yougram.feature.chat.data.PAID_REACTION) paidFor = id else viewModel.react(id, emoji); haptics(Haptics.Kind.Click) },
                        selected = selected,
                        highlight = highlight,
                        flashTick = flashTick,
                        jumping = jumping,
                        onSelect = ::toggleSelection,
                        onReplyTap = { ref ->
                            if (ref.chatId == viewModel.chatId) {
                                quotedTarget = ref
                                viewModel.jumpTo(ref.messageId)
                            } else onOpenMessage(ref.chatId, ref.messageId)
                        },
                        onSwipeReply = { mode = ComposerMode.Reply(it); haptics(Haptics.Kind.Tick) },
                        onDoubleTapReact = { message, showEffect ->
                            if (prefs.doubleTapReaction.isNotEmpty() && !state.isSecret &&
                                message.delivery == app.yougram.feature.chat.data.DeliveryState.Sent &&
                                message.id !in state.deletedIds
                            ) {
                                viewModel.quickReact(message.id, prefs.doubleTapReaction) { added ->
                                    haptics(Haptics.Kind.Click)
                                    showEffect(added)
                                }
                            }
                        },
                    ) }
                }
            }

        }

        if (deleteChatConfirm) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { deleteChatConfirm = false },
                title = { Text("Удалить чат?") },
                text = { Text("Переписка будет удалена у вас.") },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        deleteChatConfirm = false
                        viewModel.deleteChat(onBack)
                    }) { Text("Удалить") }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { deleteChatConfirm = false }) { Text("Отмена") }
                },
            )
        }
        if (blockConfirm) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { blockConfirm = false },
                title = { Text("Заблокировать?") },
                text = { Text("Собеседник не сможет писать вам. Чат будет удалён из списка.") },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        blockConfirm = false
                        viewModel.blockAndDelete(onBack)
                    }) { Text("Заблокировать") }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { blockConfirm = false }) { Text("Отмена") }
                },
            )
        }

        val chatBarTint = app.yougram.core.ui.glass.barTint()

        val fullBar = selected.isNotEmpty() || searchActive
        Column(
            Modifier.align(Alignment.TopCenter).fillMaxWidth()
                .then(if (fullBar) Modifier.glassTopBar(backdrop, glass, tint = chatBarTint) else Modifier)
                .onSizeChanged { topBarPx = it.height },
        ) {
            if (selected.isNotEmpty()) {
                Box(Modifier.statusBarsPadding()) {
                    SelectionBar(
                        count = selected.size,
                        onCancel = { selected = emptySet() },
                        onForward = { forwardOf = selected.sorted() },
                        onDelete = { confirmDelete = true },
                    )
                }
            } else if (searchActive) {
                var query by remember(viewModel) { mutableStateOf(searchState.query) }
                var calendar by remember(viewModel) { mutableStateOf(false) }
                if (calendar) ChatCalendar(viewModel, onDismiss = { calendar = false }) { day ->
                    calendar = false
                    query = ""
                    viewModel.goToDay(day)
                }
                ChatSearchTopBar(
                    query = query,
                    onCalendar = if (viewModel.topicId == 0 && viewModel.threadId == 0L &&
                        viewModel.savedTopicId == 0L && viewModel.savedTag.isBlank() && !state.isSecret) ({
                        keyboard?.hide()
                        calendar = true
                    }) else null,
                    searchState = searchState,
                    onQueryChange = { query = it; viewModel.search(it) },
                    onClose = {
                        searchActive = false
                        viewModel.clearSearch()
                    },
                    onOlder = { viewModel.searchOlder() },
                    onNewer = { viewModel.searchNewer() },
                )
            } else {
                ChatTopBar(
                    backdrop = backdrop,
                    muted = state.muted,
                    muteEnabled = !state.changingMute && !state.loading,
                    onToggleMute = viewModel::toggleNotifications,
                    title = titleOverride ?: state.title,
                    subtitle = subtitleOverride ?: secretInfo.label ?: state.typing ?: state.subtitle,
                    typing = subtitleOverride == null && state.typing != null,
                    online = state.isOnline,
                    avatarFileId = state.avatarFileId,
                    fileState = { viewModel.fileState(it) },
                    showBack = showBack,
                    onBack = onBack,
                    onTitleClick = onOpenChatProfile,
                    canCall = isDirect && !isSavedChat,
                    onCall = { video -> onCall(viewModel.chatId, video) },
                    overflowOpen = overflowOpen,
                    onOverflow = { overflowOpen = it },
                    onSearch = { pickerOpen = false; attachOpen = false; searchActive = true },
                    onWallpaper = { wallpaperDialog = true },
                    onGift = if (isDirect && canGift == true) ({ giftOpen = true }) else null,
                    onSecret = if (secretInfo.canAct && !threadMode) ({ secretDialog = true }) else null,
                    secret = secretChat,
                    onScheduled = if (state.isSecret) null else ({
                        viewModel.refreshScheduled()
                        scheduledSheetOpen = true
                    }),
                    onVoiceChat = if (state.isGroup || state.isChannel) ({ voiceChatOpen = true }) else null,
                    onDeleteChat = if (isDirect) ({ deleteChatConfirm = true }) else null,
                    onBlock = if (isDirect && !isSavedChat) ({ blockConfirm = true }) else null,
                    chatId = viewModel.chatId,
                )
            }
            // API 2.4: кнопки плагинов под шапкой чата (register_ui slot=chat_top_bar)
            if (!secretChat) app.yougram.plugin.PluginSlot(
                app.yougram.plugin.PluginUi.CHAT_TOP_BAR,
                Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                chatId = viewModel.chatId,
            )

            if (state.pinned.isNotEmpty()) {
                val pinPlate = if (fullBar) Modifier else Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    .glass(backdrop, glass, RoundedCornerShape(22.dp), chatBarTint)
                Box(pinPlate) {
                    // Каждый тап ведёт к показанному закрепу и переключает плашку на следующий, более старый.
                    val current = pinIndex % state.pinned.size
                    PinnedBar(
                        text = state.pinned[current].text,
                        count = state.pinned.size,
                        number = state.pinned.size - current,
                        onClick = {
                            viewModel.jumpTo(state.pinned[current].id)
                            pinIndex = (current + 1) % state.pinned.size
                        },
                    )
                }
            }

        }

        Box(
            Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { bottomBarPx = it.height }
                .layout { measurable, constraints ->
                    val panel = measurable.measure(constraints)
                    val inset = DockInset.roundToPx()
                    layout(panel.width, (panel.height - inset).coerceAtLeast(0)) {
                        panel.placeRelative(0, -inset)
                    }
                }
                .glass(
                    backdrop, glass.copy(opacity = glass.opacity.coerceAtLeast(0.62f)), InputDockShape,
                    tint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f)
                        MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surface,
                )
                .padding(top = DockInset),
        ) {
            when {
                state.canJoin -> JoinBar(
                    channel = state.isChannel,
                    joining = state.joining,
                    onJoin = viewModel::join,
                )

                state.loading && secretChat -> Spacer(Modifier.height(54.dp))
                (secretChat && secretInfo.status != SecretState.Ready) || !state.canSendMessages || state.savedReadOnly -> ReadOnlyBar()

                else -> Column {
                    // Пилюля записи голосового: вместо поля ввода — индикатор, таймер и кнопки завершения.
                    AnimatedVisibility(visible = voiceDragging, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        VoiceRecordingBar(
                            seconds = voiceSeconds,
                            locked = voiceHold == HOLD_LOCKED || voiceHold == HOLD_CANCELLED,
                            tapMode = voiceTapMode,
                            cancelled = voiceHold == HOLD_CANCELLED,
                            onSend = { finishVoice(true) },
                            onCancel = { finishVoice(false) },
                        )
                    }

                    // API 2.4: кнопки плагинов над полем ввода (register_ui slot=chat_input)
                    if (!secretChat) app.yougram.plugin.PluginSlot(
                        app.yougram.plugin.PluginUi.CHAT_INPUT,
                        Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        chatId = viewModel.chatId,
                    )
                    Composer(
                        viewModel = viewModel,
                        mode = mode,
                        input = input,
                        container = container,
                        onCancelMode = {
                            if (mode is ComposerMode.Edit) input.replace("")
                            mode = ComposerMode.Idle
                        },
                        allowInline = !secretChat && viewModel.savedTopicId == 0L && viewModel.savedTag.isBlank(),
                        paidStars = state.paidMessageStars,
                        replyKeysVisible = showKeys,
                        toggleReplyKeys = if (replyKeys == null || mode is ComposerMode.Edit) null else ({
                            if (showKeys) closedKeyboard = keyboardMessage
                            else {
                                pickerOpen = false
                                attachOpen = false
                                focusManager.clearFocus()
                                keyboard?.hide()
                                closedKeyboard = null
                            }
                        }),
                        pickerOpen = pickerOpen,
                        attachOpen = attachOpen,
                        voiceRecording = voiceDragging,
                        onVoicePress = startVoiceTap,
                        onVoiceDrag = onVoiceDrag,
                        onVoiceRelease = onVoiceRelease,
                        onRoundHoldStart = onRoundHoldStart,
                        onRoundHoldDrag = onRoundHoldDrag,
                        onRoundHoldRelease = onRoundHoldRelease,
                        onTogglePicker = {
                            if (pickerOpen) {
                                pickerOpen = false
                            } else {
                                focusManager.clearFocus()
                                keyboard?.hide()
                                attachOpen = false
                                pickerOpen = true
                            }
                        },
                        onFieldFocus = { pickerOpen = false; attachOpen = false; closedKeyboard = keyboardMessage },
                        onAttach = {
                            if (attachOpen) {
                                attachOpen = false
                            } else {
                                focusManager.clearFocus()
                                keyboard?.hide()
                                pickerOpen = false
                                attachOpen = true
                            }
                        },
                        onSend = { submit() },
                        onSendOptions = { sendOptionsOpen = true },
                        canShowOptions = !state.isSecret,
                        onGallery = {
                            attachOpen = false
                            pickerOpen = false
                            pickPhotoVideo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        onStickers = {
                            focusManager.clearFocus()
                            keyboard?.hide()
                            attachOpen = false
                            stickerQuery = ""
                            pickerTab = PickerTab.Stickers
                            pickerOpen = true
                        },
                        botMenu = state.botMenu,
                        onBotMenu = {
                            state.botMenu?.let { m ->
                                focusManager.clearFocus()
                                keyboard?.hide()
                                openMiniAppFromBar(
                                    MiniAppRequest(
                                        chatId = viewModel.chatId,
                                        botUserId = m.botUserId,
                                        botName = m.botName,
                                        url = m.url,
                                    ),
                                )
                            }
                        },
                        botCommands = state.botCommands,
                        onPickCommand = { cmd ->
                            // Команда с «@бот» из групп отправляется как есть; в личке сразу уходит боту.
                            input.replace("")
                            viewModel.send("/$cmd")
                        },
                    )

                    Column(Modifier.onSizeChanged { panelPx = it.height }) {
                        if (showKeys && replyKeys != null && !voiceDragging) {
                            ReplyKeyboardPanel(replyKeys.first, Modifier.windowInsetsPadding(WindowInsets.navigationBars)) { key ->
                                when {
                                    key.sendable && state.paidMessageStars == 0L -> {
                                        if (replyKeys.first.oneTime) closedKeyboard = keyboardMessage
                                        viewModel.send(key.text, replyToId = keyboardMessage.takeIf { viewModel.chatId < 0 },
                                            onRejected = { if (closedKeyboard == keyboardMessage) closedKeyboard = null })
                                    }
                                    key.webAppUrl != null && viewModel.chatId > 0L ->
                                        openMiniAppFromBar(MiniAppRequest(chatId = viewModel.chatId,
                                            botUserId = viewModel.chatId, botName = state.title, url = key.webAppUrl))
                                    else -> android.widget.Toast.makeText(context,
                                        tr("Эта кнопка пока не поддерживается"), android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        // Панель эмодзи / стикеров / GIF — часть той же стеклянной панели: общий фон, без отдельных углов и «ручки».
                        AnimatedVisibility(
                            visible = pickerOpen,
                            enter = expandVertically(
                                animationSpec = tween(420, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)),
                                expandFrom = Alignment.Top,
                            ) + slideInVertically(
                                animationSpec = tween(420, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)),
                            ) { it / 5 } + fadeIn(tween(280, delayMillis = 40)),
                            exit = shrinkVertically(
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Top,
                            ) + fadeOut(tween(160)),
                        ) {
                            Column {
                                // Фиксированная высота: панель не «прыгает» при смене вкладок; содержимое выезжает в сторону переключения.
                                AnimatedContent(
                                    targetState = pickerTab,
                                    modifier = Modifier.fillMaxWidth().height(368.dp).clipToBounds(),
                                    transitionSpec = {
                                        val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                                        (slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = 500f)) { dir * it / 3 } + fadeIn(tween(200, delayMillis = 60)))
                                            .togetherWith(slideOutHorizontally(tween(180)) { -dir * it / 3 } + fadeOut(tween(120)))
                                    },
                                    label = "pickerTab",
                                ) { tab ->
                                    when (tab) {
                                        PickerTab.Emoji -> EmojiTab(
                                            repository = viewModel.emojiRepository,
                                            onPick = { id, emoji -> input.append(emoji, id) },
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        PickerTab.Stickers -> StickerTab(
                                            viewModel = viewModel,
                                            query = stickerQuery,
                                            onQueryChange = { stickerQuery = it },
                                            onPickFile = { pickStickerFile.launch("image/*") },
                                            onSend = { sticker ->
                                                sendStickerReply(mode as? ComposerMode.Reply) { ref, restore ->
                                                    viewModel.sendSticker(sticker, 0L, ref, restore)
                                                }
                                            },
                                            onStickerLongPress = if (isDirect) ({ sticker -> stickerEffect = sticker }) else null,
                                        )
                                        PickerTab.Gif -> GifTab(
                                            viewModel = viewModel,
                                            onPickFile = { pickMedia.launch("image/gif") },
                                            onSent = { pickerOpen = false },
                                            onGifLongPress = if (isDirect) ({ gif -> gifEffect = gif }) else null,
                                        )
                                    }
                                }
                                PickerTabs(selected = pickerTab, onSelect = { pickerTab = it })
                                Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                            }
                        }

                        // Панель вложений: та же анимация и тот же стиль кнопок, что у панели эмодзи.
                        AnimatedVisibility(
                            visible = attachOpen,
                            enter = expandVertically(
                                animationSpec = tween(420, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)),
                                expandFrom = Alignment.Top,
                            ) + slideInVertically(
                                animationSpec = tween(420, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)),
                            ) { it / 5 } + fadeIn(tween(280, delayMillis = 40)),
                            exit = shrinkVertically(
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Top,
                            ) + fadeOut(tween(160)),
                        ) {
                            Column {
                                AttachActionsPanel(
                                    onFile = { attachOpen = false; pickFile.launch("*/*") },
                                    onMedia = {
                                        attachOpen = false
                                        pickPhotoVideo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                    },
                                    onPoll = { attachOpen = false; pollOpen = true },
                                    onLocation = { attachOpen = false; locationOpen = true },
                                    onVoice = {
                                        attachOpen = false
                                        voiceTapMode = true
                                        startVoiceTap()
                                    },
                                    onRound = { attachOpen = false; openRound() },
                                    onMusic = { attachOpen = false; pickAudio.launch("audio/*") },
                                    onArticle = { attachOpen = false; articleOpen = true },
                                    onChecklist = { attachOpen = false; checklistOpen = true },
                                    onContact = { attachOpen = false; pickContact.launch(null) },
                                )
                                Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                            }
                        }
                    }
                }
            }
        }

        state.unreadReactionId?.let { id ->
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = with(density) { bottomBarPx.toDp() } + if (atBottom) 12.dp else 68.dp),
                shape = CircleShape, shadowElevation = 4.dp, color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Box(Modifier.size(48.dp).combinedClickable(
                    onClick = { viewModel.jumpTo(id) },
                    onLongClickLabel = tr("Отметить все реакции прочитанными"),
                    onLongClick = { viewModel.readAllReactions() },
                ), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Favorite, tr("Новые реакции"))
                }
            }
        }

        ScrollDownFab(
            visible = positionReady && !atBottom,
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = with(density) { bottomBarPx.toDp() } + 12.dp),
        )

        state.error?.let { err ->
            ErrorSnack(
                text = err,
                onDismiss = viewModel::dismissError,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = with(density) { bottomBarPx.toDp() } + 12.dp),
            )
        }

        // Эффект сообщения — последним слоем, поверх шапки, поля ввода и панелей эмодзи/вложений.
        playingEffect?.let { (effect, alignEnd) ->
            MessageEffectOverlay(
                effect = effect,
                viewModel = viewModel,
                alignEnd = alignEnd,
                onDone = { playingEffect = null },
            )
        }
    }

    }

    // ───── диалоги и панели ─────
    if (roundOpen) {
        VideoNoteRecorderDialog(
            onSend = { path, seconds, length, effectId ->
                roundOpen = false
                roundHold = HOLD_NONE
                roundAuto = false
                scope.launch { viewModel.sendVideoNote(path, seconds, length, effectId) }
                if (effectId != 0L) playEffect(effectId, true)
                haptics(Haptics.Kind.Confirm)
            },
            effectPicker = if (isDirect) effectPicker else null,
            onDismiss = { roundOpen = false; roundHold = HOLD_NONE; roundAuto = false },
            autoStart = roundAuto,
            hold = roundHold,
            camera = cameraPrefs,
            onCameraUsed = { used -> settings.updateCamera { it.copy(lastFront = used) } },
        )
    }

    if (locationOpen) {
        LocationDialog(
            onDismiss = { locationOpen = false },
            onSend = { lat, lon, accuracy, livePeriod, proximityRadius ->
                locationOpen = false
                viewModel.sendLocation(lat, lon, accuracy, livePeriod, proximityRadius)
                if (livePeriod > 0) viewModel.ensureLiveLocation(locationContext)
            },
            onSendVenue = { venue ->
                locationOpen = false
                viewModel.sendVenue(venue)
            },
            searchVenues = viewModel::searchVenues,
            allowProximity = isDirect,
        )
    }

    if (articleOpen) {
        ArticleDialog(
            onDismiss = { articleOpen = false },
            onSend = { link ->
                articleOpen = false
                viewModel.send(link)
            },
        )
    }

    if (checklistOpen) {
        ChecklistDialog(
            onDismiss = { checklistOpen = false },
            onSend = { title, tasks, add, mark ->
                checklistOpen = false
                viewModel.sendChecklist(title, tasks, add, mark)
            },
        )
    }

    if (pollOpen) {
        PollDialog(
            onDismiss = { pollOpen = false },
            onSend = { q, options, anonymous, multiple ->
                pollOpen = false
                viewModel.sendPoll(q, options, anonymous, multiple)
            },
        )
    }

    if (voiceChatOpen) {
        app.yougram.feature.calls.ui.VoiceChatDialog(
            repository = viewModel.groupCalls,
            chatId = viewModel.chatId,
            onDismiss = { voiceChatOpen = false },
        )
    }

    // Разбор ссылок нужен только при открытии меню или отправке с выбранной карточкой.
    val urls = if (sendOptionsOpen || previewOpen) remember(input.text) { previewUrls(input.text) } else emptyList()
    if (sendOptionsOpen) {
        SendOptionsDialog(
            onDismiss = { sendOptionsOpen = false },
            onSchedule = { sendOptionsOpen = false; scheduleOpen = true },
            onSilent = { sendOptionsOpen = false; submit(silent = true) },
            onEffect = if (isDirect) ({ sendOptionsOpen = false; effectOpen = true }) else null,
            onPreview = if (urls.isNotEmpty()) ({ sendOptionsOpen = false; previewOpen = true }) else null,
        )
    }

    if (previewOpen && urls.isNotEmpty()) {
        PreviewDialog(urls, preview?.takeIf { it.url in urls }, onDismiss = { previewOpen = false }) {
            preview = it
            previewOpen = false
        }
    }

    if (effectOpen) {
        MessageEffectDialog(
            loadEffects = { viewModel.messageEffects() },
            loadPremium = { viewModel.isPremium() },
            onDismiss = { effectOpen = false },
            onPick = { effectId ->
                effectOpen = false
                submit(effectId = effectId)
            },
        )
    }

    paidFor?.let { id ->
        PaidReactionDialog(
            onDismiss = { paidFor = null },
            onSend = { stars -> paidFor = null; viewModel.sendPaidReaction(id, stars) },
        )
    }

    if (scheduleOpen) {
        val premium by produceState(false, viewModel) { value = viewModel.isPremium() }
        ScheduleSendDialog(
            canWhenOnline = isDirect,
            canRepeat = premium,
            onDismiss = { scheduleOpen = false },
            onConfirm = { schedule ->
                scheduleOpen = false
                submit(schedule = schedule)
            },
        )
    }

    if (scheduledSheetOpen) {
        ScheduledMessagesSheet(
            items = scheduled,
            canWhenOnline = isDirect,
            onDismiss = { scheduledSheetOpen = false },
            onSendNow = viewModel::sendScheduledNow,
            onReschedule = viewModel::rescheduleMessage,
            onDelete = viewModel::deleteScheduled,
        )
    }

    pendingMedia?.let { pending ->
        MediaComposerDialog(
            pending = pending,
            onDismiss = { discardCopies(context, listOf(pending.path)); pendingMedia = null },
            onSend = { path, caption ->
                pendingMedia = null
                when (pending.kind) {
                    PendingKind.PHOTO -> viewModel.sendPhoto(path, caption)
                    PendingKind.GIF -> viewModel.sendAnimation(path, caption = caption)
                    PendingKind.VIDEO -> viewModel.sendDocument(path, caption)
                }
            },
            effectPicker = if (isDirect) effectPicker else null,
            onSendWithEffect = { path, caption, effectId ->
                pendingMedia = null
                when (pending.kind) {
                    PendingKind.PHOTO -> viewModel.sendPhoto(path, caption, effectId)
                    PendingKind.GIF -> viewModel.sendAnimation(path, caption = caption, effectId = effectId)
                    PendingKind.VIDEO -> viewModel.sendDocument(path, caption, effectId)
                }
                playEffect(effectId, true)
            },
        )
    }

    albumPaths?.let { paths ->
        AlbumComposerDialog(
            paths = paths,
            effectPicker = effectPicker,
            onDismiss = { discardCopies(context, paths); albumPaths = null },
            onSend = { caption, effectId ->
                albumPaths = null
                viewModel.sendPhotoAlbum(paths, caption, effectId)
                if (effectId != 0L) playEffect(effectId, true)
            },
        )
    }

    stickerEffect?.let { sticker ->
        MessageEffectDialog(
            loadEffects = effectPicker.load,
            loadPremium = effectPicker.premium,
            onDismiss = { stickerEffect = null },
            onPick = { effectId ->
                stickerEffect = null
                sendStickerReply(mode as? ComposerMode.Reply) { ref, restore ->
                    viewModel.sendSticker(sticker, effectId, ref, restore)
                }
                playEffect(effectId, true)
            },
        )
    }

    gifEffect?.let { gif ->
        MessageEffectDialog(
            loadEffects = effectPicker.load,
            loadPremium = effectPicker.premium,
            onDismiss = { gifEffect = null },
            onPick = { effectId ->
                gifEffect = null
                pickerOpen = false
                viewModel.sendGif(gif, effectId)
                playEffect(effectId, true)
            },
        )
    }

    pendingFiles?.let { files ->
        FilesComposerDialog(
            paths = files,
            effectPicker = effectPicker,
            onDismiss = { discardCopies(context, files); pendingFiles = null },
            onSend = { caption, effectId ->
                pendingFiles = null
                viewModel.sendDocuments(files, caption, effectId)
                if (effectId != 0L) playEffect(effectId, true)
            },
        )
    }

    viewer?.let { gallery ->
        val items = remember(gallery) { gallery.pages.map { it.media } }
        PhotoViewer(
            items = items, startIndex = gallery.start, fileState = viewModel::fileState,
            download = { id, priority -> viewModel.download(id, priority) },
            onDismiss = { viewer = null }, gallery = gallery,
            author = { message ->
                if (message.isOutgoing) tr("Вы") else message.senderKey?.let { senders[it]?.name } ?: state.title
            },
            onJump = { id -> viewer = null; viewModel.jumpTo(id) },
            onPauseDownload = viewModel::pauseDownload,
        )
    }

    if (stickerSet != 0L) StickerSetSheet(setId = stickerSet, viewModel = viewModel, onDismiss = { stickerSet = 0L })

    forwardOf?.let { ids ->
        ForwardSheet(viewModel, onDismiss = { forwardOf = null }, onPick = { to, _ ->
            viewModel.forward(ids, to)
            selected = emptySet()
        })
    }

    if (confirmDelete && selected.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(tr("Удалить сообщения у всех? ({0})", selected.size)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(selected.toList())
                    selected = emptySet()
                    confirmDelete = false
                }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Отмена") } },
        )
    }
    translateId?.let { TranslationDialog(it, viewModel) { translateId = null } }
    quoteFor?.let { message ->
        val limit by produceState<Int?>(null, viewModel) { value = viewModel.quoteLimit() }
        QuoteDialog(message, limit, onDismiss = { quoteFor = null }) { quote ->
            mode = ComposerMode.Reply(message, quote)
            quoteFor = null
        }
    }
    replyElsewhere?.let { message ->
        val target = replyTarget
        if (target == null) {
            ForwardSheet(
                viewModel, replying = true,
                onDismiss = { if (replyTarget == null) replyElsewhere = null },
                onPick = { id, title -> replyTarget = id to title },
            )
        } else {
            ExternalReplyDialog(message, target.second, onDismiss = {
                replyElsewhere = null
                replyTarget = null
            }) { text -> viewModel.replyElsewhere(target.first, message.id, text) }
        }
    }
    // «Сохранить в файлы»: ждём выбор места в системном проводнике, затем копируем файл.
    var exportMedia by remember { mutableStateOf<MediaItem?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val media = exportMedia
        exportMedia = null
        if (uri == null || media == null) return@rememberLauncherForActivityResult
        scope.launch {
            val path = app.yougram.feature.chat.ui.awaitFilePath(media.fileId, viewModel::fileState, { id, p -> viewModel.download(id, p) })
            val ok = path != null && app.yougram.feature.chat.ui.exportToUri(context, path, uri)
            Toast.makeText(context, if (ok) tr("Сохранено") else tr("Не удалось сохранить"), Toast.LENGTH_SHORT).show()
        }
    }

    var receiptFor by remember(viewModel) { mutableStateOf<Long?>(null) }
    receiptFor?.let { id ->
        ReceiptDialog(viewModel, id, state.isGroup, onProfile = { viewModel.openSender(it, onOpenProfile) }) {
            receiptFor = null
        }
    }
    menuFor?.let { entry ->
        val m = entry.message
        val pinned = state.pinned.any { it.id == m.id }
        // Реакции в меню — только разрешённые в этом чате; иначе TDLib отвечает «The reaction isn't available for the message».
        val allowed by produceState<ReactionChoices?>(null, m.id) { if (!state.isSecret) value = viewModel.availableReactions(m.id) }
        val external by produceState(false, m.id) {
            if (!state.isSecret) value = runCatching { viewModel.canReplyElsewhere(m.id) }.getOrDefault(false)
        }
        val choices = allowed
        val quick = remember(choices, prefs.doubleTapReaction) {
            reactionStrip(choices?.items.orEmpty(), prefs.doubleTapReaction)
        }
        ChatPalette(config = chosenWall?.config?.value ?: WallpaperStore.get(context).config.collectAsState().value, prefs = prefs) { MessageMenu(
            secret = state.isSecret,
            message = m,
            receiptAction = if (m.isOutgoing && !m.isService && !state.isSecret &&
                (state.isGroup || isDirect) && m.delivery == app.yougram.feature.chat.data.DeliveryState.Sent)
                tr(if (state.isGroup) "Кто прочитал" else "Время прочтения") to {
                    receiptFor = m.id
                    menuFor = null
                } else null,
            onRetry = if (m.canRetrySend) ({ viewModel.retryFailedMessage(m.id) }) else null,
            isRead = state.isRead(m),
            canEdit = m.isOutgoing && m.media == null && m.poll == null && m.location == null && m.card == null && !m.isService,
            canSave = m.media != null,
            canShadowBan = false,
            canWatchTyping = false,
            watchingTyping = false,
            reactions = quick,
            choices = choices,
            emojiRepository = viewModel.emojiRepository,
            onSelect = { toggleSelection(entry) },
            onQuote = if (m.text.isNotBlank() && state.canSendMessages && !state.savedReadOnly) ({ quoteFor = m }) else null,
            onReplyElsewhere = if (external) ({ replyElsewhere = m }) else null,
            onTranslate = if (!state.isSecret && m.text.isNotBlank()) ({ translateId = m.id }) else null,
            onDismiss = { menuFor = null },
            onReact = { pick ->
                menuFor = null
                if (pick.emoji == app.yougram.feature.chat.data.PAID_REACTION) {
                    paidFor = m.id
                } else {
                    viewModel.react(m.id, pick.emoji, big = pick.big) { applied ->
                        if (!reducedEffects && applied != null) {
                            reactionUi.flight = ReactionFlight(m.id, pick.copy(emoji = applied))
                        }
                    }
                }
            },
            onReply = { mode = ComposerMode.Reply(m); menuFor = null },
            onSave = {
                menuFor = null
                val media = m.media
                if (media != null) scope.launch {
                    if (media.locked) {
                        Toast.makeText(context, tr("Сначала откройте медиа"), Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    val ready = viewModel.fileState(media.fileId).first().path != null
                    if (!ready) Toast.makeText(context, tr("Загрузка файла…"), Toast.LENGTH_SHORT).show()
                    val path = app.yougram.feature.chat.ui.awaitFilePath(media.fileId, viewModel::fileState, { id, p -> viewModel.download(id, p) })
                    val ok = path != null && app.yougram.feature.chat.ui.saveMedia(context, path, media)
                    Toast.makeText(
                        context,
                        when {
                            ok -> tr("Сохранено")
                            path == null -> tr("Не удалось скачать файл")
                            else -> tr("Не удалось сохранить")
                        },
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
            onExport = if (m.media?.locked == false) ({
                menuFor = null
                val media = m.media
                if (media != null) {
                    exportMedia = media
                    val ext = media.name.substringAfterLast('.', "")
                    val fallback = when (media.kind) {
                        MediaKind.PHOTO, MediaKind.STICKER -> "jpg"
                        MediaKind.VIDEO, MediaKind.VIDEO_NOTE, MediaKind.ANIMATION -> "mp4"
                        MediaKind.VOICE -> "ogg"
                        MediaKind.AUDIO -> "mp3"
                        else -> ""
                    }
                    val base = media.name.ifBlank { "yougram_${media.fileId}" }
                    exportLauncher.launch(if (ext.isNotEmpty() || fallback.isEmpty()) base else "$base.$fallback")
                }
            }) else null,
            onForward = { forwardOf = entry.ids.sorted(); menuFor = null },
            isPinned = pinned,
            onPin = { if (pinned) viewModel.unpin(m.id) else viewModel.pin(m.id); menuFor = null },
            onEdit = { mode = ComposerMode.Edit(m); input.replace(m.text, m.emojis, m.mentions); preview = null; menuFor = null },
            onDelete = { viewModel.delete(listOf(m.id)); menuFor = null },
            onShadowBan = { menuFor = null },
            onToggleTypingWatch = { menuFor = null },
            onCopy = if (m.text.isNotEmpty()) ({ copyToClipboard(context, m.text); menuFor = null }) else null,
            onCopyLink = {
                menuFor = null
                scope.launch {
                    val link = viewModel.messageLink(m.id)
                    if (link != null) copyToClipboard(context, link)
                    else Toast.makeText(context, tr("Ссылка недоступна"), Toast.LENGTH_SHORT).show()
                }
            },
            onNote = { noteFor = m; menuFor = null },
            // Статистика сообщения: только в каналах и только для обычных сообщений; права проверяет сервер.
            onStats = if (state.isChannel && !m.isService && m.id > 0) ({ statsFor = m.id; menuFor = null }) else null,
            hasNote = app.yougram.feature.extras.MessageNotesStore.get(context).get(viewModel.chatId, m.id) != null,
            chatId = viewModel.chatId,
            anchor = menuAnchor,
        ) }
    }

    statsFor?.let { id ->
        app.yougram.feature.groupadmin.ui.ContentStatsDialog(chatId = viewModel.chatId, messageId = id, onDismiss = { statsFor = null })
    }

    noteFor?.let { m ->
        val notes = app.yougram.feature.extras.MessageNotesStore.get(context)
        val existing = notes.get(viewModel.chatId, m.id)
        app.yougram.feature.extras.MessageNoteDialog(
            messagePreview = m.summary.ifBlank { m.text },
            initial = existing?.text.orEmpty(),
            onSave = { notes.set(viewModel.chatId, m.id, it, m.summary.ifBlank { m.text }); noteFor = null },
            onDelete = if (existing != null) ({ notes.remove(viewModel.chatId, m.id); noteFor = null }) else null,
            onDismiss = { noteFor = null },
        )
    }
}

private fun copyToClipboard(context: android.content.Context, text: String) {
    val cm = context.getSystemService(android.content.ClipboardManager::class.java)
    cm?.setPrimaryClip(android.content.ClipData.newPlainText("YouGram", text))
}

@Composable
private fun ScrollDownFab(visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = scaleIn(spring(stiffness = 600f)) + fadeIn(),
        exit = scaleOut() + fadeOut(),
    ) {
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = tr("Вниз")) }
    }
}

// ───────────────────────── Top bar ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatTopBar(
    backdrop: app.yougram.core.ui.glass.BackdropState,
    muted: Boolean,
    muteEnabled: Boolean,
    onToggleMute: () -> Unit,
    title: String,
    subtitle: String,
    typing: Boolean,
    online: Boolean,
    avatarFileId: Int?,
    fileState: (Int) -> kotlinx.coroutines.flow.Flow<app.yougram.feature.chat.data.FileState>,
    showBack: Boolean,
    onBack: () -> Unit,
    onTitleClick: () -> Unit,
    canCall: Boolean,
    onCall: (Boolean) -> Unit,
    overflowOpen: Boolean,
    onOverflow: (Boolean) -> Unit,
    onSearch: () -> Unit,
    onWallpaper: () -> Unit,
    onGift: (() -> Unit)?,
    onSecret: (() -> Unit)?,
    secret: Boolean,
    onScheduled: (() -> Unit)? = null,
    onVoiceChat: (() -> Unit)? = null,
    onDeleteChat: (() -> Unit)? = null,
    onBlock: (() -> Unit)? = null,
    chatId: Long = 0L,
) {
    val pluginApi = app.yougram.plugin.LocalPluginApi.current
    val pluginActions by (pluginApi?.actions ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList<app.yougram.plugin.PluginAction>())).collectAsState()
    val chatMenuActions = remember(pluginActions, secret) { pluginActions.filter { !secret && it.where == "chat_menu" } }
    ChatHeader(
        backdrop = backdrop, title = title, subtitle = subtitle, active = typing || online,
        avatarFileId = avatarFileId, fileState = fileState, showBack = showBack,
        onBack = onBack, onTitleClick = onTitleClick, muted = muted, muteEnabled = muteEnabled,
        onToggleMute = onToggleMute, canCall = canCall, onCall = onCall,
        menuOpen = overflowOpen, onMore = { onOverflow(true) },
    ) {
        ChatActionMenu(overflowOpen, onDismiss = { onOverflow(false) }) {
            add(ChatAction(tr("Поиск"), Icons.Filled.Search, action = onSearch))
            if (onGift != null) add(ChatAction(tr("Отправить подарок"), Icons.Filled.CardGiftcard, action = onGift))
            add(ChatAction(tr("Обои и тема"), Icons.Filled.Palette, action = onWallpaper))
            if (onSecret != null) add(ChatAction(tr(if (secret) "Закрыть секретный чат" else "Начать секретный чат"),
                Icons.Filled.Lock, danger = secret, action = onSecret))
            if (onScheduled != null) add(ChatAction(tr("Отложенные"), Icons.Filled.Schedule, action = onScheduled))
            if (onVoiceChat != null) add(ChatAction(tr("Голосовой чат"), Icons.Filled.Mic, action = onVoiceChat))
            add(ChatAction(tr("Профиль"), Icons.Filled.Person, action = onTitleClick))
            chatMenuActions.forEach { item ->
                add(ChatAction(item.title, app.yougram.plugin.PluginUi.icon(item.icon)) {
                    pluginApi?.invokeAction(item, chatId, 0L)
                })
            }
            if (onDeleteChat != null) add(ChatAction(tr("Удалить чат"), Icons.Filled.Delete, true, onDeleteChat))
            if (onBlock != null) add(ChatAction(tr("Заблокировать"), Icons.Filled.Block, true, onBlock))
        }
    }
}

@Composable
private fun PinnedBar(text: String, count: Int, number: Int, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(color = Color.Transparent, modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 3.dp, height = 28.dp).clip(CircleShape).background(scheme.primary))
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (count > 1) tr("Закреплённое сообщение ({0})", "$number/$count") else "Закреплённое сообщение",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.primary,
                )
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Filled.PushPin, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}

// Параметры движения пузыря из SlimChat You. Плашки даты и непрочитанных остаются на месте.
@Composable
private fun Modifier.messageArrival(key: Long, fresh: Boolean, origin: Float): Modifier {
    if (!fresh) return this
    val enter = remember(key) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(enter) { enter.animateTo(1f, spring(dampingRatio = .88f, stiffness = 300f)) }
    return graphicsLayer {
        val k = enter.value
        alpha = k.coerceIn(0f, 1f)
        translationY = (1f - k) * 64.dp.toPx()
        scaleX = .94f + .06f * k
        scaleY = scaleX
        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(origin, 1f)
    }
}

// ───────────────────────── Message list ─────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageList(
    positionReady: Boolean,
    unreadKey: Long?,
    topPad: androidx.compose.ui.unit.Dp,
    bottomPad: androidx.compose.ui.unit.Dp,
    bottomShift: () -> Float,
    entries: List<ChatEntry>,
    listState: LazyListState,
    state: ChatUiState,
    textSize: Int,
    bubbleRadius: Int,
    viewModel: ChatViewModel,
    senders: Map<Long, app.yougram.feature.chat.data.SenderInfo>,
    replies: Map<ReplyRef, app.yougram.feature.chat.data.ReplyPreview>,
    onOpenMedia: (ChatEntry, Int) -> Unit,
    onOpenProfile: (Long) -> Unit,
    onWrite: (Long) -> Unit,
    onOpenComments: (Long, Long) -> Unit,
    onLongPress: (ChatEntry, MessageAnchor) -> Unit,
    onReact: (Long, String) -> Unit,
    selected: Set<Long>,
    highlight: ReplyRef?,
    flashTick: Int,
    jumping: BooleanArray,
    onSelect: (ChatEntry) -> Unit,
    onReplyTap: (ReplyRef) -> Unit,
    onSwipeReply: (MessageItem) -> Unit,
    onDoubleTapReact: (MessageItem, (String?) -> Unit) -> Unit,
) {
    // Без отскока: пружина expressive заставляла соседние сообщения дёргаться при изменении высоты.
    val motion = remember { androidx.compose.material3.MotionScheme.standard() }
    val reduceMotion = rememberReduceMotion()
    val configuration = LocalConfiguration.current
    val scale = messageScale(configuration.smallestScreenWidthDp)
    val density = LocalDensity.current
    val messageDensity = remember(density, scale) {
        androidx.compose.ui.unit.Density(density.density * scale, density.fontScale)
    }
    val scrollGuard = remember(listState) { MessageScrollGuard { listState.isScrollInProgress } }
    // Быстрый скролл: не запускаем анимацию появления и не создаём новые плееры и Lottie.
    val flinging = remember(listState) { mutableStateOf(false) }
    val fastStep = with(density) { 36.dp.toPx() }
    val speedGuard = remember(listState, fastStep) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (kotlin.math.abs(consumed.y) > fastStep) flinging.value = true
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect { if (!it) flinging.value = false }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides messageDensity, LocalListFlinging provides flinging) {
        LazyColumn(
            state = listState,
            reverseLayout = true,
            modifier = Modifier.fillMaxSize().motionBlurVertical().nestedScroll(scrollGuard).nestedScroll(speedGuard).graphicsLayer {
                alpha = if (positionReady) 1f else 0f
                translationY = -bottomShift()
            },
            // contentPadding физический и при reverseLayout не меняется местами: top — у верхней панели, bottom — у нижней.
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 12.dp, end = 12.dp,
                top = topPad / scale,
                bottom = bottomPad / scale + 8.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(if (selected.isEmpty()) 1.dp else 0.dp, Alignment.Bottom),
        ) {
            items(
                count = entries.size,
                key = { entries[it].key },
                // Тип контента: Compose переиспользует разметку пузырей одного вида, а не пересобирает с нуля.
                contentType = {
                    val e = entries[it]
                    when {
                        e.message.isService -> 0
                        e.albumMedia.size > 1 -> 1
                        e.message.media != null -> 2
                        else -> 3
                    }
                },
            ) { index ->
                val entry = entries[index]
                val older = entries.getOrNull(index + 1)      // reverseLayout: следующий в списке — более старый
                val newer = entries.getOrNull(index - 1)
                val m = entry.message
                val sameAsOlder = remember(m.date, older?.message?.date) {
                    older != null && sameDay(older.message.date, m.date)
                }

                // Разделитель даты показываем над первым сообщением дня (визуально выше → рисуется после в reverse).
                // animateItem: удалённое сообщение плавно гаснет, а соседние мягко сдвигаются на его место.
                // Появление при пролистывании, масштаб — от стороны пузыря.
                val originX = if (m.isOutgoing) 1f else 0f
                val fresh = remember(entry.key, reduceMotion) {
                    !reduceMotion && positionReady && entry.arrival?.isRecent(System.nanoTime()) == true
                }
                Column(
                    Modifier
                        .then(if (fresh || reduceMotion) Modifier else Modifier.lazyItemAppear(
                            listState, entry.key, reverseLayout = true, originX = originX,
                            skip = { jumping[0] || flinging.value },
                        ))
                        .then(
                            if (reduceMotion) Modifier else Modifier.animateItem(
                                fadeInSpec = if (fresh) null else motion.defaultEffectsSpec(),
                                placementSpec = motion.defaultSpatialSpec(),
                                fadeOutSpec = motion.fastEffectsSpec(),
                            ),
                        ),
                ) {
                    entry.ids.firstOrNull { it in state.historyGaps }?.let { edge ->
                        androidx.compose.material3.FilledTonalButton(
                            onClick = { viewModel.fillGap(edge) },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) { Text(tr("Загрузить пропущенные сообщения")) }
                    }
                    if (!sameAsOlder) DateChip(m.date)
                    if (entry.key == unreadKey) UnreadDivider()

                    if (m.isService) {
                        val joined = m.joinedUserIds
                        if (joined.isEmpty()) {
                            ServiceMessage(m.text)
                        } else {
                            // «Ник присоединился к группе»: ник — @username, а без него имя; тип чата берём из самого чата.
                            joined.forEach { id -> LaunchedEffect(id) { viewModel.ensureSender(id) } }
                            val names = joined.joinToString(", ") { id ->
                                senders[id]?.let { s -> s.username?.let { "@$it" } ?: s.name } ?: "…"
                            }
                            val chatType = tr(if (state.isChannel) "каналу" else if (state.isGroup) "группе" else "чату")
                            ServiceMessage(tr(if (joined.size > 1) "{0} присоединились к {1}" else "{0} присоединился к {1}", names, chatType))
                        }
                    } else {
                        val groupedWithOlder = entry.key != unreadKey && older != null && sameAsOlder &&
                            sameMessageRun(older.message, m)
                        val groupedWithNewer = newer != null && newer.key != unreadKey &&
                            sameDay(newer.message.date, m.date) && sameMessageRun(m, newer.message)

                        LaunchedEffect(m.senderKey) { m.senderKey?.let(viewModel::ensureSender) }
                        LaunchedEffect(m.reply) { m.reply?.let(viewModel::ensureReply) }

                        val target = highlight?.takeIf { it.messageId in entry.ids }
                        val flash = if (target != null) Modifier.jumpFlash(flashTick, MaterialTheme.colorScheme.primary) else Modifier
                        Box(Modifier.fillMaxWidth().then(flash).messageArrival(entry.key, fresh, originX)) {
                            @Composable
                            fun EntryRow(preview: Boolean, hold: (MessageAnchor) -> Unit) {
                                MessageRow(
                                    entry = entry,
                                    showSender = state.isGroup && !m.isOutgoing && !groupedWithOlder,
                                    sender = m.senderKey?.let { senders[it] },
                                    groupChat = state.isGroup,
                                    inMenu = preview,
                                    showAvatar = !preview && state.isGroup && !m.isOutgoing && !groupedWithNewer,
                                    channel = state.isChannel,
                                    senders = senders,
                                    separate = !preview && index < entries.lastIndex && !groupedWithOlder && selected.isEmpty(),
                                    tailTop = groupedWithOlder,
                                    tailBottom = groupedWithNewer,
                                    edited = state.edits.containsKey(m.id),
                                    read = state.isRead(m),
                                    deleted = m.id in state.deletedIds,
                                    textSize = textSize,
                                    radius = bubbleRadius,
                                    replyPreview = m.reply?.let { replies[it] },
                                    highlightedQuote = target?.takeIf { it.messageId == m.id }?.quote,
                                    viewModel = viewModel,
                                    onOpenMedia = onOpenMedia,
                                    onOpenProfile = onOpenProfile,
                                    onWrite = onWrite,
                                    onOpenComments = onOpenComments,
                                    scrollGuard = scrollGuard,
                                    onLongPress = hold,
                                    onReact = { emoji -> onReact(m.id, emoji) },
                                    onReplyTap = { m.reply?.let(onReplyTap) },
                                    onDoubleTap = { effect -> if (selected.isEmpty()) onDoubleTapReact(m, effect) },
                                    reduceMotion = reduceMotion,
                                    onSwipeReply = { onSwipeReply(m) },
                                )
                            }
                            EntryRow(preview = false) { anchor ->
                                if (!listState.isScrollInProgress) {
                                    val selectedAnchor = if (anchor.bitmap != null) anchor else anchor.copy(
                                        content = {
                                            androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides messageDensity) {
                                                EntryRow(preview = true, hold = {})
                                            }
                                        },
                                    )
                                    onLongPress(entry, selectedAnchor)
                                }
                            }
                            if (selected.isNotEmpty()) {
                                val checked = entry.ids.any { it in selected }
                                Box(
                                    Modifier.matchParentSize()
                                        .background(if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent)
                                        .clickable { onSelect(entry) },
                                    contentAlignment = if (m.isOutgoing) Alignment.CenterStart else Alignment.CenterEnd,
                                ) {
                                    if (checked) Icon(Icons.Filled.Check, tr("Выбрано"), tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageStamp(
    m: MessageItem, edited: Boolean, read: Boolean, ink: Color, modifier: Modifier = Modifier,
    onMedia: Boolean = false, standalone: Boolean = false,
) {
    val mine = m.isOutgoing && !m.channelPost
    val custom = messageColors(mine).metadata
    val solid = !onMedia && !standalone && custom.isSpecified
    fun tone(alpha: Float) = if (solid) custom else ink.copy(alpha = alpha)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (edited) Text(tr("изменено"), style = MaterialTheme.typography.labelSmall,
            color = tone(.5f), maxLines = 1, softWrap = false)
        if (m.effectId != 0L) EffectBadge(m.effectId, onDark = onMedia)
        if (m.viewCount > 0) {
            Icon(Icons.Rounded.Visibility, null, Modifier.size(13.dp), tint = tone(.6f))
            Text(m.viewCount.toString(), style = MaterialTheme.typography.labelSmall,
                color = tone(.6f), maxLines = 1, softWrap = false)
        }
        Text(timeOf(m.date), color = tone(if (standalone) { if (onMedia) .95f else .45f } else .6f), maxLines = 1, softWrap = false,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium, fontSize = if (standalone) 11.sp else 12.sp, letterSpacing = 0.sp,
            ))
        if (mine) MessageReceipt(m.delivery, read, if (solid) custom else ink, onMedia, solid)
    }
}

@Composable
private fun MessageRow(
    entry: ChatEntry,
    showSender: Boolean,
    sender: app.yougram.feature.chat.data.SenderInfo?,
    groupChat: Boolean,
    inMenu: Boolean,
    channel: Boolean,
    senders: Map<Long, app.yougram.feature.chat.data.SenderInfo>,
    separate: Boolean,
    showAvatar: Boolean,
    tailTop: Boolean,
    tailBottom: Boolean,
    edited: Boolean,
    read: Boolean,
    deleted: Boolean,
    textSize: Int,
    radius: Int,
    replyPreview: app.yougram.feature.chat.data.ReplyPreview?,
    highlightedQuote: MessageQuote?,
    viewModel: ChatViewModel,
    onOpenMedia: (ChatEntry, Int) -> Unit,
    onOpenProfile: (Long) -> Unit,
    onWrite: (Long) -> Unit,
    onOpenComments: (Long, Long) -> Unit,
    scrollGuard: MessageScrollGuard,
    onLongPress: (MessageAnchor) -> Unit,
    onReact: (String) -> Unit,
    onReplyTap: () -> Unit,
    onDoubleTap: ((String?) -> Unit) -> Unit,
    reduceMotion: Boolean,
    onSwipeReply: () -> Unit,
) {
    val m = entry.message
    val scheme = MaterialTheme.colorScheme
    val mine = m.isOutgoing && !m.channelPost
    val (container, content) = messageColors(mine)
    val maxWidth = messageWidth(channel && !mine, LocalConfiguration.current.screenWidthDp).dp
    val simple = m.forward == null && m.card == null && m.poll == null && m.location == null &&
        m.buttons.isEmpty() && !m.hasComments && entry.albumMedia.size <= 1
    val emoji = remember(m.text, simple, m.media?.kind, m.formats) {
        if (simple && m.media == null && m.formats.isEmpty()) standaloneEmoji(m.text) else emptyList()
    }
    val bare = simple && (emoji.isNotEmpty() || (m.text.isEmpty() &&
        (m.media?.kind == MediaKind.STICKER || m.media?.kind == MediaKind.VIDEO_NOTE)))

    // Кружок занимает всю строку и стоит по центру: без аватара и без ограничения ширины пузыря.
    val roundNote = entry.albumMedia.size <= 1 && m.media?.kind == MediaKind.VIDEO_NOTE

    val visual = if (entry.albumMedia.size > 1) entry.albumMedia.all {
        it.kind == MediaKind.PHOTO || it.kind == MediaKind.VIDEO
    } else m.media?.kind == MediaKind.PHOTO || m.media?.kind == MediaKind.VIDEO || m.media?.kind == MediaKind.ANIMATION
    val overlayStamp = visual && m.text.isBlank()
    val stampInMedia = entry.albumMedia.size <= 1 && (m.media?.kind == MediaKind.VOICE ||
        (m.media?.kind == MediaKind.DOCUMENT && m.text.isBlank()))
    val embeddedStamp = stampInMedia || overlayStamp || bare
    val big = radius.dp
    val small = minOf(big, 6.dp)
    val replyThreshold = with(LocalDensity.current) { 50.dp.toPx() }
    val limit = with(LocalDensity.current) { 80.dp.toPx() }
    var swipeOffset by remember { mutableFloatStateOf(0f) }
    var settling by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val swipeScope = rememberCoroutineScope()
    val latestReply by rememberUpdatedState(onSwipeReply)
    fun releaseSwipe() {
        settling = swipeScope.launch {
            animate(swipeOffset, 0f, animationSpec = tween(180, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) {
                value, _ -> swipeOffset = value
            }
        }
    }

    val topCorner by androidx.compose.animation.core.animateDpAsState(
        if (tailTop) small else big, androidx.compose.animation.core.tween(180), label = "bubbleTop",
    )
    val bottomCorner by androidx.compose.animation.core.animateDpAsState(
        if (tailBottom) small else big, androidx.compose.animation.core.tween(180), label = "bubbleBottom",
    )
    val shape = RoundedCornerShape(
        topStart = if (mine) big else topCorner,
        topEnd = if (mine) topCorner else big,
        bottomEnd = if (m.hasComments) small else if (mine) bottomCorner else big,
        bottomStart = if (m.hasComments) small else if (mine) big else bottomCorner,
    )
    val mediaShape = RoundedCornerShape(
        topStart = ((if (mine) big else topCorner) - 2.dp).coerceAtLeast(2.dp),
        topEnd = ((if (mine) topCorner else big) - 2.dp).coerceAtLeast(2.dp),
        bottomEnd = ((if (mine) bottomCorner else big) - 2.dp).coerceAtLeast(2.dp),
        bottomStart = ((if (mine) big else bottomCorner) - 2.dp).coerceAtLeast(2.dp),
    )

    // Для медиа сохраняем текущий кадр только в момент долгого нажатия.
    val captureLayer = rememberGraphicsLayer()
    var burst by remember(m.id) { mutableStateOf<String?>(null) }
    val reactions = LocalChatReactions.current
    val replyBounds = remember(m.id) { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(2) }
    val coordsRef = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    var capturing by remember(m.id) { mutableStateOf(false) }
    val captureScope = rememberCoroutineScope()
    val linkTargets = remember(m.id) { MessageLinkTargets() }
    val holdLink = LocalHoldLink.current
    val fireLongPress: (androidx.compose.ui.geometry.Offset) -> Unit = press@{ point ->
        val origin = replyBounds[0]
        if (origin?.isAttached == true) {
            linkTargets.find(origin, point)?.let { holdLink(it); return@press }
        }
        val coords = coordsRef[0]?.takeIf { it.isAttached }
        if (coords != null && !capturing) {
            val size = coords.size
            val media = m.media != null || entry.albumMedia.isNotEmpty()
            if (!media || !canCaptureMedia(size.width, size.height)) {
                onLongPress(MessageAnchor(coords.positionOnScreen(), size))
            } else captureScope.launch {
                capturing = true
                val bmp = try {
                    withFrameNanos { }
                    withFrameNanos { }
                    runCatching { captureLayer.toImageBitmap() }.getOrNull()
                } finally {
                    capturing = false
                }
                if (coords.isAttached) onLongPress(MessageAnchor(coords.positionOnScreen(), size, bmp))
            }
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = if (separate) 5.dp else 0.dp),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!roundNote && !mine && showAvatar && sender != null) {
            PeekAvatar(sender.name, sender.avatarFileId, viewModel::fileState, 30.dp,
                onProfile = { onOpenProfile(sender.key) },
                onWrite = { onWrite(sender.key) })
            Spacer(Modifier.size(6.dp))
        } else if (!roundNote && !mine && groupChat && !inMenu) {
            Spacer(Modifier.size(36.dp))
        }

        Column(
            Modifier
                .then(
                    if (roundNote) Modifier.weight(1f)
                    else Modifier.widthIn(max = maxWidth).width(IntrinsicSize.Max),
                )
                .onGloballyPositioned { coordsRef[0] = it }
                .drawWithContent {
                    if (capturing) captureLayer.record { this@drawWithContent.drawContent() }
                    drawContent()
                },
            verticalArrangement = Arrangement.spacedBy(if (m.hasComments) 0.dp else 2.dp),
        ) {
            Box(
                Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd,
            ) {
                // Подсказка за пузырём: стрелка реплая проявляется по мере свайпа.
                Icon(
                    Icons.AutoMirrored.Filled.Reply,
                    contentDescription = tr("Ответить"),
                    tint = scheme.primary,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            val t = (swipeOffset / replyThreshold).coerceIn(0f, 1f)
                            alpha = t
                            scaleX = 0.6f + 0.4f * t
                            scaleY = 0.6f + 0.4f * t
                        },
                )
                Surface(
                    color = if (bare) Color.Transparent else container,
                    contentColor = content,
                    shape = if (bare) androidx.compose.ui.graphics.RectangleShape else shape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(-swipeOffset.roundToInt(), 0) }
                        .then(if (bare) Modifier else Modifier.clip(shape))
                        .reactionAnchor(m.id)
                        .onGloballyPositioned { replyBounds[0] = it }
                        .longPressFirst(m.id, fireLongPress, scrollGuard) { point ->
                            val outer = replyBounds[0]
                            val quote = replyBounds[1]
                            outer?.isAttached == true && (
                                (quote?.isAttached == true && outer.localBoundingBoxOf(quote).contains(point)) ||
                                    reactions.hit(m.id, outer.localToScreen(point))
                                )
                        }
                        .combinedClickable(onClick = {}, onDoubleClick = {
                            onDoubleTap { burst = if (reduceMotion) null else it }
                        })
                        .then(if (channel) Modifier else Modifier.pointerInput(m.id, limit) {
                            detectHorizontalDragGestures(
                                onDragStart = { settling?.cancel() },
                                onDragEnd = {
                                    if (swipeOffset >= replyThreshold) latestReply()
                                    releaseSwipe()
                                },
                                onDragCancel = { releaseSwipe() },
                            ) { change, amount ->
                                change.consume()
                                swipeOffset = (swipeOffset - amount).coerceIn(0f, limit)
                            }
                        }),
                ) {
                    val textOnly = m.media == null && entry.albumMedia.isEmpty() && m.card == null &&
                        m.location == null && m.poll == null
                    val inset = if (textOnly) 0.dp else 11.dp
                    Column(when {
                        bare -> Modifier
                        textOnly -> Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                        else -> Modifier.padding(2.dp)
                    }) {
                        if (deleted && !bare) {
                            Text("Удалённое сообщение", Modifier.padding(horizontal = 8.dp),
                                style = MaterialTheme.typography.labelSmall, color = content.copy(alpha = .72f))
                        }
                        if (m.reply != null) {
                            ReplyQuote(
                                standalone = bare,
                                author = replyPreview?.author.orEmpty(),
                                text = m.reply.quote?.text ?: replyPreview?.text ?: "…",
                                onClick = onReplyTap,
                                ink = content,
                                quoted = m.reply.quote != null,
                                inset = inset,
                                modifier = Modifier.onGloballyPositioned { replyBounds[1] = it },
                            )
                        }
                        m.forward?.let { f ->
                            Text(
                                tr("Переслано от {0}", f.hiddenName.ifEmpty { f.signature.ifEmpty { tr("неизвестного") } }),
                                modifier = Modifier.padding(start = inset, bottom = 2.dp),
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                color = if (mine) content.copy(alpha = .85f) else scheme.primary,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        // Пока имя не загружено, держим под него строку: иначе сообщение подрастает прямо во время скролла.
                        if (showSender && sender == null && m.senderKey != null) {
                            Text(" ", Modifier.padding(start = inset, bottom = 2.dp), fontSize = 13.sp,
                                fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        if (showSender && sender != null) {
                            Text(
                                sender.name,
                                modifier = Modifier.padding(start = inset, bottom = 2.dp)
                                    .combinedClickable(onClick = { onOpenProfile(sender.key) }),
                                fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                color = app.yougram.core.ui.component.avatarBaseColor(sender.name),
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (entry.albumMedia.size > 1 || m.media != null) {
                            Box(if (bare) Modifier else Modifier.clip(mediaShape)) {
                                if (entry.albumMedia.size > 1) {
                                    AlbumMedia(entry.albumMedia, viewModel) { index -> onOpenMedia(entry, index) }
                                } else m.media?.let { media ->
                                    MessageMedia(media, viewModel, onOpenPhoto = { onOpenMedia(entry, 0) },
                                        mine = mine, mediaMeta = if (stampInMedia) {
                                            { MessageStamp(m, edited, read, content) }
                                        } else null)
                                }
                                if (overlayStamp || bare) {
                                    val pad = if (bare) 4.dp else 8.dp
                                    MessageStamp(m, edited, read, Color.White, Modifier.align(Alignment.BottomEnd)
                                        .padding(pad).clip(CircleShape)
                                        .background(Color.Black.copy(alpha = if (bare) .40f else .48f))
                                        .padding(horizontal = if (bare) 7.dp else 8.dp, vertical = if (bare) 2.dp else 3.dp),
                                        onMedia = true, standalone = bare)
                                }
                            }
                        }

                        m.location?.let { loc ->
                            LocationMessage(
                                item = loc,
                                mine = mine,
                                onStopLive = { viewModel.stopLiveLocation(m.id) },
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                            )
                        }

                        m.card?.let { card ->
                            if (card.giftSticker != null) {
                                Column(Modifier.padding(12.dp).widthIn(min = 156.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (card.giftBackdrop == null) {
                                        GiftArtwork(viewModel.emojiRepository, card.giftSticker, Modifier.size(144.dp), animate = true)
                                    } else {
                                        GiftBackground(viewModel.emojiRepository, card.giftBackdrop,
                                            Modifier.padding(bottom = 6.dp).size(184.dp).clip(RoundedCornerShape(24.dp))) {
                                            GiftArtwork(viewModel.emojiRepository, card.giftSticker,
                                                Modifier.align(Alignment.Center).size(132.dp), animate = true)
                                        }
                                    }
                                    Text(card.title, style = MaterialTheme.typography.titleMedium)
                                    if (card.subtitle.isNotBlank()) Text(card.subtitle)
                                }
                            } else if (card.kind == app.yougram.feature.chat.data.MessageCardKind.GIVEAWAY) {
                                GiveawayCard(
                                    card = card,
                                    messageId = card.giveawayMessageId.takeIf { it != 0L } ?: m.id,
                                    load = { id, winners -> viewModel.giveawayDetails(id, winners) },
                                    join = viewModel::joinGiveawayChannel,
                                    onOpenProfile = onOpenProfile,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            } else MessageCardView(
                                card = card,
                                onOpenProfile = onOpenProfile,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        m.poll?.let {
                            PollMessage(
                                poll = it,
                                messageId = m.id,
                                viewModel = viewModel,
                                canStop = mine,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        val hasQuotes = m.formats.any { it.quote }
                        val inlineStamp = !embeddedStamp && m.text.isNotEmpty() && !hasQuotes && m.reactions.isEmpty() && m.buttons.isEmpty()
                        if (emoji.isNotEmpty()) {
                            LargeEmojiRow(m, emoji, viewModel)
                            MessageStamp(m, edited, read, scheme.onSurface, Modifier
                                .align(if (mine) Alignment.End else Alignment.Start).padding(top = 2.dp, end = 2.dp),
                                standalone = true)
                        } else if (m.text.isNotEmpty()) {
                            val openLink = LocalOpenLink.current
                            val textLinks = remember(m.links, m.mentions) {
                                if (m.mentions.isEmpty()) m.links else m.links + m.mentions.map {
                                    app.yougram.core.ui.component.LinkSpan(it.offset, it.length, "tg://user?id=${it.userId}")
                                }
                            }
                            val annotated = rememberLinkified(
                                text = m.text,
                                linkColor = scheme.primary,
                                onOpen = { url ->
                                    val person = m.mentions.firstOrNull { url == "tg://user?id=${it.userId}" }
                                    if (person != null) onOpenProfile(person.userId) else openLink(url)
                                },
                                onMention = LocalOpenUsername.current,
                                emojis = m.emojis,
                                links = textLinks,
                            )
                            Column(Modifier.padding(
                                start = inset, end = inset, top = if (textOnly) 0.dp else 6.dp,
                                bottom = if (stampInMedia) 8.dp else 0.dp,
                            )) {
                                val quote = highlightedQuote?.takeIf { m.text.startsWith(it.text, it.offset) }
                                val styled = remember(annotated, m.formats) { annotated.formatted(m.formats) }
                                val emphasized = if (quote == null) styled else androidx.compose.ui.text.buildAnnotatedString {
                                    append(styled)
                                    addStyle(
                                        androidx.compose.ui.text.SpanStyle(background = scheme.primary.copy(alpha = 0.26f)),
                                        quote.offset, quote.offset + quote.text.length,
                                    )
                                }
                                val inline = rememberEmojiInlineContent(
                                    m.emojis, viewModel, (textSize * 1.2f).sp, animated = false,
                                )
                                val textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = content, fontSize = textSize.sp, fontWeight = FontWeight.Bold,
                                    lineHeight = (textSize * 1.5f).sp,
                                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                                )
                                if (hasQuotes) {
                                    QuotedPost(emphasized, m.formats, textStyle, inline, linkTargets)
                                } else if (inlineStamp) {
                                    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current ==
                                        androidx.compose.ui.unit.LayoutDirection.Rtl
                                    val stampTime = timeOf(m.date)
                                    val tail = remember(stampTime, mine, edited, m.viewCount, m.effectId, rtl, emphasized) {
                                        if (rtl || java.text.Bidi.requiresBidi(emphasized.text.toCharArray(), 0, emphasized.length)) ""
                                        else messageTail(stampTime, mine, edited, m.viewCount, m.effectId != 0L)
                                    }
                                    val shown = remember(emphasized, tail) {
                                        if (tail.isEmpty()) emphasized else emphasized + androidx.compose.ui.text.AnnotatedString(tail)
                                    }
                                    val tight = if (textOnly && inline.isEmpty() && tail.isNotEmpty())
                                        wrappedMessageWidth(shown, textStyle, maxWidth - 18.dp) else Modifier
                                    TextWithStamp(
                                        tailLength = tail.length,
                                        body = { measured ->
                                            LinkedText(shown, modifier = tight, registry = linkTargets, style = textStyle, inlineContent = inline, onTextLayout = measured)
                                        },
                                        stamp = { MessageStamp(m, edited, read, content) },
                                    )
                                } else {
                                    val tight = if (textOnly && inline.isEmpty())
                                        wrappedMessageWidth(emphasized, textStyle, maxWidth - 18.dp) else Modifier
                                    LinkedText(emphasized, modifier = tight, registry = linkTargets, style = textStyle, inlineContent = inline)
                                }
                            }
                        }

                        if (m.buttons.isNotEmpty()) {
                            InlineKeyboard(
                                message = m,
                                viewModel = viewModel,
                                mine = mine,
                                modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
                            )
                        }

                        if (m.reactions.isNotEmpty()) {
                            Row(
                                Modifier.fillMaxWidth().padding(
                                    start = if (textOnly) 2.dp else inset, end = inset,
                                    top = 4.dp, bottom = if (overlayStamp) 4.dp else 6.dp,
                                ),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Box(Modifier.weight(1f)) {
                                    ReactionsRow(m, viewModel, onReact, content, if (mine) content else scheme.primary,
                                        if (mine) container else scheme.onPrimary, senders, channel, groupChat)
                                }
                                if (!embeddedStamp) MessageStamp(m, edited, read, content, Modifier.padding(bottom = 1.dp))
                            }
                        } else if (!inlineStamp && !embeddedStamp) {
                            MessageStamp(m, edited, read, content,
                                Modifier.align(Alignment.End).padding(end = inset, top = 2.dp))
                        }
                    }
                }
                burst?.let { ReactionBurst(it, viewModel.emojiRepository) { burst = null } }
            }
            if (m.hasComments) {
                // Кнопка комментариев — продолжение сообщения: тот же цвет, соединённая группа (малые внутренние углы, крупные внешние).
                val commentsShape = if (mine) {
                    RoundedCornerShape(topStart = small, topEnd = small, bottomStart = big, bottomEnd = bottomCorner)
                } else {
                    RoundedCornerShape(topStart = small, topEnd = small, bottomStart = bottomCorner, bottomEnd = big)
                }
                Surface(
                    onClick = { onOpenComments(m.chatId, m.id) },
                    color = container,
                    contentColor = content,
                    shape = commentsShape,
                    modifier = Modifier.fillMaxWidth().longPressFirst(m.id, fireLongPress, scrollGuard),
                ) {
                    Row(
                        Modifier.heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.ChatBubble, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            if (m.commentCount > 0) {
                                "${m.commentCount} " + Localization.pluralForm(m.commentCount, tr("комментарий"), tr("комментария"), tr("комментариев"))
                            } else tr("Оставить комментарий"),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(start = 8.dp).weight(1f),
                        )
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = content.copy(alpha = .6f), modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplyQuote(
    standalone: Boolean, author: String, text: String, onClick: () -> Unit, ink: Color, quoted: Boolean, inset: androidx.compose.ui.unit.Dp, modifier: Modifier,
) {
    if (standalone) {
        val scheme = MaterialTheme.colorScheme
        Row(Modifier.padding(bottom = 4.dp).widthIn(max = 200.dp).then(modifier)
            .combinedClickable(onClick = onClick, onLongClick = onClick).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.width(2.dp).fillMaxHeight().background(scheme.primary, RoundedCornerShape(1.dp)))
            Column {
                Text(author.ifBlank { tr("Сообщение") }, color = scheme.primary,
                    fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                Text(text, color = scheme.onSurface.copy(alpha = .6f), fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        return
    }
    Row(
        Modifier.padding(start = inset, end = inset, bottom = 4.dp)
            .fillMaxWidth().height(IntrinsicSize.Min).then(modifier)
            .clip(RoundedCornerShape(10.dp)).background(ink.copy(alpha = 0.10f))
            .combinedClickable(onClick = onClick, onLongClick = onClick, onLongClickLabel = tr("К сообщению"))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(ink.copy(alpha = 0.6f), RoundedCornerShape(2.dp)))
        Column(Modifier.padding(start = 8.dp).weight(1f, fill = false)) {
            Text(author.ifBlank { tr("Сообщение") }, color = ink.copy(alpha = 0.85f),
                fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text.ifBlank { tr("Вложение") }, color = ink.copy(alpha = 0.70f),
                fontSize = 12.sp, lineHeight = 16.sp, maxLines = if (quoted) 3 else 1, overflow = TextOverflow.Ellipsis)
        }
        if (quoted) Icon(Icons.Filled.FormatQuote, tr("Цитата"), Modifier.size(14.dp), tint = ink.copy(alpha = .64f))
    }
}

@Composable
private fun ReactionsRow(
    m: MessageItem, viewModel: ChatViewModel, onReact: (String) -> Unit, contentColor: Color,
    chosenColor: Color, onChosen: Color, senders: Map<Long, app.yougram.feature.chat.data.SenderInfo>,
    channel: Boolean, group: Boolean,
) {
    val reactions = LocalChatReactions.current
    val total = m.reactions.sumOf { it.count }
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (r in m.reactions) androidx.compose.runtime.key(r.emoji) {
            val bg by animateColorAsState(if (r.chosen) chosenColor else contentColor.copy(alpha = .10f),
                tween(260), label = "reactionBg")
            val ink by animateColorAsState(if (r.chosen) onChosen else contentColor, tween(260), label = "reactionInk")
            val source = remember { MutableInteractionSource() }
            val pressed by source.collectIsPressedAsState()
            val scale by animateFloatAsState(if (pressed) .9f else 1f,
                if (pressed) tween(60) else spring(dampingRatio = .58f, stiffness = 350f), label = "reactionPress")
            val faces = if (channel || (group && total > 3)) emptyList() else r.recentSenders
            LaunchedEffect(faces) { faces.forEach(viewModel::ensureSender) }
            // Show the count until the entire stack is ready, so loading a second photo
            // never briefly displays a single person as the only reactor.
            val peers = faces.mapNotNull { senders[it] }.takeIf { it.size == r.count }.orEmpty()
            val stack = peers.size > 1
            Row(
                Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(CircleShape).background(bg)
                    .reactionAnchor(m.id, r.emoji)
                    .combinedClickable(interactionSource = source, indication = null,
                        onLongClickLabel = tr("Посмотреть реакцию"),
                        onLongClick = { reactions.show(m.id, r.emoji) },
                        onClick = { onReact(r.emoji) })
                    .padding(horizontal = if (stack) 7.dp else 12.dp, vertical = 6.dp)
                    .animateContentSize(tween(250)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (stack) 3.dp else 5.dp),
            ) {
                ReactionIcon(r.emoji, viewModel.emojiRepository, 18.dp)
                if (peers.isEmpty()) {
                    AnimatedContent(r.count, transitionSpec = {
                        val sign = if (targetState > initialState) 1 else -1
                        (slideInVertically(tween(300)) { sign * it } + fadeIn(tween(200))) togetherWith
                            (slideOutVertically(tween(260)) { -sign * it } + fadeOut(tween(160)))
                    }, label = "reactionCount") { count ->
                        Text(count.toString(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ink)
                    }
                } else {
                    val diameter = if (stack) 16.dp else 20.dp
                    val step = 10.dp
                    Box(Modifier.width(diameter + step * (peers.size - 1)).height(20.dp),
                        contentAlignment = Alignment.CenterStart) {
                        for (index in peers.indices.reversed()) {
                            val peer = peers[index]
                            FileAvatar(peer.name, peer.avatarFileId, viewModel::fileState,
                                modifier = Modifier.offset(x = step * index), size = diameter,
                                borderColor = bg, borderWidth = if (index == peers.lastIndex) 0.dp else 1.dp,
                                enablePressScale = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DateChip(date: Int) {
    // Подложка сохраняет контраст даты и на светлых, и на тёмных участках обоев.
    val lowTier = rememberDeviceTier() == DeviceTier.Low
    val wall = LocalPillBackdrop.current.takeIf { !lowTier }
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Surface(
            shape = CircleShape,
            color = if (wall != null) MaterialTheme.colorScheme.surface.copy(alpha = 0.68f)
                else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
            modifier = if (wall != null) Modifier.pillBlur(wall) else Modifier,
        ) {
            Text(
                dayLabel(date),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (wall != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun ServiceMessage(text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 24.dp), contentAlignment = Alignment.Center) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
            Text(
                text,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// ───────────────────────── Composer ─────────────────────────

/** Начало хэштега в конце [draft] (текст после «#», возможно пустой); null, если в конце нет набираемого тега. */
private fun trailingHashtagPrefix(draft: String): String? {
    var i = draft.lastIndex
    while (i >= 0 && draft[i] != '#') {
        val c = draft[i]
        if (draft.length - i > 64 || !(c.isLetterOrDigit() || c == '_')) return null
        i--
    }
    if (i < 0) return null
    if (i > 0 && !draft[i - 1].isWhitespace()) return null
    return draft.substring(i + 1)
}

@Composable
private fun Composer(
    viewModel: ChatViewModel,
    mode: ComposerMode,
    input: ChatDraft,
    container: AppContainer?,
    onCancelMode: () -> Unit,
    allowInline: Boolean,
    paidStars: Long,
    replyKeysVisible: Boolean,
    toggleReplyKeys: (() -> Unit)?,
    pickerOpen: Boolean,
    attachOpen: Boolean = false,
    voiceRecording: Boolean = false,
    onVoicePress: () -> Unit = {},
    onVoiceDrag: (Float, Float) -> Unit = { _, _ -> },
    onVoiceRelease: () -> Unit = {},
    onRoundHoldStart: () -> Unit = {},
    onRoundHoldDrag: (Float, Float) -> Unit = { _, _ -> },
    onRoundHoldRelease: () -> Unit = {},
    onTogglePicker: () -> Unit,
    onFieldFocus: () -> Unit,
    onAttach: () -> Unit,
    onSend: () -> Unit,
    botMenu: app.yougram.feature.chat.data.BotMenu? = null,
    onBotMenu: () -> Unit = {},
    botCommands: List<Pair<String, String>> = emptyList(),
    onPickCommand: (String) -> Unit = {},
    onSendOptions: () -> Unit,
    canShowOptions: Boolean,
    onGallery: () -> Unit,
    onStickers: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val draft = input.text
    // Подсказки хэштегов: начало «#тег» в конце черновика (после пробела или в начале строки).
    var hashtagTick by remember { mutableStateOf(0) }
    val hashPrefix = remember(draft) { trailingHashtagPrefix(draft) }
    val hashtagSuggestions by produceState(emptyList<String>(), hashPrefix, hashtagTick) {
        value = if (hashPrefix == null) emptyList() else {
            delay(120)
            runCatching { container?.chatRepository?.searchHashtags(hashPrefix) ?: emptyList() }.getOrDefault(emptyList())
                // Полностью набранный тег единственной подсказкой не показываем.
                .filterNot { it.equals(hashPrefix, ignoreCase = true) && hashPrefix.isNotEmpty() }
        }
    }
    val hashtagScope = rememberCoroutineScope()
    val hasText = draft.isNotBlank()
    val commandQuery = if (draft.startsWith("/") && !draft.contains(' ') && !draft.contains('\n')) draft.drop(1) else null
    val commandMatches = remember(commandQuery, botCommands) {
        if (commandQuery == null) emptyList()
        else botCommands.filter { it.first.startsWith(commandQuery, ignoreCase = true) }
    }
    var videoMode by remember { mutableStateOf(false) }
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Surface(
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
            .let {
                if (imeVisible || pickerOpen || attachOpen || replyKeysVisible) it
                else it.windowInsetsPadding(WindowInsets.navigationBars)
            },
    ) {
        Column {
            // Подсказки хэштегов; долгое нажатие убирает тег из недавних.
            AnimatedVisibility(
                visible = hashtagSuggestions.isNotEmpty(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                LazyRow(
                    Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 8.dp).motionBlurHorizontal(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(hashtagSuggestions, key = { it }) { tag ->
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.5f),
                            modifier = Modifier.clip(CircleShape)
                                .combinedClickable(
                                    onClick = {
                                        val i = draft.lastIndexOf('#')
                                        if (i >= 0) input.update(draft.substring(0, i) + "#" + tag + " ")
                                    },
                                    onLongClick = {
                                        hashtagScope.launch {
                                            runCatching { container?.chatRepository?.removeRecentHashtag(tag) }
                                            hashtagTick++
                                        }
                                    },
                                ),
                        ) {
                            Text(
                                "#$tag",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = mode !is ComposerMode.Idle,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                val (icon, label, preview) = when (mode) {
                    is ComposerMode.Reply -> Triple(Icons.AutoMirrored.Filled.Reply, "Ответ", mode.quote?.text ?: mode.message.summary)
                    is ComposerMode.Edit -> Triple(Icons.Filled.Edit, "Редактирование", mode.message.text)
                    ComposerMode.Idle -> Triple(Icons.AutoMirrored.Filled.Reply, "", "")
                }
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                        Text(preview, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = onCancelMode) { Icon(Icons.Filled.Close, tr("Отмена")) }
                }
            }

            if (!voiceRecording && !pickerOpen && !attachOpen) {
                val query = if (allowInline && mode !is ComposerMode.Edit && paidStars == 0L)
                    app.yougram.feature.chat.data.inlineQuery(draft) else null
                if (query == null) { if (allowInline) MentionSuggestions(input, viewModel) }
                else androidx.compose.runtime.key(viewModel, query) {
                    val activeMode by androidx.compose.runtime.rememberUpdatedState(mode)
                    InlineResults(viewModel, query) { hit ->
                        val reply = (mode as? ComposerMode.Reply)?.let { ReplyRef(it.message.chatId, it.message.id, it.quote) }
                        viewModel.sendInline(hit, reply) {
                            if (input.text == draft && activeMode == mode) {
                                input.replace("")
                                onCancelMode()
                            }
                        }
                    }
                }
            }

            // Подсказки команд бота по «/».
            AnimatedVisibility(
                visible = commandMatches.isNotEmpty(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 8.dp),
                ) {
                    LazyColumn(Modifier.heightIn(max = 220.dp)) {
                        items(commandMatches, key = { it.first }) { (cmd, desc) ->
                            Column(
                                Modifier.fillMaxWidth()
                                    .combinedClickable(onClick = { onPickCommand(cmd) })
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Text("/$cmd", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                if (desc.isNotBlank()) {
                                    Text(
                                        desc,
                                        color = Color.White.copy(alpha = 0.7f),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val fieldFocus = remember { FocusRequester() }
            val keyboard = LocalSoftwareKeyboardController.current
            val ink = scheme.onSurfaceVariant
            val fieldColor = if (scheme.surface.luminance() > 0.5f) scheme.surfaceContainerHighest else scheme.surfaceContainerHigh
            val maxHeight = (LocalConfiguration.current.screenHeightDp / 3).dp.coerceAtLeast(ComposerHeight)
            val lastLine = with(LocalDensity.current) { ComposerHeight.roundToPx() }
            val composerStyle = MaterialTheme.typography.bodyLarge.copy(
                color = scheme.onSurface, fontSize = 16.sp, lineHeight = 22.sp,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                    alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                    trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.None,
                ),
            )
            val textPadding = with(LocalDensity.current) { ((ComposerHeight - composerStyle.lineHeight.toDp()) / 2).coerceAtLeast(3.dp) }
            val compactField = LocalConfiguration.current.screenWidthDp < 360 || LocalDensity.current.fontScale > 1.15f
            val iconSlot = Modifier.size(width = if (compactField) 40.dp else 48.dp, height = 48.dp)
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                // Кнопка меню бота: мини-приложение, а если его нет — список команд через «/».
                if (botMenu != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.5f),
                        contentColor = Color.White,
                        modifier = Modifier.widthIn(max = 100.dp).height(ComposerHeight).clip(CircleShape).combinedClickable(onClick = onBotMenu),
                    ) {
                        Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Menu, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(botMenu.text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(Modifier.size(8.dp))
                } else if (botCommands.isNotEmpty()) {
                    FilledIconButton(
                        onClick = { input.update("/") },
                        modifier = Modifier.size(ComposerHeight),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.5f),
                            contentColor = Color.White,
                        ),
                    ) { Icon(Icons.Filled.Menu, tr("Команды")) }
                    Spacer(Modifier.size(8.dp))
                }
                Row(
                    Modifier.weight(1f)
                        .clip(RoundedCornerShape(27.dp, 8.dp, 8.dp, 27.dp))
                        .background(fieldColor)
                        .animateContentSize(tween(220))
                        .heightIn(min = ComposerHeight),
                    verticalAlignment = Alignment.Vertical { size, space ->
                        space - size - ((lastLine - size) / 2).coerceAtLeast(0)
                    },
                ) {
                    IconButton(onClick = onAttach, modifier = iconSlot) {
                        Icon(
                            if (attachOpen) Icons.Filled.Close else Icons.Filled.Add,
                            tr(if (attachOpen) "Закрыть" else "Прикрепить"),
                            Modifier.size(28.dp), tint = ink,
                        )
                    }
                    BasicTextField(
                        value = input.fieldValue,
                        onValueChange = input::update,
                        textStyle = composerStyle,
                        cursorBrush = SolidColor(scheme.primary),
                        modifier = Modifier.weight(1f).heightIn(min = ComposerHeight, max = maxHeight)
                            .focusRequester(fieldFocus).onFocusChanged { if (it.isFocused) onFieldFocus() },
                        decorationBox = { inner ->
                            // Same line box and optical center for the placeholder, cursor and typed text.
                            Box(
                                Modifier.fillMaxWidth().heightIn(min = ComposerHeight)
                                    .padding(vertical = textPadding),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (draft.isEmpty()) {
                                    Text(
                                        if (paidStars > 0) tr("Сообщение · {0} ★", paidStars) else tr("Сообщение"),
                                        style = composerStyle, color = ink, maxLines = 1, softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Box(Modifier.alignLabel(composerStyle)) { inner() }
                            }
                        },
                    )
                    Box(
                        iconSlot.clip(CircleShape).combinedClickable(
                            onLongClick = onStickers,
                            onClick = {
                                onTogglePicker()
                                if (pickerOpen) {
                                    fieldFocus.requestFocus()
                                    keyboard?.show()
                                }
                            },
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (pickerOpen) Icons.Filled.Keyboard else Icons.Outlined.Mood,
                            tr(if (pickerOpen) "Клавиатура" else "Эмодзи"), Modifier.size(24.dp), tint = ink,
                        )
                    }
                    AnimatedVisibility(visible = !hasText && !voiceRecording) {
                        if (toggleReplyKeys != null) {
                            IconButton(onClick = toggleReplyKeys, modifier = iconSlot) {
                                Icon(if (replyKeysVisible) Icons.Filled.KeyboardArrowDown else Icons.Filled.Keyboard,
                                    tr(if (replyKeysVisible) "Скрыть кнопки" else "Кнопки бота"), Modifier.size(24.dp), tint = ink)
                            }
                        } else IconButton(onClick = onGallery, modifier = iconSlot) {
                            Icon(Icons.Outlined.Image, tr("Галерея"), Modifier.size(25.dp), tint = ink)
                        }
                    }
                }
                Spacer(Modifier.width(3.dp))
                val kind = when {
                    voiceRecording -> ComposerButtonKind.Voice // во время записи кнопка ничего не активирует: завершает Pill
                    hasText && mode is ComposerMode.Edit -> ComposerButtonKind.Confirm
                    hasText -> ComposerButtonKind.Send
                    videoMode -> ComposerButtonKind.Round
                    else -> ComposerButtonKind.Voice
                }
                val buttonShape = RoundedCornerShape(8.dp, 27.dp, 27.dp, 8.dp)
                val container by animateColorAsState(
                    if (hasText) scheme.primary else scheme.tertiaryContainer,
                    tween(200), label = "composerContainer",
                )
                val onContainer = if (hasText) scheme.onPrimary else scheme.onTertiaryContainer

                // Жест голосового: тап — переключить на кружок, удержание ≥280 мс — запись,
                // свайп вверх во время записи — закреп, влево — отмена, отпустил — отправка.
                val pressV by rememberUpdatedState(onVoicePress)
                val dragV by rememberUpdatedState(onVoiceDrag)
                val releaseV by rememberUpdatedState(onVoiceRelease)
                val pressR by rememberUpdatedState(onRoundHoldStart)
                val dragR by rememberUpdatedState(onRoundHoldDrag)
                val releaseR by rememberUpdatedState(onRoundHoldRelease)
                val holdGesture = if (kind == ComposerButtonKind.Voice || kind == ComposerButtonKind.Round) {
                    val isRound = kind == ComposerButtonKind.Round
                    Modifier.pointerInput(isRound) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val tapped = withTimeoutOrNull(280L) {
                                while (awaitPointerEvent().changes.any { it.id == down.id && it.pressed }) {
                                    // Удержание должно сработать и без движения пальца.
                                }
                                true
                            }
                            if (tapped == true) {
                                videoMode = !videoMode
                                return@awaitEachGesture
                            }
                            if (isRound) pressR() else pressV()
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                val delta = change.position - down.position
                                if (isRound) dragR(delta.x, delta.y) else dragV(delta.x, delta.y)
                                if (!change.pressed) break
                            }
                            if (isRound) releaseR() else releaseV()
                        }
                    }
                } else Modifier

                val action = when (kind) {
                    ComposerButtonKind.Send -> Modifier.combinedClickable(
                        onClick = onSend,
                        onLongClick = if (canShowOptions) onSendOptions else null,
                    )
                    ComposerButtonKind.Confirm -> Modifier.clickable(onClick = onSend)
                    else -> holdGesture
                }
                Box(
                    Modifier.size(ComposerHeight).clip(buttonShape).background(container).then(action),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.animation.Crossfade(kind, animationSpec = tween(160), label = "composerIcon") { k ->
                        Icon(
                            when (k) {
                                ComposerButtonKind.Confirm -> Icons.Filled.Check
                                ComposerButtonKind.Send -> Icons.AutoMirrored.Filled.Send
                                ComposerButtonKind.Round -> Icons.Filled.Videocam
                                ComposerButtonKind.Voice -> Icons.Filled.Mic
                            },
                            modifier = Modifier.size(if (k == ComposerButtonKind.Voice || k == ComposerButtonKind.Round) 26.dp else 24.dp),
                            tint = onContainer,
                            contentDescription = tr(
                                when (k) {
                                    ComposerButtonKind.Confirm, ComposerButtonKind.Send -> "Отправить"
                                    ComposerButtonKind.Round -> "Видеосообщение"
                                    ComposerButtonKind.Voice -> "Голосовое сообщение"
                                },
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JoinBar(channel: Boolean, joining: Boolean, onJoin: () -> Unit) {
    Surface(color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            FilledTonalButton(onClick = onJoin, enabled = !joining) {
                Text(if (channel) "Подписаться" else "Вступить")
            }
        }
    }
}

/** Пилюля записи голосового: пульсирующий индикатор, таймер и подсказка про свайпы. */
@Composable
private fun VoiceRecordingBar(
    seconds: Int,
    locked: Boolean,
    tapMode: Boolean,
    cancelled: Boolean,
    onSend: () -> Unit,
    onCancel: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val pulse = rememberInfiniteTransition(label = "voicePulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "voiceDotAlpha",
    )
    val showButtons = locked || tapMode

    Surface(color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Красный индикатор: пульсирует, в режиме отмены — статичный приглушённый.
            Box(
                Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .alpha(if (cancelled) 0.4f else dotAlpha)
                    .background(if (cancelled) scheme.errorContainer else scheme.error),
            )
            Spacer(Modifier.size(12.dp))
            Text(
                "%d:%02d".format(seconds / 60, seconds % 60),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurface,
            )
            Spacer(Modifier.size(12.dp))
            Text(
                when {
                    cancelled -> tr("Отменяю…")
                    locked -> tr("Запись закреплена")
                    else -> tr("Вверх — закрепить, влево — отмена")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (showButtons) {
                IconButton(onClick = onCancel) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = tr("Отмена"),
                        tint = scheme.error,
                    )
                }
                FilledIconButton(
                    onClick = onSend,
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = scheme.primary),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = tr("Отправить"), tint = scheme.onPrimary)
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyBar() {
    Surface(color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Писать сообщения здесь нельзя",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ErrorSnack(text: String, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(text) {
        kotlinx.coroutines.delay(3500)
        onDismiss()
    }
    Surface(
        modifier = modifier.padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 6.dp,
    ) {
        Text(text, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

// ───────────────────────── Helpers ─────────────────────────

private fun sameDay(a: Int, b: Int): Boolean {
    val zone = java.time.ZoneId.systemDefault()
    return java.time.Instant.ofEpochSecond(a.toLong()).atZone(zone).toLocalDate() ==
        java.time.Instant.ofEpochSecond(b.toLong()).atZone(zone).toLocalDate()
}

/** 950 → "950", 1200 → "1.2K", 3_400_000 → "3.4M". */
private fun formatViews(n: Int): String = when {
    n < 1_000 -> n.toString()
    n < 1_000_000 -> "${(n / 100) / 10.0}K".replace(".0K", "K")
    else -> "${(n / 100_000) / 10.0}M".replace(".0M", "M")
}

@Composable
internal fun timeOf(date: Int): String {
    val config = LocalConfiguration.current
    return remember(date, config) {
        ChatTime.message(date)
    }
}

internal fun dayLabel(date: Int): String {
    val now = Calendar.getInstance()
    val d = Calendar.getInstance().apply { timeInMillis = date * 1000L }
    val sameYear = now.get(Calendar.YEAR) == d.get(Calendar.YEAR)
    val diff = now.get(Calendar.DAY_OF_YEAR) - d.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && diff == 0 -> tr("Сегодня")
        sameYear && diff == 1 -> tr("Вчера")
        else -> SimpleDateFormat(if (sameYear) "d MMMM" else "d MMMM yyyy", Locale.getDefault()).format(d.time)
    }
}

/** Копирует выбранный через SAF файл в кэш приложения: TDLib принимает только обычные пути. */
private suspend fun copyToCache(context: android.content.Context, uri: Uri): File? =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                ?: "file_${System.currentTimeMillis()}"
            val dir = File(context.cacheDir, "outgoing").apply { mkdirs() }
            val out = File(dir, "${System.nanoTime()}_${File(name).name}")
            val input = context.contentResolver.openInputStream(uri) ?: return@runCatching null
            var complete = false
            try {
                input.use { src -> out.outputStream().use { src.copyTo(it) } }
                complete = out.length() > 0
                out.takeIf { complete }
            } finally {
                if (!complete) out.delete()
            }
        }.getOrNull()
    }

private fun discardCopies(context: android.content.Context, paths: List<String>) {
    val dir = File(context.cacheDir, "outgoing")
    paths.map { File(it) }.filter { it.parentFile == dir }.forEach { it.delete() }
}

private val DockInset = 26.dp

private object InputDockShape : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density,
    ): androidx.compose.ui.graphics.Outline {
        val radius = with(density) { DockInset.toPx() }.coerceAtMost(minOf(size.width / 2f, size.height))
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, size.height)
            lineTo(0f, 0f)
            arcTo(androidx.compose.ui.geometry.Rect(0f, -radius, 2 * radius, radius), 180f, -90f, false)
            lineTo(size.width - radius, radius)
            arcTo(androidx.compose.ui.geometry.Rect(size.width - 2 * radius, -radius, size.width, radius), 90f, -90f, false)
            lineTo(size.width, size.height)
            close()
        }
        return androidx.compose.ui.graphics.Outline.Generic(path)
    }
}

private class PickedContact(val phone: String, val firstName: String, val lastName: String)

/** Читает имя и первый номер телефона выбранного контакта (доступ к URI выдаёт системный пикер). */
private suspend fun readPickedContact(context: android.content.Context, uri: Uri): PickedContact? =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var id: String? = null
            var name = ""
            resolver.query(
                uri,
                arrayOf(android.provider.ContactsContract.Contacts._ID, android.provider.ContactsContract.Contacts.DISPLAY_NAME),
                null, null, null,
            )?.use { c ->
                if (c.moveToFirst()) { id = c.getString(0); name = c.getString(1).orEmpty() }
            }
            val contactId = id ?: return@runCatching null
            var phone = ""
            resolver.query(
                android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${android.provider.ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(contactId), null,
            )?.use { c -> if (c.moveToFirst()) phone = c.getString(0).orEmpty() }
            if (phone.isBlank()) return@runCatching null
            val parts = name.trim().split(" ", limit = 2)
            PickedContact(phone, parts.getOrNull(0).orEmpty().ifEmpty { phone }, parts.getOrNull(1).orEmpty())
        }.getOrNull()
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatSearchTopBar(
    query: String,
    onCalendar: (() -> Unit)?,
    searchState: ChatSearchState,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onOlder: () -> Unit,
    onNewer: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Закрыть поиск"))
            }
        },
        title = {
            val focusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(tr("Поиск в чате...")) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Очистить"))
                        }
                    }
                } else null,
                singleLine = true,
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = scheme.surfaceContainerHighest.copy(alpha = 0.7f),
                    unfocusedContainerColor = scheme.surfaceContainerHighest.copy(alpha = 0.7f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        },
        actions = {
            if (searchState.loading) {
                LoadingIndicator(Modifier.size(20.dp).padding(end = 8.dp))
            } else if (query.isBlank() && onCalendar != null) {
                IconButton(onClick = onCalendar) { Icon(Icons.Filled.CalendarMonth, tr("Перейти к дате")) }
            } else if (searchState.query.isNotEmpty()) {
                val countText = if (searchState.notFound) tr("0 результатов")
                else if (searchState.total > 0 && searchState.index >= 0) "${searchState.index + 1} / ${searchState.total}"
                else ""
                if (countText.isNotEmpty()) {
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                IconButton(
                    onClick = onOlder,
                    enabled = searchState.ids.isNotEmpty() && searchState.index + 1 < searchState.total,
                ) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = tr("Предыдущее"))
                }
                IconButton(
                    onClick = onNewer,
                    enabled = searchState.ids.isNotEmpty() && searchState.index > 0,
                ) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = tr("Следующее"))
                }
            }
        },
    )
}
