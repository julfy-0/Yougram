package app.yougram.feature.chat

import app.yougram.feature.chat.data.*
import app.yougram.feature.profile.ui.giftRarity
import app.yougram.feature.splash.ui.WinterEvent
import java.time.LocalDateTime
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class GiftDesignTest {
    @Test fun snowIsOnByDefaultOnlyDuringWinterEvent() {
        val date = LocalDateTime.of(2026, 12, 24, 12, 0)
        assertTrue(WinterEvent.isInPeriod(date))
        assertTrue(WinterEvent.snowfallEnabled)
        assertTrue(WinterEvent.showSnow(date))
        assertFalse(WinterEvent.showSnow(WinterEvent.Start.minusSeconds(1)))
        assertFalse(WinterEvent.showSnow(WinterEvent.End.plusSeconds(1)))
    }

    @Test fun rarityUsesTelegramPerMille() {
        assertEquals("0.6%", giftRarity(6, Locale.US))
        assertEquals("1%", giftRarity(10, Locale.US))
        assertEquals("100%", giftRarity(1000, Locale.US))
        assertNull(giftRarity(0, Locale.US))
        assertNull(giftRarity(1001, Locale.US))
    }

    @Test fun distinctSymbolsDifferentiateOtherwiseIdenticalCards() {
        val model = StickerItem(8, 512, 512, "", format = StickerFmt.TGS)
        val symbol = StickerItem(9, 512, 512, "", format = StickerFmt.TGS)
        val bg = GiftBackdrop(0xf05f4f, 0xc43949, 0xffb7a6, 0x690009, symbol)
        val first = MessageCard(MessageCardKind.GIFT, "Heart Locket", giftSticker = model, giftBackdrop = bg)
        val second = first.copy(giftBackdrop = bg.copy(symbol = symbol.copy(fileId = 10)))
        assertNotEquals(first, second)
        assertNull(GiftBackdrop(1, 2, 3).symbol)
    }
}
