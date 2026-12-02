package app.yougram.feature.update

import app.yougram.YougramApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Пока жив процесс (ConnectionService держит его в фоне), раз в [INTERVAL_MS] (90 секунд) читает update.json
 * из последнего релиза на GitHub. Это раздача файла, а не GitHub API, поэтому лимиты запросов не действуют.
 * Вышла новая сборка (versionCode выше установленного) — в приложении сам появится диалог обновления,
 * плюс одно уведомление на версию. Когда процесса нет — подстраховывает [UpdateCheckWorker].
 */
object UpdatePoller {
    private const val INTERVAL_MS = 90_000L
    private var started = false

    fun start(app: YougramApp) {
        if (started) return
        started = true
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            while (isActive) {
                runCatching {
                    val info = app.container.updater.poll()
                    if (info != null) UpdateNotifier.notifyOnce(app, info)
                }
                delay(INTERVAL_MS)
            }
        }
    }
}
