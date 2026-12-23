package app.yougram.feature.chat.data

import app.yougram.core.i18n.tr
import app.yougram.core.telegram.getOrThrow
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.ChatFolder
import dev.g000sha256.tdl.dto.ChatFolderName
import dev.g000sha256.tdl.dto.FormattedText
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal enum class FolderRule(val title: String, val exclude: Boolean = false) {
    Contacts("Контакты"), Others("Не из контактов"), Groups("Группы"), Channels("Каналы"), Bots("Боты"),
    Muted("Без звука", true), Read("Прочитанные", true), Archived("В архиве", true),
}

internal data class FolderDraft(
    val title: String = "",
    val rules: Set<FolderRule> = emptySet(),
    val pinned: List<Long> = emptyList(),
    val included: Set<Long> = emptySet(),
    val excluded: Set<Long> = emptySet(),
    val original: ChatFolder? = null,
) {
    val shared get() = original?.isShareable == true
    val hasSources get() = included.isNotEmpty() || pinned.isNotEmpty() || rules.any { !it.exclude }
    val valid get() = hasSources && validTitle(title.trim())

    fun choose(ids: Set<Long>, include: Boolean?): FolderDraft {
        val pins = if (include == true) pinned else pinned.filterNot { it in ids }
        return copy(
            pinned = pins,
            included = if (include == true) (included + ids) - pins.toSet() else included - ids,
            excluded = if (include == false && !shared) excluded + ids else excluded - ids,
        )
    }

    fun toFolder(): ChatFolder {
        require(valid)
        val trimmed = title.trim()
        val name = original?.name?.takeIf { it.text.text == trimmed }
            ?: ChatFolderName(FormattedText(trimmed, emptyArray()), original?.name?.animateCustomEmoji ?: false)
        return ChatFolder(name, original?.icon, original?.colorId ?: -1, shared,
            pinned.toLongArray(), included.toLongArray(), excluded.toLongArray(),
            FolderRule.Muted in rules, FolderRule.Read in rules, FolderRule.Archived in rules,
            FolderRule.Contacts in rules, FolderRule.Others in rules, FolderRule.Bots in rules,
            FolderRule.Groups in rules, FolderRule.Channels in rules)
    }

    companion object {
        fun validTitle(text: String) = text.isNotBlank() && text.codePointCount(0, text.length) <= 12 &&
            text.none { it == '\n' || it == '\r' }
        fun from(folder: ChatFolder) = with(folder) {
            FolderDraft(name.text.text, buildSet {
                if (includeContacts) add(FolderRule.Contacts)
                if (includeNonContacts) add(FolderRule.Others)
                if (includeGroups) add(FolderRule.Groups)
                if (includeChannels) add(FolderRule.Channels)
                if (includeBots) add(FolderRule.Bots)
                if (excludeMuted) add(FolderRule.Muted)
                if (excludeRead) add(FolderRule.Read)
                if (excludeArchived) add(FolderRule.Archived)
            }, pinnedChatIds.toList(), includedChatIds.toSet(), excludedChatIds.toSet(), folder)
        }
    }
}

internal class ChatFolders(private val client: TdlClient) {
    private val lock = Mutex()
    suspend fun load(id: Int) = FolderDraft.from(client.getChatFolder(id).getOrThrow())

    suspend fun save(id: Int?, draft: FolderDraft) = lock.withLock {
        val folder = draft.toFolder()
        if (id == null) client.createChatFolder(folder).getOrThrow()
        else {
            check(load(id).original == draft.original) { tr("Папка изменилась. Откройте её заново.") }
            client.editChatFolder(id, folder).getOrThrow()
        }
    }

    suspend fun delete(id: Int) = lock.withLock {
        // Удаление папки никогда не должно отписывать от каналов.
        client.deleteChatFolder(id, longArrayOf()).getOrThrow()
    }

    suspend fun search(query: String): List<Long> =
        client.searchChats(query, typeFilter = null, limit = 60).getOrThrow().chatIds.toList()
}
