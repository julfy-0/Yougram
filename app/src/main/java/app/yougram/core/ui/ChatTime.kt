package app.yougram.core.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale

/** Неизменяемые форматы можно использовать и в списке чатов, и в сообщениях. */
internal object ChatTime {
    private val clock = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    private val day = DateTimeFormatter.ofPattern("dd.MM", Locale.ROOT)
    private val full = DateTimeFormatter.ofPattern("dd.MM.yy", Locale.ROOT)

    private fun DateTimeFormatter.localized() = withDecimalStyle(DecimalStyle.of(Locale.getDefault()))

    fun message(seconds: Int, zone: ZoneId = ZoneId.systemDefault()): String =
        clock.localized().format(Instant.ofEpochSecond(seconds.toLong()).atZone(zone))

    fun preview(
        seconds: Int,
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
        rollingDay: Boolean = false,
    ): String {
        if (seconds == 0) return ""
        val time = Instant.ofEpochSecond(seconds.toLong()).atZone(zone)
        val today = now.atZone(zone).toLocalDate()
        val format = when {
            rollingDay -> if (time.toInstant() > now.minusSeconds(86400)) clock else day
            time.toLocalDate() == today -> clock
            time.year == today.year -> day
            else -> full
        }
        return format.localized().format(time)
    }
}
