package app.yougram.feature.chat.ui

import app.yougram.core.ui.component.CustomEmojiSpan

/**
 * Пересчитывает позиции премиум-эмодзи в черновике после правки текста (из [old] получился [new]).
 * Изменённый участок ищется по общему началу и концу строк: эмодзи до него остаются на месте, после — сдвигаются,
 * а затронутые правкой (стёртые или разрезанные) пропадают, чтобы не уйти в отправку со сбитыми смещениями.
 */
internal fun shiftEmojis(old: String, new: String, spans: List<CustomEmojiSpan>): List<CustomEmojiSpan> {
    if (spans.isEmpty() || old == new) return spans
    val common = minOf(old.length, new.length)
    var prefix = 0
    while (prefix < common && old[prefix] == new[prefix]) prefix++
    var suffix = 0
    while (suffix < common - prefix && old[old.length - 1 - suffix] == new[new.length - 1 - suffix]) suffix++
    val oldEnd = old.length - suffix
    val delta = new.length - old.length
    return spans.mapNotNull { s ->
        when {
            s.offset + s.length <= prefix -> s
            s.offset >= oldEnd -> s.copy(offset = s.offset + delta)
            else -> null
        }
    }
}

/** Эмодзи для отправки: сообщение уходит обрезанным по краям, поэтому смещения сдвигаются на убранные пробелы в начале. */
internal fun trimmedEmojis(draft: String, spans: List<CustomEmojiSpan>): List<CustomEmojiSpan> {
    if (spans.isEmpty()) return spans
    val lead = draft.length - draft.trimStart().length
    val length = draft.trim().length
    return spans.mapNotNull { s ->
        val offset = s.offset - lead
        if (offset >= 0 && offset + s.length <= length) s.copy(offset = offset) else null
    }
}
