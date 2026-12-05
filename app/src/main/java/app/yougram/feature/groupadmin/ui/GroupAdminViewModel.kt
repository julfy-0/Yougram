package app.yougram.feature.groupadmin.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.yougram.feature.groupadmin.data.AdminLogEntry
import app.yougram.feature.groupadmin.data.BoostDetails
import app.yougram.feature.groupadmin.data.ChannelAppearance
import app.yougram.feature.groupadmin.data.ChatStatsResult
import app.yougram.feature.groupadmin.data.DiscussionChatItem
import app.yougram.feature.groupadmin.data.DiscussionInfo
import app.yougram.feature.groupadmin.data.GroupAdminRepository
import app.yougram.feature.groupadmin.data.InviteLinkItem
import app.yougram.feature.groupadmin.data.JoinRequestItem
import app.yougram.feature.groupadmin.data.LinkLifetime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdminTab(val title: String) {
    LOG("Журнал"),
    REQUESTS("Заявки"),
    LINKS("Ссылки"),
    STATS("Данные"),
    BOOSTS("Бусты"),
    LOOK("Вид"),
    SETTINGS("Режим"),
}

data class GroupAdminState(
    val tab: AdminTab = AdminTab.LOG,
    val log: List<AdminLogEntry>? = null,
    val logEnd: Boolean = false,
    val logLoadingMore: Boolean = false,
    val requests: List<JoinRequestItem>? = null,
    val links: List<InviteLinkItem>? = null,
    val revokedLinks: List<InviteLinkItem> = emptyList(),
    /** null — медленный режим недоступен (канал или обычная группа). */
    val slowMode: Int? = null,
    val slowModeLoaded: Boolean = false,
    val autoDelete: Int = 0,
    /** null — у этого чата нет связи с обсуждением (обычная группа). */
    val discussion: DiscussionInfo? = null,
    /** Группы, доступные для привязки; null — ещё не загружены. */
    val discussionOptions: List<DiscussionChatItem>? = null,
    val discussionBusy: Boolean = false,
    val stats: ChatStatsResult? = null,
    val statsLoaded: Boolean = false,
    val statsError: String? = null,
    val graphs: List<app.yougram.feature.groupadmin.data.StatGraph> = emptyList(),
    val boosts: BoostDetails? = null,
    val boostsLoaded: Boolean = false,
    val boostsError: String? = null,
    val boostBusy: Boolean = false,
    val look: ChannelAppearance? = null,
    val lookError: String? = null,
    val lookBusy: Boolean = false,
    val error: String? = null,
)

/** Как runCatching, но отмену корутины не глотает (иначе закрытый экран продолжал бы «работать»). */
private inline fun <T> safeCall(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(e)
}

class GroupAdminViewModel(
    private val repository: GroupAdminRepository,
    val chatId: Long,
) : ViewModel() {

    private val _state = MutableStateFlow(GroupAdminState())
    val state: StateFlow<GroupAdminState> = _state.asStateFlow()

    val slowModeSteps get() = repository.slowModeSteps
    val autoDeleteSteps get() = repository.autoDeleteSteps

    init {
        loadLog()
    }

    fun selectTab(tab: AdminTab) {
        _state.update { it.copy(tab = tab) }
        when (tab) {
            AdminTab.LOG -> if (_state.value.log == null) loadLog()
            AdminTab.REQUESTS -> loadRequests()
            AdminTab.LINKS -> loadLinks()
            AdminTab.STATS -> if (!_state.value.statsLoaded) loadStats()
            AdminTab.BOOSTS -> if (!_state.value.boostsLoaded) loadBoosts()
            AdminTab.LOOK -> if (_state.value.look == null) loadLook()
            AdminTab.SETTINGS -> if (!_state.value.slowModeLoaded) loadSlowMode()
        }
    }

    // ── Вид (цвета канала) ──

    val appearanceColors get() = repository.appearance.colors

    private fun loadLook() {
        viewModelScope.launch {
            safeCall { repository.appearance.load(chatId) }
                .onSuccess { v -> _state.update { it.copy(look = v, lookError = null) } }
                .onFailure { e -> _state.update { it.copy(lookError = e.message ?: "Не удалось загрузить") } }
        }
    }

    /** Применяет цвет/эмодзи имени ([forProfile] = false) или профиля; после успеха перечитывает оформление. */
    fun applyLook(forProfile: Boolean, colorId: Int, emojiId: Long) {
        if (_state.value.lookBusy) return
        _state.update { it.copy(lookBusy = true) }
        viewModelScope.launch {
            val r = safeCall {
                if (forProfile) repository.appearance.setProfileColor(chatId, colorId, emojiId)
                else repository.appearance.setNameColor(chatId, colorId, emojiId)
                repository.appearance.load(chatId)
            }
            r.onSuccess { v -> _state.update { it.copy(look = v, lookBusy = false) } }
                .onFailure { e -> _state.update { it.copy(lookBusy = false, error = e.message ?: "Не удалось выполнить действие") } }
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    private fun fail(e: Throwable) = _state.update { it.copy(error = e.message ?: "Не удалось выполнить действие") }

    // ── Журнал ──

    private var logJob: kotlinx.coroutines.Job? = null

    fun loadLog() {
        if (logJob?.isActive == true) return
        logJob = viewModelScope.launch { fetchLog() }
    }

    private suspend fun fetchLog() {
        safeCall { repository.adminLog(chatId) }
            .onSuccess { page -> _state.update { it.copy(log = page, logEnd = page.size < 50) } }
            .onFailure { e -> _state.update { it.copy(log = emptyList(), logEnd = true, error = e.message) } }
    }

    fun loadMoreLog() {
        val current = _state.value
        val last = current.log?.lastOrNull() ?: return
        if (current.logEnd || current.logLoadingMore) return
        _state.update { it.copy(logLoadingMore = true) }
        viewModelScope.launch {
            safeCall { repository.adminLog(chatId, fromEventId = last.id) }
                .onSuccess { page ->
                    _state.update { it.copy(log = it.log.orEmpty() + page, logEnd = page.size < 50, logLoadingMore = false) }
                }
                .onFailure { e -> _state.update { it.copy(logLoadingMore = false, logEnd = true, error = e.message) } }
        }
    }

    // ── Заявки ──

    fun loadRequests() = viewModelScope.launch {
        safeCall { repository.joinRequests(chatId) }
            .onSuccess { list -> _state.update { it.copy(requests = list) } }
            .onFailure { e -> _state.update { it.copy(requests = emptyList(), error = e.message) } }
    }

    fun processRequest(userId: Long, approve: Boolean) = viewModelScope.launch {
        safeCall { repository.processJoinRequest(chatId, userId, approve) }
            .onSuccess { _state.update { s -> s.copy(requests = s.requests?.filterNot { it.userId == userId }) } }
            .onFailure(::fail)
    }

    fun processAllRequests(approve: Boolean) = viewModelScope.launch {
        val all = _state.value.requests.orEmpty()
        all.forEach { r ->
            safeCall { repository.processJoinRequest(chatId, r.userId, approve) }
                .onSuccess { _state.update { s -> s.copy(requests = s.requests?.filterNot { it.userId == r.userId }) } }
                .onFailure(::fail)
        }
    }

    // ── Ссылки ──

    fun loadLinks() = viewModelScope.launch {
        safeCall { repository.inviteLinks(chatId, revoked = false) to repository.inviteLinks(chatId, revoked = true) }
            .onSuccess { (active, revoked) -> _state.update { it.copy(links = active, revokedLinks = revoked) } }
            .onFailure { e -> _state.update { it.copy(links = emptyList(), error = e.message) } }
    }

    fun createLink(name: String, lifetime: LinkLifetime, memberLimit: Int, createsJoinRequest: Boolean) =
        viewModelScope.launch {
            safeCall { repository.createInviteLink(chatId, name, lifetime, memberLimit, createsJoinRequest) }
                .onSuccess { loadLinks() }
                .onFailure(::fail)
        }

    fun revokeLink(link: String) = viewModelScope.launch {
        safeCall { repository.revokeInviteLink(chatId, link) }.onSuccess { loadLinks() }.onFailure(::fail)
    }

    fun deleteRevokedLink(link: String) = viewModelScope.launch {
        safeCall { repository.deleteRevokedInviteLink(chatId, link) }.onSuccess { loadLinks() }.onFailure(::fail)
    }

    // ── Медленный режим ──

    private fun loadSlowMode() = viewModelScope.launch {
        val auto = safeCall { repository.autoDeleteTime(chatId) }.getOrDefault(0)
        val discussion = safeCall { repository.discussionInfo(chatId) }.getOrNull()
        safeCall { repository.slowModeDelay(chatId) }
            .onSuccess { delay ->
                _state.update { it.copy(slowMode = delay, autoDelete = auto, discussion = discussion, slowModeLoaded = true) }
            }
            .onFailure { e -> _state.update { it.copy(slowModeLoaded = true, error = e.message) } }
    }

    fun setSlowMode(seconds: Int) = viewModelScope.launch {
        val before = _state.value.slowMode
        _state.update { it.copy(slowMode = seconds) }
        safeCall { repository.setSlowModeDelay(chatId, seconds) }
            .onFailure { e -> _state.update { it.copy(slowMode = before, error = e.message) } }
    }

    private fun loadStats() = viewModelScope.launch {
        safeCall { repository.stats(chatId) }
            .onSuccess { r ->
                _state.update { it.copy(stats = r, statsLoaded = true, statsError = null) }
                // Графики подгружаются отдельно: карточки с числами не ждут асинхронных токенов.
                val g = runCatching { repository.graphs(chatId) }.getOrDefault(emptyList())
                _state.update { it.copy(graphs = g) }
            }
            .onFailure { e -> _state.update { it.copy(statsLoaded = true, statsError = e.message ?: "Статистика недоступна") } }
    }

    /** Подробный график для точки [x] (по часам выбранного дня); null — сервер не дал. */
    suspend fun zoomGraph(graph: app.yougram.feature.groupadmin.data.StatGraph, x: Long): app.yougram.feature.groupadmin.data.StatGraph? =
        repository.zoomGraph(chatId, graph, x)

    fun loadBoosts() = viewModelScope.launch {
        safeCall { repository.boostDetails(chatId) }
            .onSuccess { r -> _state.update { it.copy(boosts = r, boostsLoaded = true, boostsError = null) } }
            .onFailure { e -> _state.update { it.copy(boostsLoaded = true, boostsError = e.message ?: "Бусты недоступны") } }
    }

    fun boostChat() = viewModelScope.launch {
        _state.update { it.copy(boostBusy = true) }
        safeCall { repository.boost(chatId) }
            .onSuccess { _state.update { s -> s.copy(boostBusy = false) }; loadBoosts() }
            .onFailure { e -> _state.update { it.copy(boostBusy = false, error = e.message) } }
    }

    fun launchGiveaway(
        item: app.yougram.feature.groupadmin.data.PrepaidGiveawayItem,
        selectionDate: Int,
        onlyNewMembers: Boolean,
        publicWinners: Boolean,
        prize: String,
    ) = viewModelScope.launch {
        _state.update { it.copy(boostBusy = true) }
        safeCall { repository.launchGiveaway(chatId, item.id, item.winners, selectionDate, onlyNewMembers, publicWinners, prize, item.stars) }
            .onSuccess { _state.update { s -> s.copy(boostBusy = false) }; loadBoosts() }
            .onFailure { e -> _state.update { it.copy(boostBusy = false, error = e.message ?: "Не удалось запустить розыгрыш") } }
    }

    fun setAutoDelete(seconds: Int) = viewModelScope.launch {
        val before = _state.value.autoDelete
        _state.update { it.copy(autoDelete = seconds) }
        safeCall { repository.setAutoDeleteTime(chatId, seconds) }
            .onFailure { e -> _state.update { it.copy(autoDelete = before, error = e.message) } }
    }

    // ── Группа обсуждения ──

    /** Подгрузить список групп для выбора (показывается в диалоге). */
    fun loadDiscussionOptions() = viewModelScope.launch {
        _state.update { it.copy(discussionOptions = null) }
        safeCall { repository.suitableDiscussionChats() }
            .onSuccess { list -> _state.update { it.copy(discussionOptions = list) } }
            .onFailure { e -> _state.update { it.copy(discussionOptions = emptyList(), error = e.message) } }
    }

    fun clearDiscussionOptions() = _state.update { it.copy(discussionOptions = null) }

    /** Привязать выбранную группу к каналу (только для канала). */
    fun linkDiscussion(groupId: Long) = viewModelScope.launch {
        _state.update { it.copy(discussionBusy = true) }
        safeCall { repository.setDiscussionGroup(chatId, groupId) }
            .onSuccess { reloadDiscussion() }
            .onFailure { e -> _state.update { it.copy(discussionBusy = false, error = e.message) } }
    }

    /** Отвязать: из канала — его группу, из группы — её канал (команда идёт на канал). */
    fun unlinkDiscussion() = viewModelScope.launch {
        val info = _state.value.discussion ?: return@launch
        val channelId = if (info.isChannel) chatId else info.linked?.chatId ?: return@launch
        _state.update { it.copy(discussionBusy = true) }
        safeCall { repository.setDiscussionGroup(channelId, 0L) }
            .onSuccess { reloadDiscussion() }
            .onFailure { e -> _state.update { it.copy(discussionBusy = false, error = e.message) } }
    }

    private suspend fun reloadDiscussion() {
        val info = safeCall { repository.discussionInfo(chatId) }.getOrNull()
        _state.update { it.copy(discussion = info, discussionBusy = false, discussionOptions = null) }
    }

    companion object {
        fun factory(repository: GroupAdminRepository, chatId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer { GroupAdminViewModel(repository, chatId) }
        }
    }
}
