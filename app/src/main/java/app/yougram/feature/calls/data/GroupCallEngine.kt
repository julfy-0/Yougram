package app.yougram.feature.calls.data

import app.yougram.BuildConfig

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import app.yougram.core.telegram.TelegramException
import app.yougram.core.telegram.getOrThrow
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.GroupCallJoinParameters
import dev.g000sha256.tdl.dto.GroupCallParticipant
import dev.g000sha256.tdl.dto.GroupCallVideoQualityFull
import dev.g000sha256.tdl.dto.GroupCallVideoQualityMedium
import dev.g000sha256.tdl.dto.GroupCallVideoQualityThumbnail
import dev.g000sha256.tdl.dto.GroupCallParticipantVideoInfo
import dev.g000sha256.tdl.dto.MessageSender
import dev.g000sha256.tdl.dto.MessageSenderUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.math.roundToInt
import org.telegram.messenger.voip.Instance
import org.telegram.messenger.voip.NativeInstance
import org.telegram.messenger.voip.VideoCapturerDevice
import org.webrtc.VideoFrame
import org.telegram.messenger.voip.VoIPService
import org.webrtc.VideoSink
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap

/** Видеопоток в голосовом чате: камера или демонстрация экрана участника либо единый поток эфира ([endpointId] = "unified"). */
data class GroupVideoSource(
    val endpointId: String,
    /** Ключ участника («u<id>» / «c<id>»); пусто у эфира. */
    val participantKey: String,
    val isScreen: Boolean,
    val paused: Boolean,
)

/** Подключённый голосовой чат. [speaking] — SSRC говорящих (0 — вы). */
data class GroupCallSession(
    val chatId: Long,
    val groupCallId: Int,
    val connected: Boolean,
    val muted: Boolean,
    val speaking: Set<Int>,
    val error: String? = null,
    /** Своя рука поднята (просьба разрешить говорить). */
    val handRaised: Boolean = false,
    /** Локальная громкость участников в процентах по SSRC (0–200); нет записи — 100. */
    val volumes: Map<Int, Int> = emptyMap(),
    /** Просмотр эфира (RTMP): вы только слушаете, в чат не входили, микрофона и руки нет. */
    val streaming: Boolean = false,
    /** Доступные видеопотоки: участников и эфира. Показ — через [GroupCallEngine.attachVideo]. */
    val videos: List<GroupVideoSource> = emptyList(),
    /** Своя камера включена и отправляется участникам. */
    val cameraOn: Boolean = false,
    val frontCamera: Boolean = true,
    /** Своя демонстрация экрана идёт (второй экземпляр tgcalls + служба mediaProjection). */
    val screenOn: Boolean = false,
    /** Пропала сеть: движок пробует войти заново, когда она вернётся. */
    val reconnecting: Boolean = false,
)

/**
 * Звук голосового чата на нативном tgcalls (NativeInstance.makeGroup из модуля :voip).
 * Порядок как в VoIPService Telegram-Android: makeGroup → resetGroupInstance (движок отдаёт join-payload и SSRC) →
 * TDLib joinVideoChat → setJoinResponsePayload. Микрофон при входе выключен. Все обращения к TDLib — здесь.
 *
 * Просмотр эфира (RTMP, только звук): [watchStream] — prepareForStream(true), движок сам просит части
 * (requestBroadcastPart), мы берём их у TDLib (getGroupCallStreamSegment) и отдаём в onStreamPartAvailable.
 *
 * Видео (приём): потоки камеры и экрана участников берутся из GroupCallParticipant.videoInfo / screenSharingVideoInfo
 * и выводятся на поверхность через [attachVideo] (NativeInstance.addIncomingVideoOutput). У эфира один поток "unified".
 * Громкость участника, выбранная в окне, отправляется и на сервер (setGroupCallParticipantVolumeLevel, с задержкой).
 *
 * Своя камера: [setCameraEnabled] (setupOutgoingVideo + повторный вход с видео-payload), превью — [attachLocal].
 * Переподключение: при возврате сети, если движок не соединился, повторно запрашивается join-payload (resetGroupInstance).
 *
 * Не поддержано: демонстрация экрана (нужен MediaProjection и нативный захват в :voip), конференции с шифрованием.
 */
class GroupCallEngine(
    context: Context,
    private val clientProvider: () -> TdlClient,
    private val scope: CoroutineScope,
    private val audio: CallAudio,
    private val busyWithCall: () -> Boolean,
) {
    private val app = context.applicationContext

    private val _state = MutableStateFlow<GroupCallSession?>(null)
    val state: StateFlow<GroupCallSession?> = _state.asStateFlow()

    private val lock = Any()

    /** Превью своей камеры: кадры tgcalls идут сюда, а дальше — в поверхность окна (если она есть). */
    private class LocalSink : org.webrtc.VideoSink {
        @Volatile var target: org.webrtc.VideoSink? = null
        override fun onFrame(frame: VideoFrame) {
            target?.onFrame(frame)
        }
    }

    private val localSink = LocalSink()
    private var netCallback: ConnectivityManager.NetworkCallback? = null
    private var reconnectJob: Job? = null
    @Volatile private var netLost = false
    private var instance: NativeInstance? = null

    /** Демонстрация экрана: второй групповой экземпляр tgcalls со своим источником кадров (указатель из createVideoCapturer). */
    private var screenInstance: NativeInstance? = null
    private var screenCapturer = 0L

    /** Служба сообщает, что она уже работает с типом mediaProjection (без этого MediaProjection получить нельзя). */
    internal val screenServiceReady = MutableStateFlow(false)

    /** Превью экрана не показываем: нативный код только требует непустой приёмник. */
    private val screenSink = VideoSink { }
    private var me: MessageSender? = null
    private var watchJob: Job? = null

    /** Запросы частей эфира по метке времени; отмена приходит от движка. */
    private val streamJobs = ConcurrentHashMap<Long, Job>()

    /** Серверное время минус местное, мс (из requestCurrentTime); нужно для responseTs. */
    @Volatile
    private var serverClockOffset = 0L

    private class VideoEntry(val source: GroupVideoSource, val groups: Array<NativeInstance.SsrcGroup>, val userId: Long)

    /** Видеопотоки участников по endpointId и нативные приёмники, уже подключённые к поверхностям. */
    private val videoEntries = ConcurrentHashMap<String, VideoEntry>()
    private val attached = ConcurrentHashMap<String, Long>()
    private val attachedSinks = ConcurrentHashMap<String, VideoSink>()

    /** SSRC → участник целиком (нужен для громкости на сервере) и отложенная отправка громкости. */
    private val senderBySsrc = ConcurrentHashMap<Int, MessageSender>()
    private val volumeJobs = ConcurrentHashMap<Int, Job>()

    /** SSRC участника → его userId (0 для каналов и анонимных). Наполняется обновлениями TDLib. */
    private val bySsrc = ConcurrentHashMap<Int, Long>()

    /** Подключиться к голосовому чату. Возвращается, когда движок запущен; соединение отражает [state].connected. */
    suspend fun join(chatId: Long, groupCallId: Int) {
        check(_state.value == null) { "Вы уже в голосовом чате" }
        check(!busyWithCall()) { "Сначала завершите текущий звонок" }
        val client = clientProvider()
        me = client.getChat(chatId = chatId).getOrThrow().videoChat.defaultParticipantId
            ?: MessageSenderUser(userId = client.getMe().getOrThrow().id)
        resetMaps()
        _state.value = GroupCallSession(chatId, groupCallId, connected = false, muted = true, speaking = emptySet())
        audio.start(false)
        audio.setRoute(AudioRoute.SPEAKER)
        GroupCallService.start(app, viewer = false)
        try {
            val created = createInstance(groupCallId)
            created.setOnStateUpdatedListener { st -> _state.update { if (it == null || it.streaming) it else it.copy(connected = st == 1, reconnecting = if (st == 1) false else it.reconnecting) } }
            synchronized(lock) { instance = created }
            created.setMuteMicrophone(true)
            watch(groupCallId)
            watchNetwork()
            created.resetGroupInstance(false, false)
        } catch (e: Throwable) {
            leave()
            throw e
        }
    }

    private suspend fun createInstance(groupCallId: Int): NativeInstance = withContext(Dispatchers.IO) {
        NativeInstance.makeGroup(
            app, if (BuildConfig.DEBUG) java.io.File(app.cacheDir, "group_call.log").absolutePath else "", true,
            { ssrc, json -> onPayload(groupCallId, ssrc, json) },
            { uids, levels, voice -> onLevels(uids, levels, voice) },
            { task, ssrcs -> onUnknownSsrcs(task, ssrcs) },
            { ts, duration, channel, quality -> onStreamPartRequest(ts, duration, channel, quality) },
            { ts, _, _, _ -> streamJobs.remove(ts)?.cancel() },
            { task -> onCurrentTimeRequest(task) },
        )
    }

    private fun resetMaps() {
        bySsrc.clear()
        senderBySsrc.clear()
        videoEntries.clear()
        attached.clear()
        attachedSinks.clear()
        volumeJobs.values.forEach { it.cancel() }
        volumeJobs.clear()
    }

    /**
     * Смотреть эфир (RTMP или трансляцию): без входа в чат через joinVideoChat. Звук идёт сразу, видео — когда
     * окно подключит поверхность к потоку "unified" ([attachVideo]). Громкость эфира — общая громкость устройства.
     */
    suspend fun watchStream(chatId: Long, groupCallId: Int) {
        check(_state.value == null) { "Вы уже в голосовом чате" }
        check(!busyWithCall()) { "Сначала завершите текущий звонок" }
        me = null
        resetMaps()
        streamJobs.clear()
        serverClockOffset = 0L
        _state.value = GroupCallSession(
            chatId, groupCallId, connected = false, muted = true, speaking = emptySet(), streaming = true,
            videos = listOf(GroupVideoSource(STREAM_ENDPOINT, "", isScreen = false, paused = false)),
        )
        audio.start(false)
        audio.setRoute(AudioRoute.SPEAKER)
        GroupCallService.start(app, viewer = true)
        try {
            val created = createInstance(groupCallId)
            synchronized(lock) { instance = created }
            created.setMuteMicrophone(true)
            created.prepareForStream(true)
            _state.update { it?.copy(connected = true) }
        } catch (e: Throwable) {
            leave()
            throw e
        }
    }

    /** Движок просит часть эфира: берём у TDLib и отдаём обратно (ошибка времени → NotReady или Resync). */
    private fun onStreamPartRequest(ts: Long, duration: Long, channel: Int, quality: Int) {
        val s = _state.value?.takeIf { it.streaming } ?: return
        val token = synchronized(lock) { instance } ?: return
        val job = scope.launch(Dispatchers.IO, start = CoroutineStart.LAZY) {
            var data: ByteArray? = null
            var missing = 0 // 0 — не готова, -1 — нужна повторная синхронизация
            try {
                data = clientProvider().getGroupCallStreamSegment(
                    groupCallId = s.groupCallId, timeOffset = ts, scale = if (duration >= 1000) 0 else 1,
                    channelId = channel,
                    videoQuality = if (channel == 0) null else when (quality) {
                        NativeInstance.VIDEO_QUALITY_THUMBNAIL -> GroupCallVideoQualityThumbnail()
                        NativeInstance.VIDEO_QUALITY_MEDIUM -> GroupCallVideoQualityMedium()
                        else -> GroupCallVideoQualityFull()
                    },
                ).getOrThrow().data
            } catch (e: CancellationException) {
                throw e
            } catch (e: TelegramException) {
                if (e.message.contains("TIME_TOO_SMALL") || e.message.contains("TIME_INVALID")) missing = -1
            } catch (_: Exception) {
            }
            val responseTs = System.currentTimeMillis() + serverClockOffset
            val part = data
            synchronized(lock) {
                if (instance !== token || !isActive) return@launch
                if (part != null && part.isNotEmpty()) {
                    val buf = ByteBuffer.allocateDirect(part.size)
                    buf.put(part)
                    buf.rewind()
                    token.onStreamPartAvailable(ts, buf, part.size, responseTs, channel, quality)
                } else {
                    token.onStreamPartAvailable(ts, null, missing, responseTs, channel, quality)
                }
            }
        }
        streamJobs[ts] = job
        job.invokeOnCompletion { streamJobs.remove(ts, job) }
        job.start()
    }

    /** Движок просит текущее время эфира: берём последнюю метку из списка потоков чата. */
    private fun onCurrentTimeRequest(taskPtr: Long) {
        val s = _state.value?.takeIf { it.streaming } ?: return
        val token = synchronized(lock) { instance } ?: return
        scope.launch(Dispatchers.IO) {
            val fromServer = try {
                clientProvider().getGroupCallStreams(groupCallId = s.groupCallId).getOrThrow().streams.firstOrNull()?.timeOffset
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            val time = fromServer ?: System.currentTimeMillis()
            serverClockOffset = time - System.currentTimeMillis()
            synchronized(lock) { if (instance === token) token.onRequestTimeComplete(taskPtr, time) }
        }
    }

    private fun watch(groupCallId: Int) {
        watchJob?.cancel()
        val client = clientProvider()
        watchJob = scope.launch {
            launch {
                client.groupCallParticipantUpdates.collect { u ->
                    if (u.groupCallId != groupCallId) return@collect
                    onParticipant(u.participant)
                }
            }
            runCatching { client.loadGroupCallParticipants(groupCallId = groupCallId, limit = 100) }
        }
    }

    /** Обновление участника: SSRC → отправитель, видеопотоки, громкость, заданная на сервере. */
    private fun onParticipant(p: GroupCallParticipant) {
        if (p.audioSourceId != 0) {
            bySsrc[p.audioSourceId] = (p.participantId as? MessageSenderUser)?.userId ?: 0L
            senderBySsrc[p.audioSourceId] = p.participantId
        }
        if (p.isCurrentUser) return
        val key = senderKeyOf(p.participantId)
        val userId = (p.participantId as? MessageSenderUser)?.userId ?: 0L
        val fresh = mutableListOf<VideoEntry>()
        fun add(info: GroupCallParticipantVideoInfo?, screen: Boolean) {
            if (info == null || info.endpointId.isEmpty()) return
            val groups = info.sourceGroups.map { NativeInstance.SsrcGroup(it.semantics, it.sourceIds) }.toTypedArray()
            fresh += VideoEntry(GroupVideoSource(info.endpointId, key, screen, info.isPaused), groups, userId)
        }
        add(p.videoInfo, false)
        add(p.screenSharingVideoInfo, true)
        var changed = false
        for (e in videoEntries.values.toList()) {
            if (e.source.participantKey == key && fresh.none { it.source.endpointId == e.source.endpointId }) {
                videoEntries.remove(e.source.endpointId)
                detach(e.source.endpointId)
                changed = true
            }
        }
        for (e in fresh) {
            if (videoEntries.put(e.source.endpointId, e)?.source != e.source) changed = true
        }
        if (changed) _state.update { it?.copy(videos = videoEntries.values.map { v -> v.source }) }

        val ssrc = p.audioSourceId
        val level = p.volumeLevel
        if (ssrc != 0 && level in 1..20000 && volumeJobs[ssrc]?.isActive != true) {
            val percent = (level / 100.0).roundToInt()
            if (percent != (_state.value?.volumes?.get(ssrc) ?: 100)) {
                synchronized(lock) { instance?.setVolume(ssrc, percent / 100.0) }
                _state.update { it?.copy(volumes = it.volumes + (ssrc to percent)) }
            }
        }
    }

    private fun senderKeyOf(s: MessageSender): String = when (s) {
        is MessageSenderUser -> "u${s.userId}"
        is dev.g000sha256.tdl.dto.MessageSenderChat -> "c${s.chatId}"
        else -> s.toString()
    }

    /**
     * Подключить приёмник кадров к видеопотоку [endpointId] ([sink] != null) или отключить ([sink] == null).
     * Вызывать с главного потока; приёмник, оставшийся после выхода из чата, безопасен (всё очищается в [leave]).
     */
    fun attachVideo(endpointId: String, sink: VideoSink?) {
        if (sink == null) {
            detach(endpointId)
            return
        }
        val inst = synchronized(lock) { instance } ?: return
        val streaming = _state.value?.streaming == true
        val entry = videoEntries[endpointId]
        if (entry == null && !(streaming && endpointId == STREAM_ENDPOINT)) return
        detach(endpointId)
        val ptr = synchronized(lock) {
            if (instance !== inst) return
            runCatching {
                inst.addIncomingVideoOutput(
                    if (streaming) NativeInstance.VIDEO_QUALITY_FULL else NativeInstance.VIDEO_QUALITY_MEDIUM,
                    endpointId, entry?.groups ?: emptyArray(), sink, entry?.userId ?: 0L,
                )
            }.getOrDefault(0L)
        }
        if (ptr != 0L) {
            attached[endpointId] = ptr
            attachedSinks[endpointId] = sink
        }
    }

    /** Отключить приёмник только если к потоку всё ещё подключён именно [sink] (замена поверхности не рвёт новую). */
    fun detachVideo(endpointId: String, sink: VideoSink) {
        if (attachedSinks[endpointId] !== sink) return
        detach(endpointId)
    }

    private fun detach(endpointId: String) {
        attachedSinks.remove(endpointId)
        val ptr = attached.remove(endpointId) ?: return
        synchronized(lock) { runCatching { instance?.removeIncomingVideoOutput(ptr) } }
    }

    /** Движок отдал данные входа: сообщаем их TDLib и возвращаем ответ в движок. */
    private fun onPayload(groupCallId: Int, ssrc: Int, json: String) {
        if (_state.value == null) return
        scope.launch {
            try {
                val response = clientProvider().joinVideoChat(
                    groupCallId = groupCallId,
                    participantId = me,
                    joinParameters = GroupCallJoinParameters(
                        audioSourceId = ssrc, payload = json, isMuted = _state.value?.muted != false, isMyVideoEnabled = _state.value?.cameraOn == true,
                    ),
                    inviteHash = "",
                ).getOrThrow()
                synchronized(lock) { instance?.setJoinResponsePayload(response.text) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it?.copy(error = e.message ?: "Не удалось подключиться") }
            }
        }
    }

    private fun onLevels(uids: IntArray, levels: FloatArray, voice: BooleanArray) {
        val speaking = HashSet<Int>()
        for (i in uids.indices) {
            if (voice.getOrElse(i) { false } || levels.getOrElse(i) { 0f } > 0.1f) speaking += uids[i]
        }
        _state.update { it?.copy(speaking = speaking) }
    }

    /** Движок не знает SSRC: ждём обновления участников (до 3 с) и отвечаем найденными. */
    private fun onUnknownSsrcs(taskPtr: Long, ssrcs: IntArray) {
        val token = instance ?: return
        scope.launch {
            var tries = 0
            while (tries < 6 && !ssrcs.all { bySsrc.containsKey(it) }) {
                delay(500)
                tries++
            }
            val found = ssrcs.filter { bySsrc.containsKey(it) }
                .map { VoIPService.RequestedParticipant(it, bySsrc[it] ?: 0L) }
                .toTypedArray()
            synchronized(lock) {
                if (instance === token) token.onMediaDescriptionAvailable(taskPtr, found)
            }
        }
    }

    /** Подключить поверхность превью своей камеры ([sink] != null) или отключить ([sink] == null). Главный поток. */
    fun attachLocal(sink: VideoSink?) {
        localSink.target = sink
    }

    /**
     * Включить или выключить свою камеру. Первое включение создаёт камеру в tgcalls и просит новый join-payload
     * (с видео) — он уходит в TDLib через [onPayload]; следующие включения только переключают состояние и флаг на сервере.
     */
    suspend fun setCameraEnabled(enable: Boolean) {
        val s = _state.value ?: return
        if (s.streaming) return
        val inst = synchronized(lock) { instance } ?: return
        val client = clientProvider()
        if (enable) {
            _state.update { it?.copy(cameraOn = true) }
            GroupCallService.start(app, viewer = false, camera = true)
            try {
                val first = withContext(Dispatchers.IO) {
                    synchronized(lock) {
                        if (instance !== inst) return@withContext null
                        if (inst.hasVideoCapturer()) {
                            inst.setVideoState(Instance.VIDEO_STATE_ACTIVE)
                            false
                        } else {
                            inst.setupOutgoingVideo(localSink, if (s.frontCamera) 1 else 0)
                            inst.resetGroupInstance(true, false)
                            true
                        }
                    }
                }
                if (first == false) client.toggleGroupCallIsMyVideoEnabled(groupCallId = s.groupCallId, isMyVideoEnabled = true).getOrThrow()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it?.copy(cameraOn = false) }
                GroupCallService.start(app, viewer = false, camera = false)
                throw e
            }
        } else {
            _state.update { it?.copy(cameraOn = false) }
            withContext(Dispatchers.IO) {
                synchronized(lock) { if (instance === inst && inst.hasVideoCapturer()) inst.setVideoState(Instance.VIDEO_STATE_INACTIVE) }
            }
            GroupCallService.start(app, viewer = false, camera = false)
            client.toggleGroupCallIsMyVideoEnabled(groupCallId = s.groupCallId, isMyVideoEnabled = false).getOrThrow()
        }
    }

    /**
     * Начать демонстрацию экрана. [data] — результат системного запроса разрешения (MediaProjectionManager.createScreenCaptureIntent).
     * Порядок как в VoIPService Telegram-Android: служба типа mediaProjection → источник кадров экрана → второй групповой
     * экземпляр (screencast) → его join-payload уходит в TDLib через startGroupCallScreenSharing, ответ — обратно в экземпляр.
     */
    suspend fun startScreenSharing(data: Intent) {
        val s = _state.value ?: return
        if (s.streaming || s.screenOn) return
        if (synchronized(lock) { instance } == null) return
        screenServiceReady.value = false
        _state.update { it?.copy(screenOn = true) }
        GroupCallService.start(app, viewer = false, camera = s.cameraOn, screen = true)
        try {
            withTimeout(5_000) { screenServiceReady.first { it } }
            VideoCapturerDevice.setScreenSession(data) { scope.launch { stopScreenSharing() } }
            val groupCallId = s.groupCallId
            withContext(Dispatchers.IO) {
                val capturer = NativeInstance.createVideoCapturer(screenSink, NativeInstance.CAPTURE_SCREEN)
                check(capturer != 0L) { "Не удалось начать захват экрана" }
                val created = try {
                    NativeInstance.makeGroupScreen(app, if (BuildConfig.DEBUG) java.io.File(app.cacheDir, "group_call_screen.log").absolutePath else "", capturer) { ssrc, json ->
                        onScreenPayload(groupCallId, ssrc, json)
                    }
                } catch (e: Throwable) {
                    NativeInstance.destroyVideoCapturer(capturer)
                    throw e
                }
                created.setMuteMicrophone(true)
                synchronized(lock) {
                    screenInstance = created
                    screenCapturer = capturer
                }
                created.resetGroupInstance(false, false)
            }
        } catch (e: CancellationException) {
            stopScreenSharing()
            throw e
        } catch (e: Throwable) {
            stopScreenSharing()
            throw e
        }
    }

    /** Движок демонстрации отдал данные входа: сообщаем их TDLib и возвращаем ответ в движок. */
    private fun onScreenPayload(groupCallId: Int, ssrc: Int, json: String) {
        if (_state.value?.screenOn != true) return
        scope.launch {
            try {
                val response = clientProvider().startGroupCallScreenSharing(
                    groupCallId = groupCallId, audioSourceId = ssrc, payload = json,
                ).getOrThrow()
                synchronized(lock) { screenInstance?.setJoinResponsePayload(response.text) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it?.copy(error = e.message ?: "Не удалось начать демонстрацию экрана") }
                stopScreenSharing()
            }
        }
    }

    /** Останавливает захват и второй экземпляр. true — что-то было запущено. Состояние и TDLib не трогает. */
    private suspend fun releaseScreen(): Boolean {
        val (inst, cap) = synchronized(lock) {
            val pair = screenInstance to screenCapturer
            screenInstance = null
            screenCapturer = 0L
            pair
        }
        if (inst == null && cap == 0L) return false
        withContext(Dispatchers.IO) {
            runCatching { inst?.stopGroup() }
            // Захват обязан остановиться до уничтожения нативного источника кадров (как с камерой).
            runCatching { VideoCapturerDevice.releaseScreenCapturers() }
            if (cap != 0L) runCatching { NativeInstance.destroyVideoCapturer(cap) }
        }
        return true
    }

    /** Остановить демонстрацию экрана (кнопка, отзыв разрешения системой, ошибка). Безопасно вызывать повторно. */
    suspend fun stopScreenSharing() {
        val had = releaseScreen()
        VideoCapturerDevice.clearScreenSession()
        screenServiceReady.value = false
        val s = _state.value ?: return
        if (!s.screenOn && !had) return
        _state.update { it?.copy(screenOn = false) }
        // Служба перезапускается уже без типа mediaProjection.
        GroupCallService.start(app, viewer = false, camera = s.cameraOn, screen = false)
        if (!s.streaming) runCatching { clientProvider().endGroupCallScreenSharing(groupCallId = s.groupCallId).getOrThrow() }
    }

    /** Переключить фронтальную и основную камеру (только при включённой камере). */
    fun switchCamera() {
        val s = _state.value ?: return
        if (!s.cameraOn) return
        val front = !s.frontCamera
        _state.update { it?.copy(frontCamera = front) }
        scope.launch(Dispatchers.IO) {
            synchronized(lock) { runCatching { instance?.takeIf { it.hasVideoCapturer() }?.switchCamera(front) } }
        }
    }

    /** Следит за сетью: после потери и возврата, если движок не соединился, заново запрашивает вход (до 3 попыток). */
    private fun watchNetwork() {
        val cm = app.getSystemService(ConnectivityManager::class.java) ?: return
        unwatchNetwork()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) {
                netLost = true
                _state.update { it?.copy(reconnecting = true) }
            }

            override fun onAvailable(network: Network) {
                if (!netLost) return
                netLost = false
                scheduleReconnect()
            }
        }
        netCallback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
    }

    private fun unwatchNetwork() {
        netCallback?.let { cb -> runCatching { app.getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(cb) } }
        netCallback = null
        reconnectJob?.cancel()
        reconnectJob = null
        netLost = false
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            repeat(3) {
                delay(6_000)
                val s = _state.value ?: return@launch
                if (s.connected) {
                    _state.update { it?.copy(reconnecting = false) }
                    return@launch
                }
                withContext(Dispatchers.IO) {
                    synchronized(lock) {
                        runCatching { instance?.resetGroupInstance(true, false) }
                        runCatching { screenInstance?.resetGroupInstance(true, false) }
                    }
                }
            }
            _state.update { it?.copy(reconnecting = false) }
        }
    }

    /** Включить или выключить свой микрофон (и сообщить об этом участникам). */
    suspend fun setMuted(muted: Boolean) {
        val s = _state.value ?: return
        synchronized(lock) { instance?.setMuteMicrophone(muted) }
        _state.update { it?.copy(muted = muted) }
        try {
            clientProvider().toggleGroupCallParticipantIsMuted(
                groupCallId = s.groupCallId, participantId = me ?: return, isMuted = muted,
            ).getOrThrow()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            synchronized(lock) { instance?.setMuteMicrophone(!muted) }
            _state.update { it?.copy(muted = !muted) }
            throw e
        }
    }

    /** Локальная громкость участника с SSRC [ssrc] в процентах (0 — заглушить у себя, до 200). Другим не слышна. */
    fun setParticipantVolume(ssrc: Int, percent: Int) {
        if (ssrc == 0) return
        val p = percent.coerceIn(0, 200)
        synchronized(lock) { instance?.setVolume(ssrc, p / 100.0) }
        _state.update { it?.copy(volumes = it.volumes + (ssrc to p)) }
        val s = _state.value ?: return
        if (s.streaming) return
        val sender = senderBySsrc[ssrc] ?: return
        volumeJobs.remove(ssrc)?.cancel()
        volumeJobs[ssrc] = scope.launch {
            delay(400)
            // 1..20000 — сотые доли процента; 0 % отправляется как минимальное значение.
            runCatching {
                clientProvider().setGroupCallParticipantVolumeLevel(
                    groupCallId = s.groupCallId, participantId = sender, volumeLevel = (p * 100).coerceIn(1, 20000),
                ).getOrThrow()
            }
        }
    }

    /** Заглушить участника для всех (нужны права администратора; сервер вернёт ошибку без них). */
    suspend fun muteParticipant(participantKey: String, muted: Boolean) {
        val s = _state.value ?: return
        val participant = senderFromKey(participantKey) ?: return
        clientProvider().toggleGroupCallParticipantIsMuted(
            groupCallId = s.groupCallId, participantId = participant, isMuted = muted,
        ).getOrThrow()
    }

    /** Поднять или опустить руку: просьба к администраторам разрешить говорить. */
    suspend fun setHandRaised(raised: Boolean) {
        val s = _state.value ?: return
        clientProvider().toggleGroupCallParticipantIsHandRaised(
            groupCallId = s.groupCallId, participantId = me ?: return, isHandRaised = raised,
        ).getOrThrow()
        _state.update { it?.copy(handRaised = raised) }
    }

    suspend fun leave() {
        val s = _state.value
        _state.value = null
        watchJob?.cancel()
        watchJob = null
        streamJobs.values.forEach { it.cancel() }
        streamJobs.clear()
        unwatchNetwork()
        localSink.target = null
        releaseScreen()
        VideoCapturerDevice.clearScreenSession()
        screenServiceReady.value = false
        val inst = synchronized(lock) { instance.also { instance = null } }
        // Камеру освобождаем до остановки экземпляра: поздний кадр не должен попасть в удалённый источник.
        // Выключенная кнопкой камера тоже ещё держит свой поток, поэтому условия по cameraOn нет.
        if (s != null) withContext(Dispatchers.IO) { runCatching { VideoCapturerDevice.releaseAllCameras() } }
        if (inst != null) withContext(Dispatchers.IO) { runCatching { inst.stopGroup() } }
        resetMaps()
        runCatching { audio.stop() }
        GroupCallService.stop(app)
        if (s != null && !s.streaming) runCatching { clientProvider().leaveGroupCall(groupCallId = s.groupCallId).getOrThrow() }
    }

    private companion object {
        const val STREAM_ENDPOINT = "unified"
    }
}
