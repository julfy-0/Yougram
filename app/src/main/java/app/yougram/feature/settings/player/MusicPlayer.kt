package app.yougram.feature.settings.player

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import app.yougram.core.i18n.tr
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.ui.AudioPlayback
import app.yougram.feature.settings.player.store.StoreTrack
import app.yougram.feature.settings.player.store.toMusicTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Режим повтора. */
enum class RepeatMode { OFF, ALL, ONE }

/** Откуда берутся треки. */
enum class MusicSource { TELEGRAM, DEVICE, STORE }

/** Трек очереди. [id] уникален: `tg:<fileId>` для Telegram, строка Uri для файлов на устройстве и `store:<id>` для магазина. */
data class MusicTrack(
    val id: String,
    val source: MusicSource,
    val title: String,
    val artist: String,
    val durationMs: Int,
    /** Формат для подписи («FLAC», «MP3»…). */
    val format: String = "",
    val uri: String? = null,
    val fileId: Int = 0,
    val coverFileId: Int? = null,
    val miniThumb: ByteArray? = null,
    /** Ссылка на обложку (треки магазина). */
    val coverUrl: String? = null,
    /** Лицензия трека (треки магазина). */
    val license: String = "",
    /** Размер файла в байтах (треки Telegram). */
    val size: Long = 0,
    /** Альбом из тегов файла или каталога магазина; пусто, если неизвестен. */
    val album: String = "",
)

/**
 * Постоянный ключ трека для плейлистов. fileId в TDLib не гарантированно переживает перезапуск,
 * поэтому треки Telegram узнаём по названию, длительности и размеру.
 */
val MusicTrack.key: String
    get() = if (source == MusicSource.TELEGRAM) "tg|$title|$durationMs|$size" else id

/** Итог добавления файлов: сколько добавлено, сколько пропущено (не аудио или уже были). */
data class AddResult(val added: Int, val skipped: Int)

/**
 * Встроенный плеер раздела «Музыка». Один движок (Media3 ExoPlayer) для обоих источников:
 * аудио из «Избранного» Telegram, файлы с устройства и треки магазина (воспроизводятся по сети). ExoPlayer сам определяет контейнер и кодек,
 * поэтому играют MP3, AAC/M4A, FLAC, OGG (Vorbis/Opus), OPUS, WAV, MKA/WebM, AMR, AC3/E-AC3 и др.
 * Играет, пока приложение живо (отдельного сервиса нет); управление выведено в уведомление — см. [MusicNotification].
 */
object MusicPlayer {
    private const val PREFS = "yougram_music_player"
    private const val KEY_TRACKS = "tracks"
    private const val KEY_STORE = "store_tracks"
    private const val KEY_FAV = "fav2"
    private const val MAX_FOLDER_FILES = 3000

    val SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)

    /** Расширения, которые умеет проигрывать ExoPlayer; нужны, когда провайдер файлов отдаёт общий MIME. */
    val SUPPORTED_EXTENSIONS = setOf(
        "mp3", "m4a", "m4b", "aac", "adts", "flac", "ogg", "oga", "opus", "wav", "wave",
        "mka", "webm", "weba", "amr", "awb", "ac3", "ec3", "eac3", "3gp", "mp4", "mp2",
    )

    /** Подпись форматов для пояснения на экране. */
    const val FORMATS_LABEL = "MP3, AAC, M4A, FLAC, OGG, OPUS, WAV, MKA, WebM, AMR, AC3"

    private lateinit var ctx: Context
    private var repo: ChatRepository? = null
    private var exo: ExoPlayer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var playJob: Job? = null
    private var tickJob: Job? = null
    private var curId: String? = null
    private val history = ArrayDeque<String>()
    private var inited = false

    private val tgTracks = MutableStateFlow<List<MusicTrack>>(emptyList())
    private val deviceTracks = MutableStateFlow<List<MusicTrack>>(emptyList())
    private val storeTracks = MutableStateFlow<List<MusicTrack>>(emptyList())

    /** Список «Магазин»: треки из каталога, добавленные пользователем. */
    val storeLibrary: StateFlow<List<MusicTrack>> = storeTracks.asStateFlow()

    /** Вся музыка: Telegram, устройство и магазин одним списком. */
    private val _library = MutableStateFlow<List<MusicTrack>>(emptyList())
    val library: StateFlow<List<MusicTrack>> = _library.asStateFlow()

    /** Очередь — список, из которого включили трек (вся музыка, фильтр или плейлист). */
    private val _tracks = MutableStateFlow<List<MusicTrack>>(emptyList())
    val tracks: StateFlow<List<MusicTrack>> = _tracks.asStateFlow()

    /** Трек, который сейчас загружен в плеер. */
    private val _current = MutableStateFlow<MusicTrack?>(null)
    val current: StateFlow<MusicTrack?> = _current.asStateFlow()

    /** Индекс текущего трека в очереди; -1 — его там нет. */
    private val _index = MutableStateFlow(-1)
    val index: StateFlow<Int> = _index.asStateFlow()

    private val _listLoading = MutableStateFlow(false)
    val listLoading: StateFlow<Boolean> = _listLoading.asStateFlow()

    /** Идёт чтение тегов добавленных файлов. */
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _position = MutableStateFlow(0)
    val position: StateFlow<Int> = _position.asStateFlow()

    private val _duration = MutableStateFlow(0)
    val duration: StateFlow<Int> = _duration.asStateFlow()

    private val _speed = MutableStateFlow(1f)
    val speed: StateFlow<Float> = _speed.asStateFlow()

    private val _shuffle = MutableStateFlow(false)
    val shuffle: StateFlow<Boolean> = _shuffle.asStateFlow()

    private val _repeat = MutableStateFlow(RepeatMode.OFF)
    val repeat: StateFlow<RepeatMode> = _repeat.asStateFlow()

    private val _favorites = MutableStateFlow<Set<String>>(emptySet())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    /** Текст последней ошибки воспроизведения; null — всё в порядке. */
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private fun prefs() = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun attach(context: Context, repository: ChatRepository) {
        ctx = context.applicationContext
        MusicNotification.init(ctx)
        if (!inited) {
            inited = true
            loadPrefs()
            PlaylistStore.init(ctx)
            MusicHistory.init(ctx)
        }
        if (repo !== repository) {
            repo = repository
            tgTracks.value = emptyList()
            reloadTelegram()
        }
        publishQueue()
    }

    private fun loadPrefs() {
        val p = prefs()
        deviceTracks.value = runCatching {
            val arr = JSONArray(p.getString(KEY_TRACKS, "[]"))
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                val uri = o.getString("uri")
                MusicTrack(
                    id = uri, source = MusicSource.DEVICE,
                    title = o.optString("title"), artist = o.optString("artist"),
                    durationMs = o.optInt("dur"), format = o.optString("fmt"), uri = uri,
                    album = o.optString("album"),
                )
            }
        }.getOrDefault(emptyList())
        storeTracks.value = runCatching {
            val arr = JSONArray(p.getString(KEY_STORE, "[]"))
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                MusicTrack(
                    id = o.getString("id"), source = MusicSource.STORE,
                    title = o.optString("title"), artist = o.optString("artist"),
                    durationMs = o.optInt("dur"), format = o.optString("fmt"), uri = o.getString("url"),
                    album = o.optString("album"),
                    coverUrl = o.optString("cover").takeIf { c -> c.isNotEmpty() }, license = o.optString("lic"),
                )
            }
        }.getOrDefault(emptyList())
        val fav = p.getStringSet(KEY_FAV, null)?.toSet()
            // Старый формат хранил id файлов Telegram числами.
            ?: p.getStringSet("fav", emptySet()).orEmpty().map { "tg:$it" }.toSet()
        _favorites.value = fav
        _shuffle.value = p.getBoolean("shuffle", false)
        _repeat.value = runCatching { RepeatMode.valueOf(p.getString("repeat", "OFF").orEmpty()) }.getOrDefault(RepeatMode.OFF)
    }

    private fun saveDevice() {
        val arr = JSONArray()
        deviceTracks.value.forEach {
            arr.put(
                JSONObject().put("uri", it.uri).put("title", it.title).put("artist", it.artist)
                    .put("dur", it.durationMs).put("fmt", it.format).put("album", it.album),
            )
        }
        prefs().edit().putString(KEY_TRACKS, arr.toString()).apply()
    }

    private fun saveStore() {
        val arr = JSONArray()
        storeTracks.value.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("url", it.uri).put("title", it.title).put("artist", it.artist)
                    .put("dur", it.durationMs).put("fmt", it.format).put("cover", it.coverUrl.orEmpty()).put("lic", it.license).put("album", it.album),
            )
        }
        prefs().edit().putString(KEY_STORE, arr.toString()).apply()
    }

    /** Пересобирает общий список и убирает из очереди треки, которых в нём больше нет. */
    private fun publishQueue() {
        val all = (tgTracks.value + deviceTracks.value + storeTracks.value).distinctBy { it.id }
        _library.value = all
        val byId = all.associateBy { it.id }
        _tracks.value = _tracks.value.mapNotNull { byId[it.id] }
        _index.value = curId?.let { id -> _tracks.value.indexOfFirst { it.id == id } } ?: -1
    }

    /** Делает [list] очередью и включает трек [id]; повторное нажатие на текущий трек — пауза/продолжить. */
    fun playFrom(list: List<MusicTrack>, id: String) {
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) return
        val same = curId == id
        if (_tracks.value.map { it.id } != list.map { it.id }) {
            _tracks.value = list
            history.clear()
            _index.value = curId?.let { c -> list.indexOfFirst { it.id == c } } ?: -1
        }
        if (same) toggle() else play(i)
    }

    /** Перечитывает музыку из Telegram. */
    fun reloadTelegram() {
        val r = repo ?: return
        if (_listLoading.value) return
        _listLoading.value = true
        scope.launch {
            val list = r.telegramMusic().map { m ->
                MusicTrack(
                    id = "tg:${m.fileId}", source = MusicSource.TELEGRAM,
                    title = m.name.ifBlank { tr("Трек") }, artist = m.artist,
                    durationMs = m.duration * 1000, format = formatOf(m.name, m.mimeType),
                    fileId = m.fileId, coverFileId = m.previewFileId, miniThumb = m.miniThumb, size = m.size.toLong(),
                )
            }
            tgTracks.value = list
            _listLoading.value = false
            publishQueue()
        }
    }

    fun fileState(fileId: Int): Flow<FileState>? = repo?.fileState(fileId)
    fun download(fileId: Int, priority: Int = 8) { repo?.download(fileId, priority) }

    // ---- Файлы с устройства ----

    private fun isAudio(mime: String?, name: String?): Boolean {
        if (mime != null && mime.startsWith("audio/")) return true
        if (mime == "application/ogg") return true
        return extOf(name) in SUPPORTED_EXTENSIONS
    }

    private fun extOf(name: String?): String = name.orEmpty().substringAfterLast('.', "").lowercase()

    private fun formatOf(name: String?, mime: String?): String {
        val ext = extOf(name)
        if (ext.isNotEmpty() && ext.length <= 5) return ext.uppercase()
        return when (mime?.lowercase()) {
            "audio/mpeg", "audio/mp3" -> "MP3"
            "audio/mp4", "audio/m4a", "audio/x-m4a" -> "M4A"
            "audio/aac" -> "AAC"
            "audio/flac", "audio/x-flac" -> "FLAC"
            "audio/ogg", "application/ogg" -> "OGG"
            "audio/opus" -> "OPUS"
            "audio/wav", "audio/x-wav", "audio/wave" -> "WAV"
            "audio/x-matroska" -> "MKA"
            else -> ""
        }
    }

    private fun displayName(uri: Uri): String? = runCatching {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull()

    private fun readTrack(uri: Uri): MusicTrack? {
        val name = displayName(uri)
        val mime = runCatching { ctx.contentResolver.getType(uri) }.getOrNull()
        if (!isAudio(mime, name)) return null
        var title = ""
        var artist = ""
        var album = ""
        var dur = 0
        runCatching {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, uri)
                title = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty()
                artist = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
                album = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty()
                dur = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull() ?: 0
            } finally {
                r.release()
            }
        }
        if (title.isBlank()) title = name.orEmpty().substringBeforeLast('.').ifBlank { tr("Трек") }
        return MusicTrack(
            id = uri.toString(), source = MusicSource.DEVICE, title = title, artist = artist,
            durationMs = dur, format = formatOf(name, mime), uri = uri.toString(), album = album,
        )
    }

    /** Добавляет выбранные файлы в плейлист устройства. */
    suspend fun addFiles(uris: List<Uri>): AddResult {
        _busy.value = true
        try {
            val known = deviceTracks.value.mapTo(HashSet()) { it.id }
            var skipped = 0
            val added = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    runCatching {
                        ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    if (!known.add(uri.toString())) { skipped++; return@mapNotNull null }
                    readTrack(uri).also { if (it == null) skipped++ }
                }
            }
            if (added.isNotEmpty()) {
                deviceTracks.value = deviceTracks.value + added
                saveDevice()
                publishQueue()
            }
            return AddResult(added.size, skipped)
        } finally {
            _busy.value = false
        }
    }

    /** Добавляет все аудиофайлы из папки (включая вложенные). */
    suspend fun addFolder(tree: Uri): AddResult {
        runCatching { ctx.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        _busy.value = true
        try {
            val files = withContext(Dispatchers.IO) { scanTree(tree) }
            return addFiles(files)
        } finally {
            _busy.value = false
        }
    }

    private fun scanTree(tree: Uri): List<Uri> {
        val out = mutableListOf<Uri>()
        fun walk(docId: String) {
            if (out.size >= MAX_FOLDER_FILES) return
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
            val rows = mutableListOf<Triple<String, String, String>>()
            runCatching {
                ctx.contentResolver.query(
                    children,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_MIME_TYPE,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    ),
                    null, null, null,
                )?.use { c ->
                    while (c.moveToNext()) rows += Triple(c.getString(0), c.getString(1).orEmpty(), c.getString(2).orEmpty())
                }
            }
            for ((id, mime, name) in rows) {
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) walk(id)
                else if (isAudio(mime, name)) out += DocumentsContract.buildDocumentUriUsingTree(tree, id)
                if (out.size >= MAX_FOLDER_FILES) return
            }
        }
        walk(DocumentsContract.getTreeDocumentId(tree))
        return out
    }

    fun removeDevice(id: String) {
        val list = deviceTracks.value
        if (list.none { it.id == id }) return
        if (curId == id) stop()
        deviceTracks.value = list.filterNot { it.id == id }
        saveDevice()
        publishQueue()
    }

    fun clearDevice() {
        if (_current.value?.source == MusicSource.DEVICE) stop()
        deviceTracks.value = emptyList()
        saveDevice()
        publishQueue()
    }

    // ---- Магазин ----

    /** Добавляет трек каталога в список «Магазин» (повторно не добавляет). */
    fun addStore(t: StoreTrack) {
        val m = t.toMusicTrack()
        if (storeTracks.value.any { it.id == m.id }) return
        storeTracks.value = storeTracks.value + m
        saveStore()
        publishQueue()
    }

    /**
     * Весь каталог магазина сразу становится списком «Магазин»: добавлять треки вручную не нужно.
     * Пустой ответ (например, сбой каталога) старый список не стирает.
     */
    fun syncStore(items: List<StoreTrack>) {
        if (items.isEmpty()) return
        val list = items.sortedByDescending { it.added }.map { it.toMusicTrack() }.distinctBy { it.id }
        if (list == storeTracks.value) return
        storeTracks.value = list
        saveStore()
        publishQueue()
    }

    /** Добавляет трек (если его ещё нет) и включает его; очередь — треки магазина. */
    fun playStore(t: StoreTrack) {
        addStore(t)
        playFrom(storeTracks.value, "store:${t.id}")
    }

    fun removeStore(id: String) {
        val list = storeTracks.value
        if (list.none { it.id == id }) return
        if (curId == id) stop()
        storeTracks.value = list.filterNot { it.id == id }
        saveStore()
        publishQueue()
    }

    fun clearStore() {
        if (_current.value?.source == MusicSource.STORE) stop()
        storeTracks.value = emptyList()
        saveStore()
        publishQueue()
    }

    // ---- Воспроизведение ----

    private fun player(): ExoPlayer {
        exo?.let { return it }
        val p = ExoPlayer.Builder(ctx)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        p.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_BUFFERING -> _loading.value = true
                    Player.STATE_READY -> {
                        _loading.value = false
                        val d = p.duration
                        if (d != C.TIME_UNSET && d > 0) _duration.value = d.toInt()
                        startTick()
                    }
                    Player.STATE_ENDED -> next(auto = true)
                    else -> Unit
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                _playing.value = playWhenReady && p.playbackState != Player.STATE_ENDED
                if (_playing.value) startTick()
            }

            override fun onPlayerError(error: PlaybackException) {
                _loading.value = false
                _playing.value = false
                _error.value = if (_current.value?.source == MusicSource.STORE) {
                    tr("Не удалось воспроизвести трек из магазина: проверьте подключение к интернету")
                } else {
                    tr("Не удалось воспроизвести: формат не поддерживается или файл повреждён")
                }
            }
        })
        exo = p
        return p
    }

    fun play(i: Int, fromHistory: Boolean = false) {
        val t = _tracks.value.getOrNull(i) ?: return
        if (!fromHistory) curId?.takeIf { it != t.id }?.let {
            history.addLast(it)
            if (history.size > 50) history.removeFirst()
        }
        playTrack(t)
    }

    private fun playTrack(t: MusicTrack) {
        playJob?.cancel()
        val p = player()
        p.stop()
        // Голосовые и музыка не должны звучать одновременно.
        AudioPlayback.stop()
        curId = t.id
        _current.value = t
        MusicHistory.trackPlayed(t)
        _index.value = _tracks.value.indexOfFirst { it.id == t.id }
        _error.value = null
        _loading.value = true
        _position.value = 0
        _duration.value = t.durationMs
        t.coverFileId?.let { download(it, 8) }
        playJob = scope.launch {
            val uri: String? = when (t.source) {
                MusicSource.DEVICE, MusicSource.STORE -> t.uri
                MusicSource.TELEGRAM -> {
                    val r = repo
                    if (r == null) null else {
                        var path = r.fileState(t.fileId).first().path
                        if (path == null) {
                            r.download(t.fileId, 16)
                            path = withTimeoutOrNull(180_000) { r.fileState(t.fileId).first { it.path != null }.path }
                        }
                        path?.let { Uri.fromFile(File(it)).toString() }
                    }
                }
            }
            if (uri == null) {
                _loading.value = false
                _error.value = tr("Не удалось загрузить трек")
                return@launch
            }
            p.setMediaItem(MediaItem.fromUri(uri))
            p.setPlaybackSpeed(_speed.value)
            p.prepare()
            p.play()
        }
    }

    fun toggle() {
        val p = exo
        val has = p != null && curId != null && p.mediaItemCount > 0 && _error.value == null
        if (!has) {
            if (_loading.value && curId != null) return
            if (_tracks.value.isEmpty()) _tracks.value = _library.value
            if (_tracks.value.isEmpty()) return
            play(_index.value.takeIf { it >= 0 } ?: 0)
            return
        }
        if (p!!.playWhenReady) {
            p.pause()
        } else {
            AudioPlayback.stop()
            if (p.playbackState == Player.STATE_ENDED) p.seekTo(0)
            p.play()
        }
    }

    /** Ставит на паузу (когда начинает звучать голосовое сообщение). */
    fun pause() {
        exo?.pause()
    }

    private fun stop() {
        playJob?.cancel()
        exo?.let { it.stop(); it.clearMediaItems() }
        curId = null
        _current.value = null
        _index.value = -1
        _playing.value = false
        _loading.value = false
        _position.value = 0
        _duration.value = 0
    }

    fun next(auto: Boolean = false) {
        val list = _tracks.value
        val n = list.size
        if (n == 0) return
        val cur = _index.value
        if (auto && _repeat.value == RepeatMode.ONE && cur >= 0) { play(cur); return }
        if (_shuffle.value && n > 1) {
            var i: Int
            do { i = (0 until n).random() } while (i == cur)
            play(i)
            return
        }
        val i = cur + 1
        when {
            i < n -> play(i)
            !auto || _repeat.value == RepeatMode.ALL -> play(0)
            else -> {   // плейлист закончился
                playJob?.cancel()
                exo?.let { it.pause(); it.seekTo(0) }
                _playing.value = false
                _position.value = 0
            }
        }
    }

    fun prev() {
        val n = _tracks.value.size
        if (n == 0) return
        if (_position.value > 3000 && exo != null && curId != null) { seekTo(0f); return }
        val last = history.removeLastOrNull()
        val hi = last?.let { id -> _tracks.value.indexOfFirst { it.id == id } } ?: -1
        if (hi >= 0) { play(hi, fromHistory = true); return }
        val i = _index.value - 1
        play(if (i >= 0) i else n - 1, fromHistory = true)
    }

    fun seekTo(fraction: Float) {
        val p = exo ?: return
        val d = _duration.value
        if (d <= 0 || curId == null) return
        val pos = (d * fraction.coerceIn(0f, 1f)).toInt()
        p.seekTo(pos.toLong())
        _position.value = pos
    }

    fun cycleSpeed() {
        val i = SPEEDS.indexOf(_speed.value)
        _speed.value = SPEEDS[(i + 1) % SPEEDS.size]
        exo?.setPlaybackSpeed(_speed.value)
    }

    fun toggleShuffle() {
        _shuffle.value = !_shuffle.value
        prefs().edit().putBoolean("shuffle", _shuffle.value).apply()
    }

    fun cycleRepeat() {
        _repeat.value = when (_repeat.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        prefs().edit().putString("repeat", _repeat.value.name).apply()
    }

    fun toggleFavorite(id: String) {
        val set = _favorites.value
        _favorites.value = if (id in set) set - id else set + id
        prefs().edit().putStringSet(KEY_FAV, _favorites.value).apply()
    }

    private fun startTick() {
        if (tickJob?.isActive == true) return
        tickJob = scope.launch {
            while (_playing.value) {
                val p = exo
                if (p != null && !_loading.value) _position.value = p.currentPosition.toInt()
                delay(250)
            }
        }
    }
}
