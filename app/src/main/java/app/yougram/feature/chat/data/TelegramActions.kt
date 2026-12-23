package app.yougram.feature.chat.data

import app.yougram.core.telegram.getOrThrow
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.*
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class BotQuery(val name: String, val text: String)
private val botPrefix = Regex("""^@([a-zA-Z][a-zA-Z0-9_]{2,31}) (.*)$""", RegexOption.DOT_MATCHES_ALL)
internal fun inlineQuery(text: String): BotQuery? {
    if (!text.startsWith('@') || text.length > 1057) return null
    val match = botPrefix.matchEntire(text) ?: return null
    return BotQuery(match.groupValues[1].lowercase(), match.groupValues[2])
}

internal data class InlineHit(
    val queryId: Long, val id: String, val title: String, val detail: String, val preview: Int?,
)
internal data class InlinePage(val hits: List<InlineHit>, val next: String)
internal data class Viewer(val userId: Long, val at: Int)
internal data class ReceiptDetails(val viewers: List<Viewer> = emptyList(), val at: Int? = null)

internal class TelegramActions(internal val client: TdlClient) {
    private val botLock = Mutex()
    private var lastBot: Pair<String, Long>? = null

    suspend fun find(query: BotQuery, chatId: Long, offset: String): InlinePage? {
        val bot = botLock.withLock {
            lastBot?.takeIf { it.first == query.name }?.second ?: run {
                val chat = client.searchPublicChat(query.name).getOrThrow()
                val id = (chat.type as? ChatTypePrivate)?.userId ?: return null
                val type = client.getUser(id).getOrThrow().type as? UserTypeBot ?: return null
                if (!type.isInline) return null
                lastBot = query.name to id
                id
            }
        }
        // Never attach device location to an inline query.
        val page = client.getInlineQueryResults(bot, chatId, null, query.text, offset).getOrThrow()
        fun hit(id: String, title: String, detail: String = "", thumb: Thumbnail? = null) =
            InlineHit(page.inlineQueryId, id, title.ifBlank { "@${query.name}" }, detail, thumb?.file?.id)
        val hits = page.results.mapNotNull { result ->
            when (result) {
                is InlineQueryResultArticle -> hit(result.id, result.title, result.description.ifBlank { result.url }, result.thumbnail)
                is InlineQueryResultPhoto -> hit(result.id, result.title.ifBlank { "Фото" }, result.description)
                    .copy(preview = result.photo.sizes.minByOrNull { it.width }?.photo?.id)
                is InlineQueryResultAnimation -> hit(result.id, result.title.ifBlank { "GIF" }, thumb = result.animation.thumbnail)
                is InlineQueryResultVideo -> hit(result.id, result.title, result.description, result.video.thumbnail)
                is InlineQueryResultSticker -> hit(result.id, result.sticker.emoji, "Стикер", result.sticker.thumbnail)
                is InlineQueryResultAudio -> hit(result.id, result.audio.title, result.audio.performer, result.audio.albumCoverThumbnail)
                is InlineQueryResultDocument -> hit(result.id, result.title, result.description, result.document.thumbnail)
                is InlineQueryResultVoiceNote -> hit(result.id, result.title, "Голосовое сообщение")
                is InlineQueryResultGame -> hit(result.id, result.game.title, result.game.description)
                is InlineQueryResultContact -> hit(result.id, result.contact.firstName, result.contact.lastName, result.thumbnail)
                is InlineQueryResultVenue -> hit(result.id, result.venue.title, result.venue.address, result.thumbnail)
                is InlineQueryResultLocation -> hit(result.id, result.title, thumb = result.thumbnail)
                else -> null
            }
        }
        return InlinePage(hits.distinctBy { it.id }, page.nextOffset.takeUnless { it == offset }.orEmpty())
    }

    suspend fun receipts(chatId: Long, id: Long, group: Boolean): ReceiptDetails {
        val props = client.getMessageProperties(chatId, id).getOrThrow()
        if (group && props.canGetViewers) {
            val people = client.getMessageViewers(chatId, id).getOrThrow().viewers
            return ReceiptDetails(people.map { Viewer(it.userId, it.viewDate) }.sortedByDescending { it.at })
        }
        if (!group && props.canGetReadDate) {
            val date = client.getMessageReadDate(chatId, id).getOrThrow() as? MessageReadDateRead
            return ReceiptDetails(at = date?.readDate)
        }
        return ReceiptDetails()
    }

    @Volatile var mainPosition = 0
    val themes = kotlinx.coroutines.flow.MutableStateFlow<List<EmojiChatTheme>>(emptyList())
    val secrets = kotlinx.coroutines.flow.MutableStateFlow<Map<Int, SecretState>>(emptyMap())
    fun secretChanged(secret: SecretChat) {
        val state = when (secret.state) {
            is SecretChatStateReady -> SecretState.Ready
            is SecretChatStateClosed -> SecretState.Closed
            else -> SecretState.Pending
        }
        secrets.update { it + (secret.id to state) }
    }

    suspend fun privatePeer(chatId: Long): Long? {
        val type = client.getChat(chatId).getOrThrow().type as? ChatTypePrivate ?: return null
        return type.userId.takeIf { it != client.getMe().getOrThrow().id && client.getUser(it).getOrThrow().type is UserTypeRegular }
    }

    suspend fun secretId(chatId: Long): Int? {
        val type = client.getChat(chatId).getOrThrow().type as? ChatTypeSecret ?: return null
        val id = type.secretChatId
        if (id !in secrets.value) {
            val current = client.getSecretChat(id).getOrThrow()
            if (id !in secrets.value) secretChanged(current)
        }
        return id
    }

    suspend fun reorder(ids: List<Int>) {
        client.reorderChatFolders(ids.toIntArray(), mainPosition.coerceIn(0, ids.size)).getOrThrow()
    }

    suspend fun folderLinks(id: Int) = client.getChatFolderInviteLinks(id).getOrThrow().inviteLinks.toList()
    suspend fun shareable(id: Int) = client.getChatsForChatFolderInviteLink(id).getOrThrow().chatIds.toList()
    suspend fun saveLink(id: Int, url: String?, name: String, chats: LongArray) {
        require(chats.isNotEmpty())
        if (url == null) client.createChatFolderInviteLink(id, name, chats).getOrThrow()
        else client.editChatFolderInviteLink(id, url, name, chats).getOrThrow()
    }

    suspend fun revokeLink(id: Int, url: String) {
        client.deleteChatFolderInviteLink(id, url).getOrThrow()
    }
}

internal enum class SecretState { Pending, Ready, Closed }

internal fun movedFolder(ids: List<Int>, id: Int, step: Int): List<Int> {
    val index = ids.indexOf(id)
    if (index < 0 || index + step !in ids.indices) return ids
    return ids.toMutableList().apply { add(index + step, removeAt(index)) }
}
