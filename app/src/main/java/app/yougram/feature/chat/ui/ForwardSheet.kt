package app.yougram.feature.chat.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.ui.component.Avatar

/**
 * Выбор чата для пересылки сообщения [messageId]: список чатов (без архива) с поиском.
 * Тап по чату пересылает сообщение и закрывает панель.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForwardSheet(messageId: Long, viewModel: ChatViewModel, onDismiss: () -> Unit) {
    val all by viewModel.chats.collectAsState()
    var query by remember { mutableStateOf("") }
    val shown = remember(all, query) {
        all.filter { it.archiveOrder == 0L && it.title.contains(query.trim(), ignoreCase = true) }
            .sortedByDescending { it.order }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp)) {
            Text(
                "Переслать",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                label = { Text("Поиск") },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
            if (shown.isEmpty()) {
                Box(Modifier.fillMaxWidth().heightIn(min = 160.dp), contentAlignment = Alignment.Center) {
                    Text("Чаты не найдены", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(Modifier.heightIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(shown, key = { it.id }) { chat ->
                        LaunchedEffect(chat.id) { viewModel.chatShown(chat.id) }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.forward(messageId, chat.id)
                                    onDismiss()
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(title = chat.title, path = chat.avatarPath, size = 44.dp, enablePressScale = false)
                            Text(
                                chat.title,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
