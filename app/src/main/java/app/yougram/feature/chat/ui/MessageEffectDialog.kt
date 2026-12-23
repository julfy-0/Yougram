@file:OptIn(ExperimentalLayoutApi::class)

package app.yougram.feature.chat.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.Text
import app.yougram.feature.chat.data.EffectItem

@Composable
fun SendOptionsDialog(
    onDismiss: () -> Unit,
    onSilent: () -> Unit,
    onSchedule: () -> Unit,
    onEffect: (() -> Unit)?,
    onPreview: (() -> Unit)?,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Отправить") },
        text = {
            Column {
                ListItem(
                    headlineContent = { Text("Отправить без звука") },
                    leadingContent = { Icon(Icons.Filled.NotificationsOff, null) },
                    modifier = Modifier.clickable(onClick = onSilent),
                )
                if (onPreview != null) ListItem(
                    headlineContent = { Text("Предпросмотр ссылки") },
                    leadingContent = { Icon(Icons.Filled.Link, null) },
                    modifier = Modifier.clickable(onClick = onPreview),
                )
                if (onEffect != null) ListItem(
                    headlineContent = { Text("Добавить эффект") },
                    supportingContent = { Text("Анимация при получении сообщения") },
                    leadingContent = { Icon(Icons.Filled.AutoAwesome, null) },
                    modifier = Modifier.clickable(onClick = onEffect),
                )
                ListItem(
                    headlineContent = { Text("Запланировать") },
                    leadingContent = { Icon(Icons.Filled.Schedule, null) },
                    modifier = Modifier.clickable(onClick = onSchedule),
                )
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

/** Выбор эффекта сообщения. Премиум-эффекты без Premium закрыты. */
@Composable
fun MessageEffectDialog(
    loadEffects: suspend () -> List<EffectItem>,
    loadPremium: suspend () -> Boolean,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
) {
    var effects by remember { mutableStateOf<List<EffectItem>?>(null) }
    var premium by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        premium = loadPremium()
        effects = loadEffects()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Эффект сообщения") },
        text = {
            val list = effects
            when {
                list == null -> Text("Загрузка…")
                list.isEmpty() -> Text("Эффекты недоступны")
                else -> Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        list.forEach { e ->
                            val open = !e.premium || premium
                            Surface(
                                onClick = { if (open) onPick(e.id) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.alpha(if (open) 1f else 0.4f),
                            ) {
                                Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                                    Text(e.emoji, fontSize = 26.sp)
                                }
                            }
                        }
                    }
                    if (!premium && list.any { it.premium }) {
                        Text(
                            "Часть эффектов доступна только с Telegram Premium.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

/** Количество звёзд для платной реакции ⭐. */
@Composable
fun PaidReactionDialog(onDismiss: () -> Unit, onSend: (Long) -> Unit) {
    var stars by remember { mutableLongStateOf(5L) }
    val options = listOf(1L, 5L, 10L, 50L, 100L, 500L)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Отправить звёзды") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Платная реакция ⭐ поддерживает автора. Звёзды списываются с вашего баланса.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { n ->
                        val sel = n == stars
                        Surface(
                            onClick = { stars = n },
                            shape = CircleShape,
                            color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) { Text("⭐ $n", modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSend(stars) }) { Text("Отправить ⭐ $stars") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
