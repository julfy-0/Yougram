package app.yougram.feature.chat

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import app.yougram.core.ui.component.CustomEmojiSpan
import app.yougram.feature.chat.data.ChatRepository.MentionCandidate
import app.yougram.feature.chat.data.MentionSpan
import app.yougram.feature.chat.ui.ChatDraft
import app.yougram.feature.chat.ui.MentionToken
import app.yougram.feature.chat.ui.mentionAt
import app.yougram.feature.chat.ui.trimmedMentions
import org.junit.Assert.*
import org.junit.Test

class MentionTest {
    private val bot = MentionCandidate(19, "Бот", "demo_bot", null)
    private val member = MentionCandidate(20, "Аня", null, null)

    private fun token(text: String) = mentionAt(TextFieldValue(text, TextRange(text.length)))

    @Test fun queriesFollowTheCaret() {
        assertEquals(MentionToken(0, 1, ""), token("@"))
        assertEquals(MentionToken(4, 8, "Ан_"), token("да, @Ан_"))
        assertEquals("A1", token("да\n@A1")?.query)
        for (invalid in listOf("a@b", "https://t.me/@a", "@@bot", "/start@bot", "@bot ", "@bot.", "text")) {
            assertNull(invalid, token(invalid))
        }
        assertNull(mentionAt(TextFieldValue("@abc", TextRange(2, 4))))
    }

    @Test fun replaceOnlyActiveTokenAndKeepPunctuation() {
        val draft = ChatDraft()
        draft.update(TextFieldValue("да @old, ещё @other", TextRange(5)))
        assertEquals("o", draft.token?.query)
        draft.selectMention(draft.token!!, bot)
        assertEquals("да @demo_bot, ещё @other", draft.text)
        assertEquals(draft.text.indexOf(','), draft.fieldValue.selection.start)
        assertNull(draft.token)
        assertTrue(draft.mentions.isEmpty())
    }

    @Test fun pickingDoesNotDuplicateSpacesOrSendAnything() {
        val draft = ChatDraft()
        draft.update(TextFieldValue("@demo текст", TextRange(5)))
        draft.selectMention(draft.token!!, bot)
        assertEquals("@demo_bot текст", draft.text)
        assertEquals(10, draft.fieldValue.selection.start)
        assertNull(draft.token)
    }

    @Test fun idMentionsKeepNamesakesSeparateAndShiftAfterTrim() {
        val draft = ChatDraft()
        draft.update("  😀 @")
        draft.selectMention(draft.token!!, member)
        draft.append("@")
        draft.selectMention(draft.token!!, member.copy(userId = 21))
        assertEquals("  😀 Аня Аня ", draft.text)
        assertEquals(listOf(MentionSpan(3, 3, 20), MentionSpan(7, 3, 21)), trimmedMentions(draft.text, draft.mentions))
        draft.update("  😀 Ася Аня ")
        assertEquals(listOf(MentionSpan(9, 3, 21)), draft.mentions)
        draft.replace("")
        assertTrue(draft.mentions.isEmpty())
    }

    @Test fun premiumEmojiAfterInsertionStaysAligned() {
        val draft = ChatDraft()
        draft.replace("@ 😃", listOf(CustomEmojiSpan(2, 2, 42)))
        draft.update(TextFieldValue(draft.text, TextRange(1)))
        draft.selectMention(draft.token!!, bot)
        assertEquals("@demo_bot 😃", draft.text)
        assertEquals(listOf(CustomEmojiSpan(10, 2, 42)), draft.emojis)
    }

    @Test fun staleResultCannotModifyChangedDraft() {
        val draft = ChatDraft()
        draft.update("@abc")
        val old = draft.token!!
        draft.update("@xyz")
        draft.selectMention(old, bot)
        assertEquals("@xyz", draft.text)
    }
}
