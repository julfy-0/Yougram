package app.yougram.feature.chat.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/** Pages are oldest first. Keep a contiguous history so the down arrow still reaches the newest post. */
internal suspend fun channelOpeningHistory(
    recent: List<MessageItem>,
    after: Long?,
    unreadCount: Int,
    older: suspend (Long) -> List<MessageItem>,
): List<MessageItem> {
    if (after == null || recent.isEmpty() || recent.first().id <= after) return recent
    var first = recent.first().id
    var incoming = recent.count { !it.isOutgoing }
    if (unreadCount > 0 && incoming >= unreadCount) return recent
    val pages = ArrayDeque<List<MessageItem>>()
    // A slow connection must not discard already available history or keep the chat loading indefinitely.
    withTimeoutOrNull(12_000) {
        while (first > after && (unreadCount == 0 || incoming < unreadCount)) {
            val page = try {
                older(first).filter { it.id < first }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                break
            }
            if (page.isEmpty()) break
            pages.addFirst(page)
            incoming += page.count { !it.isOutgoing }
            first = page.first().id
        }
    }
    if (pages.isEmpty()) return recent
    return buildList {
        pages.forEach { addAll(it) }
        addAll(recent)
    }
}
