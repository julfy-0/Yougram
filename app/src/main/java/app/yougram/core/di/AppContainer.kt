package app.yougram.core.di

import android.content.Context
import app.yougram.core.settings.PlateRepository
import app.yougram.core.settings.SettingsRepository
import app.yougram.core.telegram.TelegramClient
import app.yougram.feature.account.data.AccountManager
import app.yougram.feature.account.data.AccountRepository
import app.yougram.feature.auth.data.AuthRepository
import app.yougram.feature.auth.data.AuthTokenStore
import app.yougram.feature.auth.data.PhoneAuthSettingsFactory
import app.yougram.feature.auth.data.AuthStep
import app.yougram.feature.calls.data.CallAudio
import app.yougram.feature.calls.data.TgCallsEngine
import app.yougram.feature.calls.data.CallManager
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.SpyStore
import app.yougram.feature.groupadmin.data.GroupAdminRepository
import app.yougram.feature.notifications.ConnectionService
import app.yougram.feature.notifications.NotificationCenter
import app.yougram.feature.security.data.AppLock
import app.yougram.feature.stories.data.StoriesRepository
import app.yougram.feature.update.yougramOtaConfig
import app.yougram.ota.AppUpdater
import app.yougram.plugin.NativePluginManager
import app.yougram.plugin.PluginApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Простой ручной DI-контейнер: один TDLib-клиент на активный аккаунт. При смене аккаунта создаётся новый контейнер
 * ([previous] — старый): общие объекты (настройки, плагины, блокировка, список аккаунтов) переиспользуются.
 */
class AppContainer(private val context: Context, previous: AppContainer? = null) {

    /** Номер поколения: растёт при каждой пересборке (смена аккаунта), по нему сбрасывается UI-состояние. */
    val generation: Int = (previous?.generation ?: 0) + 1

    // Без обработчика любое необработанное исключение в корутинах приложения (в т.ч. при разборе потока
    // обновлений TDLib сразу после входа) роняет весь процесс. Логируем и продолжаем работу.
    private val errorHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, e ->
        android.util.Log.e("YougramApp", "uncaught coroutine error", e)
    }

    /** Живёт весь процесс: для общих объектов, переживающих смену аккаунта. */
    private val processScope: CoroutineScope =
        previous?.processScope ?: CoroutineScope(SupervisorJob() + Dispatchers.Default + errorHandler)

    /** Только для активного аккаунта: отменяется в [shutdown]. */
    private val appScope = CoroutineScope(
        SupervisorJob(processScope.coroutineContext[Job]) + Dispatchers.Default + errorHandler,
    )

    // Общие для всех аккаунтов объекты.
    val settings: SettingsRepository = previous?.settings ?: SettingsRepository(context.applicationContext)
    val plugins: NativePluginManager = previous?.plugins ?: NativePluginManager(context.applicationContext)
    val plates: PlateRepository = previous?.plates ?: PlateRepository(context.applicationContext)
    val appLock: AppLock = previous?.appLock ?: AppLock(context.applicationContext)
    val accountManager: AccountManager = previous?.accountManager ?: AccountManager(context.applicationContext)
    val authTokens: AuthTokenStore = previous?.authTokens ?: AuthTokenStore(context.applicationContext)
    val spy: SpyStore = SpyStore(context.applicationContext)
    val updater: AppUpdater = previous?.updater ?: AppUpdater(context.applicationContext, processScope, yougramOtaConfig())
    val assistant: app.yougram.feature.assistant.data.AiAssistant =
        previous?.assistant ?: app.yougram.feature.assistant.data.AiAssistant(context.applicationContext, processScope, settings)

    // Всё ниже привязано к аккаунту и пересоздаётся при его смене.
    val telegram = TelegramClient(context.applicationContext, appScope, accountManager.activeAccountId.value)
        .also { it.onAuthenticationToken = authTokens::add }
    val authRepository = AuthRepository(
        telegram,
        PhoneAuthSettingsFactory(context.applicationContext, authTokens) { accountManager.accounts.value.any { !it.isBlank } },
        accountManager,
    )
    val groupAdmin = GroupAdminRepository(telegram)
    init {
        app.yougram.feature.extras.HiddenChatsStore.migrate(context, accountManager.accounts.value.map { it.id })
    }
    val chatRepository = ChatRepository(telegram, appScope, settings, spy, context.applicationContext, plugins)
    val cloud = app.yougram.core.cloud.YougramCloud(telegram, context.applicationContext)
    val photoBanners = app.yougram.feature.badge.data.PhotoBannerRepository(
        cloud, appScope, context.applicationContext, chatRepository.ownUserId,
        ownIsPhoto = { settings.banner.value?.isPhoto == true },
    )
    val stories = StoriesRepository(telegram, appScope, chatRepository)
    val wallpaperSync = app.yougram.feature.chat.data.WallpaperSync(telegram, appScope, settings, context.applicationContext)
    val autoReply = app.yougram.feature.extras.AutoReplyManager(context.applicationContext, appScope, chatRepository)

    /** API плагинов: команды, пункты меню, хуки. UI читает pluginApi.commands / pluginApi.actions. */
    val pluginApi = PluginApi(context.applicationContext, telegram, chatRepository, plugins, settings)
        .also { plugins.api = it }

    val accountRepository = AccountRepository(telegram, accountManager)
    val callAudio = CallAudio(context.applicationContext)
    val notificationCenter = NotificationCenter(context.applicationContext, telegram, appScope, chatRepository, settings)
    val callManager = CallManager(telegram, appScope, chatRepository, context.applicationContext, callAudio)
        .also { it.engine = TgCallsEngine(context.applicationContext) }

    val groupCallEngine = app.yougram.feature.calls.data.GroupCallEngine(
        context.applicationContext, { telegram.client }, appScope, callAudio, { callManager.call.value != null },
    )

    init {
        // Окно приложения уже на экране: новому центру уведомлений не нужно показывать уведомления поверх него.
        notificationCenter.appVisible = previous?.notificationCenter?.appVisible ?: false
    }

    /** Чат, который нужно открыть по тапу на уведомление; навигация сбрасывает значение после открытия. */
    val pendingOpenChat = MutableStateFlow<Long?>(null)

    /** Ссылка t.me / tg://, пришедшая снаружи (из браузера или другого приложения); навигация сбрасывает значение. */
    val pendingOpenUrl = MutableStateFlow<String?>(null)

    fun start() {
        processScope.launch(Dispatchers.IO) { authTokens.migrate() }
        // loadAll заново выгружает и загружает плагины: так они привязываются к PluginApi нового аккаунта.
        plugins.loadAll()
        // После очистки переписок TDLib нужно открыть заново в обычном режиме.
        telegram.onLocalChatsDropped = { accountManager.reloadCurrent() }
        // TDLib can emit cached chats as soon as the database opens.
        chatRepository.start()
        telegram.start()
        // Прокси из настроек (в том числе заданный на экране входа) передаём в TDLib при каждом изменении.
        appScope.launch {
            settings.dataPrefs
                .map { listOf(it.proxyType, it.proxyServer, it.proxyPort, it.proxyUser, it.proxyPass) }
                .distinctUntilChanged()
                .collect { runCatching { telegram.applyProxy(settings.dataPrefs.value) } }
        }
        // Свои трансляции геопозиции после перезапуска процесса: сверяем с сервером и продолжаем.
        app.yougram.feature.chat.location.LiveLocationSharer.restore(context.applicationContext, chatRepository, telegram.accountDirName)
        autoReply.start()
        photoBanners.start()
        wallpaperSync.start()
        notificationCenter.start()
        callManager.start()
        // После входа записываем имя, телефон и аватарку в список аккаунтов, чтобы переключатель их показывал.
        appScope.launch {
            authRepository.step.first { it == AuthStep.Ready }
            chatRepository.startStorageMaintenance()
            runCatching { chatRepository.bindArchive() }
            runCatching { accountRepository.loadAccount() }
            syncOwnBanner()
            // Соединение поднимаем здесь, а не только из Activity: так оно работает и после перезапуска процесса системой.
            if (settings.notifications.value.backgroundConnection) ConnectionService.start(context.applicationContext)
        }
    }

    /**
     * Баннер и вид значка лежат в «О себе»: на новом устройстве (или после правки на другом) берём их оттуда,
     * чтобы настройки совпадали. Если метки в bio нет — локальные настройки не трогаем.
     */
    private suspend fun syncOwnBanner() {
        val me = kotlinx.coroutines.withTimeoutOrNull(30_000L) { chatRepository.ownUserId.first { it != 0L } } ?: return
        chatRepository.checkBadge(me)
        // checkBadge ленивый: ждём, пока bio разберётся (или метки нет — тогда таймаут и выходим).
        val remote = kotlinx.coroutines.withTimeoutOrNull(15_000L) {
            chatRepository.banners.map { it[me] }.first { it != null }
        } ?: return
        if (settings.banner.value != remote) settings.setBanner(remote)
        val style = chatRepository.badgeStyles.value[me] ?: 0
        if (settings.badgeStyle.value != style) settings.setBadgeStyle(style)
        if (remote.isPhoto) photoBanners.sync()
    }

    /** Останавливает всё, что связано с аккаунтом контейнера: звонок, TDLib-клиент и корутины. Общие объекты не трогает. */
    suspend fun shutdown() {
        runCatching { callManager.shutdown() }
        runCatching { groupCallEngine.leave() }
        runCatching { callAudio.stop() }
        notificationCenter.appVisible = false
        runCatching { telegram.close() }
        appScope.cancel()
        // Дожидаемся корутин аккаунта, прежде чем закрывать их базу.
        kotlinx.coroutines.withTimeoutOrNull(2_000L) { appScope.coroutineContext[Job]?.join() }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { spy.close() }
    }
}