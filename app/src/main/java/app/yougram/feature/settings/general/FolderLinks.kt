package app.yougram.feature.settings.general

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.tr
import app.yougram.feature.chat.data.ChatFolderItem
import app.yougram.feature.chat.data.ChatRepository
import dev.g000sha256.tdl.dto.ChatFolderInviteLink
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun FolderLinks(repo: ChatRepository, folder: ChatFolderItem, dismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val api = repo.actions
    var links by remember { mutableStateOf(emptyList<ChatFolderInviteLink>()) }
    var editing by remember { mutableStateOf(false) }
    var current by remember { mutableStateOf<ChatFolderInviteLink?>(null) }
    var name by remember { mutableStateOf("") }
    var titles by remember { mutableStateOf(emptyMap<Long, String>()) }
    var chosen by remember { mutableStateOf(emptySet<Long>()) }
    var revoke by remember { mutableStateOf<ChatFolderInviteLink?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }

    fun runRequest(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = false
        scope.launch {
            try {
                if (kotlinx.coroutines.withTimeoutOrNull(20_000L) { block() } == null) error = true
            }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = true }
            finally { busy = false }
        }
    }
    suspend fun refresh() {
        loaded = false
        links = api.folderLinks(folder.id)
        loaded = true
    }
    fun editor(link: ChatFolderInviteLink?) = runRequest {
        val existing = link?.chatIds?.toSet().orEmpty()
        val ids = (api.shareable(folder.id) + existing).distinct()
        val cached = repo.listChats.value.associate { it.id to it.title }
        titles = ids.associateWith { cached[it] ?: repo.getChatTitle(it) }
        chosen = existing
        name = link?.name.orEmpty()
        current = link
        editing = true
    }
    fun back() {
        if (!busy) {
            if (editing) { editing = false; error = false } else dismiss()
        }
    }
    LaunchedEffect(folder.id) { runRequest { refresh() } }
    AlertDialog(onDismissRequest = ::back, title = { Text(folder.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (error) Text(tr("Telegram не смог выполнить действие. Проверьте права на приглашение и состав папки."),
                    color = MaterialTheme.colorScheme.error)
                if (editing) {
                    OutlinedTextField(name, { name = it.take(32) }, singleLine = true,
                        label = { Text(tr("Название ссылки")) })
                    Text(tr(if (titles.isEmpty()) "Нет доступных чатов для приглашения" else "Чаты, доступные по ссылке"),
                        style = MaterialTheme.typography.labelLarge)
                    LazyColumn(Modifier.heightIn(max = 300.dp)) {
                        items(titles.keys.toList(), key = { it }) { id ->
                            Row(Modifier.fillMaxWidth().clickable(enabled = !busy) {
                                chosen = if (id in chosen) chosen - id else chosen + id
                            }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(id in chosen, onCheckedChange = null)
                                Text(titles[id].orEmpty(), Modifier.padding(start = 12.dp), maxLines = 2,
                                    overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                } else if (loaded) {
                    if (links.isEmpty()) Text(tr("У этой папки пока нет ссылок"))
                    LazyColumn(Modifier.heightIn(max = 340.dp)) {
                        items(links, key = { it.inviteLink }) { link ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                if (link.name.isNotBlank()) Text(link.name, style = MaterialTheme.typography.titleSmall)
                                Text(link.inviteLink, style = MaterialTheme.typography.bodyMedium)
                                FlowRow {
                                    TextButton(onClick = {
                                        context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(
                                            ClipData.newPlainText(folder.title, link.inviteLink))
                                    }) { Text(tr("Копировать")) }
                                    TextButton(onClick = { editor(link) }) { Text(tr("Изменить")) }
                                    TextButton(onClick = { revoke = link }) { Text(tr("Отозвать"), color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && (!editing || chosen.isNotEmpty()), onClick = {
                when {
                    editing -> runRequest {
                        api.saveLink(folder.id, current?.inviteLink, name.trim(), chosen.toLongArray())
                        editing = false
                        refresh()
                    }
                    !loaded -> runRequest { refresh() }
                    else -> editor(null)
                }
            }) { Text(tr(if (editing) "Сохранить" else if (!loaded) "Повторить" else "Создать ссылку")) }
        },
        dismissButton = { TextButton(onClick = ::back, enabled = !busy) { Text(tr(if (editing) "Назад" else "Закрыть")) } })
    revoke?.let { link ->
        AlertDialog(onDismissRequest = { revoke = null },
            title = { Text(tr("Отозвать ссылку?")) }, text = { Text(link.inviteLink) },
            confirmButton = { TextButton(onClick = {
                revoke = null
                runRequest { api.revokeLink(folder.id, link.inviteLink); refresh() }
            }) { Text(tr("Отозвать")) } },
            dismissButton = { TextButton(onClick = { revoke = null }) { Text(tr("Отмена")) } })
    }
}
