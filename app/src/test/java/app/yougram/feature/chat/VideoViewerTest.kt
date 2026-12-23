package app.yougram.feature.chat

import androidx.compose.ui.graphics.Color
import app.yougram.core.ui.theme.contrast
import app.yougram.feature.chat.data.MediaItem
import app.yougram.feature.chat.data.MediaKind
import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.ui.*
import org.junit.Assert.*
import org.junit.Test

class VideoViewerTest {
    private val video = MediaItem(MediaKind.VIDEO, 15, null, 640, 480, "", "video/mp4", 12L, null, allowSave = true)
    private val photo = video.copy(kind = MediaKind.PHOTO, fileId = 16, mimeType = "image/jpeg")

    @Test fun controlsUseVideoHueAndRetainContrast() {
        val fallback = Color(0xff4488ff)
        val warm = videoPalette(Color(0xff673a10), fallback)
        val cool = videoPalette(Color(0xff003388), fallback)
        for (color in listOf(warm.accent, warm.container)) assertTrue(color.red > color.blue)
        for (color in listOf(cool.accent, cool.container)) assertTrue(color.blue > color.red)
        for (seed in listOf(Color.Red, Color.Green, Color.Blue, Color.Yellow, Color.Cyan, Color.Magenta, Color.Black)) {
            val palette = videoPalette(seed, fallback)
            assertTrue(contrast(palette.accent, palette.ink) >= 7f)
            assertTrue(contrast(palette.container, Color.White) >= 5f)
        }
    }

    @Test fun missingOrNeutralFramesKeepThemeHue() {
        val fallback = Color(0xff4488ff)
        val themed = videoPalette(null, fallback)
        for (seed in listOf(Color.Black, Color.White, Color.Gray, Color(0xff121215))) {
            assertEquals(themed, videoPalette(seed, fallback))
        }
        assertTrue(themed.accent.blue > themed.accent.red)
    }

    @Test fun onlyOuterZonesSeek() {
        for (width in listOf(400, 1080)) {
            assertEquals(-10, videoSeekSeconds(width * .30f, width))
            assertEquals(0, videoSeekSeconds(width * .31f, width))
            assertEquals(0, videoSeekSeconds(width * .5f, width))
            assertEquals(0, videoSeekSeconds(width * .69f, width))
            assertEquals(10, videoSeekSeconds(width * .70f, width))
        }
    }

    @Test fun saveAllStaysWithinCurrentAlbumEvenIfFileIsRepeated() {
        val message = MessageItem(1, 1, "", false, 1, video)
        val gallery = ChatGallery(listOf(
            GalleryPage(video, message, 1, 1),
            GalleryPage(photo, message.copy(id = 2), 1, 2),
            GalleryPage(video, message.copy(id = 2), 2, 2),
            GalleryPage(photo, message.copy(id = 3), 1, 1),
        ), 2)
        assertEquals(listOf(photo, video), gallery.savableAlbum(2))
        assertEquals(listOf(video), gallery.savableAlbum(0))
    }

    @Test fun protectedOrEphemeralAttachmentsCannotBeExported() {
        val message = MessageItem(1, 1, "", false, 1, video)
        for (restricted in listOf(video.copy(allowSave = false), video.copy(locked = true), video.copy(ephemeral = true))) {
            val gallery = ChatGallery(listOf(
                GalleryPage(restricted, message, 1, 2), GalleryPage(photo, message, 2, 2),
            ), 0)
            assertTrue(gallery.savableAlbum(0).isEmpty())
            assertEquals(listOf(photo), gallery.savableAlbum(1))
        }
    }
}
