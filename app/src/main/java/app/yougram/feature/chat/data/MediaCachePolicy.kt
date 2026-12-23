package app.yougram.feature.chat.data

import app.yougram.core.settings.DataPrefs

internal const val MAX_AUTO_BYTES = 15L shl 20

internal fun DataPrefs.allowsDownloads(wifi: Boolean, roaming: Boolean): Boolean = when {
    wifi -> autoWifi
    roaming -> autoRoaming
    else -> autoMobile
}

// Освобождаем запас до следующего прохода, чтобы не запускать сборку после каждого файла.
internal fun trimTarget(files: Long, limit: Long): Long? =
    if (limit > 0 && files >= limit - MAX_AUTO_BYTES) limit * 85 / 100 else null

/** Загрузки, ещё не попавшие в статистику TDLib. Обновления защищает storageMutex. */
internal class DownloadBudget {
    private val pending = mutableMapOf<Int, Long>()
    private var reserved = 0L
    private var completed = 0L

    fun refreshed() { completed = 0L }

    fun reserve(id: Int, bytes: Long, files: Long, total: Long, limit: Long, cap: Long): Boolean {
        if (id in pending || bytes !in 1..MAX_AUTO_BYTES) return false
        val projected = reserved + completed + bytes
        if (limit > 0 && projected > limit - files) return false
        if (cap > 0 && projected > cap - total) return false
        pending[id] = bytes
        reserved += bytes
        return true
    }

    fun finish(id: Int, received: Long) {
        reserved -= pending.remove(id) ?: return
        completed += received.coerceAtLeast(0)
    }
}
