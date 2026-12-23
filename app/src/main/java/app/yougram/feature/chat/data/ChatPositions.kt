package app.yougram.feature.chat.data

import dev.g000sha256.tdl.dto.ChatList
import dev.g000sha256.tdl.dto.ChatListArchive
import dev.g000sha256.tdl.dto.ChatListFolder
import dev.g000sha256.tdl.dto.ChatListMain
import dev.g000sha256.tdl.dto.ChatPosition

/** TDLib sends both full position snapshots and individual list changes. */
internal data class ChatPositions(
    val main: Long = 0,
    val archive: Long = 0,
    val folders: Map<Int, Long> = emptyMap(),
    val pinned: Set<Int> = emptySet(),
) {
    fun orderIn(list: ChatList): Long = when (list) {
        is ChatListMain -> main
        is ChatListArchive -> archive
        is ChatListFolder -> folders[list.chatFolderId] ?: 0L
        else -> 0L
    }

    fun changed(position: ChatPosition): ChatPositions {
        val order = position.order
        fun pins(id: Int) = if (order != 0L && position.isPinned) pinned + id else pinned - id
        return when (val list = position.list) {
            is ChatListMain -> copy(main = order, archive = if (order == 0L) archive else 0L, pinned = pins(0))
            is ChatListArchive -> if (order == 0L) copy(archive = 0)
                else copy(main = 0, archive = order, pinned = pinned - 0)
            is ChatListFolder -> {
                val id = list.chatFolderId
                copy(folders = if (order == 0L) folders - id else folders + (id to order), pinned = pins(id))
            }
            else -> this
        }
    }

    // Only IDs explicitly returned by getChats may receive a provisional rank. Never infer
    // membership from a search result. Real positions replace the rank on the next update.
    fun confirmed(list: ChatList, index: Int): ChatPositions {
        if (orderIn(list) != 0L) return this
        val rank = -1L - index
        return when (list) {
            is ChatListMain -> if (archive == 0L) copy(main = rank) else this
            is ChatListArchive -> if (main == 0L) copy(archive = rank) else this
            is ChatListFolder -> copy(folders = folders + (list.chatFolderId to rank))
            else -> this
        }
    }

    /** A getChat response can race a live move or removal, or contain no positions yet. */
    fun recovered(
        before: ChatPositions?,
        snapshot: ChatPositions,
        list: ChatList,
        index: Int,
        archived: Boolean,
    ): ChatPositions {
        if (this != (before ?: ChatPositions())) return this
        val base = if (snapshot == ChatPositions()) this else snapshot
        if (list is ChatListMain && archived) return base.copy(main = 0, pinned = base.pinned - 0)
        return base.confirmed(list, index)
    }

    companion object {
        fun from(positions: Array<out ChatPosition?>): ChatPositions =
            positions.fold(ChatPositions()) { state, p -> if (p == null) state else state.changed(p) }
    }
}
