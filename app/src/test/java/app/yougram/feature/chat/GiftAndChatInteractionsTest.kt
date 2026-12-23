package app.yougram.feature.chat

import app.yougram.core.telegram.telegramUserId
import app.yougram.feature.chat.data.*
import app.yougram.feature.chat.search.ui.GlobalSearchState
import app.yougram.feature.chat.search.ui.discovery
import app.yougram.feature.chat.ui.activeReplyKeyboard
import org.junit.Assert.*
import org.junit.Test

class GiftAndChatInteractionsTest {
    @Test fun stoppingFlingDoesNotStartLongPressTimer() {
        var moving = true
        val guard = app.yougram.feature.chat.ui.MessageScrollGuard { moving }
        assertTrue(guard.stopsScroll(1000))
        guard.recordMovement(1050)
        moving = false
        assertTrue(guard.stopsScroll(1070))
        assertFalse(guard.stopsScroll(1400))
    }

    @Test fun keyboardSurvivesOutgoingRepliesAndHonorsRemoval() {
        val keyboard = ReplyKeyboardItem(listOf(listOf(ReplyKey("Сезоны", true))), false)
        val message = MessageItem(1, 123, "", false, 1, replyKeyboard = keyboard)
        val sent = MessageItem(2, 123, "Сезоны", true, 2)
        assertEquals(keyboard to 1L, activeReplyKeyboard(listOf(sent, message)))
        val hide = MessageItem(3, 123, "", false, 3, removesKeyboard = true)
        assertNull(activeReplyKeyboard(listOf(hide, sent, message)))
        assertEquals(keyboard to 4L, activeReplyKeyboard(listOf(message.copy(id = 4), hide, message)))
    }

    @Test fun discoveryIncludesOnlyVisibleBotsAndChannels() {
        val channel = SearchChatHit(-1, "News", "", null, SearchKind.Channel)
        val bot = SearchChatHit(2, "Bot", "", null, SearchKind.Bot)
        val privateChat = SearchChatHit(3, "User", "", null)
        val hits = GlobalSearchState(chats = listOf(channel, privateChat),
            global = listOf(channel, bot, channel.copy(chatId = -4)), canLoadMore = true)
            .withoutHidden(setOf(-4L)).discovery()
        assertEquals(listOf(channel), hits.chats)
        assertEquals(listOf(bot), hits.global)
        assertFalse(hits.canLoadMore)
    }

    @Test fun onlyExplicitUserIdsNavigateToProfiles() {
        assertEquals(123L, telegramUserId("tg://user?id=123"))
        assertEquals(123L, telegramUserId("TG:user?id=123&x=abc"))
        listOf("https://t.me/123", "tg://user?id=0", "tg://user?id=-9", "tg://user?id=12abc",
            "tg://user?id=123456789012345678901", "tg://resolve?domain=user").forEach { assertNull(telegramUserId(it)) }
    }

    @Test fun giftsWithIdenticalEmojiRetainTheirOwnModels() {
        val sticker = StickerItem(56, 512, 512, "🎁", format = StickerFmt.TGS)
        val regular = MessageCard(MessageCardKind.GIFT, "Подарок", giftSticker = sticker)
        val second = regular.copy(giftSticker = sticker.copy(fileId = 57))
        assertNotEquals(regular, second)
        assertEquals("Подарок", regular.summary)
    }
}
