package app.yougram.feature.chat.ui

import app.yougram.feature.chat.data.MessageItem

/** Склеивает подряд идущие сообщения одного альбома. Список — от новых к старым, как в чате. */
fun List<MessageItem>.groupAlbums(previous: Map<Long, ChatEntry> = emptyMap()): List<ChatEntry> {
    val out = ArrayList<ChatEntry>(size)
    // Если строка не изменилась, отдаём тот же экземпляр: Compose пропустит её перерисовку,
    // и новое сообщение/реакция не пересобирает все видимые пузыри.
    fun ChatEntry.reuse(): ChatEntry = previous[key]?.takeIf { it == this } ?: this
    var i = 0
    while (i < size) {
        val first = this[i]
        var j = i + 1
        if (first.albumId != 0L && first.media != null) {
            while (
                j < size &&
                this[j].albumId == first.albumId &&
                this[j].chatId == first.chatId &&
                this[j].media != null
            ) j++
        }
        if (j - i < 2) {
            val key = first.arrival?.key ?: first.id
            val cached = previous[key]
            out += if (cached != null && cached.albumMedia.isEmpty() && cached.message === first) {
                cached
            } else {
                ChatEntry(key, first, emptyList(), setOf(first.id))
            }
        } else {
            val group = subList(i, j).asReversed()
            val primary = group.firstOrNull { it.text.isNotEmpty() } ?: group.first()
            out += ChatEntry(
                key = group.first().arrival?.key ?: group.first().id,
                message = primary,
                albumMedia = group.mapNotNull { it.media },
                ids = group.map { it.id }.toSet(),
                arrival = group.first().arrival,
            ).reuse()
        }
        i = j
    }
    return out
}
