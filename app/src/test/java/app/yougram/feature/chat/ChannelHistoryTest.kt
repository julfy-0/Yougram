package app.yougram.feature.chat

import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.data.channelOpeningHistory
import app.yougram.feature.chat.ui.ChatEntry
import app.yougram.feature.chat.ui.firstUnreadEntry
import app.yougram.feature.chat.ui.postVisible
import app.yougram.feature.chat.ui.visiblePostIds
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ChannelHistoryTest {
    private fun post(id: Long) = MessageItem(id, 1, "Пост", false, 1)
    private fun entries(posts: List<MessageItem>) =
        posts.asReversed().map { ChatEntry(it.id, it, emptyList(), setOf(it.id)) }

    @Test fun twentyUnreadPostsOpenOnFirstUnreadWithoutMoreRequests() = runBlocking {
        val history = channelOpeningHistory((151L..200L).map(::post), 180L, 20) { error("unexpected request") }
        val rows = entries(history)
        assertEquals(181L, firstUnreadEntry(rows, 180L))
        assertEquals(182L, firstUnreadEntry(rows, 180L, setOf(181L)))
        assertNull(firstUnreadEntry(rows, null))
    }

    @Test fun largerBacklogKeepsNewestPostAndDoesNotDuplicatePageEdges() = runBlocking {
        val calls = mutableListOf<Long>()
        val history = channelOpeningHistory((151L..200L).map(::post), 80L, 120) { before ->
            calls.add(before)
            (before - 40..before).map(::post)
        }
        assertEquals(listOf(151L, 111L), calls)
        assertEquals((71L..200L).toList(), history.map { it.id })
        assertEquals(81L, firstUnreadEntry(entries(history), 80L))
    }

    @Test fun noReadIdStopsAtUnreadCount() = runBlocking {
        var calls = 0
        val history = channelOpeningHistory((91L..100L).map(::post), 0L, 20) {
            calls++
            (81L..90L).map(::post)
        }
        assertEquals(1, calls)
        assertEquals(81L, history.first().id)
    }

    @Test fun exhaustedOrUnavailableHistoryKeepsRecentPosts() = runBlocking {
        val posts = listOf(post(88), post(102))
        assertEquals(posts, channelOpeningHistory(posts, 40L, 12) { listOf(post(88)) })
        assertEquals(posts, channelOpeningHistory(posts, 40L, 12) { error("offline") })
    }

    @Test fun clippedPostsBehindHeaderAndComposerStayUnread() {
        assertFalse(postVisible(-95, 100, 500))
        assertFalse(postVisible(480, 100, 500))
        assertTrue(postVisible(0, 100, 500))
        assertTrue(postVisible(-700, 1200, 500))
        assertFalse(postVisible(0, 0, 500))
    }

    @Test fun receiptsUseDisplayedIdsAndIgnoreStaleIndicesDeletedAndOutgoingRows() {
        val rows = listOf(
            ChatEntry(91, post(91), emptyList(), setOf(91L, 92L, 93L)),
            ChatEntry(90, post(90).copy(isOutgoing = true), emptyList(), setOf(90L)),
            ChatEntry(89, post(89), emptyList(), setOf(89L)),
        )
        assertEquals(listOf(91L, 93L), visiblePostIds(rows, listOf(0 to 91L, 1 to 90L, 2 to 88L), setOf(92L)))
    }
}
