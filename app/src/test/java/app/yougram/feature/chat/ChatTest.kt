package app.yougram.feature.chat

import app.yougram.core.ui.component.CustomEmojiSpan
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.FileStates
import app.yougram.feature.chat.data.MediaItem
import app.yougram.feature.chat.data.MediaKind
import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.data.MessageQuote
import app.yougram.feature.chat.data.PreviewSettings
import app.yougram.feature.chat.data.PreviewSize
import app.yougram.feature.chat.data.SendSchedule
import app.yougram.feature.chat.ui.groupAlbums
import app.yougram.feature.chat.ui.shiftEmojis
import app.yougram.feature.chat.ui.trimmedEmojis
import dev.g000sha256.tdl.dto.FormattedText
import dev.g000sha256.tdl.dto.TextEntity
import dev.g000sha256.tdl.dto.TextEntityTypeBold
import dev.g000sha256.tdl.dto.TextEntityTypeTextUrl
import org.junit.Assert.*
import org.junit.Test

class ChatTest {
    @Test fun downloadProgressIsIsolated() {
        val files = FileStates()
        val first = files.observe(1)
        val second = files.observe(2)
        repeat(1000) { files.record(1, FileState(downloaded = it.toLong())) }
        assertSame(first, files.observe(1))
        assertEquals(999L, first.value.downloaded)
        assertEquals(FileState(), second.value)
    }

    @Test fun staleHistoryDoesNotEraseLocalFile() {
        val files = FileStates()
        files.record(5, FileState(path = "photo.jpg"))
        files.record(5, FileState())
        assertEquals("photo.jpg", files.observe(5).value.path)
    }

    @Test fun unchangedRowsAreReusedWhenOneMessageChanges() {
        val messages = (3000L downTo 1L).map { MessageItem(it, 1, "Текст", false, 1) }
        val cache = messages.groupAlbums().associateBy { it.key }
        val changed = messages.toMutableList()
        changed[120] = changed[120].copy(text = "Правка")
        val rows = changed.groupAlbums(cache)
        assertEquals(2999, rows.count { cache[it.key] === it })
        assertEquals("Правка", rows[120].message.text)
    }

    @Test fun albumKeepsItsKeyAndCanShrinkToOnePhoto() {
        val photo = MediaItem(MediaKind.PHOTO, 1, null, 640, 480, "", "image/jpeg", 500L, null)
        val first = MessageItem(1, 1, "", false, 1, media = photo, albumId = 8)
        val second = first.copy(id = 2, text = "Подпись", media = photo.copy(fileId = 2))
        val row = listOf(second, first).groupAlbums().single()
        assertEquals(1L, row.key)
        assertEquals("Подпись", row.message.text)
        assertEquals(listOf(1, 2), row.albumMedia.map { it.fileId })
        val single = listOf(first).groupAlbums(mapOf(row.key to row)).single()
        assertTrue(single.albumMedia.isEmpty())
        assertEquals(setOf(1L), single.ids)
    }

    @Test fun customEmojiOffsetsFollowTypingAndTrimming() {
        val spans = listOf(CustomEmojiSpan(0, 2, 45))
        val moved = shiftEmojis("😀", "  😀", spans)
        assertEquals(2, moved.single().offset)
        assertEquals(spans, trimmedEmojis("  😀 ", moved))
        assertTrue(shiftEmojis("😀", "", spans).isEmpty())
    }

    @Test fun quoteClipsFormattingUsingUtf16Offsets() {
        val source = FormattedText("Я 😀 читаю", arrayOf(
            TextEntity(0, 9, TextEntityTypeBold()),
            TextEntity(5, 5, TextEntityTypeTextUrl("https://example.com")),
        ))
        val quote = MessageQuote("читаю", 5).toInput(source)
        assertEquals(5, quote.position)
        assertEquals(0, quote.text.entities.single().offset)
        assertEquals(4, quote.text.entities.single().length)
    }

    @Test(expected = IllegalArgumentException::class)
    fun changedSourceRejectsStaleQuote() {
        MessageQuote("было", 0).toInput(FormattedText("стало", emptyArray()))
    }

    @Test fun disabledPreviewResetsMediaFlags() {
        val disabled = PreviewSettings("https://example.com", PreviewSize.Large, above = true, disabled = true).toOptions()
        assertTrue(disabled.isDisabled)
        assertTrue(disabled.url.isEmpty())
        assertFalse(disabled.showAboveText || disabled.forceLargeMedia || disabled.forceSmallMedia)
    }

    @Test fun ordinaryScheduledMessageDoesNotRepeat() {
        assertEquals(0, SendSchedule.At(123456).repeatPeriod)
    }
}
