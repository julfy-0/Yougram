package app.yougram.navigation

import app.yougram.core.i18n.tr
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.RectangleShape
import androidx.navigation.NavHostController
import app.yougram.core.ui.glass.LocalGlass
import app.yougram.core.ui.glass.glass
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import app.yougram.core.ui.component.LoadingIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.yougram.core.i18n.Text
import app.yougram.core.ui.component.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.rememberDeviceTier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.yougram.core.di.AppContainer
import app.yougram.core.telegram.TgLinkHandler
import app.yougram.core.telegram.TgLinkResult
import app.yougram.core.telegram.joinByInvite
import app.yougram.core.ui.adaptive.DetailRoute
import app.yougram.feature.settings.SettingsDetailPane
import app.yougram.feature.settings.SettingsPage
import app.yougram.core.ui.adaptive.TwoPaneShell
import app.yougram.core.ui.adaptive.decodeDetail
import app.yougram.core.ui.adaptive.encodeDetail
import app.yougram.core.ui.adaptive.rememberIsTwoPane
import app.yougram.core.ui.component.LocalOpenLink
import app.yougram.feature.miniapp.ui.LocalOpenMiniApp
import app.yougram.feature.miniapp.ui.MiniAppHost
import app.yougram.feature.miniapp.ui.MiniAppRequest
import app.yougram.core.ui.component.LocalOpenHashtag
import app.yougram.core.ui.component.LocalOpenUsername
import app.yougram.feature.chat.search.ui.HashtagSearchScreen
import app.yougram.core.ui.component.isTelegramUrl
import app.yougram.core.ui.component.isWebUrl
import app.yougram.core.ui.component.normalizeUrl
import app.yougram.core.ui.component.openExternally
import app.yougram.core.ui.glass.backdropSource
import app.yougram.core.ui.glass.rememberBackdropState
import app.yougram.feature.auth.data.AuthStep
import app.yougram.feature.auth.ui.AuthScreen
import app.yougram.feature.auth.ui.AuthViewModel
import app.yougram.feature.browser.ui.BrowserScreen
import app.yougram.feature.browser.instantview.InstantViewScreen
import app.yougram.feature.browser.instantview.isInstantViewHost
import app.yougram.feature.calls.ui.CallOverlay
import app.yougram.feature.chat.comments.navigation.commentsRoute
import app.yougram.feature.chat.ui.ChatOrTopics
import app.yougram.feature.chat.ui.ChatScreen
import app.yougram.feature.chat.ui.ChatViewModel
import app.yougram.feature.groupadmin.ui.GroupAdminScreen
import app.yougram.feature.groupadmin.ui.GroupAdminViewModel
import app.yougram.feature.main.ui.MainScreen
import app.yougram.feature.profile.ui.ProfileScreen
import app.yougram.feature.profile.ui.ProfileViewModel
import app.yougram.feature.chat.ui.HeldLink
import app.yougram.feature.chat.ui.LinkActions
import app.yougram.feature.chat.ui.LinkPeer
import app.yougram.feature.chat.ui.LocalHoldLink
import app.yougram.feature.chat.ui.LocalLinkMenuVisible
import app.yougram.core.telegram.telegramUserId
import app.yougram.core.telegram.getOrThrow
import app.yougram.feature.stories.ui.StoriesScreen
import app.yougram.feature.stories.ui.LocalCreateStory
import app.yougram.feature.stories.ui.StoryComposer
import app.yougram.feature.stories.ui.StoryComposerViewModel
import app.yougram.feature.stories.ui.StoryViewerViewModel
import kotlinx.coroutines.launch

private const val ROUTE_SPLASH = "splash"
private const val ROUTE_AUTH = "auth"
private const val ROUTE_CHATS = "chats"
private const val ROUTE_CHAT = "chat/{chatId}?messageId={messageId}&topicId={topicId}"
private const val ROUTE_PROFILE = "profile/{chatId}"
private const val ROUTE_GROUP_ADMIN = "groupadmin/{chatId}"
private const val ROUTE_BROWSER = "browser/{url}"
private const val ROUTE_HASHTAG = "hashtag/{tag}"
private const val ROUTE_IV = "iv/{url}"
private const val ROUTE_STORIES = "stories/{chatId}/{storyId}"

private const val NavMillis = 320
private const val FadeMillis = 220

@Composable
fun YougramNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val step by container.authRepository.step.collectAsState(initial = AuthStep.Loading)

    // Планшет / разложенный фолд: список слева, чат или профиль справа (стек хранится строкой).
    val twoPane = rememberIsTwoPane()
    val twoPaneNow = rememberUpdatedState(twoPane)
    var detailRaw by rememberSaveable { mutableStateOf("") }
    val detail = remember(detailRaw) { decodeDetail(detailRaw) }
    val detailNow = rememberUpdatedState(detail)
    val setDetail: (List<DetailRoute>) -> Unit = remember { { list -> detailRaw = list.encodeDetail() } }
    val openChat: (Long, Long) -> Unit = remember(navController) {
        { chatId: Long, messageId: Long ->
            if (twoPaneNow.value) {
                setDetail(listOf(DetailRoute.Chat(chatId, messageId)))
            } else {
                navController.navigate(if (messageId != 0L) "chat/$chatId?messageId=$messageId" else "chat/$chatId")
            }
        }
    }

    // Сложили / разложили устройство: переносим открытые чат и профиль между режимами.
    LaunchedEffect(twoPane) {
        if (step != AuthStep.Ready) return@LaunchedEffect
        if (twoPane) {
            val items = listOfNotNull(navController.previousBackStackEntry, navController.currentBackStackEntry)
                .mapNotNull { it.toDetailRoute() }
            if (items.isNotEmpty()) {
                detailRaw = items.encodeDetail()
                navController.popBackStack(ROUTE_CHATS, inclusive = false)
            }
        } else {
            val items = decodeDetail(detailRaw)
            if (items.isNotEmpty()) {
                detailRaw = ""
                // Страницы настроек в одноколоночном режиме не переносим: настройки там — вкладка главного экрана.
                items.filterNot { it is DetailRoute.Settings }.forEach { r ->
                    navController.navigate(
                        when (r) {
                            is DetailRoute.Settings -> return@forEach
                            is DetailRoute.Chat -> "chat/${r.chatId}?messageId=${r.messageId}&topicId=${r.topicId}"
                            is DetailRoute.Profile -> "profile/${r.chatId}"
                        },
                    )
                }
            }
        }
    }

    // Авторизация управляет верхним уровнем навигации: вошли -> чаты, вышли -> экран входа.
    LaunchedEffect(step) {
        val current = navController.currentDestination?.route
        when (step) {
            AuthStep.Ready -> if (current != ROUTE_CHATS && current != ROUTE_CHAT && current != ROUTE_STORIES && current != ROUTE_PROFILE && current != ROUTE_GROUP_ADMIN && current != ROUTE_BROWSER && current != ROUTE_HASHTAG && current != ROUTE_IV) {
                navController.navigate(ROUTE_CHATS) { popUpTo(0) { inclusive = true } }
            }
            AuthStep.Loading -> Unit
            else -> if (current != ROUTE_AUTH) {
                navController.navigate(ROUTE_AUTH) { popUpTo(0) { inclusive = true } }
            }
        }
    }

    // Тап по уведомлению: открываем нужный чат поверх списка, когда вход выполнен.
    val pendingChat by container.pendingOpenChat.collectAsState()
    LaunchedEffect(pendingChat, step) {
        val id = pendingChat ?: return@LaunchedEffect
        if (step != AuthStep.Ready) return@LaunchedEffect
        if (twoPane) setDetail(listOf(DetailRoute.Chat(id))) else navController.navigate("chat/$id") { launchSingleTop = true }
        container.pendingOpenChat.value = null
    }

    val context = LocalContext.current
    val inAppBrowser by container.settings.inAppBrowser.collectAsState()
    val scope = rememberCoroutineScope()
    var joinPrompt by remember { mutableStateOf<TgLinkResult.JoinInvite?>(null) }
    // Мини-приложение (Telegram Web App), открытое поверх любого экрана.
    var miniApp by remember { mutableStateOf<MiniAppRequest?>(null) }
    val openMiniApp: (MiniAppRequest) -> Unit = remember { { r -> miniApp = r } }
    val linkHandler = remember(container) { TgLinkHandler(container.telegram.client) }

    // Ссылки t.me / tg:// разбираем через TDLib и открываем прямо в клиенте; обычные — в браузере.
    val openLink: (String) -> Unit = remember(inAppBrowser, navController, context, linkHandler) {
        { raw: String ->
            val url = normalizeUrl(raw)
            val openWeb = {
                if (inAppBrowser && isWebUrl(url)) navController.navigate("browser/${Uri.encode(url)}")
                else openExternally(context, url)
            }
            // Instant View: у telegra.ph — из сети, у остальных сайтов — если страница уже закэширована TDLib.
            val openWebOrInstantView: () -> Unit = {
                if (!isWebUrl(url)) openWeb()
                else {
                    scope.launch {
                        val iv = runCatching {
                            container.chatRepository.loadInstantView(url, onlyLocal = !isInstantViewHost(url))
                        }.getOrNull()
                        if (iv != null) navController.navigate("iv/${Uri.encode(url)}") else openWeb()
                    }
                }
            }
            if (isTelegramUrl(url)) {
                scope.launch {
                    when (val r = runCatching { linkHandler.resolve(url) }.getOrDefault(TgLinkResult.Failed)) {
                        is TgLinkResult.OpenProfile -> if (twoPaneNow.value) {
                            setDetail(detailNow.value + DetailRoute.Profile(r.userId))
                        } else navController.navigate("profile/${r.userId}")
                        is TgLinkResult.OpenChat -> openChat(r.chatId, r.messageId)
                        is TgLinkResult.JoinInvite -> joinPrompt = r
                        is TgLinkResult.MiniApp -> miniApp = MiniAppRequest(
                            chatId = r.chatId,
                            botUserId = r.botUserId,
                            botName = r.botName,
                            shortName = r.shortName,
                            startParameter = r.startParameter,
                            fromLink = true,
                        )
                        // Не открываем снаружи: наш же фильтр t.me вернул бы ссылку обратно в приложение.
                        is TgLinkResult.OpenUrl ->
                            if (isWebUrl(url)) navController.navigate("browser/${Uri.encode(url)}")
                            else Toast.makeText(context, tr("Эта ссылка пока не поддерживается"), Toast.LENGTH_SHORT).show()
                        TgLinkResult.Failed -> Toast.makeText(context, tr("Не удалось открыть ссылку"), Toast.LENGTH_SHORT).show()
                    }
                }
            } else openWebOrInstantView()
        }
    }
    val openLinkNow = rememberUpdatedState(openLink)

    // Ссылка пришла снаружи (браузер, другое приложение): открываем после входа.
    val pendingUrl by container.pendingOpenUrl.collectAsState()
    LaunchedEffect(pendingUrl, step) {
        val url = pendingUrl ?: return@LaunchedEffect
        if (step != AuthStep.Ready) return@LaunchedEffect
        container.pendingOpenUrl.value = null
        openLinkNow.value(url)
    }

    joinPrompt?.let { invite ->
        AlertDialog(
            onDismissRequest = { joinPrompt = null },
            title = { Text("Вступить в чат?") },
            text = { Text(invite.title.ifBlank { "Приглашение в чат" }) },
            confirmButton = {
                TextButton(onClick = {
                    joinPrompt = null
                    scope.launch {
                        val id = runCatching { container.telegram.client.joinByInvite(invite.url) }.getOrNull()
                        if (id != null) openChat(id, 0L)
                        else Toast.makeText(context, tr("Не удалось вступить"), Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Вступить") }
            },
            dismissButton = { TextButton(onClick = { joinPrompt = null }) { Text("Отмена") } },
        )
    }

    // Тап по @username: ищем в Telegram. Пользователь или бот — профиль (в планшетном режиме в правой панели),
    // публичный канал или группа (id отрицательный) — сразу сам чат, как в обычном Telegram.
    val openUsername: (String) -> Unit = remember(navController, context, openChat, container) {
        { username: String ->
            scope.launch {
                val id = runCatching { container.chatRepository.resolveUsername(username) }.getOrNull()
                if (id == null) {
                    Toast.makeText(context, tr("@{0} не найден", username), Toast.LENGTH_SHORT).show()
                } else if (id < 0) {
                    openChat(id, 0L)
                } else if (twoPaneNow.value) {
                    setDetail(detailNow.value + DetailRoute.Profile(id))
                } else {
                    navController.navigate("profile/$id") { launchSingleTop = true }
                }
            }
        }
    }

    // Тап по #хэштегу: отдельный экран поиска сообщений по тегу.
    val openHashtag: (String) -> Unit = remember(navController) {
        { tag: String -> navController.navigate("hashtag/" + android.net.Uri.encode(tag)) }
    }

    var heldLink by remember(container, step) { mutableStateOf<HeldLink?>(null) }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val onHold = remember(container, step, haptics) {
        { link: HeldLink ->
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            heldLink = link
        }
    }
    heldLink?.let { link ->
        LinkActions(
            held = link,
            resolve = { raw ->
                runCatching {
                    val client = container.telegram.client
                    val userId = telegramUserId(raw)
                    val chat = if (userId == null) client.searchPublicChat(raw.removePrefix("@")).getOrThrow()
                        else client.createPrivateChat(userId = userId, force = false).getOrThrow()
                    val photo = chat.photo?.small?.local
                    LinkPeer(chat.id, chat.title, photo?.path?.takeIf { photo.isDownloadingCompleted },
                        (chat.type as? dev.g000sha256.tdl.dto.ChatTypeSupergroup)?.isChannel == true)
                }.getOrNull()
            },
            onDismiss = { heldLink = null },
            onOpen = { if (link.value.startsWith('@')) openUsername(link.value.drop(1)) else openLink(link.value) },
            onChat = { openChat(it, 0L) },
            onProfile = { id ->
                if (twoPaneNow.value) setDetail(detailNow.value + DetailRoute.Profile(id))
                else navController.navigate("profile/$id") { launchSingleTop = true }
            },
        )
    }

    CompositionLocalProvider(
        LocalHoldLink provides onHold,
        LocalLinkMenuVisible provides (heldLink != null),
        LocalCreateStory provides { navController.navigate("stories/0/0") { launchSingleTop = true } },
        LocalOpenLink provides openLink,
        LocalOpenUsername provides openUsername,
        LocalOpenHashtag provides openHashtag,
        LocalOpenMiniApp provides openMiniApp,
    ) {
        // Пружинное движение Expressive (spatial для сдвигов, effects для прозрачности); на слабых устройствах — прежние tween.
        val motion = MaterialTheme.motionScheme
        val lowTier = rememberDeviceTier() == DeviceTier.Low
        val slideSpec: FiniteAnimationSpec<IntOffset> =
            if (lowTier) tween(NavMillis, easing = FastOutSlowInEasing) else motion.defaultSpatialSpec()
        val fadeSpec: FiniteAnimationSpec<Float> =
            if (lowTier) tween(NavMillis / 2) else motion.defaultEffectsSpec()
        val slowFadeSpec: FiniteAnimationSpec<Float> =
            if (lowTier) tween(NavMillis) else motion.slowEffectsSpec()
        val baseFadeSpec: FiniteAnimationSpec<Float> =
            if (lowTier) tween(FadeMillis) else motion.defaultEffectsSpec()
        Box(Modifier.fillMaxSize()) {
            NavHost(
                modifier = Modifier,
                navController = navController,
                startDestination = ROUTE_SPLASH,
                // По умолчанию (заставка, вход) — плавное затухание.
                enterTransition = { fadeIn(baseFadeSpec) },
                exitTransition = { fadeOut(baseFadeSpec) },
                popEnterTransition = { fadeIn(baseFadeSpec) },
                popExitTransition = { fadeOut(baseFadeSpec) },
            ) {
                composable(ROUTE_SPLASH) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            LoadingIndicator(contained = true)
                        }
                    }
                }
                composable(ROUTE_AUTH) {
                    val vm: AuthViewModel = viewModel(
                        factory = AuthViewModel.factory(container.authRepository, container.settings),
                    )
                    // Если добавляем аккаунт поверх уже существующего — даём вернуться назад.
                    val accounts by container.accountManager.accounts.collectAsState()
                    val activeId by container.accountManager.activeAccountId.collectAsState()
                    val previousId = remember(accounts, activeId) { container.accountManager.returnTargetId() }
                    AuthScreen(
                        viewModel = vm,
                        onSwitchAccount = container.accountManager::switchAndRestart,
                        onBack = previousId?.let { id -> { container.accountManager.cancelAddAndRestart(id) } },
                    )
                }
                composable(
                    route = ROUTE_CHATS,
                    // Когда сверху открывается чат, главный экран слегка сдвигается влево и гаснет.
                    exitTransition = {
                        slideOutHorizontally(slideSpec) { -it / 4 } + fadeOut(slowFadeSpec)
                    },
                    popEnterTransition = {
                        slideInHorizontally(slideSpec) { -it / 4 } + fadeIn(slowFadeSpec)
                    },
                ) {
                    // movableContentOf: вкладка, прокрутка и поиск не сбрасываются при складывании/раскладывании.
                    val mainPane = remember {
                        movableContentOf { selected: Long? ->
                            MainScreen(
                                container = container,
                                onOpenChat = { chatId -> openChat(chatId, 0L) },
                                onOpenMessage = { chatId, messageId -> openChat(chatId, messageId) },
                                selectedChatId = selected,
                                onOpenSettingsDetail = if (twoPaneNow.value) { page -> setDetail(listOf(DetailRoute.Settings(page.name))) } else null,
                                onSettingsTabLeft = { if (detailNow.value.lastOrNull() is DetailRoute.Settings) setDetail(emptyList()) },
                                onOpenStories = { chatId, storyId -> navController.navigate("stories/$chatId/$storyId") },
                                onOpenProfile = { id ->
                                    if (twoPaneNow.value) setDetail(detailNow.value + DetailRoute.Profile(id))
                                    else navController.navigate("profile/$id")
                                },
                            )
                        }
                    }
                    val selectedChat = detail.firstNotNullOfOrNull { (it as? DetailRoute.Chat)?.chatId }
                    if (twoPane) {
                        val haptics = app.yougram.core.ui.rememberHaptics()
                        BackHandler(enabled = detail.isNotEmpty() && !app.yougram.feature.settings.player.MusicUi.playerExpanded) {
                            haptics(app.yougram.core.ui.Haptics.Kind.Tick)
                            setDetail(detail.dropLast(1))
                        }
                        TwoPaneShell(
                            detail = detail.lastOrNull(),
                            listPane = { mainPane(selectedChat) },
                            detailPane = { route -> DetailPane(route, detail, setDetail, container) },
                        )
                    } else {
                        mainPane(selectedChat)
                    }
                }
                composable(
                    route = ROUTE_STORIES,
                    arguments = listOf(navArgument("chatId") { type = NavType.LongType }, navArgument("storyId") { type = NavType.IntType }),
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    val chatId = entry.arguments?.getLong("chatId") ?: 0L
                    val storyId = entry.arguments?.getInt("storyId") ?: 0
                    if (chatId == 0L && storyId == 0) {
                        val composer: StoryComposerViewModel = viewModel(factory = StoryComposerViewModel.factory(container.stories))
                        StoryComposer(composer) { navController.popBackStack() }
                        return@composable
                    }
                    val vm: StoryViewerViewModel = viewModel(
                        key = "story-$chatId-$storyId",
                        factory = StoryViewerViewModel.factory(container.stories, container.chatRepository, chatId, storyId),
                    )
                    StoriesScreen(viewModel = vm, onBack = { navController.popBackStack() })
                }
                composable(
                    route = ROUTE_CHAT,
                    arguments = listOf(
                        navArgument("chatId") { type = NavType.LongType },
                        navArgument("messageId") {
                            type = NavType.LongType
                            defaultValue = 0L
                        },
                        navArgument("topicId") {
                            type = NavType.IntType
                            defaultValue = 0
                        },
                    ),
                    // Чат выезжает справа и уезжает обратно вправо.
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    val chatId = entry.arguments!!.getLong("chatId")
                    val messageId = entry.arguments!!.getLong("messageId")
                    val topicId = entry.arguments!!.getInt("topicId")
                    ChatWithProfileOverlay(
                        container = container,
                        navController = navController,
                        chatId = chatId,
                        messageId = messageId,
                        topicId = topicId,
                    )
                }

                commentsRoute(navController, container)

                composable(
                    route = ROUTE_HASHTAG,
                    arguments = listOf(navArgument("tag") { type = NavType.StringType }),
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    val tag = entry.arguments?.getString("tag").orEmpty()
                    HashtagSearchScreen(
                        container = container,
                        tag = tag,
                        onOpenProfile = { id -> navController.navigate("profile/$id") { launchSingleTop = true } },
                        onBack = { navController.popBackStack() },
                        // На планшете чат открывается в правой панели, поэтому экран тега закрываем.
                        onOpenMessage = { c, m ->
                            if (twoPaneNow.value) navController.popBackStack()
                            openChat(c, m)
                        },
                    )
                }
                composable(
                    route = ROUTE_BROWSER,
                    arguments = listOf(navArgument("url") { type = NavType.StringType }),
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    BrowserScreen(
                        initialUrl = entry.arguments?.getString("url").orEmpty(),
                        onClose = { navController.popBackStack() },
                    )
                }
                composable(
                    route = ROUTE_IV,
                    arguments = listOf(navArgument("url") { type = NavType.StringType }),
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    val ivUrl = entry.arguments?.getString("url").orEmpty()
                    InstantViewScreen(
                        container = container,
                        url = ivUrl,
                        onClose = { navController.popBackStack() },
                        onOpenInBrowser = { u ->
                            navController.popBackStack()
                            if (inAppBrowser) navController.navigate("browser/${Uri.encode(u)}")
                            else openExternally(context, u)
                        },
                        onOpenLink = { openLinkNow.value(it) },
                    )
                }
                composable(
                    route = ROUTE_PROFILE,
                    arguments = listOf(navArgument("chatId") { type = NavType.LongType }),
                    enterTransition = {
                        slideInVertically(slideSpec) { -it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutVertically(slideSpec) { -it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    val chatId = entry.arguments!!.getLong("chatId")
                    val vm: ProfileViewModel = viewModel(
                        key = "profile-$chatId",
                        factory = ProfileViewModel.factory(container.chatRepository, chatId),
                    )
                    ProfileScreen(
                        viewModel = vm,
                        onOpenMessage = { id, message -> navController.navigate("chat/$id?messageId=$message") {
                            popUpTo(ROUTE_PROFILE) { inclusive = true }
                        } },
                        onBack = { navController.popBackStack() },
                        onOpenChat = {
                            // Если профиль открыт из этого же чата — просто возвращаемся, иначе открываем чат.
                            val previous = navController.previousBackStackEntry?.arguments?.getLong("chatId")
                            if (previous == chatId) navController.popBackStack() else navController.navigate("chat/$chatId")
                        },
                        onLeft = { navController.popBackStack(ROUTE_CHATS, inclusive = false) },
                        onCall = { userId, video -> container.callManager.startCall(userId, video) },
                        onOpenAdmin = { id -> navController.navigate("groupadmin/$id") },
                        onOpenProfile = { id -> navController.navigate("profile/$id") },
                        onOpenPersonalChat = { id -> navController.navigate("chat/$id") },
                    )
                }
                composable(
                    route = ROUTE_GROUP_ADMIN,
                    arguments = listOf(navArgument("chatId") { type = NavType.LongType }),
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    val chatId = entry.arguments!!.getLong("chatId")
                    val vm: GroupAdminViewModel = viewModel(
                        key = "groupadmin-$chatId",
                        factory = GroupAdminViewModel.factory(container.groupAdmin, chatId),
                    )
                    GroupAdminScreen(viewModel = vm, onBack = { navController.popBackStack() }, chats = container.chatRepository)
                }
            }
            CallOverlay(container.callManager, container.chatRepository) { userId ->
                scope.launch {
                    try {
                        openChat(container.chatRepository.openPrivateChat(userId), 0L)
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        Toast.makeText(context, tr("Не удалось открыть чат"), Toast.LENGTH_SHORT).show()
                    }
                }
            }
            MiniAppHost(
                request = miniApp,
                repository = container.chatRepository,
                openLink = openLink,
                onClose = { miniApp = null },
            )
            if (step == AuthStep.Ready) app.yougram.feature.chat.ui.PlaybackMiniPlayer(Modifier.align(Alignment.TopCenter))
        }
    }
}

private fun NavBackStackEntry.toDetailRoute(): DetailRoute? {
    val id = arguments?.getLong("chatId") ?: return null
    return when (destination.route) {
        ROUTE_CHAT -> DetailRoute.Chat(id, arguments?.getLong("messageId") ?: 0L, arguments?.getInt("topicId") ?: 0)
        ROUTE_PROFILE -> DetailRoute.Profile(id)
        else -> null
    }
}

/** Правая панель: чат или профиль, навигация — по собственному стеку. */
@Composable
private fun DetailPane(
    route: DetailRoute,
    stack: List<DetailRoute>,
    setStack: (List<DetailRoute>) -> Unit,
    container: AppContainer,
) {
    when (route) {
        is DetailRoute.Settings -> {
            val page = runCatching { SettingsPage.valueOf(route.page) }.getOrDefault(SettingsPage.Home)
            SettingsDetailPane(
                page = page,
                canGoBack = stack.size > 1,
                container = container,
                onBack = { setStack(stack.dropLast(1)) },
                // «Домой» закрывает правую панель, остальные страницы кладутся в стек поверх текущей.
                onNavigate = { next ->
                    if (next == SettingsPage.Home) setStack(emptyList()) else setStack(stack + DetailRoute.Settings(next.name))
                },
                onOpenChat = { id -> setStack(listOf(DetailRoute.Chat(id))) },
            )
        }
        is DetailRoute.Chat -> {
            ChatOrTopics(
                container = container,
                chatId = route.chatId,
                messageId = route.messageId,
                topicId = route.topicId,
                onBack = { setStack(stack.dropLast(1)) },
                // Корневой чат правой панели не имеет «Назад»; чат, открытый из профиля, — имеет.
                showBack = stack.size > 1,
                onOpenTopic = { id -> setStack(stack + DetailRoute.Chat(route.chatId, 0L, id)) },
                onOpenMessage = { c, m -> setStack(stack + DetailRoute.Chat(c, m)) },
                onOpenChatProfile = { setStack(stack + DetailRoute.Profile(route.chatId)) },
                onOpenProfile = { id -> setStack(stack + DetailRoute.Profile(id)) },
                onCall = { userId, video -> container.callManager.startCall(userId, video) },
            )
        }
        is DetailRoute.Profile -> {
            val vm: ProfileViewModel = viewModel(
                key = "profile-${route.chatId}",
                factory = ProfileViewModel.factory(container.chatRepository, route.chatId),
            )
            // На широкой панели профиль не растягиваем: колонка до 640dp по центру.
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(Modifier.widthIn(max = 640.dp).fillMaxHeight()) {
                    ProfileScreen(
                        viewModel = vm,
                        onOpenMessage = { id, message -> setStack(stack.dropLast(1) + DetailRoute.Chat(id, message)) },
                        onBack = { setStack(stack.dropLast(1)) },
                        onOpenChat = {
                            val prev = stack.getOrNull(stack.size - 2)
                            if (prev is DetailRoute.Chat && prev.chatId == route.chatId) setStack(stack.dropLast(1))
                            else setStack(listOf(DetailRoute.Chat(route.chatId)))
                        },
                        onLeft = { setStack(emptyList()) },
                        onCall = { userId, video -> container.callManager.startCall(userId, video) },
                        onOpenProfile = { id -> setStack(stack + DetailRoute.Profile(id)) },
                        onOpenPersonalChat = { id -> setStack(listOf(DetailRoute.Chat(id))) },
                    )
                }
            }
        }
    }
}
/** Чат + профиль, который выезжает сверху вниз поверх него; чат под профилем размывается. */
@Composable
private fun ChatWithProfileOverlay(
    container: AppContainer,
    navController: NavHostController,
    chatId: Long,
    messageId: Long,
    topicId: Int,
) {
    var profileId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Чтобы при закрытии профиль не пропадал мгновенно, а уезжал вверх.
    val last = remember { longArrayOf(0L) }
    profileId?.let { last[0] = it }

    val chatBackdrop = rememberBackdropState()
    val activeChat = remember(chatId, topicId) { mutableStateOf<ChatViewModel?>(null) }

    BackHandler(enabled = profileId != null) { profileId = null }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().backdropSource(chatBackdrop)) {
            ChatOrTopics(
                container = container,
                chatId = chatId,
                messageId = messageId,
                topicId = topicId,
                onBack = { navController.popBackStack() },
                onOpenTopic = { id -> navController.navigate("chat/$chatId?topicId=$id") },
                onOpenMessage = { c, m -> navController.navigate("chat/$c?messageId=$m") },
                onChatReady = remember(activeChat) { { vm -> activeChat.value = vm } },
                onOpenChatProfile = { profileId = chatId },
                onOpenProfile = { id -> profileId = id },
                onCall = { userId, video -> container.callManager.startCall(userId, video) },
                onOpenComments = { c, m -> navController.navigate("comments/$c/$m") },
            )
        }

        AnimatedVisibility(
            visible = profileId != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
        ) {
            val id = profileId ?: last[0]
            val vm: ProfileViewModel = viewModel(
                key = "profile-$id",
                factory = ProfileViewModel.factory(container.chatRepository, id),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    // Не пропускаем касания в чат под профилем.
                    .pointerInput(Unit) { detectTapGestures { } },
            ) {
                ProfileScreen(
                    viewModel = vm,
                    overlayBackdrop = chatBackdrop,
                    onOpenMessage = { cid, message ->
                        profileId = null
                        val current = activeChat.value
                        if (current != null && cid == chatId && topicId == 0) {
                            // Even a second request for the same file should scroll back to it.
                            current.jumpTo(message)
                        } else {
                            navController.navigate("chat/$cid?messageId=$message")
                        }
                    },
                    onBack = { profileId = null },
                    onOpenChat = {
                        if (id == chatId) profileId = null else navController.navigate("chat/$id")
                    },
                    onLeft = { navController.popBackStack(ROUTE_CHATS, inclusive = false) },
                    onCall = { userId, video -> container.callManager.startCall(userId, video) },
                    onOpenAdmin = { cid -> navController.navigate("groupadmin/$cid") },
                    onOpenProfile = { uid -> profileId = uid },
                    onOpenPersonalChat = { cid -> navController.navigate("chat/$cid") },
                )
            }
        }
    }
}
