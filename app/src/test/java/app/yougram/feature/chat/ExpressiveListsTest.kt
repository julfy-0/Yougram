package app.yougram.feature.chat

import app.yougram.feature.chat.data.CallItem
import app.yougram.feature.chat.data.CallKind
import app.yougram.feature.chat.data.ChatItem
import app.yougram.feature.chat.search.ui.pinnedSearchChats
import app.yougram.feature.calls.ui.callsByDay
import app.yougram.feature.calls.ui.recentCallPeers
import app.yougram.feature.stories.data.StoryRef
import app.yougram.feature.stories.ui.onlyStoryComposer
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.LocalDate

class ExpressiveListsTest {
    private fun call(id: Long, user: Long?, at: Int = 0) =
        CallItem(id, id, "Peer", null, false, false, CallKind.INCOMING, 0, at, user)

    @Test fun onlyEmptyOwnStoryUsesCompactLayout() {
        val me = StoryRef(1L, isOwn = true)
        val friend = StoryRef(2L, storyIds = listOf(44))
        assertEquals(true, listOf(me).onlyStoryComposer())
        assertEquals(false, listOf(me.copy(storyIds = listOf(1))).onlyStoryComposer())
        assertEquals(false, listOf(friend).onlyStoryComposer())
        assertEquals(false, listOf(me, friend).onlyStoryComposer())
        assertEquals(false, emptyList<StoryRef>().onlyStoryComposer())
    }

    @Test fun quickDialUsesNewestCallableEntryForEachPerson() {
        val recent = listOf(call(8, null), call(7, 1), call(6, 2), call(5, 1))
        assertEquals(listOf(7L, 6L), recentCallPeers(recent).map { it.messageId })
        assertEquals(8, recentCallPeers((1L..20L).map { call(it, it) }).size)
    }

    @Test fun localMidnightSplitsHistory() {
        val zone = ZoneId.of("Europe/Moscow")
        val today = LocalDate.of(2026, 12, 17)
        val midnight = today.atStartOfDay(zone).toEpochSecond().toInt()
        val days = callsByDay(listOf(call(1, 1, midnight), call(2, 1, midnight - 1)), zone)
        assertEquals(listOf(today, today.minusDays(1)), days.keys.toList())
    }

    @Test fun searchShortcutsExcludeHiddenArchivedAndFolderOnlyPins() {
        val chat = ChatItem(1L, "Test", "", 0, 0, 9L, pinnedLists = setOf(0))
        val chats = listOf(chat, chat.copy(id = 2L), chat.copy(id = 3L, archiveOrder = 8L),
            chat.copy(id = 4L, pinnedLists = setOf(8)), chat.copy(id = 5L, order = 0L))
        assertEquals(listOf(chat), pinnedSearchChats(chats, setOf(2L)))
    }
}
