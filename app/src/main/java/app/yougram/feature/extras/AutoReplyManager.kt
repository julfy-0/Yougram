package app.yougram.feature.extras

import android.content.Context
import android.util.Log
import app.yougram.feature.chat.data.ChatKind
import app.yougram.feature.chat.data.ChatRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Автоответчик: на входящее сообщение в личном чате (не бот, не «Заметки», не группа и не канал) один раз за
 * [AutoReplyPrefs.cooldownMinutes] отправляет заготовленный текст. Работает, пока запущен клиент
 * (в том числе в фоне — через службу соединения).
 */
class AutoReplyManager(
    context: Context,
    private val scope: CoroutineScope,
    private val chats: ChatRepository,
) {
    private val appContext = context.applicationContext
    private val store = AutoReplyStore.get(appContext)

    fun start() {
        scope.launch {
            chats.newMessages.collect { m ->
                runCatching { handle(m) }.onFailure { Log.w("YougramAutoReply", "failed: ${it.message}") }
            }
        }
    }

    private suspend fun handle(m: app.yougram.feature.chat.data.MessageItem) {
        val p = store.state.value
        if (!p.enabled || p.text.isBlank()) return
        if (m.isOutgoing || m.isService) return
        // Старые сообщения, пришедшие при синхронизации после запуска, не трогаем.
        val nowSec = System.currentTimeMillis() / 1000
        if (nowSec - m.date > 120) return
        // Личный чат: у него id совпадает с id собеседника.
        if (m.senderUserId == null || m.senderUserId != m.chatId) return
        if (chats.chatKind(m.chatId) != ChatKind.PRIVATE) return
        if (chats.isBotChat(m.chatId)) return
        if (p.skipMuted && chats.chats.value.firstOrNull { it.id == m.chatId }?.muted == true) return
        val last = store.lastReplyAt(m.chatId)
        if (System.currentTimeMillis() - last < p.cooldownMinutes * 60_000L) return
        // Отмечаем до отправки: два сообщения подряд не должны вызвать два ответа.
        store.markReplied(m.chatId)
        chats.sendText(m.chatId, p.text, fromPlugin = true)
    }
}
