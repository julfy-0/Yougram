package app.yougram.feature.chat

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import app.yougram.feature.chat.data.MediaItem
import app.yougram.feature.chat.data.MediaKind
import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.ui.*
import org.junit.Assert.*
import org.junit.Test

class ChatGalleryTest {
    private val photo = MediaItem(MediaKind.PHOTO, 7, null, 640, 480, "", "image/jpeg", 500L, null)
    private val video = photo.copy(kind = MediaKind.VIDEO, fileId = 8, mimeType = "video/mp4")
    private fun entry(id: Long, vararg media: MediaItem) = ChatEntry(id,
        MessageItem(id, 1, "", false, 1, media.first()), media.toList(), setOf(id))

    @Test fun orderAndIndexFollowTappedOccurrenceEvenWithDuplicateFiles() {
        val album = entry(3, photo, video, photo, photo, video)
        val gallery = chatGallery(listOf(entry(5, video), album, entry(1, photo)), album, 4, emptySet())!!
        assertEquals(listOf(1L, 3L, 3L, 3L, 3L, 3L, 5L), gallery.pages.map { it.message.id })
        assertEquals(5, gallery.start)
        assertEquals(GalleryPage(video, album.message, 5, 5), gallery.pages[gallery.start])
    }

    @Test fun ordinaryPhotosInNonAlbumMessagesOpen() {
        val a = entry(1, photo).copy(albumMedia = emptyList())
        val b = entry(2, photo).copy(albumMedia = emptyList())
        val gallery = chatGallery(listOf(b, a), b, 0, emptySet())!!
        assertEquals(1, gallery.start)
        assertEquals(1, gallery.pages[1].count)
    }

    @Test fun filtersDeletedLockedNonVisualAndUnrevealedMedia() {
        val album = entry(3, photo.copy(locked = true), photo.copy(spoiler = true), video)
        val entries = listOf(entry(5, photo), album, entry(2, photo.copy(kind = MediaKind.DOCUMENT)))
        assertNull(chatGallery(entries, album, 0, emptySet()))
        assertNull(chatGallery(entries, album, 3, emptySet()))
        assertNull(chatGallery(entries, album, 2, setOf(3L)))
        assertEquals(listOf(video), chatGallery(entries, album, 2, setOf(5L))!!.pages.map { it.media })
        assertTrue(chatGallery(entries, album, 1, emptySet())!!.pages.first().media.spoiler)
    }

    @Test fun ephemeralMediaIsIsolatedInBothDirections() {
        val single = entry(2, video.copy(ephemeral = true))
        val regular = entry(1, photo)
        val all = listOf(single, regular)
        for (tap in all) assertEquals(tap.message, chatGallery(all, tap, 0, emptySet())!!.pages.single().message)
    }

    @Test fun gridIsBoundedToFourCells() {
        assertEquals(listOf(1, 2), albumRows(3))
        assertEquals(listOf(2, 2), albumRows(10))
        for (count in 0..10) assertEquals(count.coerceAtMost(4), albumRows(count).sum())
    }

    @Test fun photoAndVideoUseSeparateAspectBounds() {
        assertEquals(.62f, mediaRatio(1, 10, false), 0f)
        assertEquals(.75f, mediaRatio(1, 10, true), 0f)
        assertEquals(1.8f, mediaRatio(30, 1, true), 0f)
        assertEquals(16f / 9f, mediaRatio(0, 0, true), 0f)
    }

    @Test fun panRespectsLetterboxAndResetsAtRest() {
        val size = IntSize(400, 800)
        val finger = Offset(1000f, -1000f)
        assertEquals(Offset.Zero, clampViewerPan(size, 2f, 1f, finger))
        val pan = clampViewerPan(size, 2f, 2f, finger)
        assertEquals(200f, pan.x, 0f)
        assertEquals(0f, pan.y, 0f)
        assertEquals(Offset(0f, -400f), clampViewerPan(size, .25f, 2f, finger))
    }
}
