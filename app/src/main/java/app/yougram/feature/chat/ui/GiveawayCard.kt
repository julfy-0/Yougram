package app.yougram.feature.chat.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.feature.chat.data.GiveawayDetails
import app.yougram.feature.chat.data.MessageCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Карточка розыгрыша в ленте; по нажатию — окно со статусом участия, итогами и победителями. */
@Composable
fun GiveawayCard(
    card: MessageCard,
    messageId: Long,
    load: suspend (messageId: Long, winnerIds: List<Long>) -> GiveawayDetails,
    onOpenProfile: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var details by remember { mutableStateOf<GiveawayDetails?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf(false) }

    MessageCardView(
        card = card, onOpenProfile = onOpenProfile, modifier = modifier,
        onClick = {
            open = true
            details = null
            error = null
            scope.launch {
                try {
                    details = load(messageId, card.winnerIds)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = e.message ?: tr("Не удалось загрузить розыгрыш")
                }
            }
        },
    )
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(card.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val d = details
                    when {
                        error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                        d == null -> Text("Загрузка…")
                        else -> {
                            d.lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            if (d.winners.isNotEmpty()) {
                                Text("Победители", style = MaterialTheme.typography.titleSmall)
                                // Имена идут в том же порядке, что и card.winnerIds: нажатие открывает профиль победителя.
                                d.winners.forEachIndexed { i, name ->
                                    val id = card.winnerIds.getOrNull(i)
                                    Text(
                                        name,
                                        modifier = if (id != null) Modifier.clickable { open = false; onOpenProfile(id) } else Modifier,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (id != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Закрыть") } },
        )
    }
}
