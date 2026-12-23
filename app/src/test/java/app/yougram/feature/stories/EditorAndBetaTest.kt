package app.yougram.feature.stories

import app.yougram.feature.update.*
import app.yougram.feature.stories.ui.*
import org.junit.Assert.*
import org.junit.Test

class EditorAndBetaTest {
    @Test fun onlyExactActiveHandlesAreEligible() {
        assertEquals(Tester(5,"slimus_minus"), betaTester(5, listOf("other","DexuZu")))
        assertEquals(Tester(6,"dexuzu"), betaTester(6, listOf("SLIMUS_MINUS")))
        assertNull(betaTester(0, listOf("dexuzu")))
        assertNull(betaTester(9, listOf("dexuzu2","slimus_minus_","@dexuzu")))
        assertNull(betaTester(5, emptyList()))
    }

    @Test fun betaNamesCannotSmuggleAnExtensionOrWrongAbi() {
        assertEquals(85, betaCode("Yougram-1.6.0-85-arm64.apk"))
        assertEquals(86, betaCode("Yougram-beta-86-arm64.apk"))
        for (bad in listOf("Yougram-beta-86-arm64.apk.zip","Yougram-beta-86-x86.apk","../Yougram-beta-86-arm64.apk",
            "Yougram-beta-0-arm64.apk","Yougram-beta-123456789123456789-arm64.apk")) assertNull(betaCode(bad))
    }

    @Test fun longVideosOpenOnAShortClipAndCoverStaysInsideTrim() {
        val media = PreparedMedia("",true,190000L,1920,1080,0,0)
        val edit = media.initialEdits()
        assertEquals(60000L, edit.duration)
        val tail = edit.trim(161000,190000,media.durationMs)
        assertEquals(161000L, tail.coverMs)
        assertEquals(29000L, tail.duration)
        val shorter = tail.copy(coverMs=180000L).trim(161000,166000,190000)
        assertEquals(165999,shorter.coverMs)
        assertTrue(storyDurationAllowed(edit.trim(4000,165000,190000).duration))
        assertTrue(storyDurationAllowed(edit.trim(190000,190000,190000).duration))
    }

    @Test fun fillRotatedLandscapeAndKeepUndoAtomic() {
        val media = PreparedMedia("",true,3000L,1920,1080,0,0)
        val history = StoryHistory(media.initialEdits())
        val initial = history.edit
        assertEquals(1f, media.frame(initial.copy(turns = 1)).fillZoom, .001f)
        repeat(5) { history.set(initial.copy(crop = StoryCrop(1f+it*.1f)), "crop") }
        val scaled = history.edit
        history.undo()
        assertEquals(initial, history.edit)
        history.redo()
        assertEquals(scaled, history.edit)
        history.undo()
        history.set(initial.copy(muted=true))
        assertFalse(history.hasRedo)
    }

    @Test fun cannotPanLandscapeVideoOffTheCanvas() {
        val media = PreparedMedia("", true, 5000L, 1920, 1080, 0, 0)
        val edit = media.initialEdits()
        assertEquals(StoryCrop(2f, .5f, 0f), media.panZoom(edit, 2f, 4f, 3f))
        val rotated = media.panZoom(edit.copy(turns = 1), 2f, 4f, 3f)
        assertEquals(StoryCrop(2f, .5f, .5f), rotated)
        assertEquals(StoryCrop(), media.panZoom(edit.copy(crop = rotated), .5f, 0f, 0f))
    }

    @Test fun storyLinksAreHttpsWithAHost() {
        assertTrue(validStoryLink("https://t.me/yougram"))
        assertFalse(validStoryLink("javascript:alert(1)"))
        assertFalse(validStoryLink("https://a@b.com"))
        assertFalse(validStoryLink("https://"))
    }
}
