package app.yougram.feature.extras

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * «Скрытые чаты»: список чатов, которые не показываются в общем списке и не присылают уведомления.
 * Открыть их можно только из «Настроек клиента» (с кодом приложения или биометрией, если они включены).
 * Хранится локально на устройстве; в Telegram ничего не отправляется.
 */
class HiddenChatsStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("yougram_hidden_chats", Context.MODE_PRIVATE)

    private val _ids = MutableStateFlow(read())
    val ids: StateFlow<Set<Long>> = _ids.asStateFlow()

    private fun read(): Set<Long> =
        prefs.getStringSet(KEY, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    private fun write(set: Set<Long>) {
        prefs.edit().putStringSet(KEY, set.map { it.toString() }.toSet()).apply()
        _ids.value = set
    }

    fun isHidden(chatId: Long): Boolean = chatId in _ids.value

    fun hide(chatIds: Collection<Long>) = write(_ids.value + chatIds)

    fun unhide(chatId: Long) = write(_ids.value - chatId)

    companion object {
        private const val KEY = "ids"

        @Volatile private var instance: HiddenChatsStore? = null

        fun get(context: Context): HiddenChatsStore =
            instance ?: synchronized(this) {
                instance ?: HiddenChatsStore(context.applicationContext).also { instance = it }
            }
    }
}
