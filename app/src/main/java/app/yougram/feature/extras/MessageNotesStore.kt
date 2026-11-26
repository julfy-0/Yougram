package app.yougram.feature.extras

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Личная заметка к сообщению; [preview] — начало текста самого сообщения, чтобы заметку можно было узнать в списке. */
data class MessageNote(
    val chatId: Long,
    val messageId: Long,
    val text: String,
    val preview: String,
    val updatedAt: Long,
)

/**
 * Локальные заметки к сообщениям: видны только на этом устройстве, собеседник их не получает.
 * Список всех заметок — в «Настройках клиента → Заметки к сообщениям».
 */
class MessageNotesStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("yougram_message_notes", Context.MODE_PRIVATE)

    private val _notes = MutableStateFlow(read())

    /** Все заметки, свежие сверху. */
    val notes: StateFlow<List<MessageNote>> = _notes.asStateFlow()

    private fun read(): List<MessageNote> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                MessageNote(
                    chatId = o.getLong("c"),
                    messageId = o.getLong("m"),
                    text = o.getString("t"),
                    preview = o.optString("p"),
                    updatedAt = o.optLong("u"),
                )
            }
        }.getOrDefault(emptyList()).sortedByDescending { it.updatedAt }
    }

    private fun write(list: List<MessageNote>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("c", it.chatId).put("m", it.messageId).put("t", it.text)
                    .put("p", it.preview).put("u", it.updatedAt),
            )
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
        _notes.value = list.sortedByDescending { it.updatedAt }
    }

    fun get(chatId: Long, messageId: Long): MessageNote? =
        _notes.value.firstOrNull { it.chatId == chatId && it.messageId == messageId }

    /** Сохраняет заметку; пустой текст удаляет её. */
    fun set(chatId: Long, messageId: Long, text: String, preview: String) {
        val rest = _notes.value.filterNot { it.chatId == chatId && it.messageId == messageId }
        val clean = text.trim()
        write(
            if (clean.isEmpty()) rest
            else rest + MessageNote(chatId, messageId, clean, preview.take(140), System.currentTimeMillis()),
        )
    }

    fun remove(chatId: Long, messageId: Long) = set(chatId, messageId, "", "")

    companion object {
        private const val KEY = "items"

        @Volatile private var instance: MessageNotesStore? = null

        fun get(context: Context): MessageNotesStore =
            instance ?: synchronized(this) {
                instance ?: MessageNotesStore(context.applicationContext).also { instance = it }
            }
    }
}
