package app.yougram.feature.update

import app.yougram.YougramApp
import app.yougram.ota.UpdateState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Пока жив процесс (ConnectionService держит его в фоне), раз в [INTERVAL_MS] смотрит GitHub Releases.
 * Запросы условные (ETag), так что без новых релизов они не тратят лимит API.
 * Когда процесса нет — подстраховывает [UpdateCheckWorker].
 */
object UpdatePoller {
    private const val INTERVAL_MS = 60_000L
    private var started = false

    fun start(app: YougramApp) {
        if (started) return
        started = true
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            while (isActive) {
                runCatching {
                    val updater = app.container.updater
                    val info = updater.peek()
                    if (info != null) {
                        // Показываем в приложении (диалог/страница обновления) и уведомлением.
                        if (updater.state.value.let { it is UpdateState.Idle || it is UpdateState.UpToDate || it is UpdateState.Error }) {
                            updater.check()
                        }
                        UpdateNotifier.notifyOnce(app, info)
                    }
                }
                delay(INTERVAL_MS)
            }
        }
    }
}
