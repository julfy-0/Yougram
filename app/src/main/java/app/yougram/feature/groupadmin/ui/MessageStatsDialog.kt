package app.yougram.feature.groupadmin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.yougram.YougramApp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.feature.groupadmin.data.StatGraph

/**
 * Статистика одного сообщения канала ([messageId] != 0) или одной истории ([storyId] != 0): графики взаимодействий
 * и реакций. Доступна администраторам канала с достаточным числом подписчиков; иначе показывается ошибка сервера.
 */
@Composable
fun ContentStatsDialog(chatId: Long, messageId: Long = 0L, storyId: Int = 0, onDismiss: () -> Unit) {
    val repository = (LocalContext.current.applicationContext as YougramApp).container.groupAdmin
    var graphs by remember { mutableStateOf<List<StatGraph>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(chatId, messageId, storyId) {
        try {
            graphs = if (storyId != 0) repository.storyGraphs(chatId, storyId) else repository.messageGraphs(chatId, messageId)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: tr("Статистика недоступна")
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (storyId != 0) "Статистика истории" else "Статистика сообщения") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val list = graphs
                when {
                    error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    list == null -> CircularProgressIndicator()
                    list.isEmpty() -> Text("Пока нет данных для графиков.")
                    else -> list.forEach { g ->
                        StatGraphView(g) { graph, x -> repository.zoomGraph(chatId, graph, x) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )
}
