package app.yougram.feature.main.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class StoryStripTest {
    private val strip = StoryStrip(heightPx = 200f)
    private val input = NestedScrollSource.UserInput

    @Test fun upwardDragOnHeaderRevealsThenCollapses() {
        strip.dragHeader(-100f)
        assertEquals(0.5f, strip.fraction, 0.001f)
        strip.release()
        assertEquals(1f, strip.fraction, 0f)
        strip.dragHeader(-100f)
        strip.release()
        assertEquals(0f, strip.fraction, 0f)
    }

    @Test fun shortPullOrBacktrackingDoesNotOpen() {
        strip.dragHeader(-40f)
        strip.release()
        assertEquals(0f, strip.fraction, 0f)
        strip.dragHeader(-125f)
        strip.dragHeader(100f)
        strip.release()
        assertEquals(0f, strip.fraction, 0f)
    }

    @Test fun listPullUsesOnlyUnconsumedVerticalDistanceAtTop() = runBlocking {
        assertEquals(Offset.Zero, strip.onPreScroll(Offset(0f, 130f), input))
        assertEquals(Offset.Zero, strip.onPostScroll(Offset(0f, 130f), Offset.Zero, input))
        assertEquals(Offset.Zero, strip.onPostScroll(Offset.Zero, Offset(100f, 160f), NestedScrollSource.SideEffect))
        assertEquals(Offset.Zero, strip.onPostScroll(Offset.Zero, Offset(100f, 0f), input))
        assertEquals(Offset(0f, 100f), strip.onPostScroll(Offset.Zero, Offset(17f, 100f), input))
        assertEquals(Velocity(0f, 500f), strip.onPreFling(Velocity(42f, 500f)))
        assertEquals(1f, strip.fraction, 0f)
        assertEquals(Offset(0f, -200f), strip.onPreScroll(Offset(5f, -320f), input))
        assertEquals(Velocity.Zero, strip.onPreFling(Velocity(0f, -300f)))
        assertEquals(0f, strip.fraction, 0f)
    }

    @Test fun tapAndDragUseSamePosition() {
        strip.toggle()
        assertEquals(1f, strip.fraction, 0f)
        strip.dragHeader(-15f)
        strip.release()
        assertEquals(1f, strip.fraction, 0f)
        strip.toggle()
        assertEquals(0f, strip.fraction, 0f)
    }
}
