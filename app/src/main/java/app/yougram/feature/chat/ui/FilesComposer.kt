@file:OptIn(ExperimentalFoundationApi::class)

package app.yougram.feature.chat.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import java.io.File

private const val FilesCaptionMax = 1024

/**
 * Окно перед отправкой выбранных файлов в личном чате: список, подпись, долгое нажатие на «Отправить» — эффект.
 * Подпись и эффект получает первое сообщение (одиночный файл или первый альбом документов из десяти).
 */
@Composable
fun FilesComposerDialog(
    paths: List<String>,
    effectPicker: EffectPicker,
    onDismiss: () -> Unit,
    onSend: (caption: String, effectId: Long) -> Unit,
) {
    var caption by remember { mutableStateOf("") }
    var effectDialog by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (paths.size == 1) "Файл" else tr("Файлы: {0}", paths.size),
                    style = MaterialTheme.typography.titleMedium,
                )
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 240.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(paths, key = { i, p -> "$i:$p" }) { _, path ->
                        val f = File(path)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.Description, null, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f)) {
                                Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    fileSizeLabel(f.length()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = caption,
                        onValueChange = { caption = it.take(FilesCaptionMax) },
                        placeholder = { Text("Добавить подпись…") },
                        maxLines = 3,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                        ),
                    )
                    Box(
                        Modifier
                            .size(52.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                            .combinedClickable(onLongClick = { effectDialog = true }) { onSend(caption.trim(), 0L) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, tr("Отправить"), tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Отмена") }
            }
        }
    }
    if (effectDialog) {
        MessageEffectDialog(
            loadEffects = effectPicker.load,
            loadPremium = effectPicker.premium,
            onDismiss = { effectDialog = false },
            onPick = { id -> effectDialog = false; onSend(caption.trim(), id) },
        )
    }
}

private fun fileSizeLabel(bytes: Long): String = when {
    bytes >= 1L shl 20 -> "%.1f МБ".format(bytes / 1048576.0)
    bytes >= 1L shl 10 -> "%d КБ".format(bytes shr 10)
    else -> "$bytes Б"
}
