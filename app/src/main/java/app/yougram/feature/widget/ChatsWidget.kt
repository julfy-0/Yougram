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
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.yougram.R
import app.yougram.core.i18n.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Список чатов: сначала с новыми сообщениями, затем недавние. Тап по строке открывает чат. */
class ChatsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadWidgetChats(context, limit = 15, avatarDp = 44f, pinnedFirst = false) }
        provideContent { GlanceTheme { ChatsContent(data) } }
    }
}

class ChatsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ChatsWidget()
}

@Composable
private fun ChatsContent(data: WidgetChats) {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(Expressive.WidgetCorner)
            .padding(12.dp),
    ) {
        WidgetHeader(R.drawable.ic_widget_chat, tr("Чаты"), data.totalUnread, openAppAction(context))
        Spacer(GlanceModifier.height(10.dp))
        if (data.chats.isEmpty()) {
            Text(
                text = tr("Откройте Yougram, чтобы загрузить чаты"),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
                modifier = GlanceModifier.clickable(openAppAction(context)),
            )
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(data.chats, itemId = { it.id }) { chat ->
                    Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        ChatRow(chat)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatRow(c: WidgetChat) {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier.fillMaxWidth()
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(Expressive.ItemCorner)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .clickable(openChatAction(context, c.id)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(provider = ImageProvider(c.avatar), contentDescription = null, modifier = GlanceModifier.size(44.dp))
        Spacer(GlanceModifier.width(10.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = c.title,
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Text(
                text = c.last.ifBlank { " " },
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                maxLines = 1,
            )
        }
        if (c.unread > 0) {
            Spacer(GlanceModifier.width(8.dp))
            CountBadge(c.unread, c.muted)
        }
    }
}
