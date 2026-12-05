package app.yougram.feature.groupadmin.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.YougramApp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.feature.groupadmin.data.ChannelTopRepository
import app.yougram.feature.groupadmin.data.TopContentItem
import java.text.DateFormat
import java.util.Date

/** Загруженные списки лучшего контента канала; null — ещё грузится или статистики нет. */
internal class TopContentState(val messages: List<TopContentItem>, val stories: List<TopContentItem>)

/** Загружает лучшие публикации и истории канала; при ошибке (нет прав, мало подписчиков) — null. */
@Composable
internal fun rememberTopContent(chatId: Long): TopContentState? {
    val telegram = (LocalContext.current.applicationContext as YougramApp).container.telegram
    var state by remember(chatId) { mutableStateOf<TopContentState?>(null) }
    LaunchedEffect(chatId) {
        state = try {
            val (m, s) = ChannelTopRepository(telegram).top(chatId)
            if (m.isEmpty() && s.isEmpty()) null else TopContentState(m, s)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }
    return state
}

private fun number(v: Int): String = "%,d".format(v)

/** Карточка со списком: заголовок и строки с просмотрами, репостами и реакциями; нажатие открывает графики элемента. */
@Composable
internal fun TopContentCard(title: String, items: List<TopContentItem>) {
    var selected by remember { mutableStateOf<TopContentItem?>(null) }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(title, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium)
        items.forEachIndexed { i, item ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            Column(
                Modifier.fillMaxWidth().clickable { selected = item }.padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
                val date = if (item.date > 0) DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(item.date * 1000L)) + " · " else ""
                Text(
                    date + tr("Просмотры {0} · Репосты {1} · Реакции {2}", number(item.views), number(item.forwards), number(item.reactions)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    selected?.let {
        ContentStatsDialog(it.chatId, messageId = it.messageId, storyId = it.storyId, onDismiss = { selected = null })
    }
}
