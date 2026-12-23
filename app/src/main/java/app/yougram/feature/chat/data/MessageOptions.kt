package app.yougram.feature.chat.data

import dev.g000sha256.tdl.dto.FormattedText
import dev.g000sha256.tdl.dto.InputTextQuote
import dev.g000sha256.tdl.dto.InputMessageReplyTo
import dev.g000sha256.tdl.dto.InputMessageReplyToMessage
import dev.g000sha256.tdl.dto.InputMessageReplyToExternalMessage
import dev.g000sha256.tdl.dto.LinkPreviewOptions
import dev.g000sha256.tdl.dto.TextEntity
import dev.g000sha256.tdl.dto.TextEntityTypeBold
import dev.g000sha256.tdl.dto.TextEntityTypeCustomEmoji
import dev.g000sha256.tdl.dto.TextEntityTypeDateTime
import dev.g000sha256.tdl.dto.TextEntityTypeItalic
import dev.g000sha256.tdl.dto.TextEntityTypeSpoiler
import dev.g000sha256.tdl.dto.TextEntityTypeStrikethrough
import dev.g000sha256.tdl.dto.TextEntityTypeUnderline

data class ReactionChoices(val items: List<String>, val customSets: Boolean)

enum class PreviewSize { Auto, Small, Large }

data class PreviewSettings(
    val url: String,
    val size: PreviewSize = PreviewSize.Auto,
    val above: Boolean = false,
    val disabled: Boolean = false,
) {
    override fun toString(): String = "[redacted]"

    internal fun toOptions() = LinkPreviewOptions(
        isDisabled = disabled,
        url = if (disabled) "" else url,
        forceSmallMedia = !disabled && size == PreviewSize.Small,
        forceLargeMedia = !disabled && size == PreviewSize.Large,
        showAboveText = !disabled && above,
    )
}

data class MessageQuote(val text: String, val offset: Int) {
    override fun toString(): String = "[redacted]"

    // TDLib и Compose используют смещения в кодовых единицах UTF-16.
    internal fun toInput(original: FormattedText): InputTextQuote {
        require(text.isNotBlank() && original.text.startsWith(text, offset)) {
            "Сообщение изменилось. Выберите цитату заново"
        }
        val end = offset + text.length
        val entities = original.entities.mapNotNull { entity ->
            val start = maxOf(offset, entity.offset)
            val stop = minOf(end, entity.offset + entity.length)
            if (start >= stop) return@mapNotNull null
            when (val type = entity.type) {
                is TextEntityTypeBold, is TextEntityTypeItalic, is TextEntityTypeUnderline,
                is TextEntityTypeStrikethrough, is TextEntityTypeSpoiler, is TextEntityTypeCustomEmoji,
                is TextEntityTypeDateTime -> TextEntity(start - offset, stop - start, type)
                else -> null
            }
        }
        return InputTextQuote(FormattedText(text, entities.toTypedArray()), offset)
    }
}

internal fun ReplyRef.toInputReply(destination: Long, resolvedId: Long, inputQuote: InputTextQuote?): InputMessageReplyTo =
    if (chatId == destination) InputMessageReplyToMessage(resolvedId, inputQuote, 0, "")
    else InputMessageReplyToExternalMessage(chatId, resolvedId, inputQuote, 0, "")
