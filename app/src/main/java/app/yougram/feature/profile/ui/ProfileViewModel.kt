package app.yougram.feature.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.GroupMemberItem
import app.yougram.feature.chat.data.GroupPerms
import app.yougram.feature.chat.data.MediaItem
import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.data.ProfileDetails
import app.yougram.feature.chat.data.ProfileGifts
import app.yougram.feature.chat.data.UserDossier
import app.yougram.feature.chat.data.UsernameCheck
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal fun mergeDocuments(current: List<MessageItem>, page: List<MessageItem>) =
    (current + page).distinctBy { it.id }.sortedByDescending { it.id }

data class DocumentsState(
    val query: String = "",
    val files: List<MessageItem> = emptyList(),
    val next: Long? = null,
    val loading: Boolean = false,
    val failed: Boolean = false,
)

data class ProfileUiState(
    val loading: Boolean = true,
    val details: ProfileDetails? = null,
    /** Последние сообщения чата, из них собираются вкладки «Медиа», «Файлы», «Ссылки». */
    val shared: List<MessageItem> = emptyList(),
    val documents: DocumentsState = DocumentsState(),
    val sharedLinks: List<MessageItem> = emptyList(),
    /** Треки из профиля пользователя (без аудио из переписки). */
    val profileMusic: List<MediaItem> = emptyList(),
    val sharedLoading: Boolean = true,
    val deleted: List<MessageItem> = emptyList(),
    /** Все аватарки профиля (от новых к старым) для просмотра и скачивания. */
    val avatars: List<MediaItem> = emptyList(),
    /** Подарки, выставленные в профиле (пусто — блок не показывается). */
    val giftLoadFailed: Boolean = false,
    val gifts: ProfileGifts = ProfileGifts(0, emptyList()),
    /** Участники группы для просмотра. */
    val members: List<GroupMemberItem> = emptyList(),
    val membersLoading: Boolean = false,
    val error: String? = null,
    val left: Boolean = false,
)

class ProfileViewModel(
    internal val repository: ChatRepository,
    private val chatId: Long,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    internal val giftRepository get() = repository
    private var loadingGifts = false

    fun loadMoreGifts() {
        val current = _state.value.gifts
        if (loadingGifts || current.next.isBlank()) return
        loadingGifts = true
        viewModelScope.launch {
            try {
                val page = repository.profileGifts(chatId, offset = current.next)
                val known = current.items.mapNotNull { it.id.takeIf(String::isNotEmpty) }.toSet()
                val items = current.items + page.items.filterNot { it.id in known }
                _state.update { it.copy(gifts = page.copy(items = items), giftLoadFailed = false) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(giftLoadFailed = true) }
            } finally {
                loadingGifts = false
            }
        }
    }

    init {
        reload()
        viewModelScope.launch {
            val items = runCatching { repository.deletedMessages(chatId) }.getOrDefault(emptyList())
            _state.update { it.copy(deleted = items) }
        }
        viewModelScope.launch {
            val avatars = runCatching { repository.avatarHistory(chatId) }.getOrDefault(emptyList())
            _state.update { it.copy(avatars = avatars) }
        }
        viewModelScope.launch {
            val gifts = runCatching { repository.profileGifts(chatId) }.getOrDefault(ProfileGifts(0, emptyList()))
            _state.update { it.copy(gifts = gifts) }
        }
        viewModelScope.launch {
            val music = repository.profileAudios(chatId)
            _state.update { it.copy(profileMusic = music) }
        }
        viewModelScope.launch {
            val recent = runCatching { repository.sharedMessages(chatId) }.getOrDefault(emptyList())
            _state.update { it.copy(shared = recent, sharedLoading = false) }
        }
        viewModelScope.launch {
            val links = runCatching { repository.sharedLinks(chatId) }.getOrDefault(emptyList())
            _state.update { it.copy(sharedLinks = links) }
        }
    }

    private var documentJob: Job? = null

    fun searchDocuments(query: String) {
        documentJob?.cancel()
        _state.update { it.copy(documents = DocumentsState(query = query)) }
        loadDocuments()
    }

    fun loadDocuments() {
        val previous = state.value.documents
        if (previous.loading || previous.next == 0L) return
        _state.update { it.copy(documents = previous.copy(loading = true, failed = false)) }
        documentJob = viewModelScope.launch {
            try {
                if (previous.next == null && previous.query.isNotBlank()) delay(300)
                val page = repository.documents(chatId, previous.query.trim(), previous.next ?: 0L)
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                val files = mergeDocuments(previous.files, page.items)
                _state.update { it.copy(documents = previous.copy(
                    files = files, next = page.next, failed = false,
                )) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(documents = previous.copy(failed = true)) }
            }
        }
    }

    suspend fun fileForOpening(fileId: Int) = repository.fileForOpening(fileId)

    fun reload() {
        viewModelScope.launch {
            try {
                val details = repository.loadProfileDetails(chatId)
                _state.update { it.copy(loading = false, details = details) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    suspend fun checkUsername(username: String): UsernameCheck =
        runCatching { repository.checkChatUsernameFor(chatId, username) }.getOrDefault(UsernameCheck.Unavailable)

    /** Сохраняет правки; возвращает предупреждения или бросает исключение. */
    suspend fun saveEdit(
        title: String?,
        description: String?,
        username: String?,
        photoPath: String?,
        removePhoto: Boolean,
    ): List<String> {
        val warnings = repository.editChat(chatId, title, description, username, photoPath, removePhoto)
        reload()
        return warnings
    }

    suspend fun loadPerms(): GroupPerms? = runCatching { repository.loadGroupPerms(chatId) }.getOrNull()

    suspend fun savePerms(perms: GroupPerms) = repository.saveGroupPerms(chatId, perms)

    suspend fun revokeLink(): String = repository.revokeInviteLink(chatId).also { reload() }

    fun deleteChat() {
        viewModelScope.launch {
            try {
                repository.deleteChatForAll(chatId)
                _state.update { it.copy(left = true) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    private val _dossier = MutableStateFlow<UserDossier?>(null)
    val dossier: StateFlow<UserDossier?> = _dossier.asStateFlow()
    private val _dossierLoading = MutableStateFlow(false)
    val dossierLoading: StateFlow<Boolean> = _dossierLoading.asStateFlow()

    fun loadDossier() {
        if (_dossierLoading.value) return
        _dossierLoading.value = true
        viewModelScope.launch {
            try {
                _dossier.value = repository.loadDossier(chatId)
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            } finally {
                _dossierLoading.value = false
            }
        }
    }

    fun toggleMute() {
        val current = _state.value.details ?: return
        val target = !current.muted
        _state.update { it.copy(details = current.copy(muted = target)) }
        viewModelScope.launch {
            try {
                repository.setMuted(chatId, target)
            } catch (e: Exception) {
                _state.update { it.copy(details = current, error = e.message) }
            }
        }
    }

    fun toggleBlock() {
        val current = _state.value.details ?: return
        val target = !current.blocked
        viewModelScope.launch {
            try {
                repository.setUserBlocked(current.id, target)
                _state.update { s -> s.copy(details = s.details?.copy(blocked = target)) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun loadMembers(query: String = "") {
        _state.update { it.copy(membersLoading = true) }
        viewModelScope.launch {
            try {
                val list = repository.loadGroupMembers(chatId, query)
                _state.update { it.copy(members = list, membersLoading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(membersLoading = false, error = e.message) }
            }
        }
    }

    fun leave() {
        viewModelScope.launch {
            try {
                repository.leaveChat(chatId)
                _state.update { it.copy(left = true) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun fileState(fileId: Int): Flow<FileState> = repository.fileState(fileId)

    fun autoDownload(fileId: Int, priority: Int) = repository.autoDownload(fileId, priority)
    fun download(fileId: Int, priority: Int = 8) = repository.download(fileId, priority)

    companion object {
        fun factory(repository: ChatRepository, chatId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer { ProfileViewModel(repository, chatId) }
        }
    }
}