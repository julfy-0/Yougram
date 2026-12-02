package app.yougram.feature.settings.player

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import app.yougram.MainActivity
import app.yougram.core.i18n.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

/**
 * Уведомление с управлением музыкой (шторка, экран блокировки, Bluetooth/наушники): название, исполнитель, обложка,
 * кнопки «назад / пауза / вперёд» и перемотка. Живёт за счёт [MediaSession] системы, отдельного сервиса не нужно:
 * процесс и так держит ConnectionService. Показывается, пока в плеере [MusicPlayer] есть текущий трек.
 */
object MusicNotification {
    private const val CHANNEL = "yougram_music"
    private const val NOTIFY_ID = 7411
    private const val A_PREV = "app.yougram.music.PREV"
    private const val A_TOGGLE = "app.yougram.music.TOGGLE"
    private const val A_NEXT = "app.yougram.music.NEXT"

    private lateinit var ctx: Context
    private var inited = false
    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // Для обнаружения перемотки: ожидаемая позиция по последнему состоянию.
    private var baseMs = 0L
    private var baseAt = 0L
    private var baseSpeed = 1f
    private var basePlaying = false

    private var coverBitmap: Bitmap? = null

    private val _cover = MutableStateFlow<Bitmap?>(null)

    /** Обложка текущего трека (для виджета плеера); null — нет трека или обложки. */
    val cover: StateFlow<Bitmap?> = _cover.asStateFlow()

    private data class Snap(val track: MusicTrack?, val cover: String?, val playing: Boolean, val loading: Boolean, val duration: Int)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun init(context: Context) {
        if (inited) return
        inited = true
        ctx = context.applicationContext
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, tr("Музыка"), NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) },
        )

        val s = MediaSession(ctx, "YougramMusic")
        s.setCallback(object : MediaSession.Callback() {
            override fun onPlay() { if (!MusicPlayer.playing.value) MusicPlayer.toggle() }
            override fun onPause() { if (MusicPlayer.playing.value) MusicPlayer.toggle() }
            override fun onSkipToNext() = MusicPlayer.next()
            override fun onSkipToPrevious() = MusicPlayer.prev()
            override fun onSeekTo(pos: Long) {
                val d = MusicPlayer.duration.value
                if (d > 0) MusicPlayer.seekTo(pos.toFloat() / d)
            }
        })
        session = s

        ContextCompat.registerReceiver(
            ctx,
            object : BroadcastReceiver() {
                override fun onReceive(c: Context, intent: Intent) {
                    when (intent.action) {
                        A_PREV -> MusicPlayer.prev()
                        A_TOGGLE -> MusicPlayer.toggle()
                        A_NEXT -> MusicPlayer.next()
                    }
                }
            },
            IntentFilter().apply { addAction(A_PREV); addAction(A_TOGGLE); addAction(A_NEXT) },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        // Обложка трека Telegram: путь к файлу появляется, когда он скачан.
        val trackWithCover = MusicPlayer.current.flatMapLatest { t ->
            val flow = t?.coverFileId?.let { MusicPlayer.fileState(it) }
            if (flow == null) flowOf(t to null as String?) else flow.map { t to it.path }
        }.distinctUntilChanged()

        scope.launch {
            combine(trackWithCover, MusicPlayer.playing, MusicPlayer.loading, MusicPlayer.duration) { tc, playing, loading, dur ->
                Snap(tc.first, tc.second, playing, loading, dur)
            }.distinctUntilChanged().collectLatest { render(it) }
        }

        // Перемотка внутри приложения: система сама двигает ползунок, ей нужно сообщить только скачок.
        scope.launch {
            MusicPlayer.position.collect { pos ->
                if (MusicPlayer.current.value == null) return@collect
                val expected = baseMs + if (basePlaying) ((SystemClock.elapsedRealtime() - baseAt) * baseSpeed).toLong() else 0L
                if (abs(pos - expected) > 1500) pushState(MusicPlayer.playing.value, MusicPlayer.loading.value)
            }
        }
    }

    private suspend fun render(s: Snap) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val sess = session ?: return
        val t = s.track
        if (t == null) {
            sess.isActive = false
            nm.cancel(NOTIFY_ID)
            coverKey = null
            coverBitmap = null
            _cover.value = null
            return
        }
        val key = "${t.id}|${s.cover}"
        if (key == coverKey) {
            show(s, t, coverBitmap)
            return
        }
        // Сначала показываем уведомление сразу (без обложки), затем догружаем обложку и обновляем его.
        _cover.value = null
        show(s, t, null)
        val bmp = loadCover(t, s.cover)
        coverKey = key
        coverBitmap = bmp
        _cover.value = bmp
        if (bmp != null) show(s, t, bmp)
    }

    @Suppress("DEPRECATION")
    private fun show(s: Snap, t: MusicTrack, bmp: Bitmap?) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val sess = session ?: return

        sess.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, t.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, t.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, t.album)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, s.duration.toLong())
                .apply { if (bmp != null) putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, bmp) }
                .build(),
        )
        pushState(s.playing, s.loading)
        sess.isActive = true

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val b = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(t.title)
            .setContentText(t.artist.ifBlank { tr("Музыка") })
            .setContentIntent(open)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setOngoing(s.playing)
            .addAction(action(android.R.drawable.ic_media_previous, tr("Назад"), A_PREV))
            .addAction(
                if (s.playing) action(android.R.drawable.ic_media_pause, tr("Пауза"), A_TOGGLE)
                else action(android.R.drawable.ic_media_play, tr("Играть"), A_TOGGLE),
            )
            .addAction(action(android.R.drawable.ic_media_next, tr("Вперёд"), A_NEXT))
            .setStyle(Notification.MediaStyle().setMediaSession(sess.sessionToken).setShowActionsInCompactView(0, 1, 2))
        if (bmp != null) b.setLargeIcon(bmp)
        nm.notify(NOTIFY_ID, b.build())
    }

    private fun action(icon: Int, title: String, act: String): Notification.Action {
        val pi = PendingIntent.getBroadcast(
            ctx, act.hashCode(),
            Intent(act).setPackage(ctx.packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Action.Builder(Icon.createWithResource(ctx, icon), title, pi).build()
    }

    private fun pushState(playing: Boolean, loading: Boolean) {
        val sess = session ?: return
        val pos = MusicPlayer.position.value.toLong()
        val speed = if (playing) MusicPlayer.speed.value else 0f
        val state = when {
            loading -> PlaybackState.STATE_BUFFERING
            playing -> PlaybackState.STATE_PLAYING
            else -> PlaybackState.STATE_PAUSED
        }
        baseMs = pos
        baseAt = SystemClock.elapsedRealtime()
        baseSpeed = MusicPlayer.speed.value
        basePlaying = playing
        sess.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SEEK_TO,
                )
                .setState(state, pos, speed, SystemClock.elapsedRealtime())
                .build(),
        )
    }

    private var coverKey: String? = null

    /**
     * Обложка трека: Telegram — файл превью (пока не скачан, берём миниатюру); файл на устройстве — картинка из тегов;
     * магазин — загрузка по [MusicTrack.coverUrl]. Всё уменьшается до ~512 px.
     */
    private suspend fun loadCover(t: MusicTrack, tgPath: String?): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            when (t.source) {
                MusicSource.TELEGRAM ->
                    tgPath?.let { decodeFile(it) } ?: t.miniThumb?.let { decodeBytes(it) }
                MusicSource.DEVICE -> t.uri?.let { uri ->
                    val r = MediaMetadataRetriever()
                    try {
                        r.setDataSource(ctx, Uri.parse(uri))
                        r.embeddedPicture?.let { decodeBytes(it) }
                    } finally {
                        runCatching { r.release() }
                    }
                }
                MusicSource.STORE -> t.coverUrl?.takeIf { it.startsWith("http") }?.let { url ->
                    val c = URL(url).openConnection() as HttpURLConnection
                    try {
                        c.connectTimeout = 8_000
                        c.readTimeout = 8_000
                        c.inputStream.use { it.readBytes().takeIf { b -> b.size <= 6_000_000 } }?.let { decodeBytes(it) }
                    } finally {
                        c.disconnect()
                    }
                }
            }
        }.getOrNull()
    }

    private fun sampleFor(w: Int): Int {
        var sample = 1
        while (w / (sample * 2) >= 512) sample *= 2
        return sample
    }

    private fun decodeFile(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sampleFor(bounds.outWidth) })
    }

    private fun decodeBytes(b: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(b, 0, b.size, bounds)
        return BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = sampleFor(bounds.outWidth) })
    }
}
