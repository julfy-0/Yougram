package app.yougram.feature.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.glance.action.Action
import androidx.glance.appwidget.action.actionStartActivity
import app.yougram.MainActivity
import app.yougram.YougramApp
import app.yougram.core.di.AppContainer
import app.yougram.feature.notifications.NotificationCenter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Контейнер активного аккаунта; null, если приложение ещё не поднялось (или это служебный процесс). */
internal fun appContainer(context: Context): AppContainer? =
    runCatching { (context.applicationContext as YougramApp).container }.getOrNull()

private fun baseIntent(context: Context) =
    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

internal fun openAppAction(context: Context): Action = actionStartActivity(baseIntent(context))

/** Открывает чат в приложении тем же способом, что тап по уведомлению. */
internal fun openChatAction(context: Context, chatId: Long): Action = actionStartActivity(
    baseIntent(context)
        .putExtra(NotificationCenter.EXTRA_CHAT_ID, chatId)
        // data нужен только чтобы PendingIntent'ы разных чатов не склеивались.
        .setData(Uri.parse("yougram-widget://chat/$chatId")),
)

internal fun Context.dpToPx(dp: Float): Int = (dp * resources.displayMetrics.density).toInt()

/** Акцент для рисуемых в коде элементов (бейдж на аватарке): системный Material You, иначе синий. */
internal fun accentColor(context: Context): Int {
    val dark = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    return if (Build.VERSION.SDK_INT >= 31) {
        context.getColor(if (dark) android.R.color.system_accent1_200 else android.R.color.system_accent1_600)
    } else 0xFF3B6FD8.toInt()
}

/** Чат в виджете: данные плюс готовая круглая аватарка. */
internal data class WidgetChat(
    val id: Long,
    val title: String,
    val last: String,
    val unread: Int,
    val muted: Boolean,
    val pinned: Boolean,
    val avatar: Bitmap,
)

internal data class WidgetChats(
    val chats: List<WidgetChat>,
    /** Непрочитанные в чатах с уведомлениями. */
    val totalUnread: Int,
    val unreadChats: Int,
    val ownChatId: Long,
)

/**
 * Читает список чатов из репозитория и готовит аватарки. Вызывать вне главного потока.
 * [pinnedFirst]: сначала закреплённые в главном списке, затем остальные по порядку; иначе — с новыми сообщениями сверху.
 */
internal fun loadWidgetChats(context: Context, limit: Int, avatarDp: Float, pinnedFirst: Boolean, badgeOnAvatar: Boolean = false): WidgetChats {
    val repo = appContainer(context)?.chatRepository
    val all = repo?.chats?.value.orEmpty().filter { it.archiveOrder == 0L }
    val ownId = repo?.ownUserId?.value ?: 0L
    val loud = all.filter { !it.muted && it.unreadCount > 0 }
    val sorted = if (pinnedFirst) {
        all.sortedWith(compareByDescending<app.yougram.feature.chat.data.ChatItem> { 0 in it.pinnedLists }.thenByDescending { it.order })
    } else {
        all.sortedWith(compareByDescending<app.yougram.feature.chat.data.ChatItem> { it.unreadCount > 0 && !it.muted }.thenByDescending { it.order })
    }
    val px = context.dpToPx(avatarDp)
    val accent = accentColor(context)
    return WidgetChats(
        chats = sorted.take(limit).map {
            WidgetChat(
                id = it.id, title = it.title, last = it.lastMessage, unread = it.unreadCount, muted = it.muted,
                pinned = 0 in it.pinnedLists,
                avatar = WidgetBitmaps.avatar(it.avatarPath, it.title, px, if (badgeOnAvatar) it.unreadCount else 0, it.muted, accent),
            )
        },
        totalUnread = loud.sumOf { it.unreadCount },
        unreadChats = loud.size,
        ownChatId = ownId,
    )
}

/** Рисуем картинки для виджетов сами: круглые аватарки и скруглённые обложки одинаково выглядят на любой версии Android. */
internal object WidgetBitmaps {
    private val cache = LruCache<String, Bitmap>(48)

    fun avatar(path: String?, title: String, px: Int, badge: Int = 0, muted: Boolean = false, accent: Int = 0): Bitmap {
        val key = "$path|$title|$px|$badge|$muted|$accent"
        cache.get(key)?.let { return it }
        val base = path?.let { circle(it, px) } ?: letter(title, px)
        val result = if (badge > 0) withBadge(base, px, badge, if (muted) 0xFF8A8F98.toInt() else accent) else base
        cache.put(key, result)
        return result
    }

    private fun decode(path: String, px: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= px) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()

    private fun squareScaled(src: Bitmap, px: Int): Bitmap {
        val size = min(src.width, src.height)
        val crop = Bitmap.createBitmap(src, (src.width - size) / 2, (src.height - size) / 2, size, size)
        return Bitmap.createScaledBitmap(crop, px, px, true)
    }

    private fun circle(path: String, px: Int): Bitmap? {
        val src = decode(path, px) ?: return null
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val sq = squareScaled(src, px)
            shader = BitmapShader(sq, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        Canvas(out).drawCircle(px / 2f, px / 2f, px / 2f, paint)
        return out
    }

    private fun letter(title: String, px: Int): Bitmap {
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val hue = (abs(title.hashCode()) % 360).toFloat()
        c.drawCircle(px / 2f, px / 2f, px / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.HSVToColor(floatArrayOf(hue, 0.45f, 0.80f)) })
        val text = (title.firstOrNull { it.isLetterOrDigit() } ?: '?').uppercaseChar().toString()
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = px * 0.45f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        c.drawText(text, px / 2f, px / 2f - (tp.ascent() + tp.descent()) / 2f, tp)
        return out
    }

    /** Аватарка чуть меньше, в правом верхнем углу — пилюля с числом новых. */
    private fun withBadge(avatar: Bitmap, px: Int, count: Int, color: Int): Bitmap {
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val inner = (px * 0.86f).toInt()
        c.drawBitmap(Bitmap.createScaledBitmap(avatar, inner, inner, true), 0f, (px - inner).toFloat(), null)
        val text = if (count > 99) "99+" else count.toString()
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
            textSize = px * 0.2f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val h = px * 0.3f
        val w = max(h, tp.measureText(text) + px * 0.14f)
        val rect = RectF(px - w, 0f, px.toFloat(), h)
        c.drawRoundRect(rect, h / 2f, h / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.WHITE })
        val inset = px * 0.025f
        val inner2 = RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset)
        c.drawRoundRect(inner2, inner2.height() / 2f, inner2.height() / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        c.drawText(text, inner2.centerX(), inner2.centerY() - (tp.ascent() + tp.descent()) / 2f, tp)
        return out
    }

    /** Квадратная обложка со скруглёнными углами. */
    fun rounded(src: Bitmap, px: Int, radiusPx: Float): Bitmap {
        val sq = squareScaled(src, px)
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(sq, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
        Canvas(out).drawRoundRect(RectF(0f, 0f, px.toFloat(), px.toFloat()), radiusPx, radiusPx, paint)
        return out
    }
}
