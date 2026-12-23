package app.yougram

import android.app.Application
import app.yougram.core.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class YougramApp : Application() {

    private lateinit var mutableContainer: MutableStateFlow<AppContainer>

    /** Текущий контейнер активного аккаунта; меняется на лету при смене аккаунта, без перезапуска процесса и Activity. */
    lateinit var containerState: StateFlow<AppContainer>
        private set

    val container: AppContainer get() = mutableContainer.value

    private val reloadScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val reloadMutex = Mutex()

    override fun onCreate() {
        super.onCreate()
        // Нативный tgcalls читает контекст из этого поля.
        org.telegram.messenger.ApplicationLoader.applicationContext = applicationContext
        app.yougram.core.i18n.Localization.init(this)
        app.yougram.core.util.AppIconManager.normalize(this)
        // Служебный процесс перезапуска не должен поднимать TDLib: база аккаунта занята основным процессом.
        if (getProcessName().endsWith(":restart")) return
        app.yougram.feature.splash.ui.HalloweenEvent.init(this)
        app.yougram.feature.splash.ui.WinterEvent.init(this)
        val first = AppContainer(this)
        mutableContainer = MutableStateFlow(first)
        containerState = mutableContainer.asStateFlow()
        first.accountManager.onReload = ::reloadContainer
        first.start()
        // Автокопия настроек: слушает изменения и пишет .zip; облако берём у текущего контейнера (меняется со сменой аккаунта).
        app.yougram.core.settings.AutoBackup.start(this) { container.cloud }
        app.yougram.feature.update.UpdateCheckWorker.schedule(this)
        app.yougram.feature.update.UpdatePoller.start(this)
        app.yougram.feature.widget.WidgetUpdater.start(this)
    }

    private companion object {
        const val UI_DETACH_MS = 500L
    }

    /**
     * Пересобирает всё, что привязано к аккаунту (TDLib-клиент, репозитории, уведомления, звонки),
     * под аккаунт, выбранный в [app.yougram.feature.account.data.AccountManager]. Процесс и Activity остаются.
     */
    fun reloadContainer() {
        reloadScope.launch {
            reloadMutex.withLock {
                val old = mutableContainer.value
                val sameDir = old.telegram.accountDirName == old.accountManager.activeAccountId.value
                // Та же папка TDLib (выход из единственного аккаунта) — старый клиент должен закрыться раньше нового.
                // Звонки завершаем, пока старый клиент ещё открыт и экран смотрит на старый контейнер.
                runCatching { old.callManager.shutdown() }
                runCatching { old.groupCallEngine.leave() }
                // Таймеры и запросы плагинов старого аккаунта гасим до выгрузки их библиотек в fresh.start().
                runCatching { old.pluginApi.stopAll() }
                if (sameDir) old.shutdown()
                val fresh = AppContainer(this@YougramApp, old)
                fresh.start()
                mutableContainer.value = fresh
                if (!sameDir) {
                    // Compose переключится только на следующем кадре. Пока старые экраны и ViewModel живы,
                    // закрытие клиента даёт им ошибку запроса, которая может уронить процесс.
                    delay(UI_DETACH_MS)
                    old.shutdown()
                }
            }
        }
    }
}