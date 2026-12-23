package app.yougram.feature.chat.data

import java.util.concurrent.ConcurrentHashMap

/** ID сообщений Telegram уникальны только внутри чата. */
internal class MessageIds {
    private data class Key(val chat: Long, val message: Long)
    private val sent = ConcurrentHashMap<Key, Long>()
    private val deleting = ConcurrentHashMap.newKeySet<Key>()

    fun sent(chat: Long, temporary: Long, confirmed: Long) {
        sent[Key(chat, temporary)] = confirmed
    }

    fun resolve(chat: Long, id: Long): Long = sent[Key(chat, id)] ?: id

    fun beginDelete(chat: Long, ids: Collection<Long>) {
        ids.forEach { deleting.add(Key(chat, it)) }
    }

    fun finishDelete(chat: Long, id: Long): Boolean = deleting.remove(Key(chat, id))
}
