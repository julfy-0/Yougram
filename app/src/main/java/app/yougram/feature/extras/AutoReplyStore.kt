package app.yougram.feature.extras

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AutoReplyPrefs(
    val enabled: Boolean = false,
    val text: String = "Сейчас я не могу ответить, напишу позже.",
    /** Не чаще одного ответа в один чат за столько минут. */
    val cooldownMinutes: Int = 360,
    /** Не отвечать в чаты с выключенными уведомлениями. */
    val skipMuted: Boolean = true,
)

/** Настройки автоответчика и время последнего ответа в каждый чат (чтобы не отвечать на каждое сообщение). */
class AutoReplyStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("yougram_auto_reply", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<AutoReplyPrefs> = _state.asStateFlow()

    private fun read() = AutoReplyPrefs(
        enabled = prefs.getBoolean("enabled", false),
        text = prefs.getString("text", null) ?: AutoReplyPrefs().text,
        cooldownMinutes = prefs.getInt("cooldown", 360),
        skipMuted = prefs.getBoolean("skipMuted", true),
    )

    fun update(block: (AutoReplyPrefs) -> AutoReplyPrefs) {
        val v = block(_state.value)
        prefs.edit()
            .putBoolean("enabled", v.enabled)
            .putString("text", v.text)
            .putInt("cooldown", v.cooldownMinutes)
            .putBoolean("skipMuted", v.skipMuted)
            .apply()
        _state.value = v
    }

    fun lastReplyAt(chatId: Long): Long = prefs.getLong("last_$chatId", 0L)

    fun markReplied(chatId: Long, at: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("last_$chatId", at).apply()
    }

    companion object {
        @Volatile private var instance: AutoReplyStore? = null

        fun get(context: Context): AutoReplyStore =
            instance ?: synchronized(this) {
                instance ?: AutoReplyStore(context.applicationContext).also { instance = it }
            }
    }
}
