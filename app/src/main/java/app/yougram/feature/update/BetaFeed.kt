package app.yougram.feature.update

import app.yougram.core.telegram.getOrThrow
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.ChatTypePrivate
import dev.g000sha256.tdl.dto.MessageDocument
import dev.g000sha256.tdl.dto.SearchMessagesFilterDocument
import java.io.File
import kotlinx.coroutines.withTimeout

internal data class Tester(val id: Long, val peer: String)
internal data class BetaBuild(val code: Int, val size: Long, val fileId: Int, val name: String, val peerId: Long)
private val betaApk = Regex("""Yougram-(?:beta|[0-9]+(?:\.[0-9]+){1,3})-([1-9][0-9]{0,8})-arm64\.apk""", RegexOption.IGNORE_CASE)

internal fun betaTester(id: Long, usernames: List<String>): Tester? {
    if (id <= 0) return null
    val names = usernames.map { it.lowercase() }
    return when {
        "dexuzu" in names -> Tester(id, "slimus_minus")
        "slimus_minus" in names -> Tester(id, "dexuzu")
        else -> null
    }
}

internal fun betaCode(name: String): Int? = betaApk.matchEntire(name)?.groupValues?.get(1)?.toIntOrNull()

// Use the authenticated Telegram session. Neither the stable manifest nor the website receives account data.
internal class BetaFeed(private val client: TdlClient) {
    suspend fun tester(): Tester? = client.getMe().getOrThrow().let {
        betaTester(it.id, it.usernames?.activeUsernames?.toList().orEmpty())
    }

    private suspend fun peer(tester: Tester): Long {
        check(tester == tester())
        val chat = client.searchPublicChat(tester.peer).getOrThrow()
        val user = (chat.type as? ChatTypePrivate)?.userId ?: error("private chat")
        check(user != tester.id && user == chat.id)
        check(client.getUser(user).getOrThrow().usernames?.activeUsernames?.any { it.equals(tester.peer, true) } == true)
        return chat.id
    }

    suspend fun latest(tester: Tester, installed: Int): BetaBuild? = withTimeout(25_000) {
        val chat = peer(tester)
        val found = client.searchChatMessages(chatId = chat, topicId = null, query = "Yougram", senderId = null,
            fromMessageId = 0L, offset = 0, limit = 100, filter = SearchMessagesFilterDocument()).getOrThrow()
        found.messages.orEmpty().filterNotNull().mapNotNull { msg ->
            if (msg.chatId != chat || msg.sendingState != null) return@mapNotNull null
            val doc = (msg.content as? MessageDocument)?.document ?: return@mapNotNull null
            val code = betaCode(doc.fileName) ?: return@mapNotNull null
            val size = doc.document.size
            if (code <= installed || size !in 1..300_000_000L) return@mapNotNull null
            BetaBuild(code, size, doc.document.id, doc.fileName, chat)
        }.maxByOrNull { it.code }
    }

    suspend fun download(tester: Tester, build: BetaBuild): File = withTimeout(300_000) {
        check(build.peerId == peer(tester))
        val data = client.downloadFile(fileId = build.fileId, priority = 16, offset = 0L, limit = 0L, synchronous = true).getOrThrow()
        check(data.id == build.fileId && data.local.isDownloadingCompleted && tester == tester())
        File(data.local.path).also { check(it.isFile && it.length() == build.size) }
    }
}
