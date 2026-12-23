package app.yougram.feature.main.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Test

class NavTest {
    @Test fun navigationStaysCompactAndLeavesRoomForCreate() {
        for (screen in listOf(280, 320, 350, 360, 384, 390, 411, 600)) {
            val width = screen.dp - 24.dp - 58.dp - 8.dp
            val room = navLabelRoom(width, 4)
            val label = if (room > 0.dp) room + LabelGap else 0.dp
            val slot = navSlot(width, 4)
            val tabs = slot * 4 + TabInset * 2 + label
            assertTrue(tabs <= width)
            assertTrue(tabs + 66.dp <= 330.dp)
            assertTrue(slot >= 44.dp)
            assertEquals(if (screen >= 360) 74.dp else 0.dp, room)
        }
    }

    @Test fun foldFollowsUserScrollAndResetsOnDirectionChange() {
        val fold = NavFold(40f)
        fun scroll(y: Float) = fold.onPostScroll(Offset(0f, y), Offset.Zero, NestedScrollSource.UserInput)
        scroll(-20f)
        assertEquals(0.5f, fold.shrink, 0.001f)
        scroll(5f)
        scroll(-20f)
        assertFalse(fold.folded)
        scroll(-20f)
        assertTrue(fold.folded)
        fold.onPostScroll(Offset(0f, 60f), Offset.Zero, NestedScrollSource.SideEffect)
        assertTrue(fold.folded)
        scroll(40f)
        assertFalse(fold.folded)
        scroll(-40f)
        fold.expand()
        assertFalse(fold.folded)
    }
}
