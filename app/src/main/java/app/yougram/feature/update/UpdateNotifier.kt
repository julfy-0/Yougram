package app.yougram.feature.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.yougram.MainActivity
import app.yougram.core.i18n.tr
import app.yougram.ota.UpdateInfo

/** Уведомление «Доступно обновление»: один раз на версию. */
object UpdateNotifier {
    private const val CHANNEL = "updates"
    private const val NOTIFY_ID = 7001

    fun notifyOnce(ctx: Context, info: UpdateInfo) {
        val prefs = ctx.getSharedPreferences("yougram_update", Context.MODE_PRIVATE)
        if (prefs.getString("notified", null) == info.versionName) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, tr("Обновления"), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        nm.notify(
            NOTIFY_ID,
            NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(tr("Доступно обновление {0}", info.versionName))
                .setContentText(tr("Нажмите, чтобы обновить Yougram"))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
        prefs.edit().putString("notified", info.versionName).apply()
    }
}
