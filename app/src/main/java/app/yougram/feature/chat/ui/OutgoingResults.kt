package app.yougram.feature.chat.ui

import app.yougram.feature.chat.data.DeliveryState
import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.data.SendResultEvent

/** Обновление о доставке и временная строка приходят по разным потокам TDLib.
 * Один экземпляр на открытый чат. Оба потока собираются на главном потоке. */
internal class OutgoingResults {
    private val recent = LinkedHashMap<Long, MessageItem>()

    fun record(event: SendResultEvent) {
        recent[event.oldMessageId] = event.message
        if (recent.size > 64) recent.remove(recent.keys.first())
    }

    fun resolve(row: MessageItem): MessageItem {
        if (row.delivery != DeliveryState.Sending) return row
        val confirmed = recent[row.id] ?: return row
        if (confirmed.chatId != row.chatId) return row
        return confirmed.copy(arrival = row.arrival)
    }
}

/** Old updates can arrive after newer rows when reconnecting. */
internal fun ChatUiState.insertIncoming(message: MessageItem): ChatUiState {
    val result = messages.binarySearch { message.id.compareTo(it.id) }
    if (result >= 0) return this
    val row = if (loading || message.isService) message else message.copy(
        arrival = app.yougram.feature.chat.data.MessageArrival(message.id, System.nanoTime()),
    )
    val rows = ArrayList<MessageItem>(messages.size + 1)
    rows.addAll(messages)
    rows.add(-result - 1, row)
    return copy(messages = rows)
}

internal fun ChatUiState.applySendResult(event: SendResultEvent): ChatUiState {
    val old = messages.firstOrNull { it.id == event.oldMessageId } ?: return this
    // A server row can already have edits/reactions newer than the send acknowledgement.
    val server = messages.firstOrNull { it.id == event.message.id && it.delivery == DeliveryState.Sent }
    val confirmed = (server ?: event.message).copy(arrival = old.arrival)
    val rows = messages.filterNotTo(ArrayList(messages.size)) { it.id == old.id || it.id == confirmed.id }
    val index = rows.indexOfFirst { it.id < confirmed.id }
    rows.add(if (index < 0) rows.size else index, confirmed)
    return copy(messages = rows, error = event.error ?: error)
}
