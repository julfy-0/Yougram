package app.yougram.feature.stories.ui

import app.yougram.core.ui.theme.sampleImageTint
import org.junit.Assert.*
import org.junit.Test

class StoryTintTest {
    @Test fun ignoresTransparentPixelsAndWeightsColourAboveNeutralBackground() {
        assertNull(sampleImageTint(intArrayOf(0x0000ff00, 0x00ffffff)))
        val red = sampleImageTint(IntArray(64) { if (it < 12) 0xffff2200.toInt() else 0xffeeeeee.toInt() })!!
        assertTrue(red.red > red.green + 0.5f)
        val blue = sampleImageTint(intArrayOf(0xff1144cc.toInt(), 0x00ff0000))!!
        assertTrue(blue.blue > blue.red && blue.blue > blue.green)
    }
}
