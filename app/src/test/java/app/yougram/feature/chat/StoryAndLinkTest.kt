package app.yougram.feature.chat

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.yougram.core.ui.component.MentionPattern
import app.yougram.feature.chat.ui.linkMenuOffset
import app.yougram.feature.stories.ui.storyDurationAllowed
import app.yougram.feature.stories.ui.storyPhotoSize
import app.yougram.feature.stories.ui.StoryCrop
import app.yougram.feature.chat.data.SearchChatHit
import app.yougram.feature.chat.data.SearchKind
import app.yougram.feature.chat.search.ui.*
import org.junit.Assert.*
import org.junit.Test

class StoryAndLinkTest {
    @Test fun storyFrameFitsBothOrientationsWithoutCropping() {
        assertEquals(720 to 1280, storyPhotoSize(1080, 1920))
        assertEquals(720 to 405, storyPhotoSize(1920, 1080))
        assertEquals(720 to 720, storyPhotoSize(256, 256))
        assertEquals(1 to 1280, storyPhotoSize(1, 20000))
    }

    @Test fun panCannotRevealEmptySpaceAndResetCentersPhoto() {
        val moved = StoryCrop().move(2f, 4f, -4f)
        assertEquals(StoryCrop(2f, .5f, -.5f), moved)
        val reset = moved.move(.25f, 0f, 0f)
        assertEquals(1f, reset.zoom, 0f)
        assertEquals(0f, reset.x, 0f)
        assertEquals(0f, reset.y, 0f)
        assertEquals(4f, moved.move(9f, 0f, 0f).zoom, 0f)
    }

    @Test fun storyVideoLengthIsBoundedBeforeEncoding() {
        assertFalse(storyDurationAllowed(0))
        assertTrue(storyDurationAllowed(8_500))
        assertTrue(storyDurationAllowed(60_000))
        assertFalse(storyDurationAllowed(60_001))
    }

    @Test fun shortHandlesWorkWithoutMatchingMailOrPath() {
        val text = "😀 @pic, @A1, @yougram! abc@host.ru /start@bot t.me/@not_here @@no"
        assertEquals(listOf("pic", "A1", "yougram"), MentionPattern.findAll(text).map { it.groupValues[1] }.toList())
        assertFalse(MentionPattern.containsMatchIn("@" + "a".repeat(33)))
    }

    @Test fun tabsDoNotExposeHiddenChatsOrMixAppsWithChannels() {
        val channel = SearchChatHit(-5, "Channel", "", null, SearchKind.Channel)
        val app = SearchChatHit(10, "App", "", null, SearchKind.Bot, true)
        val bot = app.copy(chatId = 11L, hasApp = false)
        val state = GlobalSearchState(chats = listOf(app, channel), global = listOf(channel, bot, app.copy(chatId = 12L)))
            .withoutHidden(setOf(12L))
        assertEquals(listOf(channel), state.forSection(SearchSection.Channels).chats)
        assertEquals(listOf(app), state.forSection(SearchSection.Apps).chats)
        assertEquals(listOf(bot), state.forSection(SearchSection.Apps).global)
        assertTrue(state.forSection(SearchSection.Media).isEmpty)
    }

    @Test fun menuAvoidsEdgesAndFlipsAboveLastLine() {
        val size = IntSize(272, 210)
        val window = IntSize(320, 640)
        assertEquals(IntOffset(16, 36), linkMenuOffset(IntOffset(5, 20), size, window, 16))
        assertEquals(IntOffset(32, 394), linkMenuOffset(IntOffset(319, 620), size, window, 16))
    }
}
