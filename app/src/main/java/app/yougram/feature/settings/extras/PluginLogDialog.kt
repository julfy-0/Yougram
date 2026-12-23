package app.yougram.feature.settings.extras

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.tr
import app.yougram.plugin.InstalledPlugin
import app.yougram.plugin.PluginApiVersion
import app.yougram.plugin.PluginLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Режим разработчика (API 2.5): диагностика плагина, его разрешения и живой журнал. */
@Composable
fun PluginLogDialog(plugin: InstalledPlugin, onReload: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val all by PluginLog.entries.collectAsState()
    val entries = all.filter { it.pluginId == plugin.manifest.id }
    val listState = rememberLazyListState()
    val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
    val m = plugin.manifest
    val apiOk = PluginApiVersion.isSupported(m.api)

    LaunchedEffect(entries.size) { if (entries.isNotEmpty()) listState.scrollToItem(entries.lastIndex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Журнал: {0}", m.name)) },
        text = {
            Column {
                Text(
                    "API ${m.api} (хост ${PluginApiVersion.CURRENT}) · " + if (apiOk) tr("совместим") else tr("НЕ совместим"),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (apiOk) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
                Text(
                    tr("Разрешения: {0}", m.permissions.joinToString().ifBlank { tr("нет") }),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                )
                if (entries.isEmpty()) {
                    Text(tr("Журнал пуст. Плагин пишет сюда через yg_log() и вызов log."), style = MaterialTheme.typography.bodyMedium)
                } else {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                        items(entries, key = { it.seq }) { e ->
                            Text(
                                "${fmt.format(Date(e.time))} ${"DIWE"[e.level]} ${e.message}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = when (e.level) {
                                    PluginLog.ERROR -> MaterialTheme.colorScheme.error
                                    PluginLog.WARN -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Закрыть")) } },
        dismissButton = {
            Column {
                TextButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("plugin-log", PluginLog.dump(m.id)))
                    Toast.makeText(context, tr("Скопировано"), Toast.LENGTH_SHORT).show()
                }) { Text(tr("Копировать")) }
                TextButton(onClick = onReload) { Text(tr("Перезагрузить")) }
                TextButton(onClick = { PluginLog.clear(m.id) }) { Text(tr("Очистить")) }
            }
        },
    )
}
