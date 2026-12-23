package app.yougram.feature.chat.search.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.PeopleSearch
import app.yougram.feature.chat.data.SearchChatHit
import app.yougram.feature.chat.data.SearchMessageHit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SearchSection(val label: String) {
    Chats("Чаты"), Channels("Каналы"), Apps("Приложения"), Media("Медиа"),
    Contacts("Контакты"), Public("Глобально"), Messages("Сообщения");

    val people get() = this != Media && this != Messages
    val messages get() = this == Chats || this == Messages || this == Media
}

data class GlobalSearchState(
    val query: String = "",
    val chats: List<SearchChatHit> = emptyList(),
    val contacts: List<SearchChatHit> = emptyList(),
    val global: List<SearchChatHit> = emptyList(),
    val messages: List<SearchMessageHit> = emptyList(),
    val loadingPeople: Boolean = false,
    val loadingMessages: Boolean = false,
    val canLoadMore: Boolean = false,
    val error: String? = null,
    val section: SearchSection = SearchSection.Chats,
) {
    fun withoutHidden(ids: Set<Long>): GlobalSearchState = if (ids.isEmpty()) this else copy(
        chats = chats.filterNot { it.chatId in ids },
        contacts = contacts.filterNot { it.chatId in ids },
        global = global.filterNot { it.chatId in ids },
        messages = messages.filterNot { it.chatId in ids },
    )

    val isEmpty: Boolean get() = chats.isEmpty() && contacts.isEmpty() && global.isEmpty() && messages.isEmpty()
}

/** Глобальный поиск в списке чатов: чаты, контакты, публичные чаты и сообщения. */
class GlobalSearchViewModel(private val repository: ChatRepository) : ViewModel() {

    private val _state = MutableStateFlow(GlobalSearchState())
    val visibleChats = repository.listChats
    internal suspend fun frequentChannelsAndBots() = repository.frequentChannelsAndBots()
    val hiddenIds = repository.hiddenIds
    val state: StateFlow<GlobalSearchState> = _state.asStateFlow()

    private var job: Job? = null
    private var moreJob: Job? = null
    private var nextOffset = ""

    internal suspend fun thumbnail(id: Int) = repository.loadAutomaticFile(id, 8)

    fun search(query: String, section: SearchSection = SearchSection.Chats) {
        val q = query.trim()
        // Тот же запрос не повторяем, кроме случая, когда прошлая попытка закончилась ошибкой.
        if (section == _state.value.section && q == _state.value.query && _state.value.error == null) return
        job?.cancel()
        moreJob?.cancel()
        nextOffset = ""
        if (q.isEmpty() && section != SearchSection.Media) {
            _state.value = GlobalSearchState(section = section)
            return
        }
        _state.value = GlobalSearchState(query = q, section = section, loadingPeople = section.people, loadingMessages = section.messages)
        job = viewModelScope.launch {
            delay(300)
            coroutineScope {
                if (section.people) launch { runPeople(q) }
                if (section.messages) launch { runMessages(q, section) }
            }
        }
    }

    private suspend fun runPeople(q: String) {
        // Сначала быстрый локальный поиск, затем серверный: результаты появляются по мере готовности.
        // Сбой одной части не должен терять результаты другой.
        var local: PeopleSearch? = null
        var remote: PeopleSearch? = null
        var failure: Exception? = null
        try {
            local = repository.searchPeopleLocal(q)
            publishPeople(q, local, null, done = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failure = e
        }
        try {
            remote = repository.searchPeopleRemote(q)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failure = failure ?: e
        }
        publishPeople(q, local, remote, done = true)
        val err = failure
        if (err != null) {
            _state.update { if (it.query == q && it.isEmpty) it.copy(error = err.message) else it }
        }
    }

    private suspend fun publishPeople(q: String, l: PeopleSearch?, r: PeopleSearch?, done: Boolean) {
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        val chats = ((l?.chats.orEmpty()) + (r?.chats.orEmpty())).distinctBy { it.chatId }
        val chatIds = chats.map { it.chatId }.toSet()
        val contacts = l?.contacts.orEmpty().filter { it.chatId !in chatIds }.distinctBy { it.chatId }
        val taken = chatIds + contacts.map { it.chatId }
        val global = r?.global.orEmpty().filter { it.chatId !in taken }.distinctBy { it.chatId }
        _state.update {
            if (it.query != q) it
            else it.copy(chats = chats, contacts = contacts, global = global, loadingPeople = !done)
        }
    }

    private suspend fun runMessages(q: String, section: SearchSection) {
        try {
            val page = repository.searchMessages(q, mediaOnly = section == SearchSection.Media)
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            nextOffset = page.nextOffset
            _state.update {
                if (it.query != q) it
                else it.copy(messages = page.hits, loadingMessages = false, canLoadMore = page.nextOffset.isNotEmpty())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { if (it.query == q) it.copy(loadingMessages = false, canLoadMore = false, error = e.message) else it }
        }
    }

    /** Подгружает следующую страницу найденных сообщений; безопасно вызывать часто. */
    fun loadMoreMessages() {
        val s = _state.value
        if (moreJob?.isActive == true || nextOffset.isEmpty() || (s.query.isEmpty() && s.section != SearchSection.Media) || s.loadingMessages) return
        val q = s.query
        val offset = nextOffset
        moreJob = viewModelScope.launch {
            _state.update { it.copy(loadingMessages = true) }
            try {
                val page = repository.searchMessages(q, offset, mediaOnly = s.section == SearchSection.Media)
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                if (_state.value.query != q || _state.value.section != s.section) return@launch
                nextOffset = page.nextOffset.takeUnless { it == offset }.orEmpty()
                _state.update {
                    it.copy(
                        messages = (it.messages + page.hits).distinctBy { hit -> hit.chatId to hit.messageId },
                        loadingMessages = false,
                        canLoadMore = nextOffset.isNotEmpty(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loadingMessages = false, canLoadMore = false, error = e.message) }
            }
        }
    }

    companion object {
        fun factory(repository: ChatRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { GlobalSearchViewModel(repository) }
        }
    }
}