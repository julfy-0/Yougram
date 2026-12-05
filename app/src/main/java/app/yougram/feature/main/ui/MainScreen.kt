package app.yougram.feature.main.ui

import app.yougram.core.ui.motionBlurHorizontal
import app.yougram.core.i18n.tr
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.yougram.core.ui.component.ExpressiveIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.yougram.core.ui.component.TextButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.AlertDialog
import app.yougram.feature.update.ui.UpdateAvailableDialog
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Archive
import app.yougram.core.i18n.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import app.yougram.core.ui.theme.FontRole
import app.yougram.core.ui.theme.withRole
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import app.yougram.core.ui.shape.LocalShapeBag
import app.yougram.core.ui.shape.ShapeBag
import app.yougram.core.ui.skipWhenOffscreen
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.yougram.core.di.AppContainer
import app.yougram.core.settings.GlassSettings
import app.yougram.core.ui.glass.BackdropState
import app.yougram.core.ui.glass.LocalPlates
import app.yougram.core.ui.glass.backdropSource
import app.yougram.core.ui.glass.glass
import app.yougram.core.ui.glass.glassTopBar
import app.yougram.core.ui.glass.rememberBackdropState
import app.yougram.feature.calls.ui.CallsScreen
import app.yougram.feature.calls.ui.CallsViewModel
import app.yougram.feature.chat.data.ChatFolderItem
import app.yougram.feature.chat.search.ui.GlobalSearchScreen
import app.yougram.feature.chat.search.ui.GlobalSearchViewModel
import app.yougram.feature.chat.ui.GlassPickerPanel
import app.yougram.feature.chatlist.ui.ChatListScreen
import app.yougram.feature.chatlist.ui.ChatListViewModel
import app.yougram.feature.settings.AccountManagerContent
import app.yougram.feature.settings.LocalOpenAccountManager
import app.yougram.feature.settings.SettingsPage
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.foundation.layout.fillMaxHeight
import app.yougram.feature.settings.SettingsPageContent
import app.yougram.feature.settings.extras.PluginStoreChipsHeight
import app.yougram.feature.settings.extras.PluginStoreSearch
import app.yougram.feature.settings.extras.PluginStoreSearchHeight
import app.yougram.feature.settings.extras.PluginStoreTopBar
import app.yougram.feature.settings.player.ChatMusicPlayerOverlay
import app.yougram.feature.settings.player.MusicChipsHeight
import app.yougram.feature.settings.player.MusicPlayer
import app.yougram.feature.settings.player.MusicPlayerHost
import app.yougram.feature.settings.player.MusicPlayerSheetState
import app.yougram.feature.settings.player.MusicSearchHeight
import app.yougram.feature.settings.player.musicBarHeight
import app.yougram.feature.settings.player.MusicTopBar
import app.yougram.feature.settings.player.MusicUi
import app.yougram.feature.settings.player.rememberMusicMiniInset
import app.yougram.feature.settings.SettingsSearchResults
import app.yougram.feature.settings.about.UpdateGlassBar
import app.yougram.feature.splash.ui.eventFall
import app.yougram.feature.stories.data.StoryRef
import app.yougram.feature.stories.ui.StoriesBar
import app.yougram.feature.stories.ui.StoriesViewModel
import kotlin.math.roundToInt
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState

enum class MainTab(val title: String, val icon: ImageVector) {
    Music("Музыка", Icons.Filled.MusicNote),
    Calls("Звонки", Icons.Filled.Call),
    Chats("Чаты", Icons.Filled.ChatBubble),
    Settings("Настройки", Icons.Filled.Settings),
    ;

    companion object {
        val DefaultOrder: List<MainTab> get() = entries.toList()

        /** Порядок из сохранённой строки: неизвестные и повторы отбрасываются, недостающие вкладки добавляются в конец. */
        fun parseOrder(saved: String?): List<MainTab> {
            val parsed = saved?.split(',')?.mapNotNull { n -> entries.firstOrNull { it.name == (if (n == "Contacts") "Music" else n) } }?.distinct().orEmpty()
            return parsed + entries.filter { it !in parsed }
        }

        fun serializeOrder(order: List<MainTab>): String = order.joinToString(",") { it.name }
    }
}

private val TopBarContentHeight = 56.dp
private val FolderBarHeight = 48.dp
private val StoriesBarHeight = 88.dp
internal val BottomBarHeight = 64.dp
internal val BottomBarMargin = 8.dp

private val SearchBlurRadius = 24.dp
/** Радиус размытия уходящей вкладки при переключении вкладок. */
private val LeavingTabBlurRadius = 18.dp
private const val SearchAnimationMillis = 260
private const val SearchResultsAlpha = 0.78f

private const val BarsAnimationMillis = 260

/** Длительность перехода между вкладками и подэкранами настроек (соответствует анимации чата). */
private const val ScreenAnimationMillis = 320

/**
 * Следит за прокруткой дочернего содержимого, ничего не потребляя: вниз по списку — прячем панели,
 * вверх — показываем. Накопительный порог гасит дребезг от мелких движений пальца.
 */
private class HideOnScrollConnection(
    private val thresholdPx: Float,
    private val onVisibleChange: (Boolean) -> Unit,
) : NestedScrollConnection {
    private var accumulated = 0f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val dy = available.y
        if (dy == 0f) return Offset.Zero
        // Смена направления сбрасывает накопленное значение.
        accumulated = if (accumulated * dy < 0f) dy else accumulated + dy
        when {
            accumulated <= -thresholdPx -> onVisibleChange(false)
            accumulated >= thresholdPx -> onVisibleChange(true)
        }
        return Offset.Zero
    }
}

/** Подсказка о нехватке места в «О себе» показывается один раз за запуск, а не при каждой смене настроек. */
private var badgeTooLongShown = false

@Composable
fun MainScreen(
    container: AppContainer,
    onOpenChat: (Long) -> Unit,
    /** Открыть чат и прокрутить к сообщению (из результатов поиска). */
    onOpenMessage: (chatId: Long, messageId: Long) -> Unit,
    /** Чат, открытый в правой панели (планшет/фолд): подсвечивается в списке. */
    selectedChatId: Long? = null,
    onOpenStories: (Long, Int) -> Unit = { _, _ -> },
    /** Открыть профиль пользователя (из шапки настроек — свой профиль). */
    onOpenProfile: (Long) -> Unit = {},
    /** Планшет: страница настроек открывается в правой панели вместо подэкрана внутри списка. */
    onOpenSettingsDetail: ((SettingsPage) -> Unit)? = null,
    /** Ушли с вкладки «Настройки»: правая панель со страницей настроек закрывается. */
    onSettingsTabLeft: () -> Unit = {},
) {
    val glass by container.settings.glass.collectAsState()
    val chatPrefs by container.settings.chatPrefs.collectAsState()
    val lockSettings by container.appLock.settings.collectAsState()
    val backdrop = rememberBackdropState()
    val badgeOn by container.settings.badge.collectAsState()
    val navOrderRaw by container.settings.navOrder.collectAsState()
    val navOrder = remember(navOrderRaw) { MainTab.parseOrder(navOrderRaw) }
    val navBarStyle by container.settings.navBarStyle.collectAsState()
    val ownBanner by container.settings.banner.collectAsState()
    val badgeContext = LocalContext.current
    val ownBadgeStyle by container.settings.badgeStyle.collectAsState()
    LaunchedEffect(badgeOn, ownBanner, ownBadgeStyle) {
        // Сеть или TDLib могут быть не готовы сразу после запуска: повторяем без шума и жалуемся только на нехватку места.
        var result = app.yougram.feature.chat.data.BadgeSync.Failed
        for (attempt in 0 until 3) {
            result = runCatching { container.chatRepository.syncOwnBadge(badgeOn, ownBanner, ownBadgeStyle) }
                .getOrDefault(app.yougram.feature.chat.data.BadgeSync.Failed)
            if (result != app.yougram.feature.chat.data.BadgeSync.Failed) break
            kotlinx.coroutines.delay(5_000L * (attempt + 1))
        }
        if (badgeOn && result == app.yougram.feature.chat.data.BadgeSync.TooLong && !badgeTooLongShown) {
            badgeTooLongShown = true
            Toast.makeText(badgeContext, tr("Метка Yougram не помещается в «О себе». Сократите текст «О себе» или выключите значок"), Toast.LENGTH_LONG).show()
        }
    }

    var tab by rememberSaveable { mutableStateOf(MainTab.Chats) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var barsVisible by rememberSaveable { mutableStateOf(true) }
    var settingsPage by rememberSaveable { mutableStateOf(SettingsPage.Home) }
    val musicPlayer = rememberSaveable(saver = MusicPlayerSheetState.Saver) { MusicPlayerSheetState() }
    // Полноэкранный плеер по кнопке в верхней панели: раскрывается из места, где кнопка нажата.
    var musicOverlayOpen by remember { mutableStateOf(false) }
    var musicOverlayOrigin by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    // История переходов (вкладка + страница настроек): жест «назад» возвращает на предыдущий экран.
    val backStack = remember { mutableStateListOf<Pair<MainTab, SettingsPage>>() }
    val haptics = app.yougram.core.ui.rememberHaptics()
    fun navigateTo(newTab: MainTab, newPage: SettingsPage) {
        if (newTab == tab && newPage == settingsPage) return
        haptics(app.yougram.core.ui.Haptics.Kind.Tick)
        backStack.add(tab to settingsPage)
        if (backStack.size > 30) backStack.removeAt(0)
        tab = newTab
        settingsPage = newPage
    }
    // Переключение вкладок нижней панелью: настройки всегда открываются с главной страницы,
    // а внутренняя история настроек (подстраницы) при уходе с вкладки сбрасывается.
    fun selectTab(newTab: MainTab) {
        if (newTab == tab) {
            if (tab == MainTab.Settings && settingsPage != SettingsPage.Home) {
                haptics(app.yougram.core.ui.Haptics.Kind.Tick)
                while (backStack.isNotEmpty() && backStack.last().first == MainTab.Settings) backStack.removeAt(backStack.lastIndex)
                settingsPage = SettingsPage.Home
            }
            return
        }
        haptics(app.yougram.core.ui.Haptics.Kind.Tick)
        if (tab == MainTab.Settings) {
            while (backStack.isNotEmpty() && backStack.last().first == MainTab.Settings) backStack.removeAt(backStack.lastIndex)
            settingsPage = SettingsPage.Home
        }
        // Музыка помнит свою внутреннюю страницу («Главная» / «Библиотека»), остальные вкладки — Home.
        backStack.add(tab to (if (tab == MainTab.Music) settingsPage else SettingsPage.Home))
        if (backStack.size > 30) backStack.removeAt(0)
        tab = newTab
        settingsPage = if (newTab == MainTab.Music) SettingsPage.Music else SettingsPage.Home
    }
    var accountSheetOpen by remember { mutableStateOf(false) }
    // Открыть страницу настроек: справа (планшет) или подэкраном внутри вкладки (телефон).
    fun openSettingsPage(page: SettingsPage) {
        if (onOpenSettingsDetail != null && page != SettingsPage.Home) onOpenSettingsDetail(page)
        else navigateTo(MainTab.Settings, page)
    }
    LaunchedEffect(tab) { if (tab != MainTab.Settings) onSettingsTabLeft() }
    // На вкладке «Музыка» settingsPage хранит внутреннюю страницу раздела и всегда должна быть музыкальной.
    LaunchedEffect(tab, settingsPage) {
        if (tab == MainTab.Music && settingsPage !in MusicPages) settingsPage = SettingsPage.Music
    }
    val inMusicTab = tab == MainTab.Music

    val chatListViewModel: ChatListViewModel = viewModel(
        factory = ChatListViewModel.factory(container.chatRepository),
    )
    val storiesViewModel: StoriesViewModel = viewModel(
        factory = StoriesViewModel.factory(container.stories, container.chatRepository),
    )
    val storyRefs by storiesViewModel.stories.collectAsState()
    val searchViewModel: GlobalSearchViewModel = viewModel(
        factory = GlobalSearchViewModel.factory(container.chatRepository),
    )

    val density = LocalDensity.current

    // Пружинное движение Expressive; на слабых устройствах остаются прежние tween.
    val motion = MaterialTheme.motionScheme
    val lowTier = app.yougram.core.ui.rememberDeviceTier() == app.yougram.core.ui.DeviceTier.Low
    val screenSlide: FiniteAnimationSpec<IntOffset> =
        if (lowTier) tween(ScreenAnimationMillis, easing = FastOutSlowInEasing) else motion.defaultSpatialSpec()
    val screenFade: FiniteAnimationSpec<Float> =
        if (lowTier) tween(ScreenAnimationMillis) else motion.defaultEffectsSpec()
    val fastFade: FiniteAnimationSpec<Float> =
        if (lowTier) tween(SearchAnimationMillis / 2) else motion.fastEffectsSpec()
    val searchFade: FiniteAnimationSpec<Float> =
        if (lowTier) tween(SearchAnimationMillis) else motion.defaultEffectsSpec()
    // Прогресс панелей идёт по effects-пружине без перелёта: он двигает панель и меняет прозрачность.
    val barsSpec: FiniteAnimationSpec<Float> =
        if (lowTier) tween(BarsAnimationMillis, easing = FastOutSlowInEasing) else motion.defaultEffectsSpec()
    val blurSpec: FiniteAnimationSpec<Dp> =
        if (lowTier) tween(SearchAnimationMillis, easing = FastOutSlowInEasing) else motion.defaultEffectsSpec()
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Контент заезжает под панели, поэтому отступы берём с запасом на высоту панелей.
    // На подстраницах настроек навбара нет: отступ снизу нужен только там, где снизу своя панель.
    val bareSettingsSubpage = tab == MainTab.Settings && settingsPage !in setOf(
        SettingsPage.Home, SettingsPage.Plugins, SettingsPage.PluginsNew, SettingsPage.PluginManager, SettingsPage.Update, SettingsPage.Assistant,
    )
    // Магазин плагинов: поиск и категории живут в верхней панели, контент опускается ниже них.
    val storePage = tab == MainTab.Settings && settingsPage in PluginStorePages
    // Музыка: так же — поиск (и фильтры на «Всей музыке») в верхней панели. В каталоге магазина музыки свой поиск.
    val musicPage = inMusicTab && settingsPage in MusicPages &&
            !(settingsPage == SettingsPage.Music && MusicUi.showStore)
    val storeBarTarget = when {
        storePage -> PluginStoreSearchHeight + (if (PluginStoreSearch.categories.size > 1) PluginStoreChipsHeight else 0.dp)
        musicPage -> musicBarHeight(library = settingsPage == SettingsPage.MusicPlaylists)
        else -> 0.dp
    }
    val storeBar by animateDpAsState(storeBarTarget, label = "storeBar")
    // Под мини-плеер: отступ плавно растёт, когда в разделе «Музыка» появляется трек, и уходит, когда плеера нет.
    val musicMiniInset = rememberMusicMiniInset(inMusicTab)
    val contentPadding = PaddingValues(
        top = topInset + TopBarContentHeight + 8.dp + storeBar,
        bottom = bottomInset + (if (bareSettingsSubpage) 16.dp else BottomBarHeight + 24.dp) + musicMiniInset,
    )

    // Папки — часть верхней панели (только на вкладке «Чаты»), поэтому списку чатов нужен отступ больше.
    val folders by chatListViewModel.folders.collectAsState()
    val selectedFolder by chatListViewModel.selectedFolder.collectAsState()
    val allChats by chatListViewModel.chats.collectAsState()
    val selection by chatListViewModel.selected.collectAsState()
    val selectionActive = tab == MainTab.Chats && selection.isNotEmpty()
    val selectedChats = remember(allChats, selection) { allChats.filter { it.id in selection } }
    var confirmDelete by remember { mutableStateOf(false) }
    val plateContext = LocalContext.current
    val plateScope = androidx.compose.runtime.rememberCoroutineScope()
    val plateStore = remember { app.yougram.core.ui.chatplate.ChatPlateStore.get(plateContext) }
    val plateStamps by plateStore.stamps.collectAsState()
    val plateChatId = if (selectionActive && selection.size == 1) selection.first() else null
    val platePicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val id = plateChatId
        if (uri != null && id != null) {
            plateScope.launch {
                val ok = plateStore.setImage(id, uri)
                if (!ok) android.widget.Toast.makeText(plateContext, tr("Не удалось загрузить картинку"), android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        chatListViewModel.clearSelection()
    }
    // Число чатов с непрочитанными (без учёта чатов без звука) для бейджей на вкладках папок.
    val folderUnread = remember(allChats, folders) {
        val unread = allChats.filter { it.unreadCount > 0 && !it.muted }
        buildMap<Int?, Int> {
            put(null, unread.size)
            folders.forEach { f -> put(f.id, unread.count { (it.folderOrders[f.id] ?: 0L) != 0L }) }
        }
    }
    // Режим выбора: панель всегда видна и сбрасывается при смене вкладки.
    LaunchedEffect(tab) { chatListViewModel.clearSelection() }
    val folderId = selectedFolder?.takeIf { id -> folders.any { it.id == id } }
    val showFolders = tab == MainTab.Chats && folders.isNotEmpty()

    // Свайп влево-вправо по списку переключает папки; чипы вверху и пейджер синхронизированы в обе стороны.
    val folderPage = folders.indexOfFirst { it.id == folderId } + 1
    val folderPager = rememberPagerState(initialPage = folderPage) { folders.size + 1 }
    val foldersNow = rememberUpdatedState(folders)
    LaunchedEffect(folderPage, folders.size) {
        if (folderPager.currentPage != folderPage) folderPager.animateScrollToPage(folderPage)
    }
    LaunchedEffect(folderPager) {
        snapshotFlow { folderPager.settledPage }.collect { page ->
            val id = foldersNow.value.getOrNull(page - 1)?.id
            if (id != chatListViewModel.selectedFolder.value) chatListViewModel.selectFolder(id)
        }
    }
    val showStories = tab == MainTab.Chats && storyRefs.isNotEmpty() && !searching && !chatPrefs.hideStories
    val storiesTop = if (showStories) StoriesBarHeight else 0.dp
    val chatsPadding = if (folders.isNotEmpty()) {
        PaddingValues(
            top = topInset + TopBarContentHeight + FolderBarHeight + storiesTop + 8.dp,
            bottom = contentPadding.calculateBottomPadding(),
        )
    } else PaddingValues(
        top = contentPadding.calculateTopPadding() + storiesTop,
        bottom = contentPadding.calculateBottomPadding(),
    )

    val scrollConnection = remember(density) {
        HideOnScrollConnection(with(density) { 24.dp.toPx() }) { barsVisible = it }
    }

    // При смене вкладки панели всегда показываем.
    LaunchedEffect(tab) { barsVisible = true }

    // Анимация 0..1 читается только в фазе layout (через лямбды), поэтому не вызывает рекомпозиций.
    val barsProgress = animateFloatAsState(
        // В настройках верхняя панель не прячется никогда.
        targetValue = if (barsVisible || searching || selectionActive || tab == MainTab.Settings || inMusicTab) 1f else 0f,
        animationSpec = barsSpec,
        label = "barsProgress",
    )

    val inSettingsSubpage = tab == MainTab.Settings && settingsPage != SettingsPage.Home

    // Пока открыт поиск, всё, что под ним (список чатов / настройки), плавно размывается;
    // под менеджером аккаунтов — слабее («немного»).
    val blurAllowed = app.yougram.core.ui.rememberDeviceTier() != app.yougram.core.ui.DeviceTier.Low
    val underSearchBlur by animateDpAsState(
        targetValue = when {
            !blurAllowed -> 0.dp
            searching -> SearchBlurRadius
            accountSheetOpen && tab == MainTab.Settings -> 6.dp
            else -> 0.dp
        },
        animationSpec = blurSpec,
        label = "underSearchBlur",
    )

    fun goBack() {
        if (backStack.isNotEmpty()) {
            val (previousTab, previousPage) = backStack.removeAt(backStack.lastIndex)
            tab = previousTab
            settingsPage = previousPage
        } else if (inSettingsSubpage) {
            settingsPage = settingsPage.parent
        }
    }

    BackHandler(enabled = (backStack.isNotEmpty() || inSettingsSubpage) && !MusicUi.playerExpanded) {
        haptics(app.yougram.core.ui.Haptics.Kind.Tick)
        goBack()
    }

    BackHandler(enabled = searching) {
        searching = false
        query = ""
    }

    // Что сейчас показано: вкладка и (для настроек) подэкран. Смена этого значения запускает анимацию.
    val screen = tab to (if (tab == MainTab.Settings || tab == MainTab.Music) settingsPage else SettingsPage.Home)

    Box(Modifier.fillMaxSize()) {
        // Слой с содержимым: именно его размытая копия видна под панелями.
        Box(
            Modifier
                .fillMaxSize()
                .nestedScroll(scrollConnection)
                .backdropSource(backdrop)
                .background(MaterialTheme.colorScheme.background),
        ) {
            AnimatedContent(
                targetState = screen,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    // «Новые» ↔ «Все» в магазине плагинов: без сдвига, поле поиска остаётся на месте.
                    val bothStore = initialState.first == MainTab.Settings && targetState.first == MainTab.Settings &&
                            initialState.second in PluginStorePages && targetState.second in PluginStorePages
                    val bothMusic = initialState.first == MainTab.Music && targetState.first == MainTab.Music &&
                            initialState.second in MusicPages && targetState.second in MusicPages
                    if (bothStore || bothMusic) {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                    } else {
                        // Открытие (другая вкладка или более глубокий подэкран) — справа налево,
                        // закрытие (подэкран выше по иерархии) — слева направо.
                        val open = if (initialState.first == targetState.first) {
                            targetState.second.depth() >= initialState.second.depth()
                        } else {
                            true
                        }
                        val spec = (
                                slideInHorizontally(screenSlide) { if (open) it else -it / 3 } + fadeIn(screenFade)
                                ).togetherWith(
                                slideOutHorizontally(screenSlide) { if (open) -it / 3 else it } + fadeOut(fastFade),
                            )
                        // Закрываемый экран уезжает поверх родительского, а не прячется под ним.
                        spec.targetContentZIndex = if (open) 1f else -1f
                        spec
                    }
                },
                label = "mainScreen",
            ) { (currentTab, currentPage) ->
                // Уходящая вкладка размывается, пока уезжает и тает; подэкраны внутри одной вкладки и слабое железо — без размытия.
                val leavingBlur by transition.animateDp(
                    transitionSpec = { tween(ScreenAnimationMillis, easing = FastOutSlowInEasing) },
                    label = "leavingTabBlur",
                ) { state ->
                    // Здесь transition — это EnterExitState, а не пара экранов: уходящий экран узнаём по тому,
                    // что его вкладка уже не совпадает с вкладкой текущей цели (screen).
                    val tabChanges = currentTab != screen.first
                    if (state == EnterExitState.PostExit && tabChanges && blurAllowed) LeavingTabBlurRadius else 0.dp
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(if (leavingBlur > 0.dp) Modifier.blur(leavingBlur, BlurredEdgeTreatment.Unbounded) else Modifier)
                        .skipWhenOffscreen(),
                ) {
                    when (currentTab) {
                        MainTab.Chats -> Box(Modifier.fillMaxSize()) {
                            // Список остаётся в композиции под результатами поиска, поэтому прокрутка не теряется.
                            Box(Modifier.fillMaxSize().then(if (underSearchBlur > 0.dp) Modifier.blur(underSearchBlur) else Modifier)) {
                                HorizontalPager(
                                    state = folderPager,
                                    modifier = Modifier.fillMaxSize().motionBlurHorizontal(),
                                    key = { page -> if (page == 0) -1 else foldersNow.value.getOrNull(page - 1)?.id ?: (-2 - page) },
                                ) { page ->
                                    Box(Modifier.fillMaxSize().skipWhenOffscreen()) {
                                        ChatListScreen(
                                            viewModel = chatListViewModel,
                                            query = "",
                                            contentPadding = chatsPadding,
                                            onOpenChat = onOpenChat,
                                            lines = chatPrefs.listLines,
                                            swipeAction = chatPrefs.swipeAction,
                                            onSwipeAction = { action ->
                                                when (action) {
                                                    app.yougram.core.settings.SwipeAction.Delete,
                                                    app.yougram.core.settings.SwipeAction.ChangeFolder -> confirmDelete = true
                                                    app.yougram.core.settings.SwipeAction.Pin -> chatListViewModel.pinSelected()
                                                    app.yougram.core.settings.SwipeAction.Archive -> chatListViewModel.archiveSelected()
                                                    app.yougram.core.settings.SwipeAction.Mute -> chatListViewModel.muteSelected()
                                                    app.yougram.core.settings.SwipeAction.Off -> Unit
                                                }
                                            },
                                            selectedChatId = selectedChatId,
                                            folderId = foldersNow.value.getOrNull(page - 1)?.id,
                                            onOpenArchive = { openSettingsPage(SettingsPage.Archive) },
                                        )
                                    }
                                }
                            }
                            AnimatedVisibility(
                                visible = searching && query.isNotBlank(),
                                enter = fadeIn(searchFade),
                                exit = fadeOut(fastFade),
                            ) {
                                GlobalSearchScreen(
                                    viewModel = searchViewModel,
                                    query = query,
                                    contentPadding = chatsPadding,
                                    fileState = container.chatRepository::fileState,
                                    onOpenChat = onOpenChat,
                                    onOpenMessage = onOpenMessage,
                                    // Полупрозрачная подложка: сквозь неё видно размытый список.
                                    modifier = Modifier.background(MaterialTheme.colorScheme.background.copy(alpha = SearchResultsAlpha)),
                                )
                            }
                        }
                        MainTab.Music -> {
                            val shapeBag = remember(currentPage) { ShapeBag() }
                            CompositionLocalProvider(LocalShapeBag provides shapeBag) {
                                SettingsPageContent(
                                    page = if (currentPage in MusicPages) currentPage else SettingsPage.Music,
                                    container = container,
                                    contentPadding = contentPadding,
                                    onNavigate = { openSettingsPage(it) },
                                    onOpenChat = onOpenChat,
                                    onOpenProfile = onOpenProfile,
                                )
                            }
                        }
                        MainTab.Calls -> CallsScreen(
                            viewModel = viewModel<CallsViewModel>(factory = CallsViewModel.factory(container.chatRepository)),
                            contentPadding = contentPadding,
                            onOpenChat = onOpenChat,
                            query = if (searching) query else "",
                        )
                        MainTab.Settings -> Box(Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize().then(if (underSearchBlur > 0.dp) Modifier.blur(underSearchBlur) else Modifier)) {
                                // На каждой странице настроек формы значков случайные, и каждая встречается не больше двух раз.
                                val shapeBag = remember(currentPage) { ShapeBag() }
                                CompositionLocalProvider(
                                    LocalOpenAccountManager provides { accountSheetOpen = true },
                                    LocalShapeBag provides shapeBag,
                                ) {
                                    SettingsPageContent(
                                        page = currentPage,
                                        container = container,
                                        contentPadding = contentPadding,
                                        onNavigate = { openSettingsPage(it) },
                                        onOpenChat = onOpenChat,
                                        onOpenProfile = onOpenProfile,
                                        query = if (searching) query else "",
                                    )
                                }
                            }
                            AnimatedVisibility(
                                visible = searching && query.isNotBlank() && currentPage != SettingsPage.Contacts,
                                enter = fadeIn(searchFade),
                                exit = fadeOut(fastFade),
                            ) {
                                SettingsSearchResults(
                                    query = query,
                                    contentPadding = contentPadding,
                                    onOpen = {
                                        openSettingsPage(it)
                                        searching = false
                                        query = ""
                                    },
                                    modifier = Modifier.background(MaterialTheme.colorScheme.background.copy(alpha = SearchResultsAlpha)),
                                )
                            }
                        }
                    }
                }
            }
        }

        val topBarBlur by animateDpAsState(
            targetValue = if (accountSheetOpen && tab == MainTab.Settings) 20.dp else 0.dp,
            animationSpec = spring(dampingRatio = 0.9f, stiffness = 400f),
            label = "topbar-blur",
        )
        val assistantOpen = tab == MainTab.Settings && settingsPage == SettingsPage.Assistant
        if (assistantOpen) {
            // Страница ИИ-ассистента: шапка как в обычном чате (аватарка, имя, статус).
            app.yougram.feature.assistant.ui.AssistantTopBar(
                assistant = container.assistant,
                backdrop = backdrop,
                glass = glass,
                topInset = topInset,
                onBack = { goBack() },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        } else
            GlassTopBar(
                title = if (inSettingsSubpage || inMusicTab) settingsPage.title else tab.title,
                roundedTitle = tab == MainTab.Settings || inMusicTab,
                searching = searching,
                searchHint = when (tab) {
                    MainTab.Chats -> "Чаты, контакты, сообщения"
                    MainTab.Music -> "Поиск музыки"
                    MainTab.Calls -> "Поиск звонков"
                    MainTab.Settings -> if (settingsPage == SettingsPage.Contacts) "Поиск контактов" else "Поиск по настройкам"
                },
                query = query,
                onQueryChange = { query = it },
                onCloseSearch = {
                    searching = false
                    query = ""
                },
                onBack = if (inSettingsSubpage || (inMusicTab && backStack.isNotEmpty())) {
                    { goBack() }
                } else null,
                searchWithBack = tab == MainTab.Settings && settingsPage == SettingsPage.Contacts,
                folders = if (showFolders) folders else emptyList(),
                folderUnread = folderUnread,
                selectionCount = if (selectionActive) selection.size else 0,
                selectionAllMuted = selectedChats.isNotEmpty() && selectedChats.all { it.muted },
                selectionAllPinned = selectedChats.isNotEmpty() && selectedChats.all { (folderId ?: 0) in it.pinnedLists },
                onClearSelection = chatListViewModel::clearSelection,
                onMuteSelected = chatListViewModel::muteSelected,
                onArchiveSelected = chatListViewModel::archiveSelected,
                onDeleteSelected = { confirmDelete = true },
                onPinSelected = chatListViewModel::pinSelected,
                onHideSelected = {
                    val ids = selection.toList()
                    app.yougram.feature.extras.HiddenChatsStore.get(plateContext).hide(ids)
                    chatListViewModel.clearSelection()
                },
                plateAvailable = plateChatId != null,
                plateHasImage = plateChatId != null && plateStamps.containsKey(plateChatId),
                onPickPlate = {
                    platePicker.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly,
                        ),
                    )
                },
                onRemovePlate = {
                    plateChatId?.let { plateStore.removeImage(it) }
                    chatListViewModel.clearSelection()
                },
                canReadAll = tab == MainTab.Chats && allChats.any { it.unreadCount > 0 },
                onReadAll = chatListViewModel::markAllRead,
                selectedFolder = folderId,
                onSelectFolder = chatListViewModel::selectFolder,
                stories = if (showStories) storyRefs else emptyList(),
                onOpenStory = onOpenStories,
                onAddStory = { onOpenStories(0L, 0) },
                searchOnTop = chatPrefs.searchOnTop,
                onSearch = { searching = true },
                // Кнопка-замок есть на всех вкладках: блокирует приложение, а если код не задан — ведёт в настройки безопасности.
                onLock = {
                    if (lockSettings.type != app.yougram.feature.security.data.LockType.None) {
                        container.appLock.lockNow()
                    } else {
                        openSettingsPage(SettingsPage.Privacy)
                    }
                },
                onMusic = { rect ->
                    musicOverlayOrigin = rect
                    musicOverlayOpen = true
                },
                storeBarHeight = storeBar,
                storeContent = when {
                    storePage -> ({ PluginStoreTopBar() })
                    musicPage -> ({ MusicTopBar(playlists = settingsPage == SettingsPage.MusicPlaylists) })
                    else -> null
                },
                backdrop = backdrop,
                glass = glass,
                topInset = topInset,
                progress = { barsProgress.value },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    // Пока открыт менеджер аккаунтов, верхняя панель размывается.
                    .blur(topBarBlur, androidx.compose.ui.draw.BlurredEdgeTreatment.Rectangle)
                    .graphicsLayer { alpha = 1f - 0.35f * (topBarBlur.value / 20f) },
            )

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Удалить чаты?") },
                text = { Text(tr("Будет удалено чатов: {0}. Из групп и каналов вы выйдете, переписка у вас очистится.", selection.size)) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        chatListViewModel.deleteSelected()
                    }) { Text("Удалить") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Отмена") } },
            )
        }

        // Диалог «Обновление vX»: проверяем при входе, на самой странице обновления не показываем.
        LaunchedEffect(Unit) { container.updater.check() }
        if (!(tab == MainTab.Settings && settingsPage == SettingsPage.Update)) {
            UpdateAvailableDialog(
                updater = container.updater,
                onOpenUpdatePage = { openSettingsPage(SettingsPage.Update) },
            )
        }

        // Нижняя панель остаётся на месте при прокрутке: прячется только верхняя.
        // На странице «Обновление» вместо навигации — панель с кнопкой в том же стеклянном стиле.
        if (tab == MainTab.Settings && settingsPage == SettingsPage.Update) {
            UpdateGlassBar(
                updater = container.updater,
                backdrop = backdrop,
                glass = glass,
                bottomInset = bottomInset,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        } else {
            // Пока открыт менеджер аккаунтов, навбар уезжает вниз за край экрана.
            val navHidden = (accountSheetOpen && tab == MainTab.Settings) ||
                    (tab == MainTab.Settings && settingsPage != SettingsPage.Home) ||
                    inMusicTab
            val navProgress by animateFloatAsState(
                targetValue = if (navHidden) 0f else 1f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f),
                label = "navbar-hide",
            )
            val navBackdrop = remember(backdrop) { app.yougram.navbar.BackdropState(backdrop.layer, backdrop.small) }
            navBackdrop.sourceOffset = backdrop.sourceOffset
            val navItems = run {
                navOrder.map { t ->
                    app.yougram.navbar.NavBarItem(t.name, tr(t.title), t.icon, if (t == MainTab.Chats) (folderUnread[null] ?: 0) else 0)
                }
            }
            val navGlass = remember(glass, lowTier) {
                app.yougram.navbar.NavBarGlassSettings(
                    blurRadius = if (lowTier) 0f else glass.blurRadius,
                    opacity = glass.opacity,
                    kawase = glass.blurType == app.yougram.core.settings.BlurType.Kawase,
                )
            }
            val navTint = androidx.compose.ui.graphics.lerp(
                MaterialTheme.colorScheme.surface,
                androidx.compose.ui.graphics.Color.White,
                0.10f,
            )
            app.yougram.navbar.YougramNavBar(
                items = navItems,
                selectedId = tab.name,
                onSelect = { id ->
                    MainTab.entries.firstOrNull { it.name == id }?.let { selectTab(it) }
                    searching = false
                    query = ""
                },
                backdrop = navBackdrop,
                onSearch = if (!chatPrefs.searchOnTop) ({ searching = true }) else null,
                glass = navGlass,
                tint = navTint,
                labelStyleFor = { item ->
                    val title = item.label
                    MaterialTheme.typography.labelLargeEmphasized
                        .copy(fontFamily = app.yougram.core.ui.theme.roundedFamilyFor(title))
                        .withRole(FontRole.Navbar)
                },
                bottomInset = bottomInset,
                haptics = false,
                progress = { navProgress },
                style = navBarStyle,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        // Страницы плагинов: вместо навбара — своя панель («Новые / Все / Менеджер») с той же анимацией, что у обычного навбара.
        val pluginsBarShown = tab == MainTab.Settings && settingsPage in setOf(
            SettingsPage.Plugins, SettingsPage.PluginsNew, SettingsPage.PluginManager,
        )
        LaunchedEffect(pluginsBarShown) {
            if (!pluginsBarShown) {
                PluginStoreSearch.query = ""
                PluginStoreSearch.category = null
            }
        }
        val pluginsBarProgress by animateFloatAsState(
            targetValue = if (pluginsBarShown) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f),
            label = "plugins-bar",
        )
        if (pluginsBarProgress > 0.001f || pluginsBarShown) {
            PluginsGlassBar(
                selected = settingsPage,
                onSelect = { settingsPage = it },
                backdrop = backdrop,
                glass = glass,
                bottomInset = bottomInset,
                progress = { pluginsBarProgress },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        // Музыка: своя нижняя панель («Вся музыка / Плейлисты»), устроенная как у магазина плагинов.
        val musicBarShown = inMusicTab && settingsPage in MusicPages
        LaunchedEffect(musicBarShown) {
            if (!musicBarShown) MusicUi.reset()
        }
        val musicBarProgress by animateFloatAsState(
            targetValue = if (musicBarShown) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f),
            label = "music-bar",
        )
        // Пока панель уезжает после выхода из раздела, выбранной остаётся последняя вкладка.
        var lastMusicPage by remember { mutableStateOf(SettingsPage.Music) }
        if (musicBarShown) lastMusicPage = settingsPage
        if (musicBarProgress > 0.001f || musicBarShown) {
            MusicGlassBar(
                selected = lastMusicPage,
                onSelect = {
                    MusicUi.query = ""
                    // Повторное нажатие на вкладку возвращает к её корню.
                    if (it == settingsPage) MusicUi.resetNav()
                    settingsPage = it
                },
                backdrop = backdrop,
                glass = glass,
                bottomInset = bottomInset,
                progress = { musicBarProgress },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        // Стекло под системной панелью навигации. Рисуется поверх «таблетки», поэтому она уезжает «под» него.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(bottomInset)
                .glass(backdrop, glass, RectangleShape),
        )

        // Плеер: мини-версия над нижней панелью раздела «Музыка» и полноэкранная версия поверх всего.
        MusicPlayerHost(
            state = musicPlayer,
            sectionVisible = inMusicTab && settingsPage in MusicPages,
            backdrop = backdrop,
            glass = glass,
            bottomOffset = bottomInset,
        )

        // Менеджер аккаунтов: полупрозрачная панель с размытием, выезжает снизу.
        GlassPickerPanel(
            visible = accountSheetOpen && tab == MainTab.Settings,
            backdrop = backdrop,
            glass = glass,
            transparency = LocalPlates.current.accounts,
            onDismiss = { accountSheetOpen = false },
        ) {
            AccountManagerContent(
                accountManager = container.accountManager,
                fileState = container.chatRepository::fileState,
                onDismiss = { accountSheetOpen = false },
            )
        }

        // Полноэкранный плеер по кнопке в верхней панели: последний слой, растёт из нажатой кнопки.
        ChatMusicPlayerOverlay(
            open = musicOverlayOpen,
            onClose = { musicOverlayOpen = false },
            backdrop = backdrop,
            glass = glass,
            origin = musicOverlayOrigin,
        )
    }
}

@Composable
private fun GlassTopBar(
    title: String,
    roundedTitle: Boolean = false,
    searching: Boolean,
    searchHint: String,
    query: String,
    onQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onBack: (() -> Unit)?,
    folders: List<ChatFolderItem>,
    folderUnread: Map<Int?, Int>,
    selectionCount: Int,
    selectionAllMuted: Boolean,
    selectionAllPinned: Boolean,
    onClearSelection: () -> Unit,
    onMuteSelected: () -> Unit,
    onArchiveSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onPinSelected: () -> Unit,
    onHideSelected: () -> Unit = {},
    plateAvailable: Boolean,
    plateHasImage: Boolean,
    onPickPlate: () -> Unit,
    onRemovePlate: () -> Unit,
    canReadAll: Boolean,
    onReadAll: () -> Unit,
    selectedFolder: Int?,
    onSelectFolder: (Int?) -> Unit,
    stories: List<StoryRef>,
    onOpenStory: (Long, Int) -> Unit,
    onAddStory: () -> Unit,
    searchOnTop: Boolean,
    onSearch: () -> Unit,
    onLock: (() -> Unit)? = null,
    onMusic: (androidx.compose.ui.geometry.Rect) -> Unit,
    searchWithBack: Boolean = false,
    backdrop: BackdropState,
    glass: GlassSettings,
    topInset: Dp,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    storeBarHeight: Dp = 0.dp,
    storeContent: (@Composable () -> Unit)? = null,
) {
    val motion = MaterialTheme.motionScheme
    val lowTier = app.yougram.core.ui.rememberDeviceTier() == app.yougram.core.ui.DeviceTier.Low
    val searchSlide: FiniteAnimationSpec<IntOffset> =
        if (lowTier) tween(SearchAnimationMillis, easing = FastOutSlowInEasing) else motion.defaultSpatialSpec()
    val searchScale: FiniteAnimationSpec<Float> =
        if (lowTier) tween(SearchAnimationMillis, easing = FastOutSlowInEasing) else motion.defaultSpatialSpec()
    val searchFadeIn: FiniteAnimationSpec<Float> =
        if (lowTier) tween(SearchAnimationMillis, delayMillis = 60) else motion.defaultEffectsSpec()
    val searchFadeOut: FiniteAnimationSpec<Float> =
        if (lowTier) tween(SearchAnimationMillis / 2) else motion.fastEffectsSpec()
    Box(
        modifier
            // Уезжает вверх только строка с заголовком: стекло под статус-баром и папки остаются.
            .offset {
                val hide = TopBarContentHeight + if (stories.isNotEmpty()) StoriesBarHeight else 0.dp
                IntOffset(0, -(hide.roundToPx() * (1f - progress())).roundToInt())
            }
            .fillMaxWidth()
            .height(
                topInset + TopBarContentHeight +
                        (if (stories.isNotEmpty()) StoriesBarHeight else 0.dp) +
                        (if (folders.isNotEmpty()) FolderBarHeight else 0.dp) +
                        storeBarHeight,
            )
            .glassTopBar(backdrop, glass)
            // Частички ивента (тыквы / снег): только в верхней панели, под её содержимым.
            .eventFall(speedScale = 3f),
    ) {
        Row(
            Modifier
                .padding(top = topInset)
                .height(TopBarContentHeight)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                // Текст плавно исчезает, пока панель уезжает.
                .graphicsLayer { alpha = progress() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(
                targetState = searching,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    (
                            fadeIn(searchFadeIn) +
                                    slideInHorizontally(searchSlide) { it / 5 } +
                                    scaleIn(searchScale, initialScale = 0.94f)
                            ).togetherWith(
                            fadeOut(searchFadeOut) +
                                    slideOutHorizontally(searchSlide) { -it / 8 },
                        )
                },
                label = "searchField",
            ) { isSearching ->
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    if (isSearching) {
                        val focusRequester = remember { FocusRequester() }
                        LaunchedEffect(Unit) { focusRequester.requestFocus() }
                        TextField(
                            value = query,
                            onValueChange = onQueryChange,
                            placeholder = { Text(searchHint) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = CircleShape,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            ),
                            modifier = Modifier.weight(1f).focusRequester(focusRequester),
                        )
                        ExpressiveIconButton(onClick = onCloseSearch) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Закрыть поиск"))
                        }
                    } else if (selectionCount > 0) {
                        ExpressiveIconButton(onClick = onClearSelection) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Отменить выбор"))
                        }
                        Text(selectionCount.toString(), style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.padding(start = 8.dp))
                        Spacer(Modifier.weight(1f))
                        ExpressiveIconButton(onClick = onMuteSelected) {
                            Icon(
                                if (selectionAllMuted) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                                contentDescription = if (selectionAllMuted) "Включить звук" else "Выключить звук",
                            )
                        }
                        ExpressiveIconButton(onClick = onArchiveSelected) {
                            Icon(Icons.Filled.Archive, contentDescription = tr("В архив"))
                        }
                        ExpressiveIconButton(onClick = onDeleteSelected) {
                            Icon(Icons.Filled.Delete, contentDescription = tr("Удалить"))
                        }
                        var moreOpen by remember { mutableStateOf(false) }
                        Box {
                            ExpressiveIconButton(onClick = { moreOpen = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = tr("Ещё"))
                            }
                            DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (selectionAllPinned) "Открепить" else "Закрепить") },
                                    onClick = {
                                        moreOpen = false
                                        onPinSelected()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("Скрыть чат")) },
                                    onClick = {
                                        moreOpen = false
                                        onHideSelected()
                                    },
                                )
                                if (plateAvailable) {
                                    DropdownMenuItem(
                                        text = { Text("Картинка на плашку") },
                                        onClick = {
                                            moreOpen = false
                                            onPickPlate()
                                        },
                                    )
                                    if (plateHasImage) {
                                        DropdownMenuItem(
                                            text = { Text("Убрать картинку") },
                                            onClick = {
                                                moreOpen = false
                                                onRemovePlate()
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        if (onBack != null) {
                            ExpressiveIconButton(
                                onClick = onBack,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
                            }
                            Spacer(Modifier.width(16.dp))
                        }
                        AnimatedContent(
                            targetState = title,
                            transitionSpec = {
                                (fadeIn(tween(320, delayMillis = 60)) togetherWith fadeOut(tween(220)))
                                    .using(SizeTransform(clip = false))
                            },
                            label = "topBarTitle",
                        ) { shownTitle ->
                            // Старая надпись размывается и тает, новая проявляется из размытия.
                            val titleBlur by transition.animateDp(
                                transitionSpec = { tween(320) },
                                label = "topBarTitleBlur",
                            ) { state -> if (state == EnterExitState.Visible) 0.dp else 14.dp }
                            Text(
                                shownTitle,
                                modifier = Modifier.blur(titleBlur, BlurredEdgeTreatment.Unbounded),
                                style = MaterialTheme.typography.titleLargeEmphasized.let {
                                    if (roundedTitle) it.copy(fontFamily = app.yougram.core.ui.theme.roundedFamilyFor(tr(shownTitle))) else it
                                },
                            )
                        }
                        // Кнопка плеера есть на всех страницах верхней панели, пока в плеере загружен трек.
                        val musicTrack by MusicPlayer.current.collectAsState()
                        val musicPlaying by MusicPlayer.playing.collectAsState()
                        val showMusic = musicTrack != null
                        if (showMusic || searchWithBack || onLock != null || (onBack == null && (searchOnTop || canReadAll))) Spacer(Modifier.weight(1f))
                        if (showMusic) {
                            var musicBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
                            ExpressiveIconButton(
                                onClick = { musicBounds?.let(onMusic) },
                                modifier = Modifier.onGloballyPositioned { musicBounds = it.boundsInRoot() },
                            ) {
                                Icon(
                                    if (musicPlaying) Icons.Filled.GraphicEq else Icons.Filled.MusicNote,
                                    contentDescription = tr("Плеер"),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        if (canReadAll && onBack == null) {
                            ExpressiveIconButton(onClick = onReadAll) {
                                Icon(Icons.Filled.DoneAll, contentDescription = tr("Прочитать всё"))
                            }
                        }
                        if (searchWithBack || (searchOnTop && onBack == null)) {
                            ExpressiveIconButton(onClick = onSearch) {
                                Icon(Icons.Filled.Search, contentDescription = tr("Поиск"))
                            }
                        }
                        if (onLock != null) {
                            ExpressiveIconButton(onClick = onLock) {
                                Icon(Icons.Filled.Lock, contentDescription = tr("Заблокировать"))
                            }
                        }
                    }
                }
            }
        }
        // Истории — между заголовком и папками; прячутся вместе с заголовком.
        if (stories.isNotEmpty()) {
            StoriesBar(
                stories = stories,
                onOpen = onOpenStory,
                onAdd = onAddStory,
                modifier = Modifier
                    .padding(top = topInset + TopBarContentHeight)
                    .height(StoriesBarHeight)
                    .graphicsLayer { alpha = progress() },
            )
        }
        if (folders.isNotEmpty()) {
            FolderTabs(
                folders = folders,
                unread = folderUnread,
                selected = selectedFolder,
                onSelect = onSelectFolder,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
        // Магазин плагинов: поиск и категории под заголовком.
        if (storeContent != null) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(storeBarHeight)
                    .graphicsLayer { alpha = progress() },
            ) { storeContent() }
        }
    }
}

/** Вкладки папок: «Все» и папки пользователя; выбранная залита акцентным цветом. */
@Composable
private fun FolderTabs(
    folders: List<ChatFolderItem>,
    unread: Map<Int?, Int>,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    var viewportPx by remember { mutableIntStateOf(0) }
    // Положение и ширина каждой вкладки внутри прокручиваемого ряда (ключ: id папки, null = «Все»).
    val bounds = remember { mutableStateMapOf<Int?, IntRange>() }
    val sel = bounds[selected]
    // Открытая папка всегда по центру: при смене (в том числе свайпом по списку) вкладки плавно докручиваются.
    LaunchedEffect(selected, sel, viewportPx) {
        val range = sel ?: return@LaunchedEffect
        if (viewportPx == 0) return@LaunchedEffect
        val center = (range.first + range.last) / 2
        scroll.animateScrollTo((center - viewportPx / 2).coerceAtLeast(0))
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(FolderBarHeight)
            .onSizeChanged { viewportPx = it.width }
            .motionBlurHorizontal().horizontalScroll(scroll)
            .padding(start = 20.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FolderChip(
            "Все", selected == null, unread[null] ?: 0,
            Modifier.onGloballyPositioned { bounds[null] = it.positionInParent().x.toInt()..(it.positionInParent().x.toInt() + it.size.width) },
        ) { onSelect(null) }
        folders.forEach { folder ->
            FolderChip(
                folder.title, selected == folder.id, unread[folder.id] ?: 0,
                Modifier.onGloballyPositioned { bounds[folder.id] = it.positionInParent().x.toInt()..(it.positionInParent().x.toInt() + it.size.width) },
            ) { onSelect(folder.id) }
        }
    }
}

@Composable
private fun FolderChip(text: String, selected: Boolean, unread: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val motion = MaterialTheme.motionScheme
    // Выбранная папка становится «таблеткой», остальные — более квадратными (connected button group).
    val interaction = remember { MutableInteractionSource() }
    val rawPressed by interaction.collectIsPressedAsState()
    // Нажатие «гаснет» само через 300 мс, даже если система не прислала отпускание (планшеты, мышь, стилус).
    var pressed by remember { mutableStateOf(false) }
    LaunchedEffect(rawPressed) {
        pressed = rawPressed
        if (rawPressed) {
            kotlinx.coroutines.delay(300)
            pressed = false
        }
    }
    // При нажатии подложка скругляется до «таблетки».
    val corner by animateIntAsState(
        targetValue = if (selected || pressed) 50 else 28,
        animationSpec = motion.fastSpatialSpec(),
        label = "folderChipShape",
    )
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f),
        animationSpec = motion.defaultEffectsSpec(),
        label = "folderChipColor",
    )
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(corner.coerceIn(0, 50)),
        color = container,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics {
            role = Role.Tab
            this.selected = selected
        },
    ) {
        Row(
            Modifier.padding(start = 18.dp, end = if (unread > 0) 10.dp else 18.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text,
                style = MaterialTheme.typography.labelLargeEmphasized.let {
                    if (selected) it.copy(fontFamily = app.yougram.core.ui.theme.roundedFamilyFor(tr(text))) else it
                },
                maxLines = 1,
            )
            if (unread > 0) {
                Surface(
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Text(
                        if (unread > 99) "99+" else unread.toString(),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                            .padding(horizontal = 6.dp)
                            .wrapContentHeight(Alignment.CenterVertically),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall.copy(
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                                alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                                trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
                            ),
                        ),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

private val NavSlot = 48.dp
private val NavGap = 2.dp
private val NavPadVertical = 8.dp
private val NavPadHorizontal = 8.dp

private val PluginStorePages = setOf(SettingsPage.Plugins, SettingsPage.PluginsNew)
private val MusicPages = setOf(SettingsPage.Music, SettingsPage.MusicPlaylists, SettingsPage.MusicLocal)

private class PluginBarTab(val page: SettingsPage, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

/** Нижняя панель раздела «Музыка». */
@Composable
internal fun MusicGlassBar(
    selected: SettingsPage,
    onSelect: (SettingsPage) -> Unit,
    backdrop: BackdropState,
    glass: GlassSettings,
    bottomInset: Dp,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val tabs = remember {
        listOf(
            PluginBarTab(SettingsPage.Music, "Главная", Icons.Filled.Home),
            PluginBarTab(SettingsPage.MusicPlaylists, "Библиотека", Icons.Filled.LibraryMusic),
            PluginBarTab(SettingsPage.MusicLocal, "На устройстве", Icons.Filled.PhoneAndroid),
        )
    }
    SectionGlassBar(tabs, selected, onSelect, backdrop, glass, bottomInset, progress, modifier)
}

/** Нижняя панель страниц плагинов: та же «таблетка» и та же пружинная анимация вкладок, что у основного навбара. */
@Composable
private fun PluginsGlassBar(
    selected: SettingsPage,
    onSelect: (SettingsPage) -> Unit,
    backdrop: BackdropState,
    glass: GlassSettings,
    bottomInset: Dp,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val tabs = remember {
        listOf(
            PluginBarTab(SettingsPage.PluginsNew, "Новые", Icons.Filled.NewReleases),
            PluginBarTab(SettingsPage.Plugins, "Все", Icons.Filled.Storefront),
            PluginBarTab(SettingsPage.PluginManager, "Менеджер", Icons.Filled.Extension),
        )
    }
    SectionGlassBar(tabs, selected, onSelect, backdrop, glass, bottomInset, progress, modifier)
}

/** Общая «таблетка» вкладок раздела (плагины, музыка). */
@Composable
private fun SectionGlassBar(
    tabs: List<PluginBarTab>,
    selected: SettingsPage,
    onSelect: (SettingsPage) -> Unit,
    backdrop: BackdropState,
    glass: GlassSettings,
    bottomInset: Dp,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val baseLabelStyle = MaterialTheme.typography.labelLargeEmphasized
    Row(
        modifier
            .offset {
                val distance = (BottomBarHeight + BottomBarMargin + bottomInset).roundToPx()
                IntOffset(0, (distance * (1f - progress())).roundToInt())
            }
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = bottomInset + BottomBarMargin),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val barTint = androidx.compose.ui.graphics.lerp(
            MaterialTheme.colorScheme.surface,
            androidx.compose.ui.graphics.Color.White,
            0.10f,
        )
        Box(
            Modifier
                .height(BottomBarHeight)
                .glass(backdrop, glass, CircleShape, barTint)
                .clip(CircleShape),
        ) {
            Row(
                Modifier.align(Alignment.Center).padding(horizontal = NavPadHorizontal, vertical = NavPadVertical),
                horizontalArrangement = Arrangement.spacedBy(NavGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val title = tr(tab.title)
                    val labelStyle = baseLabelStyle.copy(fontFamily = app.yougram.core.ui.theme.roundedFamilyFor(title)).withRole(FontRole.Navbar)
                    val px = remember(title, labelStyle) { measurer.measure(title, labelStyle, maxLines = 1).size.width }
                    val extra = with(density) { px.toDp() } + 8.dp
                    PluginBarTabItem(tab, selected = tab.page == selected, extra = extra, style = labelStyle, onClick = { onSelect(tab.page) })
                }
            }
        }
    }
}

@Composable
private fun PluginBarTabItem(tab: PluginBarTab, selected: Boolean, extra: Dp, style: TextStyle, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val frac by animateFloatAsState(
        if (selected) 1f else 0f,
        spring(dampingRatio = 0.72f, stiffness = 650f),
        label = "pluginNavFrac",
    )
    val textAlpha by animateFloatAsState(
        if (selected) 1f else 0f,
        tween(200, easing = FastOutSlowInEasing),
        label = "pluginNavTextAlpha",
    )
    val container by animateColorAsState(
        if (selected) scheme.primaryContainer else scheme.primaryContainer.copy(alpha = 0f),
        tween(160),
        label = "pluginNavContainer",
    )
    val content by animateColorAsState(
        if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        tween(160),
        label = "pluginNavContent",
    )
    Box(
        Modifier
            .width(NavSlot + extra * frac.coerceIn(0f, 1.12f))
            .height(NavSlot)
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
    ) {
        Row(
            Modifier.align(Alignment.CenterStart).wrapContentWidth(Alignment.Start, unbounded = true),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(NavSlot), contentAlignment = Alignment.Center) {
                Icon(tab.icon, contentDescription = if (selected) null else tr(tab.title), tint = content, modifier = Modifier.size(24.dp))
            }
            if (selected || frac > 0.001f) {
                Text(
                    tab.title,
                    modifier = Modifier.graphicsLayer { alpha = textAlpha },
                    color = content,
                    maxLines = 1,
                    softWrap = false,
                    style = style,
                )
            }
        }
    }
}

/** Глубина страницы настроек: Home = 0, подстраница = 1 + глубина родителя. */
private fun SettingsPage.depth(): Int {
    var d = 0
    var p = this
    while (p != SettingsPage.Home && d < 8) {
        d++
        p = p.parent
    }
    return d
}