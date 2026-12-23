package app.yougram.feature.stories.ui

import app.yougram.core.i18n.tr
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.yougram.feature.stories.data.StoriesRepository
import app.yougram.feature.stories.data.StoryAudience
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import android.content.Context
import android.net.Uri
import java.io.File
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.update

internal data class StoryDraft(
    val media: PreparedMedia? = null,
    val preparing: Boolean = false,
    val publishing: Boolean = false,
    val premium: Boolean = false,
    val error: String? = null,
    val confirmed: Boolean? = null,
) {
    val busy get() = preparing || publishing
}

internal class StoryComposerViewModel(private val repo: StoriesRepository) : ViewModel() {
    private val _draft = MutableStateFlow(StoryDraft())
    val draft = _draft.asStateFlow()

    init {
        viewModelScope.launch {
            val premium = repo.premium()
            _draft.update { it.copy(premium = premium) }
        }
    }

    val history = StoryHistory()
    suspend fun contacts() = repo.storyContacts()
    fun select(context: Context, uri: Uri, capture: File? = null) {
        if (_draft.value.busy) return
        val old = _draft.value.media
        _draft.update { it.copy(preparing = true, error = null) }
        val app = context.applicationContext
        viewModelScope.launch {
            try {
                val media = prepareStory(app, uri)
                history.reset(media.initialEdits())
                _draft.update { it.copy(media = media, preparing = false) }
                if (old != null) withContext(Dispatchers.IO) { File(old.path).delete() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = if (e is StoryMediaException)
                    e.message else tr("Не удалось подготовить файл. Выберите другое фото или видео до 60 секунд")
                _draft.update { it.copy(preparing = false, error = message) }
            } finally { capture?.delete() }
        }
    }

    fun publish(context: Context, caption: String, audience: StoryAudience, hours: Int, protect: Boolean, edit: StoryEdits) {
        val state = _draft.value
        val media = state.media ?: return
        if (state.busy || state.confirmed != null) return
        _draft.update { it.copy(publishing = true, error = null) }
        viewModelScope.launch {
            var edited: File? = null
            var keepFile = false
            try {
                val output = exportStory(context, media, edit)
                edited = output.file
                val confirmed = repo.post(output.file.path, output.video, output.duration,
                    caption.trim(), audience, hours * 3600, protect, output.cover, edit.link, edit.recipients.toLongArray())
                keepFile = !confirmed
                _draft.update { it.copy(confirmed = confirmed, publishing = false) }
            } catch (e: CancellationException) {
                keepFile = true
                throw e
            } catch (e: Exception) {
                val message = when {
                    e is StoryMediaException || e is IllegalStateException -> e.message
                    e.message?.contains("CAPTION_TOO_LONG") == true -> tr("Сократите подпись к истории")
                    else -> tr("Не удалось опубликовать историю. Проверьте соединение и попробуйте ещё раз")
                }
                _draft.update { it.copy(publishing = false, error = message) }
            } finally {
                if (!keepFile) edited?.delete()
            }
        }
    }

    override fun onCleared() {
        val state = _draft.value
        state.media?.let { File(it.path).delete() }
        history.clearMusic()
    }

    companion object {
        fun factory(repo: StoriesRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { StoryComposerViewModel(repo) }
        }
    }
}