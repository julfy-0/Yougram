package app.yougram.feature.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.text.TextAlign
import app.yougram.R
import app.yougram.core.i18n.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Сетка аватарок: закреплённые чаты, затем недавние. Число новых — пилюля на аватарке. Размер сетки следует размеру виджета. */
class PinnedWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) {
            loadWidgetChats(context, limit = 24, avatarDp = 60f, pinnedFirst = true, badgeOnAvatar = true)
        }
        provideContent { GlanceTheme { PinnedContent(data) } }
    }
}

class PinnedWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PinnedWidget()
}

@Composable
private fun PinnedContent(data: WidgetChats) {
    val context = LocalContext.current
    val size = LocalSize.current
    val cols = ((size.width.value - 24f) / 76f).toInt().coerceIn(2, 6)
    val rows = ((size.height.value - 24f - 46f) / 88f).toInt().coerceIn(1, 4)
    val shown = data.chats.take(cols * rows)

    Column(
        modifier = GlanceModifier.fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(Expressive.WidgetCorner)
            .padding(12.dp),
    ) {
        WidgetHeader(R.drawable.ic_widget_pin, tr("Закреплённые"), data.totalUnread, openAppAction(context))
        Spacer(GlanceModifier.height(8.dp))
        if (shown.isEmpty()) {
            Text(
                text = tr("Откройте Yougram, чтобы загрузить чаты"),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
                modifier = GlanceModifier.clickable(openAppAction(context)),
            )
        } else {
            shown.chunked(cols).forEach { line ->
                Row(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 4.dp)) {
                    line.forEach { chat -> Tile(chat, GlanceModifier.defaultWeight()) }
                    // Неполный ряд добиваем пустыми ячейками, чтобы аватарки не растягивались.
                    repeat(cols - line.size) { Spacer(GlanceModifier.defaultWeight()) }
                }
            }
        }
    }
}

@Composable
private fun Tile(c: WidgetChat, modifier: GlanceModifier) {
    val context = LocalContext.current
    Column(
        modifier = modifier.clickable(openChatAction(context, c.id)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(provider = ImageProvider(c.avatar), contentDescription = null, modifier = GlanceModifier.size(60.dp))
        Text(
            text = c.title,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 11.sp,
                fontWeight = if (c.unread > 0 && !c.muted) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            modifier = GlanceModifier.padding(horizontal = 2.dp),
        )
    }
}
