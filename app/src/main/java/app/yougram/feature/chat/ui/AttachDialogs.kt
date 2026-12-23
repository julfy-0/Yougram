package app.yougram.feature.chat.ui

import app.yougram.feature.settings.component.CheckSwitch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import app.yougram.core.ui.component.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text

/** «Статья»: вставляется ссылка (и необязательный текст), Telegram сам делает превью страницы. */
@Composable
fun ArticleDialog(onDismiss: () -> Unit, onSend: (String) -> Unit) {
    var link by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Статья") },
        text = {
            OutlinedTextField(
                value = link,
                onValueChange = { link = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Ссылка на статью") },
                placeholder = { Text("https://…") },
                minLines = 1,
                maxLines = 4,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSend(link.trim()) }, enabled = link.isNotBlank()) { Text("Отправить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

/** «Чек-лист»: название и список задач. */
@Composable
fun ChecklistDialog(
    onDismiss: () -> Unit,
    onSend: (title: String, tasks: List<String>, othersCanAdd: Boolean, othersCanMark: Boolean) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    val tasks = remember { mutableStateListOf("", "") }
    var othersAdd by remember { mutableStateOf(false) }
    var othersMark by remember { mutableStateOf(false) }
    val filled = tasks.map { it.trim() }.filter { it.isNotEmpty() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Чек-лист") },
        text = {
            Column(
                Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Название") },
                    singleLine = true,
                )
                tasks.forEachIndexed { i, t ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = t,
                            onValueChange = { tasks[i] = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("Задача") },
                            singleLine = true,
                        )
                        if (tasks.size > 1) {
                            IconButton(onClick = { tasks.removeAt(i) }) {
                                Icon(Icons.Filled.Close, contentDescription = null)
                            }
                        }
                    }
                }
                if (tasks.size < 30) {
                    TextButton(onClick = { tasks.add("") }) { Text("Добавить задачу") }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Другие могут добавлять задачи", modifier = Modifier.weight(1f))
                    CheckSwitch(checked = othersAdd, onCheckedChange = { othersAdd = it })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Другие могут отмечать задачи", modifier = Modifier.weight(1f))
                    CheckSwitch(checked = othersMark, onCheckedChange = { othersMark = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSend(title.trim(), filled, othersAdd, othersMark) },
                enabled = title.isNotBlank() && filled.isNotEmpty(),
            ) { Text("Отправить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
