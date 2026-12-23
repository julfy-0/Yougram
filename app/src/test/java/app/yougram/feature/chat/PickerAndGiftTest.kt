package app.yougram.feature.chat

import app.yougram.feature.chat.data.SearchChatHit
import app.yougram.feature.chat.data.canPurchaseGift
import app.yougram.feature.chat.search.ui.GlobalSearchState
import app.yougram.feature.chat.search.ui.filtered
import app.yougram.feature.chat.ui.EmojiEntry
import app.yougram.feature.chat.ui.addRecentEmoji
import app.yougram.feature.chat.ui.recentEmojis
import org.junit.Assert.*
import org.junit.Test

class PickerAndGiftTest {
    @Test fun recentEmojiKeepsTwoPremiumPacksWithTheSameFallback() {
        var history = emptyList<EmojiEntry>()
        val plain = EmojiEntry("😃")
        val first = EmojiEntry("😃", 123L)
        val second = EmojiEntry("😃", 456L)
        for (item in listOf(plain, first, second, first)) history = recentEmojis(addRecentEmoji(history, item))
        assertEquals(listOf(first, second, plain), history)
    }

    @Test fun historyIsBoundedAndSkipsBrokenRows() {
        val history = recentEmojis("broken\n0:\n" + (1..55).joinToString("\n") { "$it:👍🏽" })
        assertEquals(40, history.size)
        assertEquals(EmojiEntry("👍🏽", 1L), history.first())
    }

    @Test fun giftPriceAndBothPurchaseLimitsAreChecked() {
        assertTrue(canPurchaseGift(100L, null, null))
        assertTrue(canPurchaseGift(1L, 1, 1))
        assertFalse(canPurchaseGift(0L, 1, 1))
        assertFalse(canPurchaseGift(1L, null, 0))
        assertFalse(canPurchaseGift(1L, 0, null))
    }

    @Test fun filtersDoNotBringBackHiddenChatsOrPaginateOtherTabs() {
        val visible = SearchChatHit(10L, "1", "", null)
        val hidden = SearchChatHit(20L, "2", "", null)
        val results = GlobalSearchState(chats = listOf(visible, hidden), contacts = listOf(hidden),
            global = listOf(hidden), canLoadMore = true, loadingMessages = true).withoutHidden(setOf(20L))
        assertEquals(listOf(visible), results.filtered(1).chats)
        assertTrue(results.filtered(2).isEmpty)
        assertTrue(results.filtered(3).isEmpty)
        assertFalse(results.filtered(1).canLoadMore)
        assertTrue(results.filtered(4).canLoadMore)
    }
}
