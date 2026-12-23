package app.yougram.feature.settings.general

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import app.yougram.feature.chat.data.movedFolder
import androidx.compose.material3.*
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.yougram.core.i18n.tr
import app.yougram.feature.chat.data.ChatFolderItem
import app.yougram.feature.chat.data.ChatItem
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.FolderDraft
import app.yougram.feature.chat.data.FolderRule
import app.yougram.feature.settings.SettingsDetailsViewModel
import app.yougram.feature.settings.component.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FoldersScreen(viewModel: SettingsDetailsViewModel, contentPadding: PaddingValues) {
    val folders by viewModel.folders.collectAsState()
    var links by remember { mutableStateOf<ChatFolderItem?>(null) }
    var orderError by remember { mutableStateOf(false) }
    var reordering by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var edit by remember { mutableStateOf(false) }
    var folder by remember { mutableStateOf<ChatFolderItem?>(null) }
    SettingsPageColumn(contentPadding) {
        SettingGroup {
            item { SettingRow("Создать папку", icon = Icons.Filled.Add, onClick = { folder = null; edit = true }) }
        }
        if (folders.isNotEmpty()) {
            SectionLabel("Ваши папки")
            SettingGroup {
                folders.forEachIndexed { index, f ->
                    item {
                        SettingRow(f.title, icon = Icons.Filled.Folder, onClick = { folder = f; edit = true },
                            trailing = {
                                var open by remember(f.id) { mutableStateOf(false) }
                                fun move(step: Int) {
                                    open = false
                                    if (reordering) return
                                    reordering = true
                                    scope.launch {
                                        try {
                                            val ids = viewModel.folders.value.map { it.id }
                                            viewModel.folderChats.actions.reorder(movedFolder(ids, f.id, step))
                                        } catch (e: CancellationException) { throw e }
                                        catch (_: Exception) { orderError = true }
                                        finally { reordering = false }
                                    }
                                }
                                Box {
                                    IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, tr("Действия с папкой")) }
                                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                                        DropdownMenuItem({ Text(tr("Выше")) }, enabled = !reordering && index > 0, onClick = { move(-1) })
                                        DropdownMenuItem({ Text(tr("Ниже")) }, enabled = !reordering && index < folders.lastIndex, onClick = { move(1) })
                                        DropdownMenuItem({ Text(tr("Ссылки на папку")) }, onClick = { open = false; links = f })
                                    }
                                }
                            })
                    }
                }
            }
        }
        SettingsFootnote("Соберите чаты вручную или выберите категории. Папки синхронизируются с Telegram.")
    }
    if (orderError) AlertDialog(onDismissRequest = { orderError = false },
        text = { Text(tr("Telegram не смог изменить порядок папок")) },
        confirmButton = { TextButton(onClick = { orderError = false }) { Text(tr("Закрыть")) } })
    links?.let { FolderLinks(viewModel.folderChats, it) { links = null } }
    if (edit) FolderEditor(viewModel.folderChats, folder?.id, onDismiss = { edit = false })
}

@Composable
internal fun FolderSelection(repository: ChatRepository, chats: List<ChatItem>, close: (Boolean) -> Unit) {
    val folders by repository.folders.collectAsState()
    var editing by remember { mutableStateOf(false) }
    var id by remember { mutableStateOf<Int?>(null) }
    val ids = remember(chats) { chats.map { it.id }.toSet() }
    var remove by remember { mutableStateOf(false) }
    if (editing) {
        FolderEditor(repository, id, ids, remove, onDismiss = { close(false) }, onSaved = { close(true) })
    } else {
        AlertDialog(
            onDismissRequest = { close(false) },
            title = { Text(tr("Папки чатов")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    folders.forEach { f ->
                        val inside = chats.all { (it.folderOrders[f.id] ?: 0L) != 0L }
                        ListItem(
                            headlineContent = { Text(f.title) },
                            supportingContent = { Text(tr(if (inside) "Убрать из папки" else "Добавить в папку")) },
                            modifier = Modifier.clickable { id = f.id; remove = inside; editing = true },
                            colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                        )
                    }
                    TextButton(onClick = { editing = true }) { Text(tr("Создать папку")) }
                }
            },
            confirmButton = { TextButton(onClick = { close(false) }) { Text(tr("Отмена")) } },
        )
    }
}

@Composable
private fun FolderEditor(
    repository: ChatRepository, id: Int?, ids: Set<Long> = emptySet(), remove: Boolean = false,
    onDismiss: () -> Unit, onSaved: () -> Unit = onDismiss,
) {
    val manager = repository.folderManager
    var draft by remember(id) { mutableStateOf<FolderDraft?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf<Boolean?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(id) {
        try {
            val current = if (id == null) FolderDraft() else manager.load(id)
            draft = if (ids.isEmpty()) current else current.choose(ids, !remove)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = tr("Не удалось открыть папку")
        }
    }
    fun submit(delete: Boolean) {
        val current = draft ?: return
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                if (delete && id != null) manager.delete(id) else manager.save(id, current)
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = when (e.message) {
                    "CHATLISTS_TOO_MUCH", "DIALOG_FILTERS_TOO_MUCH" -> tr("Достигнут лимит папок")
                    "FILTER_INCLUDE_EMPTY" -> tr("Добавьте хотя бы один чат или категорию")
                    else -> if (e is IllegalStateException) e.message else tr("Не удалось применить изменения. Проверьте соединение и ограничения папки.")
                }
            } finally { busy = false }
        }
    }
    Dialog(onDismissRequest = { if (!busy) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss, enabled = !busy) { Text(tr("Отмена")) }
                    Spacer(Modifier.weight(1f))
                    if (busy) CircularProgressIndicator(Modifier.size(24.dp))
                    else Button(onClick = { submit(false) }, enabled = draft?.valid == true) { Text(tr("Сохранить")) }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp)) }
                val d = draft
                if (d == null && error == null) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                if (d != null) Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr(if (id == null) "Новая папка" else "Изменить папку"), style = MaterialTheme.typography.headlineSmall)
                    OutlinedTextField(
                        value = d.title, onValueChange = { value ->
                            if (value.codePointCount(0, value.length) <= 12) draft = d.copy(title = value)
                        }, singleLine = true, label = { Text(tr("Название")) },
                        suffix = { Text("${d.title.codePointCount(0, d.title.length)}/12") },
                        modifier = Modifier.fillMaxWidth(), enabled = !busy,
                    )
                    if (ids.isNotEmpty()) Text(tr(if (remove) "Убрать из папки · {0}" else "Добавить в папку · {0}", ids.size))
                    if (d.shared) SettingsFootnote("У этой папки есть ссылки. Для неё доступны только отдельные чаты.")
                    for (exclude in listOf(false, true)) {
                        if (exclude && d.shared) continue
                        Text(tr(if (exclude) "Исключить" else "Включить"), style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary)
                        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
                            Column {
                                if (!d.shared) FolderRule.entries.filter { it.exclude == exclude }.forEach { rule ->
                                    val selected = rule in d.rules
                                    Row(Modifier.fillMaxWidth().clickable(enabled = !busy) {
                                        draft = d.copy(rules = if (selected) d.rules - rule else d.rules + rule)
                                    }.heightIn(min = 48.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(tr(rule.title), Modifier.weight(1f))
                                        Checkbox(selected, onCheckedChange = null)
                                    }
                                }
                                val count = if (exclude) d.excluded.size else d.included.size + d.pinned.size
                                TextButton(onClick = { picker = !exclude }, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                                    Text(tr("Выбрать чаты") + if (count > 0) " · $count" else "")
                                }
                            }
                        }
                    }
                    if (!d.hasSources) SettingsFootnote("Добавьте хотя бы один чат или категорию.")
                    if (id != null) TextButton(onClick = { deleting = true }, enabled = !busy) {
                        Text(tr("Удалить папку"), color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
    picker?.let { include ->
        val d = draft ?: return@let
        val initial = if (include) d.included + d.pinned else d.excluded
        FolderChatPicker(repository, initial, onDismiss = { picker = null }) { chosen ->
            draft = d.choose(initial - chosen, null).choose(chosen, include)
            picker = null
        }
    }
    if (deleting) AlertDialog(
        onDismissRequest = { deleting = false },
        title = { Text(tr("Удалить папку?")) },
        text = { Text(tr("Чаты и подписки сохранятся. Папка исчезнет на всех устройствах.")) },
        confirmButton = { TextButton(onClick = { deleting = false; submit(true) }) { Text(tr("Удалить")) } },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text(tr("Отмена")) } },
    )
}

@Composable
private fun FolderChatPicker(
    repository: ChatRepository, initial: Set<Long>, onDismiss: () -> Unit, onApply: (Set<Long>) -> Unit,
) {
    val chats by repository.listChats.collectAsState()
    val archive by repository.archivedChats.collectAsState()
    val hidden by repository.hiddenIds.collectAsState()
    val local = remember(chats, archive, hidden) {
        (chats + archive).filterNot { it.id in hidden }.associate { it.id to it.title }
    }
    var query by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf(initial) }
    val extra = remember { mutableStateMapOf<Long, String>() }
    var found by remember { mutableStateOf<List<Long>>(emptyList()) }
    LaunchedEffect(query, hidden) {
        found = emptyList()
        if (query.isNotBlank()) {
            delay(220)
            try {
                found = repository.folderManager.search(query.trim()).filterNot { it in hidden }
            } catch (e: CancellationException) { throw e } catch (_: Exception) { /* Оставляем локальную выдачу. */ }
        }
    }
    LaunchedEffect(initial, found, hidden) {
        for (id in (initial + found) - hidden) if (id !in local && id !in extra) {
            try { extra[id] = repository.getChatTitle(id) }
            catch (e: CancellationException) { throw e } catch (_: Exception) { /* Недоступный чат сохраняется. */ }
        }
    }
    val names = extra.toMap() + local
    val shown = (initial + names.keys).filter { id ->
        id !in hidden && (query.isBlank() || id in found || names[id]?.contains(query.trim(), true) == true)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Выбрать чаты")) },
        text = {
            Column {
                OutlinedTextField(query, { query = it }, singleLine = true, placeholder = { Text(tr("Поиск")) })
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(shown, key = { it }) { id ->
                        Row(Modifier.fillMaxWidth().clickable {
                            chosen = if (id in chosen) chosen - id else chosen + id
                        }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(id in chosen, onCheckedChange = null)
                            Text(names[id] ?: tr("Недоступный чат"), Modifier.padding(start = 12.dp))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(chosen) }) { Text(tr("Готово")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена")) } },
    )
}
