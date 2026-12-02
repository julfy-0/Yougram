package app.yougram.feature.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.yougram.R
import app.yougram.core.i18n.tr
import app.yougram.feature.settings.player.MusicNotification
import app.yougram.feature.settings.player.MusicPlayer
import app.yougram.feature.settings.player.MusicTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

/**
 * Плеер: обложка, название, исполнитель и кнопки. Кнопка «играть» меняет форму: на паузе — скруглённый квадрат,
 * во время игры — круг (в духе Expressive). Управляет тем же [MusicPlayer], что и приложение.
 */
class MusicWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    private data class Snapshot(val track: MusicTrack?, val playing: Boolean, val cover: android.graphics.Bitmap?)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val track = MusicPlayer.current.value
        val playing = MusicPlayer.playing.value
        val raw = MusicNotification.cover.value
        val cover = if (raw != null && track != null) {
            withContext(Dispatchers.Default) { WidgetBitmaps.rounded(raw, context.dpToPx(120f), context.dpToPx(22f).toFloat()) }
        } else null
        val snap = Snapshot(track, playing, cover)
        provideContent { GlanceTheme { MusicContent(snap) } }
    }

    @Composable
    private fun MusicContent(s: Snapshot) {
        val context = LocalContext.current
        val c = GlanceTheme.colors
        val base = GlanceModifier.fillMaxSize()
            .appWidgetBackground()
            .background(c.widgetBackground)
            .cornerRadius(Expressive.WidgetCorner)
            .padding(12.dp)

        val t = s.track
        if (t == null) {
            Row(
                modifier = base.clickable(openAppAction(context)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBlob(icon = R.drawable.ic_widget_music, size = 56, corner = 20)
                Spacer(GlanceModifier.width(12.dp))
                Column {
                    Text(tr("Ничего не играет"), style = TextStyle(color = c.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                    Text(tr("Откройте плеер"), style = TextStyle(color = c.onSurfaceVariant, fontSize = 13.sp), maxLines = 1)
                }
            }
            return
        }

        val size = LocalSize.current
        val coverDp = min(size.height.value - 24f, 120f).coerceAtLeast(56f)
        Row(modifier = base, verticalAlignment = Alignment.CenterVertically) {
            if (size.width.value >= 260f) {
                Box(modifier = GlanceModifier.size(coverDp.dp).clickable(openAppAction(context)), contentAlignment = Alignment.Center) {
                    if (s.cover != null) {
                        Image(ImageProvider(s.cover), null, GlanceModifier.size(coverDp.dp))
                    } else {
                        IconBlob(
                            icon = R.drawable.ic_widget_music, size = coverDp.toInt(), corner = 22, iconSize = coverDp.toInt() / 2,
                            container = c.tertiaryContainer, tint = c.onTertiaryContainer,
                        )
                    }
                }
                Spacer(GlanceModifier.width(12.dp))
            }
            Column(modifier = GlanceModifier.defaultWeight().fillMaxSize()) {
                Column(modifier = GlanceModifier.clickable(openAppAction(context))) {
                    Text(t.title, style = TextStyle(color = c.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                    Text(
                        t.artist.ifBlank { tr("Музыка") },
                        style = TextStyle(color = c.onSurfaceVariant, fontSize = 13.sp),
                        maxLines = 1,
                    )
                }
                Spacer(GlanceModifier.defaultWeight())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBlob(
                        icon = R.drawable.ic_widget_prev, size = 44,
                        container = c.secondaryContainer, tint = c.onSecondaryContainer,
                        modifier = GlanceModifier.clickable(actionRunCallback<MusicPrevAction>()),
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    // Форма кнопки по состоянию: играет — круг, пауза — скруглённый квадрат.
                    IconBlob(
                        icon = if (s.playing) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                        size = 56, corner = if (s.playing) 28 else 18, iconSize = 28,
                        container = c.primary, tint = c.onPrimary,
                        modifier = GlanceModifier.clickable(actionRunCallback<MusicToggleAction>()),
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    IconBlob(
                        icon = R.drawable.ic_widget_next, size = 44,
                        container = c.secondaryContainer, tint = c.onSecondaryContainer,
                        modifier = GlanceModifier.clickable(actionRunCallback<MusicNextAction>()),
                    )
                }
            }
        }
    }
}

class MusicWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MusicWidget()
}

// ExoPlayer живёт в главном потоке, поэтому команды выполняем там.
class MusicPrevAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: androidx.glance.action.ActionParameters) {
        withContext(Dispatchers.Main) { MusicPlayer.prev() }
    }
}

class MusicToggleAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: androidx.glance.action.ActionParameters) {
        withContext(Dispatchers.Main) { MusicPlayer.toggle() }
    }
}

class MusicNextAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: androidx.glance.action.ActionParameters) {
        withContext(Dispatchers.Main) { MusicPlayer.next() }
    }
}
