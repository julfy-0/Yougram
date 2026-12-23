package app.yougram.feature.chat.ui

import android.media.MediaPlayer
import android.view.Surface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Один общий плеер для голосовых и кружков: одновременно звучит только одно сообщение. */
object AudioPlayback {
    private var player: MediaPlayer? = null

    private val _current = MutableStateFlow<Int?>(null)

    /** id файла, который сейчас загружен в плеер (играет или на паузе). */
    val current: StateFlow<Int?> = _current.asStateFlow()

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    /** Чат, из которого запущено сообщение; null — запуск не из чата, мини-плеер не нужен. */
    var sourceChat: Long? = null
        private set
    private var videoSurface: Surface? = null

    private val _video = MutableStateFlow(false)
    val video: StateFlow<Boolean> = _video.asStateFlow()

    private val _openChats = MutableStateFlow<List<Long>>(emptyList())

    /** Чаты, открытые на экране прямо сейчас. */
    val openChats: StateFlow<List<Long>> = _openChats.asStateFlow()

    fun chatShown(chatId: Long) { _openChats.value = _openChats.value + chatId }
    fun chatHidden(chatId: Long) { _openChats.value = _openChats.value - chatId }

    /** Подключает картинку кружка. Звук идёт и без неё — например, после выхода из чата. */
    fun attach(fileId: Int, surface: Surface) {
        if (_current.value != fileId) return
        videoSurface = surface
        runCatching { player?.setSurface(surface) }
    }

    fun detach(surface: Surface) {
        if (videoSurface !== surface) return
        videoSurface = null
        runCatching { player?.setSurface(null) }
    }

    /** Пауза или продолжение того, что уже загружено (для мини-плеера). */
    fun pauseResume() {
        val active = player ?: return
        if (active.isPlaying) {
            active.pause()
            _playing.value = false
        } else {
            app.yougram.feature.settings.player.MusicPlayer.pause()
            active.start()
            _playing.value = true
        }
    }

    fun toggle(fileId: Int, path: String, chatId: Long? = null, video: Boolean = false) {
        val active = player
        if (_current.value == fileId && active != null) {
            pauseResume()
            return
        }
        stop()
        // Музыка из настроек и голосовые не звучат одновременно.
        app.yougram.feature.settings.player.MusicPlayer.pause()
        val p = MediaPlayer()
        try {
            p.setDataSource(path)
            p.setOnCompletionListener { stop() }
            p.setOnErrorListener { _, _, _ ->
                stop()
                true
            }
            p.prepare()
            p.start()
        } catch (e: Exception) {
            runCatching { p.release() }
            return
        }
        player = p
        sourceChat = chatId
        _video.value = video
        _current.value = fileId
        _playing.value = true
    }

    fun seek(fileId: Int, path: String, fraction: Float, chatId: Long? = null) {
        if (_current.value != fileId) toggle(fileId, path, chatId)
        val active = player ?: return
        if (_current.value != fileId) return
        runCatching {
            val position = fraction.coerceIn(0f, 1f)
            if (active.duration > 0) {
                active.seekTo((active.duration * position).toInt())
                _progress.value = position
            }
        }
    }

    /** Обновляет прогресс; вызывается из UI, пока сообщение играет. */
    fun tick() {
        val p = player ?: return
        val total = runCatching { p.duration }.getOrDefault(0)
        if (total > 0) _progress.value = (p.currentPosition.toFloat() / total).coerceIn(0f, 1f)
    }

    fun stop() {
        runCatching { player?.release() }
        player = null
        videoSurface = null
        sourceChat = null
        _video.value = false
        _current.value = null
        _playing.value = false
        _progress.value = 0f
    }
}
