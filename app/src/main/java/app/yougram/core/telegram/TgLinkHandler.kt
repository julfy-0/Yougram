package app.yougram.core.telegram

import dev.g000sha256.tdl.TdlClient

sealed interface TgLinkResult {
    data class OpenProfile(val userId: Long) : TgLinkResult
    data class OpenChat(val chatId: Long, val messageId: Long = 0L) : TgLinkResult
    data class OpenUrl(val url: String) : TgLinkResult {
        override fun toString(): String = "[redacted]"
    }
    /** Приглашение в чат, где мы ещё не состоим: перед вступлением спрашиваем пользователя. */
    data class JoinInvite(val url: String, val title: String) : TgLinkResult {
        override fun toString(): String = "[redacted]"
    }
    /** t.me/бот/приложение или главное приложение бота: [shortName] == null — главное. */
    data class MiniApp(
        val chatId: Long,
        val botUserId: Long,
        val botName: String,
        val shortName: String?,
        val startParameter: String,
    ) : TgLinkResult {
        override fun toString(): String = "[redacted]"
    }
    data object Failed : TgLinkResult
}

/** Передай сюда сам TdlClient (поле client внутри TelegramClient). */
class TgLinkHandler(private val tdl: TdlClient) {
    // t.me, telegram.me и telegram.dog: обычные ссылки на чаты, сообщения и приглашения.
    private val tme = Regex("""^(?:https?://)?(?:(?:[a-z0-9_]+\.)?t\.me|telegram\.me|telegram\.dog)(?:/.*)?""", RegexOption.IGNORE_CASE)

    fun isTgLink(url: String) =
        tme.matches(url) || url.startsWith("tg:", ignoreCase = true)

    suspend fun resolve(url: String): TgLinkResult {
        telegramUserId(url)?.let { return TgLinkResult.OpenProfile(it) }
        return if (isTgLink(url)) tdl.resolveInternalLink(url) else TgLinkResult.OpenUrl(url)
    }
}

private val userLink = Regex("tg:(?://)?user/?[?]id=([0-9]+)(?:&.*)?", RegexOption.IGNORE_CASE)

internal fun telegramUserId(url: String): Long? =
    userLink.matchEntire(url)?.groupValues?.get(1)?.toLongOrNull()?.takeIf { it > 0 }
