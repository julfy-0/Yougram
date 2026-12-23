package app.yougram.core.ui

import app.yougram.core.ui.component.labelOffsetPx
import org.junit.Assert.assertEquals
import org.junit.Test

class LabelAlignmentTest {
    @Test fun centersCapHeightAtDifferentDensities() {
        assertEquals(2, labelOffsetPx(16, 12, 12, 16f))
        assertEquals(3, labelOffsetPx(32, 24, 24, 32f))
        assertEquals(4, labelOffsetPx(56, 38, 38, 40f))
    }

    @Test fun leavesParagraphsMissingAndAlreadyCenteredBaselinesAlone() {
        assertEquals(0, labelOffsetPx(36, 12, 30, 16f))
        assertEquals(0, labelOffsetPx(18, Int.MIN_VALUE, Int.MIN_VALUE, 16f))
        assertEquals(0, labelOffsetPx(24, 19, 19, 20f))
    }

    @Test fun descendersChangeVisibleCenterWithoutMovingTheWholeLine() {
        assertEquals(0, labelOffsetPx(32, 24, 24, 32f, 8f))
        assertEquals(3, labelOffsetPx(32, 24, 24, 32f, 11f))
    }

    @Test fun tallContainerDoesNotMoveTextAcrossItsHeight() {
        assertEquals(2, labelOffsetPx(96, 12, 12, 16f))
    }
}
