package app.yougram.feature.main.ui

import app.yougram.core.ui.theme.selectionInk
import app.yougram.core.ui.theme.selectionFill
import app.yougram.core.ui.component.CenteredLabel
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
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import app.yougram.core.ui.component.TextField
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.rememberCoroutineScope
import app.yougram.feature.stories.ui.StoryPreview
import app.yougram.core.ui.shape.LocalShapeBag
import app.yougram.core.ui.shape.ShapeBag
import app.yougram.core.ui.skipWhenOffscreen
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.yougram.core.di.AppContainer
import app.yougram.core.settings.GlassSettings
import app.yougram.core.ui.glass.BackdropState
import app.yougram.core.ui.glass.LocalPlates
import app.yougram.core.ui.glass.SystemBarBlur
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
import app.yougram.feature.chatlist.ui.ChatListSideInset
import app.yougram.feature.chatlist.ui.ChatListScreen
import app.yougram.feature.chatlist.ui.ChatListViewModel
import app.yougram.feature.settings.AccountManagerContent
import app.yougram.feature.settings.LocalOpenAccountManager
import app.yougram.feature.settings.SettingsPage
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.foundation.layout.fillMaxHeight
import app.yougram.feature.settings.SettingsPageContent
import app.yougram.feature.settings.extras.PluginStoreChipsHeight
import app.yougram.feature.settings.extras.PluginStoreSearch
import app.yougram.feature.settings.extras.PluginStoreSearchHeight
import app.yougram.feature.settings.extras.PluginStoreTopBar
import app.yougram.feature.settings.player.ChatMusicPlayerOverlay
import app.yougram.feature.settings.player.MusicPlayer
import app.yougram.feature.settings.player.MusicPlayerHost
import app.yougram.feature.settings.player.MusicPlayerSheetState
import app.yougram.feature.settings.player.musicBarHeight
import app.yougram.feature.settings.player.MusicTopBar
import app.yougram.feature.settings.player.MusicUi
import app.yougram.feature.settings.player.rememberMusicMiniInset
import app.yougram.feature.settings.SettingsSearchResults
import app.yougram.feature.settings.about.UpdateGlassBar
import app.yougram.feature.splash.ui.eventFall
import app.yougram.feature.chatlist.ui.unreadCounts
import app.yougram.feature.chatlist.ui.visibleUnread
import app.yougram.feature.stories.data.StoryRef
import app.yougram.feature.stories.ui.onlyStoryComposer
import app.yougram.feature.stories.ui.StoriesBar
import app.yougram.feature.stories.ui.topAnchoredHeight
import app.yougram.feature.stories.ui.StoriesViewModel
import kotlin.math.roundToInt
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState

enum class MainTab(val title: String, val icon: ImageVector) {
    Music("Музыка", Icons.Filled.MusicNote),
    Calls("Звонки", Icons.Filled.Call),
    Chats("Чаты", Icons.Filled.Forum),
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

private val TopBarContentHeight = 60.dp
private val FolderBarHeight = 48.dp
private fun storiesHeight(stories: List<StoryRef>) = when {
    stories.isEmpty() -> 0.dp
    stories.onlyStoryComposer() -> 56.dp
    else -> 88.dp
}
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

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        // Не прячем шапку, когда короткий список не сдвинулся. Потянув за верхний
        // край, пользователь должен вернуть заголовок даже при нулевой прокрутке.
        val dy = if (available.y > 0f && source == NestedScrollSource.UserInput)
            consumed.y + available.y else consumed.y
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
    val navOrderRaw by container.settings.navOrder.collectAsState()
    val navOrder = remember(navOrderRaw) { MainTab.parseOrder(navOrderRaw) }
    val navBarStyle by container.settings.navBarStyle.collectAsState()
    val showCreateButton by container.settings.showCreateButton.collectAsState()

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
    // AnimatedContent уничтожает ушедшую страницу после анимации, а вместе с ней и позицию прокрутки.
    // Держатель сохраняет её до возвращения на страницу.
    val pageStates = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    fun navigateTo(newTab: MainTab, newPage: SettingsPage) {
        if (newTab == tab && newPage == settingsPage) return
        haptics(app.yougram.core.ui.Haptics.Kind.Tick)
        backStack.add(tab to settingsPage)
        if (backStack.size > 30) backStack.removeAt(0)
        // Заново открытый подраздел начинается сверху; главная настроек помнит позицию.
        if (newPage != SettingsPage.Home) pageStates.removeState("settings:${newPage.name}")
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
    val screenScale: FiniteAnimationSpec<Float> =
        if (lowTier) tween(ScreenAnimationMillis, easing = FastOutSlowInEasing) else motion.defaultSpatialSpec()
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
    val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInset = if (searching || tab == MainTab.Music) {
        WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding()
    } else systemBottom

    val floating = navBarStyle == app.yougram.navbar.NavBarStyle.Floating
    val navHeight = if (floating) SlimNavigationHeight else app.yougram.navbar.YougramNavBarDefaults.totalHeight(navBarStyle)
    val assistantOpen = tab == MainTab.Settings && settingsPage == SettingsPage.Assistant
    val storePage = tab == MainTab.Settings && settingsPage in PluginStorePages
    val pluginSection = storePage || (tab == MainTab.Settings && settingsPage == SettingsPage.PluginManager)
    val musicSearch = inMusicTab && !(settingsPage == SettingsPage.Music && MusicUi.showStore)
    val storeBarTarget = when {
        storePage -> PluginStoreSearchHeight
        inMusicTab -> SectionTabsHeight + if (musicSearch) musicBarHeight(settingsPage == SettingsPage.MusicPlaylists) else 0.dp
        else -> 0.dp
    }
    val storeBar by animateDpAsState(storeBarTarget, label = "storeBar")
    // Отступ контента при смене вкладки/страницы переключается мгновенно: иначе пока страница едет вбок,
    // её отступ сверху «доезжает» и страница ползёт по диагонали (влево-вверх). Шапка по-прежнему анимируется.
    var shownScreenKey by remember { mutableStateOf(tab to settingsPage) }
    val screenSwitched = shownScreenKey != (tab to settingsPage)
    SideEffect { shownScreenKey = tab to settingsPage }
    val contentStoreBar by animateDpAsState(
        storeBarTarget,
        animationSpec = if (screenSwitched) snap() else spring(),
        label = "contentStoreBar",
    )
    // Под мини-плеер: отступ плавно растёт, когда в разделе «Музыка» появляется трек, и уходит, когда плеера нет.
    val musicMiniInset = rememberMusicMiniInset(inMusicTab)
    val contentPadding = PaddingValues(
        top = topInset + TopBarContentHeight + 8.dp + contentStoreBar,
        bottom = bottomInset + (if (assistantOpen) 16.dp else navHeight + 12.dp) + musicMiniInset,
    )

    // Папки — часть верхней панели (только на вкладке «Чаты»), поэтому списку чатов нужен отступ больше.
    val folders by chatListViewModel.folders.collectAsState()
    val selectedFolder by chatListViewModel.selectedFolder.collectAsState()
    val allChats by chatListViewModel.chats.collectAsState()
    val selection by chatListViewModel.selected.collectAsState()
    val selectionActive = tab == MainTab.Chats && selection.isNotEmpty()
    val selectedChats = remember(allChats, selection) { allChats.filter { it.id in selection } }
    var confirmDelete by remember { mutableStateOf(false) }
    var folderSelection by remember { mutableStateOf(false) }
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
    val hiddenIds by chatListViewModel.hiddenIds.collectAsState()
    val folderUnread = remember(allChats, hiddenIds) { allChats.unreadCounts(hiddenIds) }
    val canReadFolder = remember(allChats, hiddenIds, selectedFolder) {
        allChats.visibleUnread(selectedFolder, hiddenIds).isNotEmpty()
    }
    val listError by chatListViewModel.error.collectAsState()
    LaunchedEffect(listError) {
        listError?.let {
            Toast.makeText(plateContext, it, Toast.LENGTH_SHORT).show()
            chatListViewModel.dismissError(it)
        }
    }
    // Режим выбора: панель всегда видна и сбрасывается при смене вкладки.
    LaunchedEffect(tab) { chatListViewModel.clearSelection() }
    val folderId = selectedFolder?.takeIf { id -> folders.any { it.id == id } }
    val showFolders = tab == MainTab.Chats && !searching && folders.isNotEmpty()

    // Свайп влево-вправо по списку переключает папки; чипы вверху и пейджер синхронизированы в обе стороны.
    val folderPage = folders.indexOfFirst { it.id == folderId } + 1
    val folderPager = rememberPagerState(initialPage = folderPage) { folders.size + 1 }
    val foldersNow = rememberUpdatedState(folders)
    // Нажатие на папку листает пейджер так же, как свайп: один эффект для обоих способов (см. graphicsLayer страницы).
    val folderScope = rememberCoroutineScope()
    val folderSlideSpec: androidx.compose.animation.core.AnimationSpec<Float> =
        tween(ScreenAnimationMillis, easing = FastOutSlowInEasing)
    // Страница, к которой едем по нажатию: пока она задана, промежуточные страницы папкой не выбираются.
    val folderTapTarget = remember { intArrayOf(-1) }
    // Свайп меняет выделение при пересечении середины, без ожидания конца инерции.
    // Нажатие переключает сразу на адресную страницу, не открывая промежуточные папки.
    LaunchedEffect(folderPager, folders.map { it.id }) {
        snapshotFlow { folderPager.currentPage }.collect { page ->
            if (folderTapTarget[0] >= 0 && page != folderTapTarget[0]) return@collect
            val id = foldersNow.value.getOrNull(page - 1)?.id
            if (id != chatListViewModel.selectedFolder.value) chatListViewModel.selectFolder(id)
        }
    }
    val showStories = tab == MainTab.Chats && storyRefs.isNotEmpty() &&
        !searching && !selectionActive && !chatPrefs.hideStories
    val stripHeight = storiesHeight(storyRefs)
    val motionScope = rememberCoroutineScope()
    val animateStrip = !lowTier && !app.yougram.core.ui.rememberReduceMotion()
    val storyStrip = remember(showStories, density, stripHeight, animateStrip) {
        if (showStories) StoryStrip(with(density) { stripHeight.toPx() }, motionScope.takeIf { animateStrip })
        else null
    }
    val topPadding = contentPadding.calculateTopPadding() + if (showFolders) FolderBarHeight else 0.dp
    // Отступ читается в списке. Движение пальца не перестраивает весь MainScreen.
    val chatsPadding = remember(contentPadding, topPadding, storyStrip, stripHeight) {
        object : PaddingValues by contentPadding {
            override fun calculateTopPadding() = topPadding + stripHeight * (storyStrip?.fraction ?: 0f)
        }
    }

    val canFold = floating && !selectionActive && !assistantOpen
    val fold = remember(density, tab, searching, canFold) { NavFold(with(density) { 40.dp.toPx() }) }
    val navLayer = if (floating && !lowTier) androidx.compose.ui.graphics.rememberGraphicsLayer() else null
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
                .then(if (storyStrip != null) Modifier.nestedScroll(storyStrip) else Modifier)
                .nestedScroll(scrollConnection)
                .then(if (canFold) Modifier.nestedScroll(fold) else Modifier)
                .backdropSource(backdrop, navigationLayer = navLayer)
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
                    if (bothStore) {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                    } else if (bothMusic || initialState.first != targetState.first) {
                        // Смена вкладки (и страниц внутри «Музыки» — Главная / Плейлисты / Локальные):
                        // страницы «плывут» в сторону, куда вкладка стоит в навбаре, новая вырастает
                        // из чуть уменьшенной, уходящая слегка уменьшается и тает.
                        val dir = if (bothMusic) {
                            if (MusicOrder.indexOf(targetState.second) >= MusicOrder.indexOf(initialState.second)) 1 else -1
                        } else if (navOrder.indexOf(targetState.first) >= navOrder.indexOf(initialState.first)) 1 else -1
                        val spec = (
                                slideInHorizontally(screenSlide) { dir * it / 3 } + fadeIn(screenFade) +
                                        scaleIn(screenScale, initialScale = 0.92f)
                                ).togetherWith(
                                slideOutHorizontally(screenSlide) { -dir * it / 3 } + fadeOut(fastFade) +
                                        scaleOut(screenScale, targetScale = 0.92f),
                            )
                        spec.targetContentZIndex = 1f
                        spec
                    } else {
                        // Открытие (более глубокий подэкран) — справа налево,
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
                // Уходящая страница держит отступ, с которым была активна: он не «плывёт» во время сдвига.
                val heldPadding = remember(currentTab, currentPage) { arrayOf(contentPadding) }
                if (currentTab == screen.first && currentPage == screen.second) heldPadding[0] = contentPadding
                val pagePadding = heldPadding[0]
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
                                    modifier = Modifier.fillMaxSize().graphicsLayer {
                                        // Моушен-блюр списка по вертикали, пока едут истории.
                                        if (animateStrip && android.os.Build.VERSION.SDK_INT >= 31) {
                                            val sf = storyStrip?.fraction ?: 0f
                                            val vy = if (storyStrip?.moving == true) 4f * sf * (1f - sf) else 0f
                                            val ry = 10.dp.toPx() * vy
                                            renderEffect = if (ry > 0.5f) {
                                                androidx.compose.ui.graphics.BlurEffect(
                                                    0.01f, ry, androidx.compose.ui.graphics.TileMode.Decal,
                                                )
                                            } else null
                                        }
                                    },
                                    key = { page -> if (page == 0) -1 else foldersNow.value.getOrNull(page - 1)?.id ?: (-2 - page) },
                                ) { page ->
                                    Box(
                                        Modifier.fillMaxSize()
                                            .graphicsLayer {
                                                // Положение страницы относительно центра: 0 — на месте, ±1 — полностью ушла.
                                                val off = (folderPager.currentPage - page) + folderPager.currentPageOffsetFraction
                                                val a = kotlin.math.abs(off).coerceIn(0f, 1f)
                                                if (a > 0f) {
                                                    // Пейджер двигает страницу на всю ширину; возвращаем 2/3, остаётся сдвиг на треть.
                                                    translationX = off * size.width * (2f / 3f)
                                                    alpha = 1f - a
                                                    val sc = 1f - 0.08f * a
                                                    scaleX = sc
                                                    scaleY = sc
                                                    if (animateStrip && android.os.Build.VERSION.SDK_INT >= 31) {
                                                        val rx = 12.dp.toPx() * 4f * a * (1f - a)
                                                        renderEffect = if (rx > 0.5f) {
                                                            androidx.compose.ui.graphics.BlurEffect(
                                                                rx, 0.01f, androidx.compose.ui.graphics.TileMode.Decal,
                                                            )
                                                        } else null
                                                    }
                                                }
                                            }
                                            .skipWhenOffscreen(),
                                    ) {
                                        ChatListScreen(
                                            viewModel = chatListViewModel,
                                            active = !searching && page == folderPage,
                                            query = "",
                                            contentPadding = chatsPadding,
                                            onOpenChat = onOpenChat,
                                            onOpenProfile = onOpenProfile,
                                            lines = chatPrefs.listLines,
                                            swipeAction = chatPrefs.swipeAction,
                                            onSwipeAction = { action ->
                                                when (action) {
                                                    app.yougram.core.settings.SwipeAction.Delete -> confirmDelete = true
                                                    app.yougram.core.settings.SwipeAction.ChangeFolder -> folderSelection = true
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
                                visible = searching,
                                enter = fadeIn(searchFade),
                                exit = fadeOut(fastFade),
                            ) {
                                GlobalSearchScreen(
                                    viewModel = searchViewModel,
                                    query = query,
                                    contentPadding = chatsPadding,
                                    fileState = container.chatRepository::fileState,
                                    onOpenChat = onOpenChat,
                                    onOpenProfile = onOpenProfile,
                                    onOpenMessage = onOpenMessage,
                                    onCreate = { channel ->
                                        searching = false
                                        query = ""
                                        openSettingsPage(if (channel) SettingsPage.CreateChannel else SettingsPage.CreateGroup)
                                    },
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
                                    contentPadding = pagePadding,
                                    onNavigate = { openSettingsPage(it) },
                                    onOpenChat = onOpenChat,
                                    onOpenProfile = onOpenProfile,
                                )
                            }
                        }
                        MainTab.Calls -> CallsScreen(
                            viewModel = viewModel<CallsViewModel>(factory = CallsViewModel.factory(container.chatRepository)),
                            onCall = container.callManager::startCall,
                            contentPadding = pagePadding,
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
                                    pageStates.SaveableStateProvider("settings:${currentPage.name}") {
                                        SettingsPageContent(
                                            page = currentPage,
                                            container = container,
                                            contentPadding = pagePadding,
                                            onNavigate = { openSettingsPage(it) },
                                            onOpenChat = onOpenChat,
                                            onOpenProfile = onOpenProfile,
                                            query = if (searching) query else "",
                                        )
                                    }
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
        // Открыт подраздел «Внешнего вида»: в панели его название, «назад» возвращает к списку разделов.
        val appearanceTitle = app.yougram.feature.settings.hub.AppearanceNav.title
            .takeIf { tab == MainTab.Settings && settingsPage == SettingsPage.Appearance }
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
                chatsHeader = tab == MainTab.Chats,
                title = appearanceTitle ?: if (inSettingsSubpage || inMusicTab) settingsPage.title else tab.title,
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
                onBack = if (inSettingsSubpage) {
                    {
                        val closeSection = if (appearanceTitle != null) app.yougram.feature.settings.hub.AppearanceNav.back else null
                        if (closeSection != null) closeSection() else goBack()
                    }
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
                onFolderSelected = { folderSelection = true },
                onPinSelected = chatListViewModel::pinSelected,
                onHideSelected = {
                    val ids = selection.toList()
                    container.chatRepository.hiddenChats.hide(ids)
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
                canReadAll = tab == MainTab.Chats && selectedFolder == folderId && canReadFolder,
                onReadAll = { chatListViewModel.markAllRead(folderId) },
                selectedFolder = folderId,
                onSelectFolder = { id ->
                    val page = folders.indexOfFirst { it.id == id } + 1
                    if (id != selectedFolder) chatListViewModel.selectFolder(id)
                    val from = folderPager.currentPage
                    if (page != from) {
                        folderTapTarget[0] = page
                        folderScope.launch {
                            try {
                                // Далёкая папка: сначала мгновенно рядом, затем один плавный шаг, как при свайпе.
                                if (kotlin.math.abs(page - from) > 1) {
                                    folderPager.scrollToPage(if (page > from) page - 1 else page + 1)
                                }
                                folderPager.animateScrollToPage(page, animationSpec = folderSlideSpec)
                            } finally {
                                folderTapTarget[0] = -1
                            }
                        }
                    }
                },
                stories = if (showStories) storyRefs else emptyList(),
                storyStrip = storyStrip,
                onOpenStory = onOpenStories,
                onAddStory = { onOpenStories(0L, 0) },
                onSearch = { searching = true },
                // В шапке «Чаты» замок открывает настройки защиты, если код ещё не задан.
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
                titleContent = if (pluginSection) ({
                    val current = if (settingsPage == SettingsPage.PluginsNew) SettingsPage.Plugins else settingsPage
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        PluginTabs.forEachIndexed { index, (page, label) ->
                            FolderChip(
                                label, selected = page == current, unread = 0,
                                first = index == 0, last = index == PluginTabs.lastIndex,
                            ) { settingsPage = page }
                        }
                    }
                }) else null,
                storeContent = when {
                    storePage -> ({ PluginStoreTopBar() })
                    inMusicTab -> ({
                        androidx.compose.foundation.layout.Column {
                            MusicTabs(settingsPage) { settingsPage = it }
                            if (musicSearch) MusicTopBar(playlists = settingsPage == SettingsPage.MusicPlaylists)
                        }
                    })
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

        if (folderSelection) {
            val visible = selectedChats.filterNot { it.id in hiddenIds }
            if (visible.isNotEmpty()) app.yougram.feature.settings.general.FolderSelection(container.chatRepository, visible) { saved ->
                folderSelection = false
                if (saved) chatListViewModel.clearSelection()
            } else LaunchedEffect(Unit) { folderSelection = false }
        }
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

        // Обе разновидности размытия рисуются под кнопками, в том числе при смене режима на ходу.
        // У ИИ-ассистента своя панель ввода у нижнего края, а навбар скрыт: размытие легло бы поверх поля и кнопки.
        if (!assistantOpen) {
            SystemBarBlur(
                backdrop, glass, atTop = false, inset = systemBottom,
                modifier = Modifier.align(Alignment.BottomCenter),
                // Размытие нарастает плавно по всей высоте панели навигации (и мини-плеера в «Музыке»), а не обрывается на её середине.
                fade = navHeight + musicMiniInset + 24.dp,
            )
        }

        // Обновление сохраняет кнопку действия над общей навигацией.
        if (tab == MainTab.Settings && settingsPage == SettingsPage.Update) {
            UpdateGlassBar(
                updater = container.updater,
                backdrop = backdrop,
                glass = glass,
                bottomInset = bottomInset + navHeight,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        val navHidden = assistantOpen || (accountSheetOpen && tab == MainTab.Settings)
        val navProgress by animateFloatAsState(
            targetValue = if (navHidden) 0f else 1f,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f),
            label = "navbar-hide",
        )
        val navBackdrop = remember(backdrop, navLayer) { app.yougram.navbar.BackdropState(backdrop.layer, navLayer ?: backdrop.small) }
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
                liquid = glass.liquid && !lowTier,
                liquidBlur = glass.liquidBlur,
            )
        }
        val navTint = androidx.compose.ui.graphics.lerp(
            MaterialTheme.colorScheme.surface,
            androidx.compose.ui.graphics.Color.White,
            0.10f,
        )
        val focus = androidx.compose.ui.platform.LocalFocusManager.current
        fun closeNavSearch() {
            focus.clearFocus()
            searching = false
            query = ""
        }
        val onNavSelect: (String) -> Unit = { id ->
            closeNavSearch()
            MainTab.entries.firstOrNull { it.name == id }?.let { selectTab(it) }
        }
        val createAction: () -> Unit = { closeNavSearch(); openSettingsPage(SettingsPage.CreateHub) }
        val onNavCreate = createAction.takeIf { showCreateButton }
        if (floating) SlimNavigation(
            items = navItems,
            selectedId = tab.name,
            onSelect = onNavSelect,
            onAccounts = { closeNavSearch(); selectTab(MainTab.Settings); accountSheetOpen = true },
            onCreate = onNavCreate,
            fold = fold,
            backdrop = navBackdrop.takeUnless { lowTier },
            glass = navGlass,
            labelStyleFor = { item ->
                val title = item.label
                MaterialTheme.typography.labelLargeEmphasized
                    .copy(fontFamily = app.yougram.core.ui.theme.roundedFamilyFor(title))
                    .withRole(FontRole.Navbar)
            },
            bottomInset = bottomInset,
            progress = { navProgress },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) else app.yougram.navbar.YougramNavBar(
            items = navItems,
            selectedId = tab.name,
            onSelect = onNavSelect,
            backdrop = navBackdrop,
            onCreate = onNavCreate,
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

        LaunchedEffect(pluginSection) {
            if (!pluginSection) {
                PluginStoreSearch.query = ""
                PluginStoreSearch.category = null
            }
        }
        LaunchedEffect(inMusicTab) { if (!inMusicTab) MusicUi.reset() }

        MusicPlayerHost(
            state = musicPlayer,
            sectionVisible = inMusicTab && settingsPage in MusicPages,
            backdrop = backdrop,
            glass = glass,
            bottomOffset = bottomInset + navHeight,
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
    chatsHeader: Boolean,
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
    onFolderSelected: () -> Unit,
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
    storyStrip: StoryStrip?,
    onOpenStory: (Long, Int) -> Unit,
    onAddStory: () -> Unit,
    onSearch: () -> Unit,
    onLock: () -> Unit,
    onMusic: (androidx.compose.ui.geometry.Rect) -> Unit,
    searchWithBack: Boolean = false,
    backdrop: BackdropState,
    glass: GlassSettings,
    topInset: Dp,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    storeBarHeight: Dp = 0.dp,
    storeContent: (@Composable () -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
) {
    val motion = MaterialTheme.motionScheme
    val lowTier = app.yougram.core.ui.rememberDeviceTier() == app.yougram.core.ui.DeviceTier.Low
    val storyFraction = storyStrip?.fraction ?: 0f
    val fullStoryHeight = storiesHeight(stories)
    val storyBarHeight = fullStoryHeight * storyFraction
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
                val hide = TopBarContentHeight + storyBarHeight
                IntOffset(0, -(hide.roundToPx() * (1f - progress())).roundToInt())
            }
            .fillMaxWidth()
            .height(
                topInset + TopBarContentHeight +
                        storyBarHeight +
                        (if (folders.isNotEmpty()) FolderBarHeight else 0.dp) +
                        storeBarHeight,
            )
            .glassTopBar(backdrop, glass)
            .storyDrag(storyStrip)
            // Частички ивента (тыквы / снег): только в верхней панели, под её содержимым.
            .then(if (lowTier || searching || selectionCount > 0 || app.yougram.core.ui.rememberReduceMotion()) {
                Modifier
            } else Modifier.eventFall(speedScale = 1f)),
    ) {
        Row(
            Modifier
                .padding(top = topInset)
                .height(TopBarContentHeight)
                .fillMaxWidth()
                .padding(horizontal = if (chatsHeader) ChatListSideInset else 16.dp)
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
                    if (isSearching && chatsHeader) {
                        app.yougram.feature.chat.search.ui.ChatSearchField(query, onQueryChange, onCloseSearch)
                    } else if (isSearching) {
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
                                    text = { Text("Папки чатов") },
                                    onClick = { moreOpen = false; onFolderSelected() },
                                )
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
                        if (chatsHeader) {
                            BoxWithConstraints(Modifier.weight(1f).padding(end = 8.dp)) {
                                val space = maxWidth
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CenteredLabel(
                                        tr(title), horizontalAlignment = Alignment.Start,
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontSize = if (space < 138.dp) 26.sp else 32.sp,
                                            letterSpacing = (-0.5).sp,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                                        ),
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (storyStrip != null) {
                                        StoryPreview(stories, space, storyFraction, onAnchor = { storyStrip.anchor = it }) {
                                            if (stories.onlyStoryComposer() && storyFraction < .5f) onAddStory()
                                            else storyStrip.toggle()
                                        }
                                    }
                                }
                            }
                        } else if (titleContent != null) {
                            Box(Modifier.weight(1f)) { titleContent() }
                        } else AnimatedContent(
                            targetState = title,
                            contentAlignment = Alignment.CenterStart,
                            transitionSpec = {
                                (fadeIn(tween(320, delayMillis = 60)) togetherWith fadeOut(tween(220)))
                                    .using(SizeTransform(clip = false))
                            },
                            label = "topBarTitle",
                        ) { shownTitle ->
                            CenteredLabel(
                                tr(shownTitle), horizontalAlignment = null,
                                style = MaterialTheme.typography.titleLargeEmphasized.let {
                                    if (roundedTitle) it.copy(fontFamily = app.yougram.core.ui.theme.roundedFamilyFor(tr(shownTitle))) else it
                                },
                            )
                        }
                        // Кнопка плеера есть на всех страницах верхней панели, пока в плеере загружен трек.
                        val musicTrack by MusicPlayer.current.collectAsState()
                        val musicPlaying by MusicPlayer.playing.collectAsState()
                        val showMusic = musicTrack != null
                        if (!chatsHeader && titleContent == null) Spacer(Modifier.weight(1f))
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
                        if (chatsHeader) {
                            val tight = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 380 || showMusic
                            // Кнопки шапки — соединённая группа Material 3 Expressive.
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(androidx.compose.material3.ButtonGroupDefaults.ConnectedSpaceBetween),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (canReadAll) HeaderSquare(Icons.Filled.DoneAll, tr("Прочитать всё"), onReadAll, tight, first = true, last = false)
                                HeaderSquare(Icons.Filled.Search, tr("Поиск"), onSearch, tight, first = !canReadAll, last = false)
                                HeaderSquare(Icons.Filled.Lock, tr("Заблокировать"), onLock, tight, first = false, last = true)
                            }
                        } else if (searchWithBack || onBack == null) {
                            ExpressiveIconButton(onClick = onSearch) {
                                Icon(Icons.Filled.Search, contentDescription = tr("Поиск"))
                            }
                        }
                    }
                }
            }
        }
        if (storyBarHeight > 0.dp) {
            Box(
                Modifier.padding(top = topInset + TopBarContentHeight)
                    .height(storyBarHeight)
                    // Клип только снизу: сверху плитки должны свободно вылетать из аватарок в заголовке.
                    .drawWithContent {
                        clipRect(top = -size.height - 400.dp.toPx(), bottom = size.height) {
                            this@drawWithContent.drawContent()
                        }
                    },
            ) {
                StoriesBar(
                    stories = stories,
                    onOpen = onOpenStory,
                    onAdd = onAddStory,
                    modifier = Modifier.topAnchoredHeight(fullStoryHeight),
                    fraction = { storyStrip?.fraction ?: 0f },
                    anchor = { storyStrip?.anchor ?: androidx.compose.ui.geometry.Offset.Unspecified },
                    visibility = progress,
                )
            }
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

private val FolderEmoji = mapOf(
    "All" to "💬", "Unread" to "🔵", "Unmuted" to "🔔", "Bots" to "🤖", "Channels" to "📢", "Groups" to "👥",
    "Private" to "👤", "Custom" to "📁", "Setup" to "📋", "Cat" to "🐱", "Crown" to "👑", "Favorite" to "⭐",
    "Flower" to "🌸", "Game" to "🎮", "Home" to "🏠", "Love" to "❤️", "Mask" to "🎭", "Party" to "🍸",
    "Sport" to "⚽", "Study" to "🎓", "Trade" to "📈", "Travel" to "✈️", "Work" to "💼", "Airplane" to "🛫",
    "Book" to "📕", "Light" to "💡", "Like" to "👍", "Money" to "💰", "Note" to "🎵", "Palette" to "🎨",
)

/** Смайлик по значку папки; если название уже начинается со смайлика, второй не добавляется. */
private fun withFolderEmoji(title: String, icon: String?): String {
    val hasOwn = title.isNotEmpty() && Character.getType(title.codePointAt(0)) == Character.OTHER_SYMBOL.toInt()
    return if (hasOwn) title else "${FolderEmoji[icon] ?: "📁"} ${tr(title)}"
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
        scroll.animateScrollTo((center - viewportPx / 2).coerceAtLeast(0), tween(145))
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(FolderBarHeight)
            .onSizeChanged { viewportPx = it.width }
            .motionBlurHorizontal().horizontalScroll(scroll)
            .padding(horizontal = ChatListSideInset),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FolderChip(
            withFolderEmoji("Все", "All"), selected == null, unread[null] ?: 0,
            Modifier.onGloballyPositioned { bounds[null] = it.positionInParent().x.toInt()..(it.positionInParent().x.toInt() + it.size.width) },
            first = true, last = folders.isEmpty(),
        ) { onSelect(null) }
        folders.forEachIndexed { index, folder ->
            FolderChip(
                withFolderEmoji(folder.title, folder.icon), selected == folder.id, unread[folder.id] ?: 0,
                Modifier.onGloballyPositioned { bounds[folder.id] = it.positionInParent().x.toInt()..(it.positionInParent().x.toInt() + it.size.width) },
                first = false, last = index == folders.lastIndex,
            ) { onSelect(folder.id) }
        }
    }
}

@Composable
internal fun FolderChip(
    text: String,
    selected: Boolean,
    unread: Int,
    modifier: Modifier = Modifier,
    first: Boolean = true,
    last: Boolean = true,
    onClick: () -> Unit,
) {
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
    val round = selected || pressed
    val startCorner by animateIntAsState(
        targetValue = if (round || first) 50 else 16,
        animationSpec = motion.fastSpatialSpec(),
        label = "folderChipStart",
    )
    val endCorner by animateIntAsState(
        targetValue = if (round || last) 50 else 16,
        animationSpec = motion.fastSpatialSpec(),
        label = "folderChipEnd",
    )
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.selectionFill
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = motion.defaultEffectsSpec(),
        label = "folderChipColor",
    )
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(
            topStartPercent = startCorner.coerceIn(0, 50),
            topEndPercent = endCorner.coerceIn(0, 50),
            bottomEndPercent = endCorner.coerceIn(0, 50),
            bottomStartPercent = startCorner.coerceIn(0, 50),
        ),
        color = container,
        contentColor = if (selected) MaterialTheme.colorScheme.selectionInk else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics {
            role = Role.Tab
            this.selected = selected
        },
    ) {
        Row(
            Modifier.padding(start = 18.dp, end = if (unread > 0) 10.dp else 18.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val title = tr(text)
            CenteredLabel(
                title,
                style = MaterialTheme.typography.labelLargeEmphasized.let {
                    if (selected) it.copy(fontFamily = app.yougram.core.ui.theme.roundedFamilyFor(title)) else it
                },
                horizontalAlignment = null,
            )
            if (unread > 0) {
                Surface(
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.selectionFill,
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Box(
                        Modifier.defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CenteredLabel(
                            if (unread > 99) "99+" else unread.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.selectionInk,
                        )
                    }
                }
            }
        }
    }
}

private val PluginStorePages = setOf(SettingsPage.Plugins, SettingsPage.PluginsNew)
private val MusicPages = setOf(SettingsPage.Music, SettingsPage.MusicPlaylists, SettingsPage.MusicLocal)

/** Порядок страниц «Музыки» слева направо — по нему выбирается направление анимации перехода. */
private val MusicOrder = listOf(SettingsPage.Music, SettingsPage.MusicPlaylists, SettingsPage.MusicLocal)

private val SectionTabsHeight = 48.dp
private val PluginTabs = listOf(
    SettingsPage.Plugins to "Магазин",
    SettingsPage.PluginManager to "Менеджер",
)
private val MusicSections = listOf(
    SettingsPage.Music to "Музыка",
    SettingsPage.MusicPlaylists to "Коллекция",
    SettingsPage.MusicLocal to "Файлы",
)

@Composable
internal fun MusicTabs(selected: SettingsPage, onSelect: (SettingsPage) -> Unit) {
    SectionTabs(MusicSections, selected) { page ->
        MusicUi.query = ""
        if (selected == page) MusicUi.resetNav() else onSelect(page)
    }
}

@Composable
private fun SectionTabs(
    tabs: List<Pair<SettingsPage, String>>,
    selected: SettingsPage,
    onSelect: (SettingsPage) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().height(SectionTabsHeight).padding(horizontal = 12.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { (page, title) ->
            val active = page == selected
            val color by animateColorAsState(
                if (active) scheme.secondaryContainer else scheme.surfaceContainer.copy(alpha = 0.6f),
                label = "sectionTab",
            )
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .selectable(selected = active, role = androidx.compose.ui.semantics.Role.Tab, onClick = { onSelect(page) })
                    .padding(vertical = 4.dp)
                    .background(color, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) {
                app.yougram.core.ui.component.CenteredLabel(
                    tr(title), MaterialTheme.typography.labelLarge,
                    if (active) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                    Modifier.padding(horizontal = 4.dp),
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