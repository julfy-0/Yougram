package app.yougram.feature.chat.ui

import app.yougram.core.ui.component.CustomEmojiSpan
import app.yougram.core.i18n.tr
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.yougram.core.settings.SettingsRepository
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.EditRecord
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.GifItem
import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.data.PinnedItem
import app.yougram.feature.chat.data.ReplyPreview
import app.yougram.feature.chat.data.ReplyRef
import app.yougram.feature.chat.data.ScheduledItem
import app.yougram.feature.chat.data.SendSchedule
import app.yougram.feature.chat.data.SenderInfo
import app.yougram.feature.chat.data.StickerItem
import app.yougram.feature.chat.data.StickerSetItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ChatUiState(
    val title: String = "",
    val subtitle: String = "",
    /** «печатает…» / «Имя печатает…», пока собеседник что-то делает; иначе null. */
    val typing: String? = null,
    /** Команды бота (команда без «/», описание); пусто, если чат не с ботом. */
    val botCommands: List<Pair<String, String>> = emptyList(),
    val botMenu: app.yougram.feature.chat.data.BotMenu? = null,
    val isOnline: Boolean = false,
    /** Порядок: новые сообщения в начале списка (для LazyColumn с reverseLayout). */
    val messages: List<MessageItem> = emptyList(),
    val loading: Boolean = true,
    val loadingOlder: Boolean = false,
    val error: String? = null,
    val canSendMessages: Boolean = true,
    /** Открыта тема «Избранного» с чатом-источником или скрытым автором: писать в неё нельзя, поле ввода скрыто. */
    val savedReadOnly: Boolean = false,
    val isChannel: Boolean = false,
    val isGroup: Boolean = false,
    val isSecret: Boolean = false,
    val avatarFileId: Int? = null,
    /** Можно подписаться на канал / вступить в группу. */
    val canJoin: Boolean = false,
    /** Цена одного вашего сообщения в звёздах; 0 — бесплатно. */
    val paidMessageStars: Long = 0L,
    val joining: Boolean = false,
    /** Сообщения, удалённые в Telegram, но сохранённые режимом шпиона. */
    val deletedIds: Set<Long> = emptySet(),
    /** Сообщения, которые прямо сейчас «растворяются» перед удалением (анимация). */
    val vanishingIds: Set<Long> = emptySet(),
    /** История правок: id сообщения -> прежние версии текста (от старых к новым). */
    val edits: Map<Long, List<EditRecord>> = emptyMap(),
    /** Когда собеседник прочитал исходящее сообщение (unix, сек). */
    val readAt: Map<Long, Int> = emptyMap(),
    /** Пользователи из чёрного списка — нужны фильтру «скрывать от ЧС». */
    val blockedUserIds: Set<Long> = emptySet(),
    /** Закреплённые сообщения, от новых к старым. */
    val pinned: List<PinnedItem> = emptyList(),
)

/** Состояние поиска внутри чата. */
data class ChatSearchState(
    val query: String = "",
    /** Найденные сообщения: от новых к старым. */
    val ids: List<Long> = emptyList(),
    val total: Int = 0,
    /** Позиция текущего результата в [ids]; -1, если результата нет. */
    val index: Int = -1,
    val loading: Boolean = false,
    val notFound: Boolean = false,
    val nextFrom: Long = 0L,
)

class ChatViewModel(
    private val repository: ChatRepository,
    val chatId: Long,
    private val settings: SettingsRepository,
    /** Если не 0 — после загрузки истории прокрутить к этому сообщению (переход из глобального поиска). */
    val initialMessageId: Long = 0L,
    /** Тема форума, в которой открыт чат; 0 — обычный чат. */
    val topicId: Int = 0,
    /** Ветка комментариев к посту канала в чате обсуждения; 0 — обычный чат. */
    val threadId: Long = 0L,
    /** Тема «Избранного», в которой открыт чат; 0 — все сообщения. */
    val savedTopicId: Long = 0L,
    /** Тег «Избранного» (эмодзи), по которому отфильтрована история; пусто — без фильтра. */
    val savedTag: String = "",
) : ViewModel() {

    init {
        repository.setActiveTopic(chatId, topicId)
        repository.setActiveThread(chatId, threadId)
        repository.setActiveSavedTopic(chatId, savedTopicId)
        repository.setActiveSavedTag(chatId, savedTag)
    }

    override fun onCleared() {
        if (savedTag.isNotEmpty()) repository.setActiveSavedTag(chatId, "")
        if (savedTopicId != 0L) repository.setActiveSavedTopic(chatId, 0L)
        if (topicId != 0) repository.setActiveTopic(chatId, 0)
        if (threadId != 0L) repository.setActiveThread(chatId, 0L)
        super.onCleared()
    }

    val typingWatch = settings.typingWatch

    /** Сообщения, которые открепили событием после открытия чата: начальная загрузка не должна их вернуть. */
    private val unpinnedByEvent = HashSet<Long>()

    private val typingNow = LinkedHashMap<Long, String>()
    private val typingJobs = HashMap<Long, Job>()
    private val typingNames = HashMap<Long, String>()

    private suspend fun publishTyping() {
        for (id in typingNow.keys) if (id !in typingNames) typingNames[id] = repository.userName(id)
        val group = _state.value.isGroup
        val text = if (typingNow.isEmpty()) null else {
            typingNow.entries.map { (id, label) -> if (group) "${typingNames[id]} $label" else label }
                .joinToString(", ") + "…"
        }
        _state.update { it.copy(typing = text) }
    }

    /** Следить / не следить за набором этого человека в группе. */
    fun toggleTypingWatch(userId: Long) = settings.toggleTypingWatch(chatId, userId)

    private val _search = MutableStateFlow(ChatSearchState())
    val search: StateFlow<ChatSearchState> = _search.asStateFlow()

    private val _jump = MutableStateFlow<Long?>(null)
    /** Сообщение, к которому нужно прокрутить; экран сбрасывает его через [consumeJump]. */
    val pendingJump: StateFlow<Long?> = _jump.asStateFlow()

    fun consumeJump() {
        _jump.value = null
    }

    private var searchJob: Job? = null
    private var moreJob: Job? = null
    private var jumpJob: Job? = null

    /** Новый запрос поиска по чату (с небольшой задержкой, пока пользователь печатает). */
    fun search(query: String) {
        searchJob?.cancel()
        moreJob?.cancel()
        val q = query.trim()
        if (q.isEmpty()) {
            _search.value = ChatSearchState()
            return
        }
        _search.value = ChatSearchState(query = q, loading = true)
        searchJob = viewModelScope.launch {
            delay(350)
            try {
                val page = repository.searchInChat(chatId, q)
                _search.value = ChatSearchState(
                    query = q,
                    ids = page.ids,
                    total = maxOf(page.total, page.ids.size),
                    index = if (page.ids.isEmpty()) -1 else 0,
                    notFound = page.ids.isEmpty(),
                    nextFrom = page.nextFromMessageId,
                )
                page.ids.firstOrNull()?.let { jumpTo(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _search.update { it.copy(loading = false) }
                _state.update { it.copy(error = e.message ?: tr("Не удалось выполнить поиск")) }
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        moreJob?.cancel()
        _search.value = ChatSearchState()
    }

    /** К более старому результату (стрелка вверх). */
    fun searchOlder() {
        val s = _search.value
        if (s.ids.isEmpty()) return
        val next = s.index + 1
        if (next < s.ids.size) {
            selectResult(next)
            if (next >= s.ids.size - 3) loadMoreResults(selectNext = false)
        } else {
            loadMoreResults(selectNext = true)
        }
    }

    /** К более новому результату (стрелка вниз). */
    fun searchNewer() {
        val s = _search.value
        if (s.index > 0) selectResult(s.index - 1)
    }

    private fun selectResult(index: Int) {
        val id = _search.value.ids.getOrNull(index) ?: return
        _search.update { it.copy(index = index) }
        jumpTo(id)
    }

    private fun loadMoreResults(selectNext: Boolean) {
        val s = _search.value
        if (moreJob?.isActive == true || s.nextFrom == 0L || s.query.isEmpty()) return
        val q = s.query
        moreJob = viewModelScope.launch {
            try {
                val page = repository.searchInChat(chatId, q, fromMessageId = s.nextFrom)
                if (_search.value.query != q) return@launch
                _search.update { cur ->
                    cur.copy(
                        ids = (cur.ids + page.ids).distinct(),
                        total = maxOf(cur.total, cur.ids.size + page.ids.size),
                        nextFrom = page.nextFromMessageId,
                    )
                }
                if (selectNext) {
                    val cur = _search.value
                    if (cur.index + 1 < cur.ids.size) selectResult(cur.index + 1)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: tr("Не удалось загрузить результаты")) }
            }
        }
    }

    /** Догружает историю до сообщения [messageId] и просит экран прокрутить к нему. */
    fun jumpTo(messageId: Long) {
        jumpJob?.cancel()
        jumpJob = viewModelScope.launch {
            if (ensureLoaded(messageId)) _jump.value = messageId
            else _state.update { it.copy(error = tr("Сообщение слишком далеко в истории")) }
        }
    }

    /** Подгружает старые сообщения, пока нужное не окажется в списке (не больше 30 порций по 100). */
    private suspend fun ensureLoaded(messageId: Long): Boolean {
        _state.first { !it.loading }
        repeat(MAX_JUMP_ROUNDS) {
            val s = _state.value
            if (s.messages.any { it.id == messageId }) return true
            if (historyEnd || s.messages.isEmpty() || s.messages.last().id < messageId) return false
            try {
                if (!fetchOlder(100)) return false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return false
            }
        }
        return _state.value.messages.any { it.id == messageId }
    }

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    init {
        if (savedTopicId != 0L) {
            // Темы приходят обновлениями и могут прийти позже открытия чата: просим их подгрузить и
            // перепроверяем тип темы при каждом обновлении, пока она не найдётся.
            viewModelScope.launch { runCatching { repository.requestSavedTopics() } }
            viewModelScope.launch {
                repository.savedTopicsVersion.collect {
                    val topic = runCatching { repository.savedTopics() }.getOrNull()?.firstOrNull { t -> t.id == savedTopicId }
                    if (topic != null) {
                        val readOnly = topic.kind != app.yougram.feature.chat.data.SavedTopicKind.NOTES
                        if (_state.value.savedReadOnly != readOnly) _state.update { it.copy(savedReadOnly = readOnly) }
                    }
                }
            }
        }
    }

    private val _stickers = MutableStateFlow<List<StickerItem>>(emptyList())
    val stickers: StateFlow<List<StickerItem>> = _stickers.asStateFlow()

    private var stickerJob: Job? = null

    /** Загружает стикеры по эмодзи/поисковому запросу для панели вложений. */
    fun loadStickers(query: String = "") {
        stickerJob?.cancel()
        stickerJob = viewModelScope.launch {
            runCatching { repository.loadStickers(query = query, chatId = chatId) }
                .onSuccess { _stickers.value = it }
                .onFailure { _state.update { cur -> cur.copy(error = it.message ?: tr("Не удалось загрузить стикеры")) } }
        }
    }

    private val _stickerSets = MutableStateFlow<List<StickerSetItem>>(emptyList())
    val stickerSets: StateFlow<List<StickerSetItem>> = _stickerSets.asStateFlow()

    private val _gifs = MutableStateFlow<List<GifItem>>(emptyList())
    val gifs: StateFlow<List<GifItem>> = _gifs.asStateFlow()

    private var stickerSetsJob: Job? = null

    fun loadStickerSets() {
        if (stickerSetsJob?.isActive == true) return
        stickerSetsJob = viewModelScope.launch {
            runCatching { repository.loadStickerSets() }
                .onSuccess { _stickerSets.value = it }
                .onFailure { error ->
                    _state.update { cur -> cur.copy(error = error.message ?: tr("Не удалось загрузить наборы стикеров")) }
                }
        }
    }

    /** setId == 0 — недавние и избранные. */
    fun openStickerSet(setId: Long) {
        stickerJob?.cancel()
        stickerJob = viewModelScope.launch {
            runCatching {
                if (setId == 0L) repository.loadRecentStickers() else repository.loadStickerSetStickers(setId)
            }.onSuccess { _stickers.value = it }
                .onFailure { _state.update { cur -> cur.copy(error = it.message ?: tr("Не удалось загрузить стикеры")) } }
        }
    }

    private var gifsJob: Job? = null

    fun loadGifs() {
        // Avoid overlapping TDLib requests when the user switches tabs quickly.
        if (gifsJob?.isActive == true) return
        gifsJob = viewModelScope.launch {
            runCatching { repository.loadSavedGifs() }
                .onSuccess { _gifs.value = it }
                .onFailure { error ->
                    _state.update { cur -> cur.copy(error = error.message ?: tr("Не удалось загрузить GIF")) }
                }
        }
    }

    fun sendGif(gif: GifItem, effectId: Long = 0L) = sendMedia { repository.sendAnimationById(chatId, gif, effectId) }

    private val _senders = MutableStateFlow<Map<Long, SenderInfo>>(emptyMap())

    /** Авторы сообщений (ключ — id пользователя или чата), подгружаются по мере показа. */
    val senders: StateFlow<Map<Long, SenderInfo>> = _senders.asStateFlow()
    private val requestedSenders = HashSet<Long>()

    private val _replies = MutableStateFlow<Map<Long, ReplyPreview>>(emptyMap())

    /** Превью оригиналов для цитат: id сообщения-оригинала -> автор и текст. */
    val replies: StateFlow<Map<Long, ReplyPreview>> = _replies.asStateFlow()
    private val requestedReplies = HashSet<Long>()

    fun ensureReply(ref: ReplyRef) {
        if (!requestedReplies.add(ref.messageId)) return
        viewModelScope.launch {
            val preview = repository.replyPreview(ref)
            _replies.update { it + (ref.messageId to preview) }
        }
    }

    fun ensureSender(key: Long) {
        if (!requestedSenders.add(key)) return
        viewModelScope.launch {
            repository.sender(key)?.let { info -> _senders.update { it + (key to info) } }
        }
    }

    /** Открывает профиль автора: для пользователя сначала создаёт личный чат. */
    fun openSender(key: Long, onReady: (Long) -> Unit) {
        viewModelScope.launch {
            try {
                onReady(if (key > 0) repository.openPrivateChat(key) else key)
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    private var olderJob: Job? = null
    private var historyEnd = false

    /** Удалённые сообщения из архива шпиона; в список попадают по мере подгрузки истории. */
    private var deletedStore: List<MessageItem> = emptyList()

    private fun deletedFrom(lowBound: Long) = deletedStore.filter { it.id >= lowBound }

    private val olderMutex = Mutex()

    /** Подгружает порцию сообщений старше самого старого из загруженных; false — загружать нечего. */
    private suspend fun fetchOlder(limit: Int): Boolean = olderMutex.withLock {
        val s = _state.value
        if (historyEnd || s.loading || s.messages.isEmpty()) return@withLock false
        val oldestId = s.messages.last().id
        _state.update { it.copy(loadingOlder = true) }
        try {
            val older = repository.loadOlder(chatId, oldestId, limit)
            if (older.isEmpty()) historyEnd = true
            val low = if (older.isEmpty()) 0L else older.minOf { it.id }
            _state.update { cur ->
                val merged = (cur.messages + older.asReversed() + deletedFrom(low)).distinctBy { it.id }.sortedByDescending { it.id }
                cur.copy(messages = merged)
            }
            older.isNotEmpty()
        } finally {
            _state.update { it.copy(loadingOlder = false) }
        }
    }

    /** Подгружает сообщения старше самого старого из загруженных. */
    fun loadOlder() {
        val s = _state.value
        if (olderJob?.isActive == true || historyEnd || s.loading || s.messages.isEmpty()) return
        olderJob = viewModelScope.launch {
            try {
                fetchOlder(40)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    init {
        repository.checkStorage()
        viewModelScope.launch {
            val commands = repository.botCommands(chatId)
            if (commands.isNotEmpty()) _state.update { it.copy(botCommands = commands) }
        }
        viewModelScope.launch {
            repository.botMenuButton(chatId)?.let { menu -> _state.update { it.copy(botMenu = menu) } }
        }
        // Сначала подписываемся на новые сообщения, потом грузим историю — чтобы ничего не потерять.
        viewModelScope.launch {
            repository.incomingFor(chatId).collect { message ->
                _state.update { s ->
                    if (s.messages.any { it.id == message.id }) s
                    else s.copy(messages = listOf(message) + s.messages)
                }
                if (!message.isOutgoing) repository.markRead(chatId, listOf(message.id))
            }
        }
        // Отправленное сообщение получает настоящий id вместо временного — иначе правка/удаление/ответ
        // уходят по старому id и TDLib отвечает «Message not found» (заметно в «Избранном»).
        viewModelScope.launch {
            repository.sendSucceeded.collect { event ->
                if (event.chatId != chatId) return@collect
                _state.update { s ->
                    if (s.messages.none { it.id == event.oldMessageId }) return@update s
                    val replaced = s.messages.filterNot { it.id == event.message.id }
                        .map { if (it.id == event.oldMessageId) event.message else it }
                    s.copy(messages = replaced.sortedByDescending { it.id })
                }
            }
        }
        viewModelScope.launch {
            repository.deletions.collect { event ->
                if (event.chatId != chatId) return@collect
                _state.update { s ->
                    s.copy(
                        messages = s.messages.filterNot { it.id in event.removedIds },
                        deletedIds = s.deletedIds + event.keptIds,
                        vanishingIds = s.vanishingIds - event.removedIds,
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.contentUpdates.collect { event ->
                if (event.chatId != chatId) return@collect
                _state.update { s ->
                    s.copy(
                        messages = s.messages.map {
                            if (it.id == event.messageId) it.copy(text = event.text, media = event.media ?: it.media, summary = event.summary, poll = event.poll ?: it.poll, emojis = event.emojis, links = event.links, location = event.location ?: it.location) else it
                        },
                        edits = if (event.oldText == null) s.edits else
                            s.edits + (event.messageId to (s.edits[event.messageId].orEmpty() + EditRecord(event.oldText, event.at))),
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.pollEvents.collect { event ->
                val poll = event.poll
                _state.update { s ->
                    if (s.messages.none { it.poll?.id == poll.id }) s
                    else s.copy(
                        messages = s.messages.map {
                            if (it.poll?.id == poll.id) it.copy(poll = poll, summary = "📊 ${poll.question}") else it
                        },
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.typingEvents.collect { e ->
                if (e.chatId != chatId) return@collect
                typingJobs.remove(e.userId)?.cancel()
                if (e.label == null) {
                    typingNow.remove(e.userId)
                } else {
                    typingNow[e.userId] = e.label
                    // Telegram сам не присылает «стоп» при тайм-ауте: гасим через 6 с.
                    typingJobs[e.userId] = viewModelScope.launch {
                        delay(6_000)
                        typingNow.remove(e.userId)
                        publishTyping()
                    }
                }
                publishTyping()
            }
        }
        viewModelScope.launch {
            repository.reactionEvents.collect { event ->
                if (event.chatId != chatId) return@collect
                _state.update { s ->
                    s.copy(
                        messages = s.messages.map {
                            if (it.id == event.messageId) {
                                it.copy(
                                    reactions = event.reactions,
                                    viewCount = if (it.viewCount > 0 || event.viewCount > 0) event.viewCount else 0,
                                )
                            } else it
                        },
                    )
                }
            }
        }
        refreshPinned()
        viewModelScope.launch {
            repository.pinEvents.collect { event ->
                if (event.chatId != chatId) return@collect
                // Точечно, без перезагрузки всего списка: поиск закреплённых бывает неполным или приходит
                // не по порядку, и тогда закреплённые «пропадали» или открепляли сами себя.
                if (event.isPinned) {
                    unpinnedByEvent.remove(event.messageId)
                    launch {
                        val item = repository.pinnedItem(chatId, event.messageId) ?: return@launch
                        _state.update { s ->
                            if (s.pinned.any { it.id == item.id } || item.id in unpinnedByEvent) s
                            else s.copy(pinned = (s.pinned + item).sortedByDescending { it.id })
                        }
                    }
                } else {
                    unpinnedByEvent += event.messageId
                    _state.update { s -> s.copy(pinned = s.pinned.filterNot { it.id == event.messageId }) }
                }
            }
        }
        viewModelScope.launch {
            repository.deletions.collect { event ->
                if (event.chatId == chatId && _state.value.pinned.any { it.id in event.removedIds }) {
                    _state.update { s -> s.copy(pinned = s.pinned.filterNot { it.id in event.removedIds }) }
                }
            }
        }
        viewModelScope.launch {
            repository.readEvents.collect { event ->
                if (event.chatId != chatId) return@collect
                _state.update { s ->
                    val fresh = s.messages
                        .filter { it.isOutgoing && it.id <= event.lastMessageId && it.id !in s.readAt }
                        .associate { it.id to event.at }
                    s.copy(readAt = s.readAt + fresh)
                }
            }
        }
        viewModelScope.launch {
            runCatching { repository.blockedUserIds() }.onSuccess { ids ->
                _state.update { it.copy(blockedUserIds = ids) }
            }
        }
        viewModelScope.launch {
            try {
                val chatInfo = repository.getChatInfo(chatId, viaThread = threadId != 0L)
                // Без таймаута зависший запрос истории (нет сети, TDLib ждёт ответа) оставлял пустой чат
                // с бесконечным спиннером и без заголовка.
                // Первая попытка могла упереться в сеть: TDLib к этому моменту уже подгрузил часть истории, повтор обычно быстрее.
                val history = (withTimeoutOrNull(HISTORY_TIMEOUT_MS) { runCatching { repository.loadHistory(chatId) }.getOrNull() }
                    ?: withTimeoutOrNull(HISTORY_TIMEOUT_MS * 2) { repository.loadHistory(chatId) }) // от старых к новым
                    ?: run {
                        _state.update { it.copy(title = chatInfo.title, loading = false, error = tr("Не удалось загрузить историю")) }
                        return@launch
                    }
                val snapshot = repository.spySnapshot(chatId)
                val lastRead = repository.getLastReadOutboxMessageId(chatId)
                deletedStore = snapshot.deleted
                // Если история короткая, она загружена целиком — показываем все сохранённые удалённые.
                val low = if (history.size < 50) 0L else history.minOf { it.id }
                val initialReadAt = snapshot.readAt + if (lastRead > 0L) {
                    history.filter { it.isOutgoing && it.id <= lastRead }.associate { it.id to it.date }
                } else emptyMap()
                _state.update { s ->
                    val merged = (history.asReversed() + s.messages + deletedFrom(low)).distinctBy { it.id }.sortedByDescending { it.id }
                    s.copy(
                        title = chatInfo.title,
                        messages = merged,
                        loading = false,
                        canSendMessages = chatInfo.canSendMessages,
                        isChannel = chatInfo.isChannel,
                        isGroup = chatInfo.isGroup,
                        isSecret = chatInfo.isSecret,
                        avatarFileId = chatInfo.avatarFileId,
                        canJoin = chatInfo.canJoin,
                        paidMessageStars = chatInfo.paidMessageStars,
                        deletedIds = s.deletedIds + deletedFrom(low).map { it.id },
                        edits = snapshot.edits + s.edits,
                        readAt = initialReadAt + s.readAt,
                    )
                }
                repository.markRead(chatId, history.filter { !it.isOutgoing }.map { it.id })
                runCatching { repository.loadProfileDetails(chatId) }.onSuccess { details ->
                    _state.update {
                        it.copy(
                            subtitle = details.subtitle,
                            isOnline = details.subtitle.contains(tr("в сети")),
                        )
                    }
                }
                if (initialMessageId != 0L) {
                    // Даём списку примениться и закончить стартовую прокрутку вниз.
                    delay(250)
                    jumpTo(initialMessageId)
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    /** Чаты для выбора адресата при пересылке. */
    val chats get() = repository.chats

    private fun action(notice: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                if (notice != null) _state.update { it.copy(error = notice) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: tr("Не удалось выполнить действие")) }
            }
        }
    }

    /** Тап по реакции: если она уже моя — снимаем, иначе ставим. */
    fun react(messageId: Long, emoji: String) {
        val mine = _state.value.messages.firstOrNull { it.id == messageId }
            ?.reactions?.any { it.emoji == emoji && it.chosen } == true
        action {
            try {
                repository.react(chatId, messageId, emoji, remove = mine)
            } catch (e: Exception) {
                // TDLib отвечает по-английски, если реакции нет в списке разрешённых для чата.
                if (e.message?.contains("isn't available", ignoreCase = true) == true) {
                    throw IllegalStateException(tr("Эта реакция недоступна в этом чате"))
                }
                throw e
            }
        }
    }

    /** Эмодзи-реакции, разрешённые для сообщения; null — не удалось узнать. */
    suspend fun availableReactions(messageId: Long): List<String>? =
        repository.availableReactions(chatId, messageId)

    fun edit(messageId: Long, text: String) {
        val trimmed = text.trim()
        if (trimmed.isNotEmpty()) action { repository.editText(chatId, messageId, trimmed) }
    }

    /** Удаление с анимацией: сперва пузырь плавно растворяется, затем сообщение уходит и список сдвигается. */
    fun delete(messageId: Long) {
        viewModelScope.launch {
            _state.update { it.copy(vanishingIds = it.vanishingIds + messageId) }
            delay(VANISH_MS.toLong())
            try {
                repository.deleteMessage(chatId, messageId)
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        vanishingIds = it.vanishingIds - messageId,
                        error = e.message ?: tr("Не удалось выполнить действие"),
                    )
                }
            }
        }
    }

    fun pin(messageId: Long) = action("Сообщение закреплено") { repository.pinMessage(chatId, messageId) }

    fun unpin(messageId: Long) = action("Сообщение откреплено") { repository.unpinMessage(chatId, messageId) }

    /** Начальная загрузка закреплённых; дальше список меняется только событиями (см. pinEvents). */
    private fun refreshPinned() {
        viewModelScope.launch {
            var loaded: List<PinnedItem>? = null
            // Поиск закреплённых иногда падает или возвращает пусто, пока TDLib не готов: пробуем несколько раз.
            for (attempt in 0 until 3) {
                val list = runCatching { repository.loadPinned(chatId) }.getOrNull()
                if (list != null && (list.isNotEmpty() || attempt == 2)) { loaded = list; break }
                if (list != null) loaded = list
                delay(800L * (attempt + 1))
            }
            val fresh = loaded ?: return@launch
            _state.update { s ->
                // Объединяем с тем, что уже добавили события за время загрузки, и убираем открепленное событиями.
                val merged = (fresh.filterNot { it.id in unpinnedByEvent } + s.pinned)
                    .distinctBy { it.id }
                    .filterNot { it.id in unpinnedByEvent }
                    .sortedByDescending { it.id }
                s.copy(pinned = merged)
            }
        }
    }

    /** Публичная ссылка на сообщение; null — недоступна (приватный чат и т.п.). */
    suspend fun messageLink(messageId: Long): String? = repository.messageLink(chatId, messageId)

    /** Строка чата показана: запускает загрузку её аватарки. */
    fun chatShown(chatId: Long) = repository.chatShown(chatId)

    fun forward(messageId: Long, toChatId: Long) =
        action(tr("Сообщение переслано")) { repository.forwardMessage(toChatId, chatId, messageId) }

    /** Участники группы для подсказки упоминания «@». */
    suspend fun searchMentions(query: String) = repository.searchMentions(chatId, query)

    private val _scheduled = MutableStateFlow<List<ScheduledItem>>(emptyList())

    /** Запланированные сообщения этого чата (обновляются через [refreshScheduled]). */
    val scheduled: StateFlow<List<ScheduledItem>> = _scheduled.asStateFlow()

    fun refreshScheduled() = action { _scheduled.value = repository.scheduledMessages(chatId) }

    val groupCalls get() = repository.groupCalls

    suspend fun messageEffects() = repository.messageEffects()

    suspend fun giveawayDetails(messageId: Long, winnerIds: List<Long>) = repository.giveawayDetails(chatId, messageId, winnerIds)

    fun sendWithEffect(text: String, effectId: Long, replyToId: Long? = null, mentions: Map<String, Long> = emptyMap(), emojis: List<CustomEmojiSpan> = emptyList()) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        action {
            repository.sendText(chatId, trimmed, replyToId, mentions = mentions, customEmojis = emojis, effectId = effectId)
        }
    }

    fun sendPaidReaction(messageId: Long, stars: Long) = action(tr("Реакция отправлена")) {
        repository.sendPaidReaction(chatId, messageId, stars)
    }

    fun sendScheduled(text: String, schedule: SendSchedule, replyToId: Long? = null, mentions: Map<String, Long> = emptyMap(), emojis: List<CustomEmojiSpan> = emptyList()) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        action(tr("Сообщение запланировано")) {
            repository.sendText(chatId, trimmed, replyToId, mentions = mentions, schedule = schedule, customEmojis = emojis)
            _scheduled.value = repository.scheduledMessages(chatId)
        }
    }

    fun deleteScheduled(messageId: Long) = action {
        repository.deleteScheduled(chatId, messageId)
        _scheduled.value = repository.scheduledMessages(chatId)
    }

    fun sendScheduledNow(messageId: Long) = action {
        repository.sendScheduledNow(chatId, messageId)
        _scheduled.value = repository.scheduledMessages(chatId)
    }

    fun rescheduleMessage(messageId: Long, schedule: SendSchedule) = action {
        repository.rescheduleMessage(chatId, messageId, schedule)
        _scheduled.value = repository.scheduledMessages(chatId)
    }

    fun send(text: String, replyToId: Long? = null, mentions: Map<String, Long> = emptyMap(), emojis: List<CustomEmojiSpan> = emptyList()) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.sendText(chatId, trimmed, replyToId, mentions = mentions, customEmojis = emojis)
                // Режим призрака: сообщения читаем только когда пользователь сам что-то делает в чате.
                if (settings.ghost.value.enabled && settings.ghost.value.readOnAction) {
                    val unread = _state.value.messages.filter { !it.isOutgoing }.take(50).map { it.id }
                    repository.markRead(chatId, unread, force = true)
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun sendPhoto(path: String, caption: String = "", effectId: Long = 0L) =
        sendMedia { repository.sendPhoto(chatId, path, caption, effectId) }

    fun sendPhotoAlbum(paths: List<String>, caption: String = "", effectId: Long = 0L) =
        sendMedia { repository.sendPhotoAlbum(chatId, paths, caption, effectId) }

    fun sendDocument(path: String, caption: String = "", effectId: Long = 0L) =
        sendMedia { repository.sendDocument(chatId, path, caption, effectId) }

    /** Анимация эффекта сообщения (для проигрывания поверх чата); null — у эффекта нет анимации. */
    suspend fun effectData(effectId: Long) = repository.effectData(effectId)

    /** Несколько файлов разом: пачками по 10 (лимит Telegram на альбом), по порядку выбора. */
    fun sendDocuments(paths: List<String>, caption: String = "", effectId: Long = 0L) = sendMedia {
        // Подпись и эффект получает только первая пачка.
        paths.chunked(10).forEachIndexed { i, chunk ->
            val cap = if (i == 0) caption else ""
            val eff = if (i == 0) effectId else 0L
            if (chunk.size == 1) repository.sendDocument(chatId, chunk[0], cap, eff) else repository.sendDocumentAlbum(chatId, chunk, cap, eff)
        }
    }

    /** Несколько фото разом: альбомами по 10. */
    fun sendPhotos(paths: List<String>) = sendMedia {
        paths.chunked(10).forEach { chunk ->
            if (chunk.size == 1) repository.sendPhoto(chatId, chunk[0]) else repository.sendPhotoAlbum(chatId, chunk)
        }
    }

    /** Несколько гифок разом: каждая отдельным сообщением. */
    fun sendAnimations(paths: List<String>) = sendMedia {
        paths.forEach { repository.sendAnimation(chatId, it) }
    }

    fun sendPoll(question: String, options: List<String>, anonymous: Boolean, multiple: Boolean) =
        sendMedia { repository.sendPoll(chatId, question, options, anonymous, multiple) }

    /** Несколько музыкальных файлов: каждый отдельным аудио-сообщением. */
    fun sendAudios(paths: List<String>) = sendMedia {
        paths.forEach { repository.sendAudio(chatId, it, title = java.io.File(it).nameWithoutExtension) }
    }

    fun sendContact(phone: String, firstName: String, lastName: String = "") =
        sendMedia { repository.sendContact(chatId, phone, firstName, lastName) }

    fun sendChecklist(title: String, tasks: List<String>, othersCanAdd: Boolean, othersCanMark: Boolean) =
        sendMedia { repository.sendChecklist(chatId, title, tasks, othersCanAdd, othersCanMark) }

    fun sendLocation(latitude: Double, longitude: Double, accuracy: Double, livePeriod: Int = 0, proximityRadius: Int = 0) =
        sendMedia { repository.sendLocation(chatId, latitude, longitude, accuracy, livePeriod, proximityRadius) }

    /** Места рядом с точкой; пустой [query] — ближайшие. */
    suspend fun searchVenues(query: String, latitude: Double, longitude: Double) =
        runCatching { repository.searchVenues(chatId, query, latitude, longitude) }.getOrDefault(emptyList())

    fun sendVenue(venue: app.yougram.feature.chat.location.VenueItem) = sendMedia { repository.sendVenue(chatId, venue) }

    /** Останавливает свою трансляцию геопозиции в сообщении [messageId]. */
    fun stopLiveLocation(messageId: Long) = sendMedia { repository.stopLiveLocation(chatId, messageId) }

    /** Включает обновление активных трансляций геопозиции (если они есть), пока приложение открыто. */
    fun ensureLiveLocation(context: android.content.Context) =
        app.yougram.feature.chat.location.LiveLocationSharer.ensureRunning(context.applicationContext, repository)

    fun sendVoice(path: String, duration: Int) = sendMedia { repository.sendVoice(chatId, path, duration) }

    fun sendVideoNote(path: String, duration: Int, length: Int, effectId: Long = 0L) =
        sendMedia { repository.sendVideoNote(chatId, path, duration, length, effectId) }

    fun sendAnimation(path: String, width: Int = 0, height: Int = 0, duration: Int = 0, caption: String = "", effectId: Long = 0L) =
        sendMedia { repository.sendAnimation(chatId, path, width, height, duration, caption, effectId) }

    fun sendSticker(sticker: StickerItem, effectId: Long = 0L) =
        sendMedia { repository.sendSticker(chatId, sticker.fileId, sticker.width, sticker.height, sticker.emoji, effectId) }

    fun sendStickerFile(path: String) =
        sendMedia { repository.sendStickerFile(chatId, path) }

    private fun sendMedia(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                if (settings.ghost.value.enabled && settings.ghost.value.readOnAction) {
                    val unread = _state.value.messages.filter { !it.isOutgoing }.take(50).map { it.id }
                    repository.markRead(chatId, unread, force = true)
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    /** Скрывает сообщения пользователя (теневой бан), имя берём из Telegram. */
    fun shadowBan(userId: Long) {
        viewModelScope.launch {
            settings.addShadowBan(userId, repository.userName(userId))
        }
    }

    fun fileState(fileId: Int): Flow<FileState> = repository.fileState(fileId)

    suspend fun votePoll(messageId: Long, optionIds: List<Int>) = repository.votePoll(chatId, messageId, optionIds)

    suspend fun stopPoll(messageId: Long) = repository.stopPoll(chatId, messageId)

    suspend fun pressButton(messageId: Long, data: ByteArray) = repository.pressInlineButton(chatId, messageId, data)

    suspend fun loadStickerSetFull(setId: Long) = repository.loadStickerSetFull(setId)

    suspend fun setStickerSetInstalled(setId: Long, installed: Boolean) = repository.setStickerSetInstalled(setId, installed)

    fun download(fileId: Int, priority: Int = 8) = repository.download(fileId, priority)

    /** Автозагрузка без нажатия: не качает, если память приложения упёрлась в лимит из настроек. */
    fun autoDownload(fileId: Int, priority: Int = 8, size: Long = 0L) = repository.autoDownload(fileId, priority, size)

    val storageAlert = repository.storageAlert

    fun dismissStorageAlert() = repository.dismissStorageAlert()

    fun clearCache() = action("Кэш очищен") { repository.clearCache() }

    fun pauseDownload(fileId: Int) = repository.pauseDownload(fileId)

    /** Стикер премиум-эмодзи по id. */
    suspend fun customEmoji(id: Long) = repository.customEmoji(id)

    suspend fun isPremium() = repository.isPremium()

    suspend fun customEmojiSets() = repository.loadCustomEmojiSets()

    suspend fun customEmojiSet(setId: Long) = repository.loadCustomEmojiSet(setId)

    /** Анимировать ли эмодзи в тексте: в энергосбережении показываем только статичные. */
    val animateEmoji: Boolean get() = !settings.powerSaving.value

    /** Подписаться на канал / вступить в группу, затем обновить права и подзаголовок. */
    fun join() {
        if (_state.value.joining) return
        _state.update { it.copy(joining = true) }
        viewModelScope.launch {
            try {
                repository.joinChat(chatId)
                // Сразу прячем кнопку; права пересчитываем уже по новому статусу.
                _state.update { it.copy(canJoin = false, joining = false) }
                runCatching { repository.getChatInfo(chatId, viaThread = threadId != 0L) }.onSuccess { info ->
                    _state.update { it.copy(canSendMessages = info.canSendMessages, paidMessageStars = info.paidMessageStars) }
                }
                runCatching { repository.loadProfileDetails(chatId) }.onSuccess { details ->
                    _state.update { it.copy(subtitle = details.subtitle) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(joining = false, error = e.message ?: tr("Не удалось подписаться")) }
            }
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    companion object {
        private const val HISTORY_TIMEOUT_MS = 12_000L

        /** Длительность растворения пузыря перед удалением, мс. */
        const val VANISH_MS = 220
        private const val MAX_JUMP_ROUNDS = 30

        fun factory(
            repository: ChatRepository,
            chatId: Long,
            settings: SettingsRepository,
            initialMessageId: Long = 0L,
            topicId: Int = 0,
            threadId: Long = 0L,
            savedTopicId: Long = 0L,
            savedTag: String = "",
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ChatViewModel(repository, chatId, settings, initialMessageId, topicId, threadId, savedTopicId, savedTag) }
        }
    }
}