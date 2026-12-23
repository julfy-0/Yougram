package app.yougram.feature.chat.data

import dev.g000sha256.tdl.dto.*

enum class TextEffect { Bold, Italic, Underline, Strike, Code, Quote, ExpandableQuote }
data class MessageFormat(val start: Int, val end: Int, val effect: TextEffect) {
    val quote get() = effect == TextEffect.Quote || effect == TextEffect.ExpandableQuote
}

internal fun FormattedText?.messageFormats(): List<MessageFormat> {
    if (this == null) return emptyList()
    return entities.orEmpty().filterNotNull().mapNotNull { entity ->
        val start = entity.offset
        if (start !in text.indices || entity.length !in 1..(text.length - start)) return@mapNotNull null
        val kind = when (entity.type) {
            is TextEntityTypeBold -> TextEffect.Bold
            is TextEntityTypeItalic -> TextEffect.Italic
            is TextEntityTypeUnderline -> TextEffect.Underline
            is TextEntityTypeStrikethrough -> TextEffect.Strike
            is TextEntityTypeCode, is TextEntityTypePre, is TextEntityTypePreCode -> TextEffect.Code
            is TextEntityTypeBlockQuote -> TextEffect.Quote
            is TextEntityTypeExpandableBlockQuote -> TextEffect.ExpandableQuote
            else -> return@mapNotNull null
        }
        MessageFormat(start, start + entity.length, kind)
    }
}
