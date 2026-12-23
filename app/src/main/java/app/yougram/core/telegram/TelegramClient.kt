package app.yougram.core.telegram

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import app.yougram.BuildConfig
import app.yougram.core.settings.DataPrefs
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.TdlResult
import dev.g000sha256.tdl.dto.AuthorizationState
import dev.g000sha256.tdl.dto.AuthorizationStateReady
import dev.g000sha256.tdl.dto.AuthorizationStateClosed
import dev.g000sha256.tdl.dto.AuthorizationStateWaitTdlibParameters
import dev.g000sha256.tdl.dto.LogStreamEmpty
import dev.g000sha256.tdl.dto.NetworkType
import dev.g000sha256.tdl.dto.NetworkTypeMobile
import dev.g000sha256.tdl.dto.NetworkTypeMobileRoaming
import dev.g000sha256.tdl.dto.NetworkTypeNone
import dev.g000sha256.tdl.dto.NetworkTypeOther
import dev.g000sha256.tdl.dto.NetworkTypeWiFi
import dev.g000sha256.tdl.dto.OptionValueInteger
import dev.g000sha256.tdl.dto.OptionValueString
import dev.g000sha256.tdl.dto.Proxy as TdProxy
import dev.g000sha256.tdl.dto.ProxyTypeHttp
import dev.g000sha256.tdl.dto.ProxyTypeMtproto
import dev.g000sha256.tdl.dto.ProxyTypeSocks5
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Единственная точка контакта с TDLib. Всё остальное приложение работает через
 * репозитории и не знает про generated-классы библиотеки — если API TDLib
 * поменяется в новой версии, править придётся только этот слой.
 */
class TelegramClient(
    private val context: Context,
    private val scope: CoroutineScope,
    val accountDirName: String = "tdlib",
) {
    val client: TdlClient = TdlClient.create()

    /** Палитры цветов имени и профиля (updateAccentColors / updateProfileAccentColors). */
    val accentColors = AccentColorsStore()

    private val _messageEffectIds = MutableStateFlow<List<Long>>(emptyList())

    /** Идентификаторы доступных эффектов сообщений (updateAvailableMessageEffects): сначала популярные. */
    val messageEffectIds: StateFlow<List<Long>> = _messageEffectIds.asStateFlow()

    private val _authState = MutableStateFlow<AuthorizationState?>(null)
    val authState: StateFlow<AuthorizationState?> = _authState.asStateFlow()

    /** true, если в local.properties не заданы TG_API_ID / TG_API_HASH. */
    private val _credentialsMissing = MutableStateFlow(false)
    val credentialsMissing: StateFlow<Boolean> = _credentialsMissing.asStateFlow()

    /**
     * TDLib сам не видит смену сети на Android: без setNetworkType после перехода Wi-Fi/моб. сеть или выхода из
     * режима сна соединение может «зависнуть», и новые сообщения (а с ними и уведомления) не приходят.
     */
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private fun registerNetworkMonitor() {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        fun push(type: NetworkType) {
            scope.launch { runCatching { client.setNetworkType(type = type) } }
        }
        runCatching {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    push(
                        when {
                            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTypeWiFi()
                            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING)) NetworkTypeMobile()
                                else NetworkTypeMobileRoaming()
                            else -> NetworkTypeOther()
                        },
                    )
                }

                override fun onLost(network: Network) {
                    push(NetworkTypeNone())
                }
            }
            networkCallback = callback
            cm.registerDefaultNetworkCallback(callback)
        }
    }

    private fun unregisterNetworkMonitor() {
        val callback = networkCallback ?: return
        networkCallback = null
        runCatching { context.getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(callback) }
    }

    /** Закрывает TDLib-клиент (при смене аккаунта) и ждёт, пока он освободит базу. */
    suspend fun close() {
        unregisterNetworkMonitor()
        if (_authState.value is AuthorizationStateClosed) return
        coroutineScope {
            val closed = async(start = CoroutineStart.UNDISPATCHED) {
                client.authorizationStateUpdates.first { it.authorizationState is AuthorizationStateClosed }
            }
            runCatching { client.close() }
            withTimeoutOrNull(5_000) { closed.await() }
            closed.cancel()
        }
    }

    /**
     * Получатель токенов авторизации, которые TDLib присылает при выходе из аккаунта
     * (`updateOption("authentication_token")`); их надо передать в настройках следующего входа.
     */
    @Volatile
    var onAuthenticationToken: ((String) -> Unit)? = null

    fun start() {
        registerNetworkMonitor()
        scope.launch {
            client.optionUpdates.collect { update ->
                if (update.name == AUTHENTICATION_TOKEN_OPTION) {
                    (update.value as? OptionValueString)?.value?.let { onAuthenticationToken?.invoke(it) }
                }
            }
        }
        scope.launch {
            runCatching {
                client.availableMessageEffectsUpdates.collect { u ->
                    // Имена полей списков в этой версии TDLib неизвестны (popularEffectIds не найден), поэтому берём все LongArray обновления.
                    _messageEffectIds.value = u.javaClass.declaredFields.flatMap { f ->
                        f.isAccessible = true
                        (f.get(u) as? LongArray)?.toList().orEmpty()
                    }.distinct()
                }
            }
        }
        scope.launch { runCatching { accentColors.collectName(client) } }
        scope.launch { runCatching { accentColors.collectProfile(client) } }
        // Subscribe first. Only the collector below may initialize this client.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            client.authorizationStateUpdates.buffer().collect {
                val state = it.authorizationState
                if (prepareAuthorization(state)) _authState.value = state
            }
        }
        scope.launch {
            authState.first { it is AuthorizationStateWaitTdlibParameters }
            initialize()
        }
        scope.launch {
            try {
                if (withTimeoutOrNull(12_000) { refreshAuthState() } == null && _authState.value == null) {
                    _initializationFailed.value = true
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                if (_authState.value == null) _initializationFailed.value = true
            }
        }
    }

    private val _initializationFailed = MutableStateFlow(false)
    val initializationFailed = _initializationFailed.asStateFlow()
    private val initializationLock = kotlinx.coroutines.sync.Mutex()

    // Gate both push updates and explicit refreshes. Do not expose Ready until key rotation succeeds.
    private suspend fun prepareAuthorization(state: AuthorizationState): Boolean {
        if (state !is AuthorizationStateReady) return true
        return initializationLock.withLock {
            try {
                withContext(Dispatchers.IO) {
                    DatabaseKey.migration(File(context.filesDir, accountDirName)).finish { key ->
                        client.setDatabaseEncryptionKey(newEncryptionKey = key).getOrThrow()
                    }
                }
                _initializationFailed.value = false
                true
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _initializationFailed.value = true
                false
            }
        }
    }

    /** Never overwrite an auth update received while getAuthorizationState was in flight. */
    suspend fun refreshAuthState(): AuthorizationState {
        val before = _authState.value
        val current = client.getAuthorizationState().getOrThrow()
        if (!prepareAuthorization(current)) throw IllegalStateException("Session protection unavailable")
        _authState.compareAndSet(before, current)
        return _authState.value ?: current
    }

    suspend fun retryInitialization() {
        val state = refreshAuthState()
        if (state is AuthorizationStateWaitTdlibParameters) initialize()
    }

    private suspend fun initialize() = initializationLock.withLock {
        if (_authState.value !is AuthorizationStateWaitTdlibParameters) return@withLock
        _initializationFailed.value = false
        try {
            sendTdlibParameters()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            _initializationFailed.value = true
        }
    }

    /** Применяет прокси из настроек. Пустой сервер или порт — прокси выключается. */
    suspend fun applyProxy(prefs: DataPrefs) {
        // До setTdlibParameters TDLib не принимает запросы.
        authState.filterNotNull().first { it !is AuthorizationStateWaitTdlibParameters }
        val old = (client.getProxies() as? TdlResult.Success)?.result?.proxies.orEmpty()
        old.forEach { client.removeProxy(proxyId = it.id) }

        val port = prefs.proxyPort.toIntOrNull()
        if (prefs.proxyServer.isBlank() || port == null) {
            client.disableProxy()
            return
        }
        val type = when (prefs.proxyType) {
            "mtproto" -> ProxyTypeMtproto(secret = prefs.proxyPass)
            "http" -> ProxyTypeHttp(username = prefs.proxyUser, password = prefs.proxyPass, httpOnly = false)
            else -> ProxyTypeSocks5(username = prefs.proxyUser, password = prefs.proxyPass)
        }
        client.addProxy(proxy = TdProxy(server = prefs.proxyServer, port = port, type = type), enable = true, comment = "")
    }

    private suspend fun sendTdlibParameters() {
        if (BuildConfig.TG_API_ID == 0 || BuildConfig.TG_API_HASH.isEmpty()) {
            // Не роняем приложение: экран входа покажет, что нужно сделать.
            _credentialsMissing.value = true
            return
        }
        // Avoid native request logs before passing credentials or the database key.
        client.setLogStream(LogStreamEmpty()).getOrThrow()
        val dbDir = File(context.filesDir, accountDirName)
        val filesDir = filesDirectory().apply { mkdirs() }
        // Запрошена очистка переписок: один запуск без базы сообщений — TDLib сам удаляет из db.sqlite
        // сохранённые сообщения и список чатов (на сервере всё остаётся).
        val dropMessages = LocalHistoryReset.isDropMessagesPending(context, accountDirName)
        val lightDb = context.getSharedPreferences("yougram_settings", android.content.Context.MODE_PRIVATE)
            .getBoolean("d_light_db", false)
        withContext(Dispatchers.IO) {
            DatabaseKey.migration(dbDir).open { key ->
                client.setTdlibParameters(
                    useTestDc = false,
                    databaseDirectory = dbDir.absolutePath,
                    filesDirectory = filesDir.absolutePath,
                    databaseEncryptionKey = key,
                    useFileDatabase = true,
                    useChatInfoDatabase = true,
                    // Режим экономии: без локальной копии сообщений база почти не растёт (история грузится с сервера).
                    useMessageDatabase = !lightDb && !dropMessages,
                    useSecretChats = true,
                    apiId = BuildConfig.TG_API_ID,
                    apiHash = BuildConfig.TG_API_HASH,
                    systemLanguageCode = Locale.getDefault().language.ifEmpty { "en" },
                    deviceModel = Build.MODEL,
                    systemVersion = Build.VERSION.RELEASE,
                    applicationVersion = BuildConfig.VERSION_NAME,
                ).getOrThrow()
            }
        }
        if (dropMessages) {
            // База открыта без сообщений — значит, TDLib их уже стёр. Дальше нужен обычный запуск
            // (с базой сообщений, если «Лёгкая база» выключена).
            LocalHistoryReset.onMessagesDropped(context, accountDirName)
            val reload = onLocalChatsDropped
            if (reload != null) {
                reload()
                return
            }
        }
        client.setOption(name = "notification_group_count_max", value = OptionValueInteger(value = 25L))
        client.setOption(name = "notification_group_size_max", value = OptionValueInteger(value = 10L))
    }

    /** Папка, где TDLib хранит скачанные файлы этого аккаунта. */
    fun filesDirectory(): File =
        File(context.getExternalFilesDir(null) ?: context.filesDir, "${accountDirName}_files")

    /**
     * Удалить сохранённые на устройстве переписки при следующем запуске клиента.
     * Сам перезапуск делает вызывающий (перезагрузка контейнера аккаунта).
     */
    fun requestLocalChatsDrop() = LocalHistoryReset.requestDropMessages(context, accountDirName)

    /**
     * Вызывается, когда TDLib удалил переписки и клиент нужно перезапустить уже в обычном режиме
     *. Ставит [app.yougram.core.di.AppContainer].
     */
    @Volatile
    var onLocalChatsDropped: (() -> Unit)? = null
}

private const val AUTHENTICATION_TOKEN_OPTION = "authentication_token"

/** Разворачивает TdlResult: успех -> значение, ошибка -> исключение с текстом от Telegram. */
fun <T> TdlResult<T>.getOrThrow(): T = when (this) {
    is TdlResult.Success -> result
    is TdlResult.Failure -> throw TelegramException(code, message)
}

class TelegramException(val code: Int, override val message: String) : Exception(message)
