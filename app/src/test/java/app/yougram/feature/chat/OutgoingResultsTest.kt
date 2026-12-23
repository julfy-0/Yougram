package app.yougram.feature.chat

import app.yougram.feature.chat.data.*
import app.yougram.feature.chat.ui.ChatUiState
import app.yougram.feature.chat.ui.OutgoingResults
import app.yougram.feature.chat.ui.applySendResult
import dev.g000sha256.tdl.dto.MessageSendingStateFailed
import org.junit.Assert.*
import org.junit.Test

class OutgoingResultsTest {
    private val pending = MessageItem(11, 42, "ok", true, 600, delivery = DeliveryState.Sending, arrival = MessageArrival(11, 100))
    private val sent = pending.copy(id = 33, delivery = DeliveryState.Sent, arrival = null)
    private val success = SendResultEvent(42, pending.id, sent)
    private val failed = SendResultEvent(42, pending.id, pending.copy(delivery = DeliveryState.Failed), "failed")

    @Test fun resultBeforeTemporaryRowStillResolvesDelivery() {
        val results = OutgoingResults()
        results.record(success)
        assertEquals(sent.copy(arrival = pending.arrival), results.resolve(pending))
        assertEquals(DeliveryState.Sending, results.resolve(pending.copy(chatId = 40)).delivery)
        assertSame(sent, results.resolve(sent))
    }

    @Test fun errorCanArriveBeforeInitialHistory() {
        val results = OutgoingResults()
        results.record(failed)
        assertEquals(DeliveryState.Failed, results.resolve(pending).delivery)
    }

    @Test fun lateResultPreservesAnimationAndDoesNotDuplicateServerMessage() {
        val updated = ChatUiState(messages = listOf(pending, sent)).applySendResult(success)
        assertEquals(listOf(sent.copy(arrival = pending.arrival)), updated.messages)
        assertSame(updated, updated.applySendResult(success))
    }

    @Test fun lateAckKeepsNewerEditsAndDescendingOrder() {
        val edited = sent.copy(text = "edited")
        val state = ChatUiState(messages = listOf(sent.copy(id = 44), edited, pending, sent.copy(id = 10)))
        val rows = state.applySendResult(success).messages
        assertEquals(listOf(44L, 33L, 10L), rows.map { it.id })
        assertEquals("edited", rows[1].text)
    }

    @Test fun failureWithSameIdRemainsVisible() {
        val updated = ChatUiState(messages = listOf(pending)).applySendResult(failed)
        assertEquals(DeliveryState.Failed, updated.messages.single().delivery)
        assertEquals("failed", updated.error)
    }

    @Test fun retryCannotSilentlySpendStarsOrChangeTheReply() {
        fun retry(allowed: Boolean = true, sender: Boolean = false, quote: Boolean = false, drop: Boolean = false, stars: Long = 0) =
            MessageSendingStateFailed(dev.g000sha256.tdl.dto.Error(400, "error"), allowed, sender, quote, drop, stars, 0.0)
                .canResendUnchanged()
        assertTrue(retry())
        assertFalse(retry(allowed = false))
        assertFalse(retry(sender = true))
        assertFalse(retry(quote = true))
        assertFalse(retry(drop = true))
        assertFalse(retry(stars = 1))
    }
}
