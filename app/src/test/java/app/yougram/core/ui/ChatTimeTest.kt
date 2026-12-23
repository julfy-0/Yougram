package app.yougram.core.ui

import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatTimeTest {
    private val now = Instant.parse("2026-01-01T01:00:00Z")
    private val earlier = Instant.parse("2025-12-31T23:15:00Z").epochSecond.toInt()

    @Test fun chatDateUsesLocalMidnight() {
        assertEquals("31.12.25", ChatTime.preview(earlier, now, ZoneOffset.UTC))
        assertEquals("01:15", ChatTime.preview(earlier, now, ZoneOffset.ofHours(2)))
        assertEquals("23:15", ChatTime.message(earlier, ZoneOffset.UTC))
        assertEquals("", ChatTime.preview(0, now, ZoneOffset.UTC))
    }

    @Test fun topicTimeUsesRollingDay() {
        assertEquals("23:15", ChatTime.preview(earlier, now, ZoneOffset.UTC, rollingDay = true))
        assertEquals("31.12", ChatTime.preview(earlier, now.plusSeconds(86400), ZoneOffset.UTC, rollingDay = true))
    }
}
