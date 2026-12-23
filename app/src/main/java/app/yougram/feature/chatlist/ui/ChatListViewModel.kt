package app.yougram.feature.chatlist.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.yougram.feature.chat.data.ChatFolderItem
import app.yougram.feature.chat.data.ChatItem
import app.yougram.feature.chat.data.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChatListViewModel(private val repository: ChatRepository) : ViewModel() {

    val chats: StateFlow<List<ChatItem>> = repository.listChats
    val hiddenIds = repository.hiddenIds
    val archivedChats = repository.archivedChats
    val folders: StateFlow<List<ChatFolderItem>> = repository.folders

    private val _selected = MutableStateFlow<Set<Long>>(emptySet())
    /** Выбранные долгим нажатием чаты; пусто — режим выбора выключен. */
    val selected: StateFlow<Set<Long>> = _selected.asStateFlow()

    fun toggleSelected(chatId: Long) = _selected.update { if (chatId in it) it - chatId else it + chatId }

    fun clearSelection() { _selected.value = emptySet() }

    private fun selectedChats() = chats.value.filter { it.id in _selected.value && it.id !in hiddenIds.value }

    private fun forSelected(action: suspend (ChatItem) -> Unit) {
        val items = selectedChats()
        clearSelection()
        viewModelScope.launch {
            items.forEach { item ->
                try {
                    action(item)
                } catch (e: Exception) {
                    _error.value = e.message
                }
            }
        }
    }

    /** Если все выбранные уже без звука — включает звук, иначе выключает. */
    fun muteSelected() {
        val mute = !selectedChats().all { it.muted }
        forSelected { repository.setMuted(it.id, mute) }
    }

    fun archiveSelected() = forSelected { repository.setChatArchived(it.id, true) }

    private val _vanishing = MutableStateFlow<Set<Long>>(emptySet())
    /** Чаты, которые прямо сейчас рассыпаются «пылью»: строка ещё в списке, но уже исчезает. */
    val vanishing: StateFlow<Set<Long>> = _vanishing.asStateFlow()

    /** Удаление с анимацией: сперва строка рассыпается, затем чат реально удаляется и список сдвигается. */
    fun deleteSelected() {
        val ids = selectedChats().map { it.id }.toSet()
        if (ids.isEmpty()) return
        clearSelection()
        _vanishing.update { it + ids }
        viewModelScope.launch {
            kotlinx.coroutines.delay(app.yougram.core.ui.DUST_VANISH_MS.toLong())
            forSelectedIds(ids) { repository.removeChat(it) }
        }
    }

    private suspend fun forSelectedIds(ids: Set<Long>, action: suspend (Long) -> Unit) {
        ids.forEach { id ->
            try {
                action(id)
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _vanishing.update { it - id }
            }
        }
    }

    /** Если все выбранные закреплены — открепляет, иначе закрепляет (в текущей папке). */
    fun pinSelected() {
        val key = _selectedFolder.value
        val pin = !selectedChats().all { (key ?: 0) in it.pinnedLists }
        forSelected { repository.setPinned(it.id, key, pin) }
    }

    /** Прочитать все непрочитанные чаты текущей вкладки («Все» или выбранной папки). */
    fun markAllRead(folder: Int?) {
        if (folder != _selectedFolder.value || (folder != null && folders.value.none { it.id == folder })) return
        val ids = chats.value.visibleUnread(folder, hiddenIds.value)
        if (ids.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.markChatsRead(ids)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    private val _selectedFolder = MutableStateFlow<Int?>(null)
    /** id выбранной папки; null — вкладка «Все». */
    val selectedFolder: StateFlow<Int?> = _selectedFolder.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    fun dismissError(message: String) { _error.compareAndSet(message, null) }
    val error: StateFlow<String?> = _error.asStateFlow()

    private val loader = ChatListLoader(
        scope = viewModelScope,
        loadPage = { repository.loadChats(folderId = it) },
        hasRows = { folder -> chats.value.any { it.inFolder(folder) && it.id !in hiddenIds.value } },
    )
    internal val listStatus = loader.status

    init {
        viewModelScope.launch {
            repository.connectionReady.collect {
                loader.request(null, refresh = true)
                _selectedFolder.value?.let { loader.request(it, refresh = true) }
            }
        }
        loadMore()
    }

    internal fun onResume(folder: Int?) = loader.refreshIfEmpty(folder)

    internal fun retry(folder: Int?) = loader.request(folder, refresh = true)

    fun selectFolder(id: Int?) {
        clearSelection()
        _selectedFolder.value = id
        loadMore()
    }

    fun setArchived(chatId: Long, archived: Boolean) {
        viewModelScope.launch {
            try {
                repository.setChatArchived(chatId, archived)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    /** Чат показан в списке: добирает его последнее сообщение, если оно ещё не пришло. */
    suspend fun previewName(key: Long) = repository.previewName(key)

    fun chatShown(chatId: Long) = repository.chatShown(chatId)

    /** Подгружает следующую порцию текущего списка чатов; безопасно вызывать часто. */
    fun loadMore(folder: Int? = _selectedFolder.value) {
        val key = folder?.takeIf { id -> folders.value.any { it.id == id } }
        loader.request(key)
    }

    companion object {
        fun factory(repository: ChatRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { ChatListViewModel(repository) }
        }
    }
}