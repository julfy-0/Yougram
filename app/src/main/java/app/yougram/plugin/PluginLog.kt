package app.yougram.plugin

import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Запись журнала плагина (API 2.5, режим разработчика). level: 0 debug, 1 info, 2 warn, 3 error. */
data class PluginLogEntry(val seq: Long, val time: Long, val pluginId: String, val level: Int, val message: String)

/**
 * Кольцевой журнал плагинов: логи из native (yg_log), ошибки host->call со stack trace, загрузка и перезагрузка.
 * Хранится в памяти, не больше [MAX] записей на плагин.
 */
object PluginLog {
    const val DEBUG = 0
    const val INFO = 1
    const val WARN = 2
    const val ERROR = 3
    private const val MAX = 300
    private const val MAX_MESSAGE = 4000

    private val seq = AtomicLong()
    private val _entries = MutableStateFlow<List<PluginLogEntry>>(emptyList())
    val entries: StateFlow<List<PluginLogEntry>> = _entries.asStateFlow()

    fun add(pluginId: String, level: Int, message: String) {
        val entry = PluginLogEntry(seq.incrementAndGet(), System.currentTimeMillis(), pluginId, level.coerceIn(0, 3), message.take(MAX_MESSAGE))
        _entries.update { list ->
            val own = list.count { it.pluginId == pluginId }
            val trimmed = if (own >= MAX) {
                val drop = list.first { it.pluginId == pluginId }
                list - drop
            } else list
            trimmed + entry
        }
    }

    fun clear(pluginId: String) = _entries.update { list -> list.filterNot { it.pluginId == pluginId } }

    fun forPlugin(pluginId: String): List<PluginLogEntry> = _entries.value.filter { it.pluginId == pluginId }

    /** Текст журнала для копирования в буфер. */
    fun dump(pluginId: String): String = forPlugin(pluginId).joinToString("\n") { e ->
        val t = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US).format(java.util.Date(e.time))
        "$t ${"DIWE"[e.level]} ${e.message}"
    }
}
