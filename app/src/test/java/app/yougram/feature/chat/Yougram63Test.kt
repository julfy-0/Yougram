package app.yougram.feature.chat

import androidx.compose.ui.text.AnnotatedString
import app.yougram.feature.chat.data.*
import app.yougram.feature.chat.ui.chatDay
import app.yougram.feature.chat.ui.formatted
import app.yougram.feature.chat.ui.groupAlbums
import dev.g000sha256.tdl.dto.*
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.*
import org.junit.Test

class Yougram63Test {
    @Test fun folderPreservesPinsAndServerMetadata() {
        val folder = ChatFolder(ChatFolderName(FormattedText("Дома", emptyArray()), true), ChatFolderIcon("Home"),
            2, false, longArrayOf(21, 17), longArrayOf(10), longArrayOf(8),
            true, false, true, true, false, false, false, true)
        val draft = FolderDraft.from(folder)
        assertEquals(folder, draft.toFolder())
        val changed = draft.choose(setOf(17, 8), true).toFolder()
        assertArrayEquals(longArrayOf(21, 17), changed.pinnedChatIds)
        assertEquals(setOf(10L, 8L), changed.includedChatIds.toSet())
        assertTrue(changed.excludedChatIds.isEmpty())
        assertEquals(folder.name, changed.name)
        assertEquals(2, changed.colorId)
    }

    @Test fun folderExclusionsAreMutuallyExclusive() {
        val draft = FolderDraft("Чаты", setOf(FolderRule.Groups), listOf(2L), setOf(3L))
        val removed = draft.choose(setOf(2L, 3L), false)
        assertTrue(removed.pinned.isEmpty() && removed.included.isEmpty())
        assertEquals(setOf(2L, 3L), removed.excluded)
        assertEquals(setOf(3L), removed.choose(setOf(2L), null).excluded)
    }

    @Test fun sharedFolderRemovalDoesNotIntroduceExclusions() {
        val original = ChatFolder(ChatFolderName(FormattedText("Дом", emptyArray()), false), null, -1, true,
            longArrayOf(9), longArrayOf(12), longArrayOf(), false, false, false, false, false, false, false, false)
        val result = FolderDraft.from(original).choose(setOf(9L), false).toFolder()
        assertTrue(result.isShareable && result.pinnedChatIds.isEmpty() && result.excludedChatIds.isEmpty())
        assertArrayEquals(longArrayOf(12), result.includedChatIds)
    }

    @Test fun folderValidationUsesCharactersAndRequiresSources() {
        assertTrue(FolderDraft.validTitle("💬".repeat(12)))
        assertFalse(FolderDraft.validTitle("💬".repeat(13)))
        assertFalse(FolderDraft.validTitle("x\ny"))
        assertFalse(FolderDraft("   ", setOf(FolderRule.Bots)).valid)
        assertFalse(FolderDraft("Дом", setOf(FolderRule.Muted)).valid)
        assertTrue(FolderDraft("Дом", setOf(FolderRule.Channels)).valid)
    }

    @Test fun localDayHonorsDaylightSaving() {
        val berlin = ZoneId.of("Europe/Berlin")
        fun seconds(day: String) = chatDay(LocalDate.parse(day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), berlin)
            .let { it.last - it.first + 1 }
        assertEquals(23 * 3600, seconds("2026-03-29"))
        assertEquals(25 * 3600, seconds("2026-10-25"))
    }

    @Test fun pickerDateIsNotShiftedToPreviousDayWestOfUtc() {
        val day = LocalDate.of(2026, 12, 16)
        val zone = ZoneId.of("America/New_York")
        val range = chatDay(day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), zone)
        assertEquals(day.atStartOfDay(zone).toEpochSecond(), range.first.toLong())
        assertEquals(day.plusDays(1).atStartOfDay(zone).toEpochSecond() - 1, range.last.toLong())
    }

    @Test fun acknowledgedBubbleKeepsKeyAndUsesServerIdForActions() {
        val live = MessageItem(11, 42, "ok", true, 10, arrival = MessageArrival(11, 100))
        val before = listOf(live).groupAlbums().single()
        val after = listOf(live.copy(id = 22)).groupAlbums(mapOf(before.key to before)).single()
        assertEquals(before.key, after.key)
        assertEquals(setOf(22L), after.ids)
        assertEquals(22L, after.message.id)
        assertTrue(after.arrival!!.isRecent(201))
        assertFalse(after.arrival!!.isRecent(1_000_000_100))
        assertNull(listOf(live.copy(arrival = null)).groupAlbums().single().arrival)
    }

    @Test fun nestedFormattingKeepsEmojiOffsetsAndDiscardsMalformedEntities() {
        val text = "💬 Текст"
        val entities = arrayOf(
            TextEntity(3, 5, TextEntityTypeBold()),
            TextEntity(0, text.length, TextEntityTypeExpandableBlockQuote()),
            TextEntity(1, Int.MAX_VALUE, TextEntityTypeItalic()),
        )
        val spans = FormattedText(text, entities).messageFormats()
        assertEquals(2, spans.size)
        assertTrue(spans[1].quote)
        val formatted = AnnotatedString(text).formatted(spans)
        assertEquals(text, formatted.text)
        assertEquals(3, formatted.spanStyles.single().start)
    }
}
