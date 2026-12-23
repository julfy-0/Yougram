package app.yougram.feature.chat.ui

import app.yougram.core.ui.theme.selectionChipColors
import app.yougram.feature.settings.component.CheckSwitch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Localization
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.data.MessageQuote
import app.yougram.feature.chat.data.PreviewSettings
import app.yougram.feature.chat.data.PreviewSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun SelectionBar(count: Int, onCancel: () -> Unit, onForward: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onCancel) { Icon(Icons.Filled.Close, tr("Отмена")) }
        Text(tr("Выбрано: {0}", count), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = onForward) { Icon(Icons.AutoMirrored.Filled.Forward, tr("Переслать")) }
        IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, tr("Удалить")) }
    }
}

@Composable
internal fun QuoteDialog(message: MessageItem, limit: Int?, onDismiss: () -> Unit, onQuote: (MessageQuote) -> Unit) {
    var value by remember(message.id) { mutableStateOf(TextFieldValue(message.text)) }
    val start = value.selection.min
    val selected = value.text.substring(start, value.selection.max)
    val tooLong = limit != null && selected.codePointCount(0, selected.length) > limit
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выделите фразу") },
        text = {
            OutlinedTextField(
                value = value, onValueChange = { value = it }, readOnly = true,
                modifier = Modifier.fillMaxWidth(), maxLines = 10, isError = tooLong,
                supportingText = { if (tooLong) Text(tr("Максимум символов: {0}", limit)) },
            )
        },
        confirmButton = {
            TextButton(enabled = selected.isNotBlank() && !tooLong, onClick = { onQuote(MessageQuote(selected, start)) }) {
                Text("Цитировать")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
internal fun ExternalReplyDialog(
    message: MessageItem,
    title: String,
    onDismiss: () -> Unit,
    send: suspend (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(message.summary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                OutlinedTextField(
                    value = text, onValueChange = { text = it }, label = { Text("Ответ") },
                    maxLines = 6, enabled = !sending,
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !sending && text.isNotBlank(), onClick = {
                sending = true
                scope.launch {
                    try {
                        send(text)
                        onDismiss()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = e.message ?: tr("Не удалось отправить ответ")
                        sending = false
                    }
                }
            }) { Text("Отправить") }
        },
        dismissButton = { TextButton(enabled = !sending, onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
internal fun TranslationDialog(messageId: Long, viewModel: ChatViewModel, onDismiss: () -> Unit) {
    val languages = Localization.languages.filterNot { it.custom }
    var language by remember { mutableStateOf(languages.firstOrNull { it.code == Localization.current }?.code ?: "ru") }
    var expanded by remember { mutableStateOf(false) }
    var translation by remember(language) { mutableStateOf<String?>(null) }
    LaunchedEffect(messageId, language) {
        translation = try {
            viewModel.translate(messageId, language)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            tr("Не удалось перевести сообщение")
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Box {
                TextButton(onClick = { expanded = true }) { Text(tr("Перевод · {0} ▾", Localization.nameOf(language))) }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    languages.forEach { lang ->
                        DropdownMenuItem(text = { Text(lang.name) }, onClick = { language = lang.code; expanded = false })
                    }
                }
            }
        },
        text = {
            SelectionContainer {
                Text(translation ?: tr("Переводим…"), Modifier.verticalScroll(rememberScrollState()))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )
}

@Composable
internal fun PreviewDialog(
    urls: List<String>,
    initial: PreviewSettings?,
    onDismiss: () -> Unit,
    onApply: (PreviewSettings) -> Unit,
) {
    var options by remember { mutableStateOf(initial ?: PreviewSettings(urls.first())) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Предпросмотр ссылки") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Показывать карточку", Modifier.weight(1f))
                    CheckSwitch(checked = !options.disabled, onCheckedChange = { options = options.copy(disabled = !it) })
                }
                if (!options.disabled) {
                    urls.forEach { url ->
                        FilterChip(
                            colors = selectionChipColors(),
                            selected = url == options.url, onClick = { options = options.copy(url = url) },
                            label = { Text(url, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                    Text("Размер изображения", style = MaterialTheme.typography.labelLarge)
                    listOf(PreviewSize.Auto to "Авто", PreviewSize.Small to "Маленькое", PreviewSize.Large to "Большое")
                        .forEach { (size, label) ->
                            FilterChip(colors = selectionChipColors(), selected = size == options.size, onClick = { options = options.copy(size = size) },
                                label = { Text(label) })
                        }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Над текстом", Modifier.weight(1f))
                        CheckSwitch(checked = options.above, onCheckedChange = { options = options.copy(above = it) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(options) }) { Text("Применить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
