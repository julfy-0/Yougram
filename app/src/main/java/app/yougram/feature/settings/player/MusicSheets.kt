@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.yougram.feature.settings.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.TextButton
import app.yougram.feature.settings.component.segmentShape

/** Меню трека: «Нравится», плейлисты и удаление. [playlistId] — плейлист, из которого открыто меню. */
@Composable
internal fun TrackMenuSheet(track: MusicTrack, playlistId: String?, onDismiss: () -> Unit) {
    val favorites by MusicPlayer.favorites.collectAsState()
    val playlists by PlaylistStore.playlists.collectAsState()
    var picking by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    val fav = track.id in favorites

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).sheetContent(),
            verticalArrangement = Arrangement.spacedBy(SheetGap),
        ) {
            Text(
                track.title, style = MaterialTheme.typography.titleLarge, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp, bottom = 10.dp),
            )
            if (!picking) {
                val removable = track.source != MusicSource.TELEGRAM
                val userPlaylist = playlistId != null && playlistId != FAVORITES_ID
                val count = 2 + (if (userPlaylist) 1 else 0) + (if (removable) 1 else 0)
                var i = 0
                SheetAction(
                    if (fav) "Убрать из любимых" else "Нравится",
                    if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    segmentShape(i++, count),
                    onClick = { MusicPlayer.toggleFavorite(track.id); onDismiss() },
                )
                SheetAction("Добавить в плейлист", Icons.Filled.PlaylistAdd, segmentShape(i++, count), onClick = { picking = true })
                if (userPlaylist) {
                    SheetAction(
                        "Убрать из плейлиста", Icons.Filled.RemoveCircleOutline, segmentShape(i++, count),
                        onClick = { PlaylistStore.remove(playlistId!!, track.key); onDismiss() },
                    )
                }
                if (removable) {
                    SheetAction(
                        "Убрать из списка", Icons.Filled.DeleteOutline, segmentShape(i, count),
                        onClick = {
                            if (track.source == MusicSource.DEVICE) MusicPlayer.removeDevice(track.id)
                            else MusicPlayer.removeStore(track.id)
                            onDismiss()
                        },
                    )
                }
            } else {
                val count = playlists.size + 1
                SheetAction("Новый плейлист", Icons.Filled.Add, segmentShape(0, count), onClick = { creating = true })
                playlists.forEachIndexed { i, p ->
                    val added = p.entries.any { it.key == track.key }
                    SheetAction(
                        p.name, Icons.Filled.QueueMusic, segmentShape(i + 1, count),
                        onClick = { PlaylistStore.toggle(p.id, track) },
                        trailing = if (added) ({
                            Icon(Icons.Filled.CheckCircle, contentDescription = tr("Добавлено"), tint = MaterialTheme.colorScheme.primary)
                        }) else null,
                    )
                }
            }
        }
    }
    if (creating) {
        PlaylistNameDialog(
            title = "Новый плейлист", initial = "", confirm = "Создать",
            onConfirm = { PlaylistStore.create(it, track); creating = false },
            onDismiss = { creating = false },
        )
    }
}

@Composable
internal fun PlaylistNameDialog(
    title: String,
    initial: String,
    confirm: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(60) },
                singleLine = true, label = { Text("Название") },
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
