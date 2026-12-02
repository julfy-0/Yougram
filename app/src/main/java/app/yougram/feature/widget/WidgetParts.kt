package app.yougram.feature.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.layout.fillMaxWidth

/** Общие детали оформления Material 3 Expressive: тональные контейнеры, крупные скругления, жирная типографика. */
internal object Expressive {
    val WidgetCorner = 28.dp
    val ItemCorner = 22.dp
}

/** Круглая кнопка/значок: тональный контейнер и иконка внутри. */
@Composable
internal fun IconBlob(
    icon: Int,
    size: Int = 36,
    corner: Int = size / 2,
    iconSize: Int = size * 5 / 9,
    container: androidx.glance.unit.ColorProvider = GlanceTheme.colors.primaryContainer,
    tint: androidx.glance.unit.ColorProvider = GlanceTheme.colors.onPrimaryContainer,
    modifier: GlanceModifier = GlanceModifier,
) {
    Box(
        modifier = modifier.size(size.dp).background(container).cornerRadius(corner.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = null,
            modifier = GlanceModifier.size(iconSize.dp),
            colorFilter = ColorFilter.tint(tint),
        )
    }
}

/** Счётчик непрочитанных в виде пилюли. */
@Composable
internal fun CountBadge(count: Int, muted: Boolean = false) {
    Box(
        modifier = GlanceModifier
            .background(if (muted) GlanceTheme.colors.outline else GlanceTheme.colors.primary)
            .cornerRadius(12.dp)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            style = TextStyle(color = GlanceTheme.colors.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
        )
    }
}

/** Шапка виджета: значок раздела, крупный заголовок и необязательный счётчик справа. */
@Composable
internal fun WidgetHeader(icon: Int, title: String, unread: Int, onClick: Action) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBlob(icon = icon)
        Spacer(GlanceModifier.width(10.dp))
        Text(
            text = title,
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold),
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1,
        )
        if (unread > 0) CountBadge(unread)
    }
}
