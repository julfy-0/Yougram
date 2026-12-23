package app.yougram.feature.chatlist.ui

import app.yougram.feature.chat.data.ChatItem

internal fun ChatItem.inFolder(folder: Int?): Boolean =
    if (folder == null) order != 0L && archiveOrder == 0L else (folderOrders[folder] ?: 0L) != 0L

internal fun List<ChatItem>.visibleUnread(folder: Int?, hidden: Set<Long>): List<Long> =
    mapNotNull { if (it.unreadCount > 0 && it.id !in hidden && it.inFolder(folder)) it.id else null }

internal fun List<ChatItem>.unreadCounts(hidden: Set<Long>): Map<Int?, Int> {
    val counts = mutableMapOf<Int?, Int>()
    for (chat in this) {
        if (chat.muted || chat.unreadCount <= 0 || chat.id in hidden) continue
        if (chat.inFolder(null)) counts[null] = counts.getOrDefault(null, 0) + 1
        for ((folder, order) in chat.folderOrders) {
            if (order != 0L) counts[folder] = counts.getOrDefault(folder, 0) + 1
        }
    }
    return counts
}
