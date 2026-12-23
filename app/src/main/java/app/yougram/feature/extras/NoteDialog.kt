package app.yougram.feature.extras

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import app.yougram.core.ui.component.OutlinedTextField
import app.yougram.core.i18n.UiText as Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.tr

/** Диалог личной заметки к сообщению: видна только вам, в Telegram не отправляется. */
@Composable
fun MessageNoteDialog(
    messagePreview: String,
    initial: String,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Заметка к сообщению")) },
        text = {
            Column {
                if (messagePreview.isNotBlank()) {
                    Text(
                        messagePreview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(12.dp))
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(tr("Ваша заметка")) },
                    minLines = 3,
                    maxLines = 8,
                    shape = MaterialTheme.shapes.large,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("Видна только вам и хранится на этом устройстве."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text(tr("Сохранить")) } },
        dismissButton = {
            Column {
                if (onDelete != null) TextButton(onClick = onDelete) { Text(tr("Удалить заметку")) }
                TextButton(onClick = onDismiss) { Text(tr("Отмена")) }
            }
        },
    )
}
