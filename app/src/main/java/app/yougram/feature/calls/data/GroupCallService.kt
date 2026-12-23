package app.yougram.feature.calls.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.core.content.ContextCompat
import app.yougram.MainActivity
import app.yougram.YougramApp
import app.yougram.core.i18n.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Служба на время голосового чата: держит процесс, микрофон (и камеру, если включена) в фоне, показывает уведомление с кнопкой «Выйти». */
class GroupCallService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null

    private val engine get() = (application as YougramApp).container.groupCallEngine

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, tr("Голосовой чат"), NotificationManager.IMPORTANCE_LOW),
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_LEAVE) {
            scope.launch { engine.leave() }
        }
        // Зритель эфира не говорит и микрофон не открывает: тип mediaPlayback не требует разрешения на запись звука.
        val viewer = intent?.getBooleanExtra(EXTRA_VIEWER, engine.state.value?.streaming == true) ?: (engine.state.value?.streaming == true)
        val camera = intent?.getBooleanExtra(EXTRA_CAMERA, false) ?: false
        // Демонстрация экрана: тип mediaProjection можно объявить только после согласия пользователя, поэтому её запуск
        // делает движок уже после запроса разрешения. Тип сохраняется и при следующих запусках службы (камера и т. п.).
        val screen = !viewer && (intent?.getBooleanExtra(EXTRA_SCREEN, false) == true || engine.state.value?.screenOn == true)
        val full = when {
            viewer -> ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            else -> ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                (if (camera) ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA else 0) or
                (if (screen) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION else 0)
        }
        // Если система отклонила полный набор типов, пробуем базовый: остановка службы, так и не вызвавшей
        // startForeground, роняет приложение.
        val base = if (viewer) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        else ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        val started = listOf(full, base).distinct().firstOrNull { type ->
            try {
                startForeground(NOTIFICATION_ID, notification(viewer), type)
                true
            } catch (e: Exception) {
                Log.w("GroupCallService", "startForeground($type) failed", e)
                false
            }
        }
        if (started == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        engine.screenServiceReady.value = screen && started == full
        if (job == null) {
            job = scope.launch {
                engine.state.collect { s ->
                    if (s == null) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun notification(viewer: Boolean): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val leave = PendingIntent.getService(
            this, 1, Intent(this, GroupCallService::class.java).setAction(ACTION_LEAVE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(tr("Голосовой чат"))
            .setContentText(if (viewer) tr("Вы смотрите эфир") else tr("Вы подключены"))
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, tr("Выйти"), leave).build())
            .build()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "group_call"
        private const val NOTIFICATION_ID = 7421
        private const val ACTION_LEAVE = "app.yougram.GROUP_CALL_LEAVE"
        private const val EXTRA_VIEWER = "viewer"
        private const val EXTRA_CAMERA = "camera"
        private const val EXTRA_SCREEN = "screen"

        /** [viewer] — просмотр эфира без микрофона (служба типа mediaPlayback), иначе участник (microphone). */
        fun start(context: Context, viewer: Boolean = false, camera: Boolean = false, screen: Boolean = false) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, GroupCallService::class.java)
                    .putExtra(EXTRA_VIEWER, viewer).putExtra(EXTRA_CAMERA, camera).putExtra(EXTRA_SCREEN, screen),
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, GroupCallService::class.java))
        }
    }
}
