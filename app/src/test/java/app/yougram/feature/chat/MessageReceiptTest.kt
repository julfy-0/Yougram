package app.yougram.feature.chat

import app.yougram.feature.chat.data.DeliveryState
import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.ui.ChatUiState
import app.yougram.feature.chat.ui.isRead
import app.yougram.feature.chat.ui.withOutboxRead
import org.junit.Assert.*
import org.junit.Test

class MessageReceiptTest {
    private val sent = MessageItem(54L, 123L, "ok", true, 600)

    @Test fun historyLoadedAfterReadUpdateUsesOutboxBoundary() {
        val chat = ChatUiState(lastReadOutboxId = 54L)
        assertTrue(chat.isRead(sent))
        assertTrue(chat.isRead(sent.copy(id = 5L)))
        assertFalse(chat.isRead(sent.copy(id = 55L)))
        assertFalse(chat.isRead(sent.copy(id = 0L)))
        assertFalse(chat.isRead(sent.copy(isOutgoing = false)))
    }

    @Test fun explicitReadReceiptIsKeptWhenBoundaryUnavailable() {
        assertTrue(ChatUiState(readAt = mapOf(54L to 12)).isRead(sent))
        assertFalse(ChatUiState(readAt = mapOf(54L to 0)).isRead(sent))
    }

    @Test fun liveUpdateDoesNotRequireRecordingReadTimes() {
        val chat = ChatUiState(messages = listOf(sent)).withOutboxRead(sent.id, 0)
        assertTrue(chat.isRead(sent))
        assertTrue(chat.readAt.isEmpty())
        assertSame(chat, chat.withOutboxRead(20L, 123))
    }

    @Test fun onlyNewOutgoingMessagesGetTheActualReadTime() {
        val chat = ChatUiState(lastReadOutboxId = 10L, messages = listOf(
            sent, sent.copy(id = 3), sent.copy(id = 48, isOutgoing = false),
        )).withOutboxRead(55, 124)
        assertEquals(mapOf(54L to 124), chat.readAt)
    }

    @Test fun unsentMessageNeverShowsReadTicks() {
        val chat = ChatUiState(lastReadOutboxId = 999L, readAt = mapOf(54L to 10))
        assertFalse(chat.isRead(sent.copy(delivery = DeliveryState.Sending)))
        assertFalse(chat.isRead(sent.copy(delivery = DeliveryState.Failed)))
    }
}
