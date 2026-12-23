package app.yougram.feature.chat

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import app.yougram.feature.chat.ui.AboveMessage
import app.yougram.feature.chat.ui.canCaptureMedia
import app.yougram.feature.chat.ui.reactionGridLimit
import app.yougram.feature.chat.ui.reactionHeaderHeight
import app.yougram.feature.chat.ui.reactionRows
import org.junit.Assert.*
import org.junit.Test

class MessageMenuLayoutTest {
    private fun place(height: Int, anchor: Int, vararg children: Int): IntArray {
        val result = IntArray(children.size)
        with(AboveMessage(anchor.dp)) {
            with(Density(1f)) { arrange(height, children, result) }
        }
        return result
    }

    @Test fun fullPostFollowsCardAndTimestampInOneScrollRange() {
        for (card in listOf(180, 320, 740)) {
            val post = 4400
            val height = card + 8 + 36 + 8 + post
            for (top in listOf(-2500, 0, 100, 692)) {
                val pos = place(height, top, card, 36, post)
                assertArrayEquals(intArrayOf(0, card + 8, card + 52), pos)
                assertEquals(height, pos.last() + post)
            }
        }
    }

    @Test fun shortBubbleRetainsPositionBelowTimeWhenPanelGrows() {
        assertArrayEquals(intArrayOf(268, 456, 500), place(700, 500, 180, 36, 58))
        assertArrayEquals(intArrayOf(128, 456, 500), place(700, 500, 320, 36, 58))
        assertArrayEquals(intArrayOf(0, 328, 372), place(700, 20, 320, 36, 58))
        assertArrayEquals(intArrayOf(270, 598, 642), place(700, 694, 320, 36, 58))
    }

    @Test fun expandedPickerLeavesRoomForActionsOnSmallScreens() {
        for (height in listOf(160, 200, 320, 480, 720, 980)) {
            val grid = reactionGridLimit(height.dp)
            assertTrue(grid >= 44.dp)
            assertTrue(height.dp - reactionHeaderHeight - grid >= 54.dp)
        }
    }

    @Test fun expandedReactionsContinueQuickRowWithoutRepeatsOrDisallowedItems() {
        val allowed = listOf("🔥", "❤", "❤️", "👍", "ce:123", "👏")
        val rows = reactionRows(listOf("👍", "👎", "❤️"), allowed, 4, false)
        assertEquals(listOf("👍", "❤️", "🔥"), rows.quick)
        assertEquals(listOf("ce:123", "👏"), rows.more)
    }

    @Test fun arrowOnlyTakesSpaceWhenNeeded() {
        val allowed = listOf("🔥", "❤️", "👍")
        assertTrue(reactionRows(allowed, allowed, 3, false).more.isEmpty())
        assertEquals(listOf("👍"), reactionRows(allowed, allowed, 3, true).more)
        assertEquals(listOf("❤️", "👍"), reactionRows(allowed, allowed, 2, false).more)
    }

    @Test fun oversizedMediaIsRenderedWithoutAHugeBitmap() {
        assertTrue(canCaptureMedia(960, 1250))
        assertFalse(canCaptureMedia(0, 100))
        assertFalse(canCaptureMedia(960, 4400))
        assertFalse(canCaptureMedia(2000, 2000))
        assertFalse(canCaptureMedia(Int.MAX_VALUE, Int.MAX_VALUE))
    }
}
