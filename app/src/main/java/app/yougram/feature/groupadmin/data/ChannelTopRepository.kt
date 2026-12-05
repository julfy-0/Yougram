package app.yougram.feature.groupadmin.data

import app.yougram.core.telegram.TelegramClient
import app.yougram.core.telegram.getOrThrow
import dev.g000sha256.tdl.dto.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Одна публикация или история из списка лучших в статистике канала. */
data class TopContentItem(
    val chatId: Long,
    /** Не 0 — это сообщение. */
    val messageId: Long = 0L,
    /** Не 0 — это история. */
    val storyId: Int = 0,
    val title: String,
    /** Дата публикации, сек; 0 — неизвестна. */
    val date: Int = 0,
    val views: Int,
    val forwards: Int,
    val reactions: Int,
) {
    val isStory: Boolean get() = storyId != 0
}

/**
 * Лучшие публикации и истории канала из [ChatStatisticsChannel.recentInteractions]. Все обращения к DTO — в этом файле:
 * в старых версиях TDLib поле называлось recentMessageInteractions (только сообщения) — при ошибке сборки править здесь.
 */
class ChannelTopRepository(private val telegram: TelegramClient) {
    private val client get() = telegram.client

    /** Пара списков (публикации, истории), каждый по убыванию просмотров, не длиннее [limit]. Пусто — статистики нет. */
    suspend fun top(chatId: Long, limit: Int = 10): Pair<List<TopContentItem>, List<TopContentItem>> {
        val st = client.getChatStatistics(chatId = chatId, isDark = false).getOrThrow() as? ChatStatisticsChannel
            ?: return emptyList<TopContentItem>() to emptyList()
        val all = st.recentInteractions.filterNotNull()
        val messages = all.filter { it.objectType is ChatStatisticsObjectTypeMessage }
            .sortedByDescending { it.viewCount }.take(limit)
        val stories = all.filter { it.objectType is ChatStatisticsObjectTypeStory }
            .sortedByDescending { it.viewCount }.take(limit)
        return coroutineScope {
            val m = messages.map { async { messageItem(chatId, it) } }
            val s = stories.map { async { storyItem(chatId, it) } }
            m.awaitAll() to s.awaitAll()
        }
    }

    private suspend fun messageItem(chatId: Long, info: ChatStatisticsInteractionInfo): TopContentItem {
        val id = (info.objectType as ChatStatisticsObjectTypeMessage).messageId
        val msg = runCatching { client.getMessage(chatId = chatId, messageId = id).getOrThrow() }.getOrNull()
        return TopContentItem(
            chatId, messageId = id,
            title = msg?.let { preview(it.content) } ?: "Сообщение",
            date = msg?.date ?: 0,
            views = info.viewCount, forwards = info.forwardCount, reactions = info.reactionCount,
        )
    }

    private suspend fun storyItem(chatId: Long, info: ChatStatisticsInteractionInfo): TopContentItem {
        val id = (info.objectType as ChatStatisticsObjectTypeStory).storyId
        val story = runCatching { client.getStory(storyPosterChatId = chatId, storyId = id, onlyLocal = false).getOrThrow() }.getOrNull()
        val kind = when (story?.content) {
            is StoryContentVideo -> "Видео-история"
            else -> "История"
        }
        val caption = story?.caption?.text.orEmpty().trim()
        return TopContentItem(
            chatId, storyId = id,
            title = if (caption.isEmpty()) kind else caption,
            date = story?.date ?: 0,
            views = info.viewCount, forwards = info.forwardCount, reactions = info.reactionCount,
        )
    }

    private fun preview(c: MessageContent): String {
        fun cap(t: FormattedText?, fallback: String) = t?.text.orEmpty().trim().ifEmpty { fallback }
        return when (c) {
            is MessageText -> cap(c.text, "Сообщение")
            is MessagePhoto -> cap(c.caption, "Фото")
            is MessageVideo -> cap(c.caption, "Видео")
            is MessageAnimation -> cap(c.caption, "GIF")
            is MessageDocument -> cap(c.caption, "Файл")
            is MessageAudio -> cap(c.caption, "Аудио")
            is MessageVoiceNote -> cap(c.caption, "Голосовое сообщение")
            is MessageVideoNote -> "Кружок"
            is MessagePoll -> "Опрос"
            is MessageSticker -> "Стикер"
            else -> "Сообщение"
        }
    }
}
