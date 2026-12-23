package app.yougram.feature.chat

import app.yougram.core.ui.component.avatarInitial
import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.ui.ChatEntry
import app.yougram.feature.chat.ui.messageWidth
import app.yougram.feature.chat.ui.messageTail
import app.yougram.feature.chat.ui.standaloneEmoji
import app.yougram.feature.chat.ui.messageScale
import app.yougram.feature.chat.ui.sameMessageRun
import app.yougram.feature.chat.ui.firstUnreadEntry
import app.yougram.feature.chat.ui.stampFits
import org.junit.Assert.*
import org.junit.Test

class ChatLayoutTest {
    @Test fun consecutiveMessagesJoinOnlyForOneSenderWithinFiveMinutes() {
        val first = MessageItem(1, 42, "hello", false, 1, senderUserId = 40)
        assertTrue(sameMessageRun(first, first.copy(id = 2, date = 301)))
        assertFalse(sameMessageRun(first, first.copy(id = 2, date = 302)))
        assertFalse(sameMessageRun(first, first.copy(senderUserId = 41)))
        assertFalse(sameMessageRun(first, first.copy(isOutgoing = true)))
        assertFalse(sameMessageRun(first, first.copy(isService = true)))
    }

    @Test fun bubbleWidthsRespectPhoneAndTabletLimits() {
        assertEquals(300, messageWidth(false, 412))
        assertEquals(340, messageWidth(true, 412))
        assertEquals(520, messageWidth(false, 1000))
        assertEquals(.85f, messageScale(320), .001f)
        assertEquals(1f, messageScale(412), .001f)
        assertEquals(1f, messageScale(740), .001f)
    }

    @Test fun onlyEmojiMessagesKeepCompoundSymbolsIntact() {
        val input = " 👨‍👩‍👧‍👦 👍🏼 🇩🇪 "
        assertEquals(listOf("👨‍👩‍👧‍👦", "👍🏼", "🇩🇪"), standaloneEmoji(input).map { input.substring(it) })
        assertTrue(standaloneEmoji("Ок 👍").isEmpty())
        assertTrue(standaloneEmoji("👍".repeat(61)).isEmpty())
    }

    @Test fun timeAndChecksHaveNonBreakingSpaceAtTheEndOfText() {
        val time = messageTail("12:45", false, false, 0, false)
        val sent = messageTail("12:45", true, false, 0, false)
        assertEquals(5, time.length)
        assertEquals(7, sent.length)
        assertTrue(sent.all { it == '\u00a0' || it == '\u2007' })
        assertTrue(messageTail("12:45", true, true, 104, false).length > sent.length)
    }

    @Test fun stampNeedsEnoughSpaceOnLastLine() {
        assertTrue(stampFits(66f, 20f, 60, 20, 6))
        assertFalse(stampFits(65.9f, 20f, 60, 20, 6))
        assertFalse(stampFits(100f, 19f, 60, 20, 6))
    }

    @Test fun avatarHandlesEmojiAndWhitespace() {
        assertEquals("Я", avatarInitial("  яна"))
        assertEquals("🌲", avatarInitial("🌲 Лес"))
        assertEquals("?", avatarInitial(" "))
    }

    @Test fun unreadDividerUsesOldestIncomingMessageAfterReadBoundary() {
        val history = (5L downTo 1L).map { id ->
            ChatEntry(id, MessageItem(id, 1, "Текст", id == 3L, 1), emptyList(), setOf(id))
        }
        assertEquals(4L, firstUnreadEntry(history, 2L))
        assertNull(firstUnreadEntry(history, 5L))
        assertNull(firstUnreadEntry(history, null))
        assertEquals(1L, firstUnreadEntry(history, 0L))
    }

    @Test fun albumHasOneUnreadDivider() {
        val album = ChatEntry(5, MessageItem(5, 1, "Альбом", false, 1), emptyList(), setOf(5L, 6L, 7L))
        assertEquals(5L, firstUnreadEntry(listOf(album), 6L))
        assertNull(firstUnreadEntry(listOf(album), 7L))
    }
}
