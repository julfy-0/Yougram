package app.yougram.feature.calls.data

import app.yougram.BuildConfig

import app.yougram.core.i18n.tr
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import dev.g000sha256.tdl.dto.CallProtocol
import dev.g000sha256.tdl.dto.CallServerTypeTelegramReflector
import dev.g000sha256.tdl.dto.CallServerTypeWebrtc
import dev.g000sha256.tdl.dto.CallStateReady
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.telegram.messenger.voip.Instance
import org.telegram.messenger.voip.NativeInstance
import org.telegram.messenger.voip.ProxyVideoSink
import org.telegram.messenger.voip.VideoCapturerDevice
import org.webrtc.VideoSink
import java.io.File
import java.util.concurrent.Executors

/**
 * Медиа-движок 1:1 звонков на родном tgcalls из Telegram-Android.
 * Сигнализацию и ключ даёт TDLib.
 */
class TgCallsEngine(context: Context) : CallEngine {

    private val app = context.applicationContext

    private class Session {
        val lock = Any()
        val pending = ArrayDeque<ByteArray>()

        /** Любой вызов в нативный экземпляр делается под [lock]: после [release] он уже недоступен. */
        var instance: NativeInstance? = null
        var active = false

        /** Только с рабочего потока. */
        fun release() {
            val i: NativeInstance?
            synchronized(lock) {
                i = instance
                instance = null
                active = false
                pending.clear()
            }
            if (i == null) return
            // Камеру гасим до остановки экземпляра: иначе поздний кадр уйдёт в уже освобождённый источник.
            runCatching { VideoCapturerDevice.releaseAllCameras() }
            runCatching { i.stop() }
        }
    }

    private val worker = Executors.newSingleThreadExecutor { r ->
        Thread(r, "tgcalls-worker").apply { isDaemon = true }
    }

    /**
     * Отдельный поток для слежения за кадрами: этот цикл живёт весь звонок, и на [worker] он блокировал
     * бы включение и переключение камеры до конца звонка.
     */
    private val frameWatcher = Executors.newSingleThreadExecutor { r ->
        Thread(r, "tgcalls-frames").apply { isDaemon = true }
    }

    @Volatile private var session: Session? = null
    @Volatile private var muted = false

    /** Камера включена пользователем: применяется и после старта движка, если нажали раньше. */
    @Volatile private var cameraWanted = false
    @Volatile private var cameraFront = true

    private val _frontCamera = MutableStateFlow(true)

    /** Работает фронтальная камера: для неё превью зеркалится. */
    val frontCamera: StateFlow<Boolean> = _frontCamera.asStateFlow()

    private val _remoteVideoActive = MutableStateFlow(false)
    @Volatile private var remoteStateActive = false
    @Volatile private var remoteFramesLive = false

    /** Собеседник реально передаёт видео: пока false, на экране остаётся аватар, а не чёрная поверхность. */
    val remoteVideoActive: StateFlow<Boolean> = _remoteVideoActive.asStateFlow()

    /** Постоянные приёмники кадров: нативный код держит их весь звонок, экран подключается к ним по необходимости. */
    private val remoteProxy = ProxyVideoSink()
    private val localProxy = ProxyVideoSink()

    @Volatile var remoteVideoSink: VideoSink? = null
        set(value) {
            field = value
            remoteProxy.setTarget(value)
        }

    @Volatile var localVideoSink: VideoSink? = null
        set(value) {
            field = value
            localProxy.setTarget(value)
        }

    /** Пакеты, пришедшие раньше, чем стартовал движок. */
    private val earlyLock = Any()
    private val early = ArrayDeque<ByteArray>()

    init {
        // Контекст нужен WebRTC (камера, кодеки) до первого звонка.
        runCatching { org.webrtc.ContextUtils.initialize(app) }
        org.telegram.messenger.ApplicationLoader.applicationContext = app
    }

    override val isAvailable: Boolean = true
    override val supportsVideo: Boolean = true

    override val protocol: CallProtocol?
        get() = runCatching {
            CallProtocol(
                udpP2p = true,
                udpReflector = true,
                minLayer = 65,
                maxLayer = 92,
                libraryVersions = sortedVersions(NativeInstance.getAllVersions().toList()),
            )
        }.getOrNull()

    override fun start(
        userId: Long,
        state: CallStateReady,
        isOutgoing: Boolean,
        isVideo: Boolean,
        sendSignaling: (ByteArray) -> Unit,
        onLink: (EngineLink) -> Unit,
    ) {
        val s = Session()
        cameraWanted = isVideo
        cameraFront = true
        _frontCamera.value = true
        val previous = synchronized(earlyLock) {
            while (early.isNotEmpty()) s.pending.addLast(early.removeFirst())
            session.also { session = s }
        }
        CallLog.d(TAG, "start user=$userId outgoing=$isOutgoing isVideo=$isVideo")
        worker.execute {
            previous?.release()
            if (session === s) connect(s, state, isOutgoing, isVideo, sendSignaling, onLink) else s.release()
        }
    }

    private fun connect(
        s: Session,
        state: CallStateReady,
        isOutgoing: Boolean,
        isVideo: Boolean,
        sendSignaling: (ByteArray) -> Unit,
        onLink: (EngineLink) -> Unit,
    ) {
        try {
            initWebrtcContext()

            val reflectorIds = state.servers
                .filter { it.type is CallServerTypeTelegramReflector }
                .map { it.id }.sorted()
            val endpoints = state.servers.map { server ->
                when (val type = server.type) {
                    is CallServerTypeTelegramReflector -> Instance.Endpoint(
                        false, server.id, server.ipAddress, server.ipv6Address, server.port,
                        if (type.isTcp) Instance.ENDPOINT_TYPE_TCP_RELAY else Instance.ENDPOINT_TYPE_UDP_RELAY,
                        type.peerTag, false, false, null, null, type.isTcp,
                    ).also { it.reflectorId = reflectorIds.indexOf(server.id) + 1 }
                    is CallServerTypeWebrtc -> Instance.Endpoint(
                        true, server.id, server.ipAddress, server.ipv6Address, server.port,
                        Instance.ENDPOINT_TYPE_UDP_RELAY,
                        null, type.supportsTurn, type.supportsStun, type.username, type.password, false,
                    )
                    else -> error(tr("Неизвестный тип сервера звонка"))
                }
            }.toTypedArray()

            val logDir = File(app.cacheDir, "voip").apply { mkdirs() }
            val config = Instance.Config(
                30.0, 10.0, Instance.DATA_SAVING_NEVER,
                state.allowP2p,
                true, true, true, isVideo, false,
                if (BuildConfig.DEBUG) File(logDir, "call.log").absolutePath else "",
                if (BuildConfig.DEBUG) File(logDir, "call_stats.log").absolutePath else "",
                state.protocol.maxLayer,
                state.customParameters,
            )
            val version = pickVersion(state.protocol.libraryVersions)
            CallLog.d(TAG, "version=$version peer=${state.protocol.libraryVersions.joinToString()}")
            val persistent = File(app.cacheDir, "voip_persistent_state.json").absolutePath
            val metrics = app.resources.displayMetrics
            val aspect = minOf(metrics.widthPixels, metrics.heightPixels).toFloat() /
                    maxOf(metrics.widthPixels, metrics.heightPixels)

            val instance = NativeInstance.make(
                version, config, persistent, endpoints, null, networkType(),
                Instance.EncryptionKey(state.encryptionKey, isOutgoing), remoteProxy, aspect,
            )
            synchronized(s.lock) { s.instance = instance }
            if (session !== s) return s.release()

            instance.setOnStateUpdatedListener { code ->
                val link = when (code) {
                    Instance.STATE_ESTABLISHED -> EngineLink.CONNECTED
                    Instance.STATE_FAILED -> EngineLink.FAILED
                    else -> EngineLink.CONNECTING
                }
                CallLog.d(TAG, "state=$code -> $link")
                if (session === s) onLink(link)
            }
            instance.setOnRemoteMediaStateUpdatedListener { _, video ->
                if (session === s) {
                    remoteStateActive = video == VIDEO_STATE_ACTIVE
                    publishRemoteVideo()
                }
            }
            startFrameWatch(s)
            instance.setOnSignalDataListener { data -> if (session === s) sendSignaling(data) }
            instance.setMuteMicrophone(muted)

            // Камера создаётся самим tgcalls и сразу подключается к звонку: кадры идут и собеседнику, и в превью.
            if (session === s && cameraWanted) {
                runCatching { instance.setupOutgoingVideo(localProxy, if (cameraFront) 1 else 0) }
                    .onFailure { CallLog.e(TAG, "setupOutgoingVideo failed", it) }
            }

            synchronized(s.lock) {
                if (session !== s) return@synchronized
                while (s.pending.isNotEmpty()) {
                    val data = s.pending.removeFirst()
                    runCatching { instance.onSignalingDataReceive(data) }
                        .onFailure { CallLog.e(TAG, "signaling flush", it) }
                }
                s.active = true
            }
            if (session !== s) s.release()
        } catch (e: Throwable) {
            CallLog.e(TAG, "start failed", e)
            s.release()
            if (session === s) onLink(EngineLink.FAILED)
        }
    }

    /** Включает или выключает свою камеру во время звонка. */
    fun setCameraEnabled(enable: Boolean) {
        cameraWanted = enable
        val s = session ?: return
        worker.execute {
            if (session !== s || cameraWanted != enable) return@execute
            synchronized(s.lock) {
                val i = s.instance ?: return@synchronized
                runCatching {
                    if (enable) {
                        if (i.hasVideoCapturer()) {
                            i.setVideoState(Instance.VIDEO_STATE_ACTIVE)
                        } else {
                            i.setupOutgoingVideo(localProxy, if (cameraFront) 1 else 0)
                        }
                    } else if (i.hasVideoCapturer()) {
                        i.setVideoState(Instance.VIDEO_STATE_INACTIVE)
                    }
                }.onFailure { CallLog.e(TAG, "setCameraEnabled($enable) failed", it) }
            }
        }
    }

    fun switchCamera() {
        val front = !cameraFront
        cameraFront = front
        _frontCamera.value = front
        val s = session ?: return
        worker.execute {
            if (session !== s || cameraFront != front) return@execute
            synchronized(s.lock) {
                val i = s.instance ?: return@synchronized
                runCatching { if (i.hasVideoCapturer()) i.switchCamera(front) }
                    .onFailure { CallLog.e(TAG, "switchCamera failed", it) }
            }
        }
    }

    override fun onSignalingData(data: ByteArray) {
        val s = synchronized(earlyLock) {
            session ?: run {
                if (early.size < MAX_PENDING) early.addLast(data)
                return
            }
        }
        synchronized(s.lock) {
            val i = s.instance
            if (s.active && i != null) {
                runCatching { i.onSignalingDataReceive(data) }.onFailure { CallLog.e(TAG, "signaling", it) }
            } else if (s.pending.size < MAX_PENDING) {
                s.pending.addLast(data)
            }
        }
    }

    override fun setMuted(muted: Boolean) {
        this.muted = muted
        val s = session ?: return
        synchronized(s.lock) {
            val i = s.instance ?: return
            if (!s.active) return
            runCatching { i.setMuteMicrophone(muted) }
        }
    }

    override fun stop() {
        CallLog.d(TAG, "stop")
        cameraWanted = false
        remoteStateActive = false
        remoteFramesLive = false
        _remoteVideoActive.value = false
        val s = synchronized(earlyLock) {
            early.clear()
            session.also { session = null }
        }
        muted = false
        if (s != null) worker.execute { s.release() }
    }


    private fun publishRemoteVideo() {
        _remoteVideoActive.value = remoteStateActive || remoteFramesLive
    }

    /**
     * Флаг «собеседник шлёт видео» у части версий tgcalls не приходит или опаздывает,
     * поэтому живость потока определяем и по самим кадрам: кадр за последние 1,5 с.
     */
    private fun startFrameWatch(s: Session) {
        frameWatcher.execute {
            while (session === s) {
                val live = SystemClock.uptimeMillis() - remoteProxy.lastFrameAt() < FRAME_LIVE_MS &&
                        remoteProxy.lastFrameAt() != 0L
                if (live != remoteFramesLive) {
                    remoteFramesLive = live
                    publishRemoteVideo()
                }
                try { Thread.sleep(FRAME_POLL_MS) } catch (_: InterruptedException) { return@execute }
            }
        }
    }

    /** Версии по убыванию: числовое сравнение (строкой «10.0.0» меньше «2.7.7»). */
    private fun sortedVersions(list: List<String>): Array<String> =
        list.sortedWith(versionOrder.reversed()).toTypedArray()

    /** Старшая версия, которую понимают обе стороны; без общей берём свою старшую. */
    private fun pickVersion(peer: Array<String>): String {
        val mine = NativeInstance.getAllVersions().toList()
        val common = mine.filter { it in peer }
        return common.maxWithOrNull(versionOrder) ?: mine.maxWithOrNull(versionOrder) ?: mine.last()
    }

    private val versionOrder = Comparator<String> { a, b ->
        val x = a.split('.').map { it.toIntOrNull() ?: 0 }
        val y = b.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val c = (x.getOrElse(i) { 0 }).compareTo(y.getOrElse(i) { 0 })
            if (c != 0) return@Comparator c
        }
        0
    }

    private fun initWebrtcContext() {
        runCatching {
            Class.forName("org.webrtc.ContextUtils")
                .getMethod("initialize", Context::class.java)
                .invoke(null, app)
        }
    }

    private fun networkType(): Int {
        val cm = app.getSystemService(ConnectivityManager::class.java) ?: return Instance.NET_TYPE_UNKNOWN
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return Instance.NET_TYPE_UNKNOWN
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Instance.NET_TYPE_WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Instance.NET_TYPE_ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Instance.NET_TYPE_LTE
            else -> Instance.NET_TYPE_OTHER_HIGH_SPEED
        }
    }

    private companion object {
        const val TAG = "TgCallsEngine"
        const val MAX_PENDING = 256
        const val VIDEO_STATE_ACTIVE = 2
        const val FRAME_LIVE_MS = 1500L
        const val FRAME_POLL_MS = 500L
    }
}