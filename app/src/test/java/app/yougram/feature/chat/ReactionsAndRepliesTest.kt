package app.yougram.feature.chat

import app.yougram.feature.chat.data.*
import dev.g000sha256.tdl.dto.FormattedText
import dev.g000sha256.tdl.dto.InputMessageReplyToExternalMessage
import dev.g000sha256.tdl.dto.InputMessageReplyToMessage
import org.junit.Assert.*
import org.junit.Test

class ReactionsAndRepliesTest {
    @Test fun onlyHoldingAnAlreadyChosenReactionReplaysLocally() {
        val reactions = listOf(ReactionItem("❤", 1, true), ReactionItem("🔥", 2, false))
        val selected = chosenReaction(reactions, "❤️")
        assertTrue(shouldReplayReaction(true, selected))
        assertFalse(shouldReplayReaction(false, selected))
        assertFalse(shouldReplayReaction(true, chosenReaction(reactions, "🔥")))
    }

    @Test fun senderListHonorsTelegramPermissionsAndAnonymity() {
        val heart = ReactionItem("❤", 1, false, canListSenders = true)
        assertTrue(heart.mayLoadSenders(channel = false))
        assertFalse(heart.mayLoadSenders(channel = true))
        assertFalse(heart.copy(canListSenders = false).mayLoadSenders(channel = false))
        assertFalse(heart.copy(emoji = PAID_REACTION).mayLoadSenders(channel = false))
    }

    @Test fun overlappingReactorPagesKeepOrderAndStopOnRepeatedCursor() {
        val head = ReactorPage(listOf(1L, -2L), "second")
        val merged = head.append(ReactorPage(listOf(-2L, 3L), "third"))
        assertEquals(listOf(1L, -2L, 3L), merged.ids)
        assertEquals("third", merged.nextOffset)
        assertEquals("", merged.append(ReactorPage(emptyList(), "third")).nextOffset)
    }

    @Test fun addingASecondReactionDoesNotRemoveTheFirst() {
        val existing = listOf(ReactionItem("❤", 1, true), ReactionItem("🔥", 2, false))
        assertNull(chosenReaction(existing, "🔥"))
        assertEquals("❤", chosenReaction(existing, "❤️"))
        val two = existing + ReactionItem("ce:42", 1, true)
        assertEquals("ce:42", chosenReaction(two, "ce:42"))
        assertNull(chosenReaction(two, "ce:43"))
    }

    @Test fun quickReactionUsesExactSpellingFromTelegram() {
        val allowed = ReactionChoices(listOf("👍", "❤"), false)
        assertEquals("❤", pickQuickReaction("❤️", allowed))
        assertEquals(listOf("❤", "👍"), reactionStrip(allowed.items + "❤️", "❤️"))
    }

    @Test fun paidOrDisabledReactionsCannotBeSentByDoubleTap() {
        val paidOnly = ReactionChoices(listOf(PAID_REACTION), false)
        assertNull(pickQuickReaction("❤️", paidOnly))
        assertNull(pickQuickReaction("", ReactionChoices(listOf("👍"), false)))
        assertNull(pickQuickReaction(PAID_REACTION, null))
        assertNull(pickQuickReaction("🔥", ReactionChoices(emptyList(), true)))
    }

    @Test fun restrictedChatNeverSubstitutesAnotherReaction() {
        val allowed = ReactionChoices(listOf("ce:42", PAID_REACTION, "🫡", "👍"), true)
        assertNull(pickQuickReaction("❤️", allowed))
        assertNull(pickQuickReaction("🫡", null))
    }

    @Test fun customReactionMustHavePermission() {
        assertEquals("ce:42", pickQuickReaction("ce:42", ReactionChoices(listOf("👍"), true)))
        assertNull(pickQuickReaction("ce:42", ReactionChoices(listOf("👍"), false)))
        assertNull(pickQuickReaction("ce:0", ReactionChoices(emptyList(), true)))
    }

    @Test fun stripDoesNotTruncateAvailableEmoji() {
        val emojis = DefaultReactions.distinctBy(::reactionKey)
        assertTrue(emojis.size > 60)
        val strip = reactionStrip(emojis + "ce:45", emojis.last())
        assertEquals(emojis.size, strip.size)
        assertEquals(emojis.last(), strip.first())
        assertEquals(emojis.toSet(), strip.toSet())
    }

    @Test fun sameChatReplyRetainsResolvedMessageIdAndQuote() {
        val selected = MessageQuote("ответ", 3)
        val quote = selected.toInput(FormattedText("😃 ответ", emptyArray()))
        val target = ReplyRef(77L, 3L, selected)
        val reply = target.toInputReply(77L, 21L, quote) as InputMessageReplyToMessage
        assertEquals(21L, reply.messageId)
        assertEquals(quote, reply.quote)
    }

    @Test fun externalReplyRetainsSourceChat() {
        val reply = ReplyRef(77L, 3L).toInputReply(44L, 3L, null) as InputMessageReplyToExternalMessage
        assertEquals(77L, reply.chatId)
        assertEquals(3L, reply.messageId)
        assertNull(reply.quote)
    }
}
