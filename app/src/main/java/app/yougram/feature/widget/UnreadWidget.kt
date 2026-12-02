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

/** Крупный счётчик непрочитанных и пилюля «Избранное» — быстрый доступ к своим заметкам. */
class UnreadWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadWidgetChats(context, limit = 0, avatarDp = 1f, pinnedFirst = false) }
        provideContent { GlanceTheme { UnreadContent(data) } }
    }
}

class UnreadWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UnreadWidget()
}

@Composable
private fun UnreadContent(data: WidgetChats) {
    val context = LocalContext.current
    val c = GlanceTheme.colors
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .appWidgetBackground()
            .background(c.primaryContainer)
            .cornerRadius(Expressive.WidgetCorner)
            .padding(16.dp)
            .clickable(openAppAction(context)),
    ) {
        Text(
            text = tr("Непрочитанные"),
            style = TextStyle(color = c.onPrimaryContainer, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
        Spacer(GlanceModifier.defaultWeight())
        Text(
            text = data.totalUnread.toString(),
            style = TextStyle(color = c.onPrimaryContainer, fontSize = 44.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Text(
            text = if (data.unreadChats == 0) tr("Всё прочитано") else tr("Чатов с новыми: {0}", data.unreadChats),
            style = TextStyle(color = c.onPrimaryContainer, fontSize = 12.sp),
            maxLines = 1,
        )
        Spacer(GlanceModifier.defaultWeight())
        // Пилюля-кнопка: акцентный контейнер поверх тонального фона.
        Row(
            modifier = GlanceModifier
                .background(c.primary)
                .cornerRadius(20.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .clickable(if (data.ownChatId != 0L) openChatAction(context, data.ownChatId) else openAppAction(context)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_saved),
                contentDescription = null,
                modifier = GlanceModifier.size(16.dp),
                colorFilter = ColorFilter.tint(c.onPrimary),
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = tr("Избранное"),
                style = TextStyle(color = c.onPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}
