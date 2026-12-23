package app.yougram.feature.settings.general

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.glass.plateColor
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chatlist.ui.ChatRow
import app.yougram.feature.chatlist.ui.ChatListLoader
import app.yougram.feature.chatlist.ui.ListLoad
import app.yougram.feature.settings.component.SettingsStatusText
import app.yougram.feature.settings.component.segmentShape
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ArchiveScreen(
    chats: ChatRepository,
    contentPadding: PaddingValues,
    onOpenChat: (Long) -> Unit,
    onOpenProfile: (Long) -> Unit,
) {
    val all by chats.archivedChats.collectAsState()
    val hidden by chats.hiddenIds.collectAsState()
    val archived = remember(all, hidden) { all.filterNot { it.id in hidden } }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val loader = remember(chats) {
        ChatListLoader(scope, { chats.loadChats(archive = true) }, {
            chats.archivedChats.value.any { it.id !in chats.hiddenIds.value }
        })
    }
    val statuses by loader.status.collectAsState()
    val status = statuses[null] ?: ListLoad.Loading
    LaunchedEffect(loader) {
        loader.request(null)
        chats.connectionReady.collect { loader.request(null, refresh = true) }
    }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    val nearEnd by remember(list, archived.size) {
        derivedStateOf { (list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1) >= archived.size - 8 }
    }
    LaunchedEffect(nearEnd, status, archived.size) {
        if (nearEnd && status == ListLoad.More) {
            kotlinx.coroutines.delay(100)
            loader.request(null)
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        state = list,
        contentPadding = PaddingValues(
            start = 12.dp, end = 12.dp,
            top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        itemsIndexed(archived, key = { _, chat -> chat.id }) { index, chat ->
            LaunchedEffect(chat.id) { chats.chatShown(chat.id) }
            Surface(shape = segmentShape(index, archived.size), color = plateColor(PlateArea.Chats)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ChatRow(
                        chat, loadName = chats::previewName, lines = 2, selected = false, highlighted = false, pinned = false,
                        avatarModifier = Modifier.clickable(onClickLabel = tr("Открыть профиль")) { onOpenProfile(chat.id) },
                        horizontalPadding = 12.dp, modifier = Modifier.weight(1f).clickable { onOpenChat(chat.id) },
                    )
                    IconButton(onClick = {
                        scope.launch {
                            try {
                                chats.setChatArchived(chat.id, false)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                Toast.makeText(context, tr("Не удалось вернуть чат из архива"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }) { Icon(Icons.Filled.Unarchive, tr("Вернуть из архива")) }
                }
            }
        }
        item(key = "status") {
            Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                when {
                    status == ListLoad.Failed -> TextButton(onClick = { loader.request(null, refresh = true) }) {
                        Text("Не удалось загрузить архив. Повторить")
                    }
                    status != ListLoad.Complete -> CircularProgressIndicator()
                    archived.isEmpty() -> SettingsStatusText("Архив пуст")
                }
            }
        }
    }
}
