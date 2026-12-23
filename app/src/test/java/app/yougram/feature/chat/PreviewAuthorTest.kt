package app.yougram.feature.chat

import app.yougram.feature.chat.data.*
import org.junit.Assert.*
import org.junit.Test

class PreviewAuthorTest {
    private val message = MessageItem(11, -42, "ok", false, 600, senderUserId = 123)

    @Test fun groupTextAndMediaShowTheSender() {
        assertEquals(PreviewAuthor.Peer(123), message.previewAuthor(true, false))
        for (caption in listOf("Фото", "Стикер", "Голосовое сообщение")) {
            val media = message.copy(text = "", summary = caption)
            assertEquals(PreviewAuthor.Peer(123), media.previewAuthor(true, false))
        }
        assertEquals(PreviewAuthor.Peer(-52), message.copy(senderUserId = null, senderChatId = -52).previewAuthor(true, false))
    }

    @Test fun privateAndChannelPreviewsDoNotRepeatTheTitle() {
        assertNull(message.previewAuthor(false, false))
        assertNull(message.copy(isOutgoing = true).previewAuthor(false, true))
        assertNull(message.copy(isService = true).previewAuthor(true, false))
        assertNull(message.copy(senderUserId = null, senderChatId = -42).previewAuthor(true, false))
        assertEquals(PreviewAuthor.Self, message.copy(isOutgoing = true).previewAuthor(true, false))
    }

    @Test fun nameFitsOnOneLineAndShorteningKeepsSurrogatePairs() {
        assertEquals("Маша Иванова", shortPreviewName(" Маша\nИванова "))
        assertEquals("123456789012😀…", shortPreviewName("123456789012😀123"))
    }
}
