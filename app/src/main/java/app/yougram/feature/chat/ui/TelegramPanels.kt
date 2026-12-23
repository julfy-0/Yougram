package app.yougram.feature.chat.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.FileAvatar
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.feature.chat.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

@Composable
internal fun InlineResults(vm: ChatViewModel, query: BotQuery, send: (InlineHit) -> Unit) {
    var rows by remember { mutableStateOf(emptyList<InlineHit>()) }
    var offset by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    val busy by vm.inlineSending.collectAsState()
    if (loading) LaunchedEffect(offset) {
        if (offset.isEmpty()) delay(320)
        try {
            val response = kotlinx.coroutines.withTimeoutOrNull(15_000L) {
                Result.success(vm.actions.find(query, vm.chatId, offset))
            } ?: error("timeout")
            val result = response.getOrThrow()
            visible = result != null
            if (result != null) {
                rows = (rows + result.hits).distinctBy { it.id }
                next = result.next
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) {
            // An ordinary @username followed by a space is not necessarily a bot.
            failed = true
            visible = rows.isNotEmpty() || query.name.endsWith("bot") || query.name in setOf("pic", "gif", "vid")
        }
        loading = false
    }
    if (!visible) return
    Surface(Modifier.fillMaxWidth().padding(horizontal = 8.dp), shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        LazyColumn(Modifier.heightIn(max = 228.dp)) {
            items(rows, key = { it.id }) { row ->
                Row(Modifier.fillMaxWidth().clickable(enabled = !busy) { send(row) }
                    .heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    row.preview?.let { id ->
                        val file by remember(vm, id) { vm.fileState(id) }.collectAsState(FileState())
                        LaunchedEffect(id) { vm.emojiRepository.autoDownload(id) }
                        val bitmap = rememberFileBitmap(file.path, 180)
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp))) {
                            if (bitmap != null) Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(row.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                        if (row.detail.isNotBlank()) Text(row.detail, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                when {
                    loading || busy -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    failed || next.isNotBlank() -> TextButton(onClick = {
                        if (!failed) offset = next
                        failed = false
                        loading = true
                    }, modifier = Modifier.fillMaxWidth()) { Text(tr(if (failed) "Повторить" else "Показать ещё")) }
                    rows.isEmpty() -> Text(tr("Ничего не найдено"), Modifier.padding(16.dp))
                }
            }
        }
    }
}

@Composable
internal fun ReceiptDialog(vm: ChatViewModel, id: Long, group: Boolean, onProfile: (Long) -> Unit, close: () -> Unit) {
    val senders by vm.senders.collectAsState()
    var details by remember(id) { mutableStateOf<ReceiptDetails?>(null) }
    var error by remember(id) { mutableStateOf(false) }
    var attempt by remember(id) { mutableIntStateOf(0) }
    LaunchedEffect(id, attempt) {
        try { details = vm.actions.receipts(vm.chatId, id, group) }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = true }
    }
    val format = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    AlertDialog(onDismissRequest = close, title = { Text(tr(if (group) "Кто прочитал" else "Время прочтения")) },
        text = {
            val data = details
            when {
                error -> TextButton(onClick = { error = false; attempt++ }) { Text(tr("Повторить")) }
                data == null -> CircularProgressIndicator()
                data.at != null -> Text(format.format(Date(data.at * 1000L)))
                data.viewers.isEmpty() -> Text(tr("Telegram пока не показывает сведения о прочтении."))
                else -> LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(data.viewers, key = { it.userId }) { person ->
                        LaunchedEffect(person.userId) { vm.ensureSender(person.userId) }
                        val sender = senders[person.userId]
                        Row(Modifier.fillMaxWidth().clickable { close(); onProfile(person.userId) }.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            FileAvatar(sender?.name.orEmpty(), sender?.avatarFileId, vm::fileState, size = 40.dp)
                            Column {
                                Text(sender?.name ?: tr("Пользователь"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (person.at > 0) Text(format.format(Date(person.at * 1000L)), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = close) { Text(tr("Закрыть")) } })
}
