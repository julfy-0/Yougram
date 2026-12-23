package app.yougram.feature.chat

import app.yougram.core.settings.SpyPrefs
import app.yougram.feature.chat.data.*
import app.yougram.feature.chat.search.ui.GlobalSearchState
import app.yougram.feature.chat.ui.EmojiCategories
import app.yougram.feature.chatlist.ui.unreadCounts
import app.yougram.feature.chatlist.ui.visibleUnread
import app.yougram.feature.profile.ui.mergeDocuments
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class ChatRegressionTest {
    @Test fun identicalTemporaryIdsInSeparateChats() {
        val ids = MessageIds()
        ids.sent(11, 99, 150)
        ids.sent(22, 99, 170)
        assertEquals(150L, ids.resolve(11, 99))
        assertEquals(170L, ids.resolve(22, 99))
        assertEquals(99L, ids.resolve(33, 99))
        ids.beginDelete(11, listOf(150))
        assertFalse(ids.finishDelete(22, 150))
        assertTrue(ids.finishDelete(11, 150))
        assertFalse(ids.finishDelete(11, 150))
    }

    @Test fun bulkReadAndCountersRespectVisibilityAndMute() {
        val chat = ChatItem(1, "", "", 0, 7, 42, folderOrders = mapOf(8 to 5L))
        val chats = listOf(
            chat, chat.copy(id = 2), chat.copy(id = 3, muted = true),
            chat.copy(id = 4, order = 0, archiveOrder = 10),
            chat.copy(id = 5, unreadCount = 0), chat.copy(id = 6, folderOrders = mapOf(8 to 0L)),
        )
        val hidden = setOf(2L)
        assertEquals(listOf(1L, 3L, 6L), chats.visibleUnread(null, hidden))
        assertEquals(listOf(1L, 3L, 4L), chats.visibleUnread(8, hidden))
        assertTrue(chats.visibleUnread(99, hidden).isEmpty())
        assertEquals(mapOf(null to 2, 8 to 2), chats.unreadCounts(hidden))
    }

    @Test fun hiddenSearchResultsDisappearFromAllSections() {
        val people = listOf(SearchChatHit(10, "Hidden", "", null))
        val state = GlobalSearchState(chats = people, contacts = people, global = people,
            messages = listOf(SearchMessageHit(10, 4, "", null, "", "private", 42)))
        assertTrue(state.withoutHidden(setOf(10L)).isEmpty)
        assertSame(state, state.withoutHidden(emptySet()))
        assertFalse(state.isEmpty)
    }

    @Test fun missingFileCanBeDownloadedAgain() {
        val states = FileStates()
        val path = File.createTempFile("yougram", ".tmp")
        try {
            states.record(1, FileState(path = path.path, downloaded = 100, total = 100))
            states.record(1, FileState())
            states.forgetMissing()
            assertEquals(path.path, states.observe(1).value.path)
            assertTrue(path.delete())
            states.forgetMissing()
            assertNull(states.observe(1).value.path)
            assertEquals(0L, states.observe(1).value.downloaded)
            states.record(1, FileState(path = "stale"))
            states.record(1, FileState(active = true), authoritative = true)
            assertTrue(states.observe(1).value.active)
            assertNull(states.observe(1).value.path)
        } finally {
            path.delete()
        }
    }

    @Test fun documentPagesMayOverlap() {
        val first = MessageItem(123, 42, "", false, 1)
        val second = first.copy(id = 122)
        val items = mergeDocuments(listOf(first), listOf(first, second))
        assertEquals(listOf(first, second), items)
        assertEquals(items, mergeDocuments(listOf(second), items))
    }

    @Test fun emojiPickerKeepsSequencesAndVariantsIntact() {
        val bases = EmojiCategories.flatMap { it.emojis }
        assertEquals(9, EmojiCategories.size)
        assertEquals(1906, bases.size)
        assertEquals(3781, bases.flatten().toSet().size)
        assertTrue(bases.any { it.first() == "👍" && "👍🏽" in it })
        assertTrue(bases.any { it.first() == "👩‍💻" && "👩🏿‍💻" in it })
        assertTrue(bases.any { it.first() == "🇺🇦" })
    }

    @Test fun optionalHistoryDisabledByDefault() {
        val prefs = SpyPrefs()
        assertFalse(prefs.saveDeleted || prefs.saveEdits || prefs.saveReadDate ||
            prefs.saveLastOnline || prefs.saveAttachments || prefs.saveInBots)
    }
}
