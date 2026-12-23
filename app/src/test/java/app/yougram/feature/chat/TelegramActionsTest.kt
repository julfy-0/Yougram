package app.yougram.feature.chat

import app.yougram.feature.chat.data.*
import app.yougram.feature.chat.ui.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TelegramActionsTest {
    @Test fun inlineTriggersOnlyAtTheStartAndAfterSpace() {
        assertEquals(BotQuery("pic", "кот"), inlineQuery("@Pic кот"))
        assertEquals(BotQuery("gif", ""), inlineQuery("@gif "))
        assertNull(inlineQuery("@gif"))
        assertNull(inlineQuery("спасибо @pic да"))
        assertNull(inlineQuery("@pic " + "x".repeat(1100)))
    }

    @Test fun foldersMoveWithoutChangingIdsOrCrossingEdges() {
        val ids = listOf(8, 3, 5)
        assertEquals(listOf(3, 8, 5), movedFolder(ids, 3, -1))
        assertEquals(listOf(8, 5, 3), movedFolder(ids, 3, 1))
        assertEquals(ids, movedFolder(ids, 8, -1))
        assertEquals(ids, movedFolder(ids, 5, 1))
        assertEquals(ids, movedFolder(ids, 9, 1))
    }

    @Test fun calendarUsesInclusiveLocalDaysAcrossClockChanges() {
        val zone = ZoneId.of("Europe/Berlin")
        val day = LocalDate.of(2026, 3, 29)
        val range = selectedDays(day.plusDays(1), day, zone)
        assertEquals(47 * 3600, range.last - range.first + 1)
        assertEquals(day.atStartOfDay(zone).toEpochSecond(), range.first.toLong())
        val fall = LocalDate.of(2026, 10, 25)
        val full = selectedDays(fall, fall, zone)
        assertEquals(25 * 3600, full.last - full.first + 1)
    }

    private fun rows(vararg ids: Int) = ids.map { MessageItem(it.toLong(), 42L, "ok", false, 600) }

    @Test fun jumpingAndBridgingAHistoryGapKeepsCurrentRows() {
        val state = ChatUiState(messages = rows(10, 9)).withHistoryWindow(rows(2, 3))
        assertEquals(setOf(9L), state.historyGaps)
        val middle = state.withHistoryWindow(rows(8, 7, 9))
        assertEquals(setOf(7L), middle.historyGaps)
        val joined = middle.withHistoryWindow(rows(7, 6, 5, 4, 3))
        assertTrue(joined.historyGaps.isEmpty())
        assertEquals((10L downTo 2L).toList(), joined.messages.map { it.id })
        val stale = rows(6).single().copy(text = "stale")
        assertEquals(joined, joined.withHistoryWindow(listOf(stale)))
    }

    @Test fun reconnectInsertsOutOfOrderUpdatesWithoutDuplicates() {
        val state = ChatUiState(messages = rows(12, 9)).insertIncoming(rows(11).single())
            .insertIncoming(rows(8).single()).insertIncoming(rows(13).single())
        assertEquals(rows(13, 12, 11, 9, 8), state.messages)
        assertSame(state, state.insertIncoming(rows(12).single()))
    }

    @Test fun secretMethodsAreNotAvailableThroughTheRawBridge() {
        val bridge = app.yougram.plugin.TdBridge
        assertEquals(app.yougram.plugin.TdBridge.Kind.BLOCKED, bridge.kindOf("get_secret_chat"))
        assertEquals(app.yougram.plugin.TdBridge.Kind.BLOCKED, bridge.kindOf("searchMessages"))
        assertEquals(app.yougram.plugin.TdBridge.Kind.BLOCKED, bridge.kindOf("getFile"))
        assertEquals(app.yougram.plugin.TdBridge.Kind.READ, bridge.kindOf("get_chat_history"))
    }

    @Test fun detachedMiddlePageLeavesBothEdgesReachable() {
        val state = ChatUiState(messages = rows(20, 19))
            .withHistoryWindow(rows(5, 4)).withHistoryWindow(rows(11, 10))
        assertEquals(setOf(19L, 10L), state.historyGaps)
        assertEquals(rows(20, 19, 11, 10, 5, 4), state.messages)
    }
}
