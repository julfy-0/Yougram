package app.yougram.feature.chat.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import app.yougram.core.ui.component.CustomEmojiSpan
import app.yougram.feature.chat.data.ChatRepository.MentionCandidate
import app.yougram.feature.chat.data.MentionSpan

/** Чтение текста при наборе ограничено полем ввода. Смещения всегда соответствуют текущему тексту. */
internal class ChatDraft {
    var fieldValue by mutableStateOf(TextFieldValue())
        private set
    val text: String get() = fieldValue.text
    private var completedAt by mutableStateOf<Int?>(null)
    val token: MentionToken?
        get() = if (completedAt == fieldValue.selection.start) null else mentionAt(fieldValue)
    var emojis: List<CustomEmojiSpan> = emptyList()
        private set
    var mentions: List<MentionSpan> = emptyList()
        private set

    fun replace(value: String, spans: List<CustomEmojiSpan> = emptyList(), people: List<MentionSpan> = emptyList()) {
        emojis = spans
        mentions = people
        completedAt = null
        fieldValue = TextFieldValue(value, TextRange(value.length))
    }

    fun update(value: String) = update(TextFieldValue(value, TextRange(value.length)))

    fun update(value: TextFieldValue) {
        if (value.text != text || value.selection != fieldValue.selection) completedAt = null
        if (value.text != text && (emojis.isNotEmpty() || mentions.isNotEmpty())) {
            shiftSpans(changedRange(text, value.text))
        }
        fieldValue = value
    }

    fun append(value: String, emojiId: Long? = null) {
        val start = fieldValue.selection.min
        insert(start, fieldValue.selection.max, value)
        if (emojiId != null) emojis = emojis + CustomEmojiSpan(start, value.length, emojiId)
    }

    fun selectMention(token: MentionToken, user: MentionCandidate) {
        if (this.token != token) return
        val username = user.username?.takeIf { it.isNotBlank() }
        val label = if (username != null) "@$username" else user.name
        val after = text.getOrNull(token.end)
        val space = after == null || (!after.isWhitespace() && after !in ",.!?;:)]}…")
        insert(token.start, token.end, if (space) "$label " else label)
        if (username == null) mentions = mentions + MentionSpan(token.start, label.length, user.userId)
        if (after == ' ') fieldValue = fieldValue.copy(selection = TextRange(fieldValue.selection.end + 1))
        completedAt = fieldValue.selection.start
    }

    private fun insert(start: Int, end: Int, value: String) {
        completedAt = null
        val edit = DraftEdit(start, end, value.length - (end - start))
        shiftSpans(edit)
        fieldValue = TextFieldValue(text.replaceRange(start, end, value), TextRange(start + value.length))
    }

    private fun shiftSpans(edit: DraftEdit) {
        emojis = edit.shiftEmojis(emojis)
        mentions = mentions.mapNotNull { edit.shift(it.offset, it.length)?.let { off -> it.copy(offset = off) } }
    }
}

internal data class MentionToken(val start: Int, val end: Int, val query: String)

internal fun mentionAt(fieldValue: TextFieldValue): MentionToken? {
    if (!fieldValue.selection.collapsed) return null
    val text = fieldValue.text
    val cursor = fieldValue.selection.start
    var start = cursor
    while (start > 0 && text[start - 1].isMentionChar()) {
        if (cursor - start >= 64) return null
        start--
    }
    if (start == 0 || text[start - 1] != '@') return null
    val at = start - 1
    if (at > 0 && !text[at - 1].isWhitespace() && text[at - 1] !in "([«{“") return null
    var end = cursor
    while (end < text.length && text[end].isMentionChar()) end++
    return MentionToken(at, end, text.substring(start, cursor))
}

private fun Char.isMentionChar() = isLetterOrDigit() || this == '_'

private data class DraftEdit(val start: Int, val end: Int, val delta: Int) {
    fun shiftEmojis(spans: List<CustomEmojiSpan>) = spans.mapNotNull { span ->
        shift(span.offset, span.length)?.let { span.copy(offset = it) }
    }

    fun shift(offset: Int, length: Int): Int? = when {
        offset + length <= start -> offset
        offset >= end -> offset + delta
        else -> null
    }
}

/**
 * Пересчитывает позиции премиум-эмодзи в черновике после правки текста (из [old] получился [new]).
 * Изменённый участок ищется по общему началу и концу строк: эмодзи до него остаются на месте, после — сдвигаются,
 * а затронутые правкой (стёртые или разрезанные) пропадают, чтобы не уйти в отправку со сбитыми смещениями.
 */
internal fun shiftEmojis(old: String, new: String, spans: List<CustomEmojiSpan>): List<CustomEmojiSpan> {
    if (spans.isEmpty() || old == new) return spans
    return changedRange(old, new).shiftEmojis(spans)
}

private fun changedRange(old: String, new: String): DraftEdit {
    val common = minOf(old.length, new.length)
    var prefix = 0
    while (prefix < common && old[prefix] == new[prefix]) prefix++
    var suffix = 0
    while (suffix < common - prefix && old[old.length - 1 - suffix] == new[new.length - 1 - suffix]) suffix++
    return DraftEdit(prefix, old.length - suffix, new.length - old.length)
}

internal fun trimmedMentions(draft: String, spans: List<MentionSpan>): List<MentionSpan> {
    if (spans.isEmpty()) return spans
    val lead = draft.length - draft.trimStart().length
    val end = draft.trimEnd().length
    return spans.filter { it.offset >= lead && it.offset + it.length <= end }
        .map { it.copy(offset = it.offset - lead) }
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
