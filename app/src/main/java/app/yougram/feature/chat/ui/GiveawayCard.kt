package app.yougram.feature.chat.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import app.yougram.feature.chat.data.GiveawayChannel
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
    join: suspend (Long) -> Unit,
    onOpenProfile: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var open by remember(messageId) { mutableStateOf(false) }
    MessageCardView(
        card = card, onOpenProfile = onOpenProfile, modifier = modifier,
        onClick = { open = true },
    )
    if (open) {
        var details by remember(messageId) { mutableStateOf<GiveawayDetails?>(null) }
        var error by remember { mutableStateOf<String?>(null) }
        var confirm by remember { mutableStateOf<GiveawayChannel?>(null) }
        var busy by remember { mutableStateOf(false) }
        var refresh by remember { mutableStateOf(0) }
        LaunchedEffect(messageId, refresh) {
            error = null
            busy = true
            try {
                details = load(messageId, card.winnerIds)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = tr("Не удалось загрузить розыгрыш")
            } finally {
                busy = false
            }
        }
        confirm?.let { target ->
            AlertDialog(
                onDismissRequest = { confirm = null },
                title = { Text("Подписаться на канал?") },
                text = { Text(target.title) },
                dismissButton = { TextButton(onClick = { confirm = null }) { Text("Отмена") } },
                confirmButton = {
                    TextButton(onClick = {
                        confirm = null
                        busy = true
                        scope.launch {
                            try {
                                join(target.id)
                                refresh++
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                error = if (e.message == "INVITE_REQUEST_SENT") tr("Заявка на вступление отправлена")
                                    else tr("Не удалось подписаться")
                                busy = false
                            }
                        }
                    }) { Text("Подписаться") }
                },
            )
        }
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(card.title) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val d = details
                    when {
                        error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                        d == null -> Text("Загрузка…")
                        else -> {
                            d.lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            d.channels.forEach { channel ->
                                if (channel.canJoin) {
                                    TextButton(enabled = !busy, onClick = { confirm = channel }) {
                                        Text(tr("Подписаться · {0}", channel.title))
                                    }
                                } else Text(channel.title, style = MaterialTheme.typography.titleSmall)
                            }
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
            dismissButton = {
                if (error != null || details?.channels?.isNotEmpty() == true) {
                    TextButton(onClick = { refresh++ }, enabled = !busy) { Text("Обновить") }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Закрыть") } },
        )
    }
}
