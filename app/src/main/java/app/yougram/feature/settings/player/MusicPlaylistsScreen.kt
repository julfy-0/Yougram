@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.yougram.feature.settings.player

import app.yougram.core.ui.lazyItemAppear
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.component.TextButton
import app.yougram.core.ui.glass.plateColor
import app.yougram.core.ui.motionBlurVertical
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.settings.component.segmentShape
import app.yougram.feature.settings.extras.EmptyStore
import app.yougram.feature.settings.extras.StoreHeader

/*
 * Общие части для «Главной» и «Библиотеки»: список плейлистов, карточки и экран плейлиста.
 * Навигацию (что открыто) решает вызывающий экран, поэтому здесь только лямбды onOpen и onBack.
 */

internal fun listPadding(contentPadding: PaddingValues) = PaddingValues(
    start = 12.dp, end = 12.dp,
    top = contentPadding.calculateTopPadding() + 4.dp,
    bottom = contentPadding.calculateBottomPadding() + 16.dp,
)

/** Список плейлистов с кнопкой «Новый плейлист» и строкой «Понравившиеся». */
@Composable
internal fun PlaylistList(contentPadding: PaddingValues, onOpen: (String) -> Unit) {
    val playlists by PlaylistStore.playlists.collectAsState()
    val library by MusicPlayer.library.collectAsState()
    val favorites by MusicPlayer.favorites.collectAsState()
    var creating by remember { mutableStateOf(false) }
    val byKey = remember(library) { library.associateBy { it.key } }
    val liked = remember(library, favorites) { library.filter { it.id in favorites } }
    val query = MusicUi.query.trim()
    val visible = playlists.filter { query.isEmpty() || it.name.contains(query, true) }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().motionBlurVertical(),
        contentPadding = listPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item("new") {
            FilledTonalButton(onClick = { creating = true }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).animateItem()) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Новый плейлист")
            }
        }
        if (query.isEmpty()) {
            item("fav") {
                PlaylistCard(
                    name = tr("Понравившиеся"), count = liked.size, cover = liked.firstOrNull(),
                    favorite = true, shape = RoundedCornerShape(28.dp),
                    onClick = { onOpen(FAVORITES_ID) }, modifier = Modifier.animateItem(),
                )
            }
        }
        if (visible.isNotEmpty()) {
            item("header") { Box(Modifier.animateItem()) { StoreHeader(tr("Мои плейлисты")) } }
            itemsIndexed(visible, key = { _, p -> p.id }) { i, p ->
                PlaylistCard(
                    name = p.name, count = p.entries.size,
                    cover = p.entries.firstNotNullOfOrNull { byKey[it.key] },
                    favorite = false, shape = segmentShape(i, visible.size),
                    onClick = { onOpen(p.id) }, modifier = Modifier.lazyItemAppear(listState, p.id).animateItem(),
                )
            }
        } else {
            item("empty") {
                Box(Modifier.animateItem()) {
                    EmptyStore(tr(if (playlists.isEmpty()) "Создайте первый плейлист" else "Ничего не найдено"), Icons.Filled.QueueMusic)
                }
            }
        }
    }

    if (creating) {
        PlaylistNameDialog(
            title = "Новый плейлист", initial = "", confirm = "Создать",
            onConfirm = { creating = false; onOpen(PlaylistStore.create(it)) },
            onDismiss = { creating = false },
        )
    }
}

@Composable
internal fun PlaylistCover(cover: MusicTrack?, favorite: Boolean, modifier: Modifier, shape: Shape) {
    if (cover != null) {
        TrackCover(cover, modifier, shape)
    } else {
        Surface(modifier, shape = shape, color = MaterialTheme.colorScheme.primaryContainer) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (favorite) Icons.Filled.Favorite else Icons.Filled.QueueMusic,
                    contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
internal fun PlaylistCard(
    name: String,
    count: Int,
    cover: MusicTrack?,
    favorite: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Своя подпись вместо «Треки: N» (например, исполнитель альбома). */
    subtitle: String? = null,
) {
    Surface(onClick = onClick, shape = shape, color = plateColor(PlateArea.Settings), modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            PlaylistCover(cover, favorite, Modifier.size(56.dp), RoundedCornerShape(18.dp))
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    subtitle ?: tr("Треки: {0}", count), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Экран плейлиста. [onBack] должен быть идемпотентным: его вызывают и после удаления плейлиста. */
@Composable
internal fun PlaylistDetail(id: String, contentPadding: PaddingValues, onBack: () -> Unit) {
    val playlists by PlaylistStore.playlists.collectAsState()
    val library by MusicPlayer.library.collectAsState()
    val favorites by MusicPlayer.favorites.collectAsState()
    val current by MusicPlayer.current.collectAsState()
    val playing by MusicPlayer.playing.collectAsState()
    val shuffle by MusicPlayer.shuffle.collectAsState()
    var menu by remember { mutableStateOf<MusicTrack?>(null) }
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    val isFav = id == FAVORITES_ID
    val playlist = playlists.firstOrNull { it.id == id }
    if (!isFav && playlist == null) {
        // Плейлист удалён: возвращаемся назад.
        LaunchedEffect(id) { onBack() }
        return
    }
    val byKey = remember(library) { library.associateBy { it.key } }
    // Пара «запись — трек»; трек null, если его сейчас нет в библиотеке.
    val rows: List<Pair<PlaylistEntry, MusicTrack?>> =
        if (isFav) library.filter { it.id in favorites }.map { PlaylistEntry(it.id, it.title, it.artist) to it }
        else playlist!!.entries.map { it to byKey[it.key] }
    val playable = rows.mapNotNull { it.second }.distinctBy { it.id }
    val query = MusicUi.query.trim()
    val visible = rows.filter { (e, _) -> query.isEmpty() || e.title.contains(query, true) || e.artist.contains(query, true) }
    val name = playlist?.name ?: tr("Понравившиеся")
    LaunchedEffect(id) { MusicHistory.opened(ViewedKind.PLAYLIST, id, name) }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().motionBlurVertical(),
        contentPadding = listPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item("head") {
            Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).animateItem(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = { MusicUi.query = ""; onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
                    }
                    Spacer(Modifier.weight(1f))
                    if (!isFav) {
                        FilledTonalIconButton(onClick = { adding = true }) {
                            Icon(Icons.Filled.AddCircleOutline, contentDescription = tr("Добавить треки"))
                        }
                        FilledTonalIconButton(onClick = { renaming = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = tr("Переименовать"))
                        }
                        FilledTonalIconButton(onClick = { deleting = true }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = tr("Удалить"))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlaylistCover(playable.firstOrNull(), isFav, Modifier.size(96.dp), RoundedCornerShape(28.dp))
                    Column(Modifier.weight(1f).padding(start = 16.dp)) {
                        Text(name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            tr("Треки: {0}", rows.size), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            // Если этот трек уже загружен, playFrom поставит его на паузу или продолжит.
                            val start = playable.firstOrNull { it.id == current?.id } ?: playable.first()
                            MusicPlayer.playFrom(playable, start.id)
                        },
                        enabled = playable.isNotEmpty(), modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Слушать")
                    }
                    FilledTonalButton(
                        onClick = {
                            if (!shuffle) MusicPlayer.toggleShuffle()
                            val others = playable.filter { it.id != current?.id }
                            MusicPlayer.playFrom(playable, (others.ifEmpty { playable }).random().id)
                        },
                        enabled = playable.size > 1, modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Перемешать")
                    }
                }
            }
        }
        if (visible.isEmpty()) {
            item("empty") {
                Box(Modifier.animateItem()) {
                    EmptyStore(
                        tr(if (rows.isNotEmpty()) "Ничего не найдено" else if (isFav) "Отмечайте треки «Нравится»" else "В плейлисте пока пусто"),
                        Icons.Filled.QueueMusic,
                    )
                }
            }
        }
        itemsIndexed(visible, key = { _, r -> "e:" + r.first.key + ":" + r.second?.id.orEmpty() }) { i, (entry, track) ->
            val shape = segmentShape(i, visible.size)
            if (track != null) {
                MusicTrackCard(
                    track = track, shape = shape,
                    active = current?.id == track.id, playing = playing,
                    onClick = { MusicPlayer.playFrom(playable, track.id) },
                    onMore = { menu = track },
                    modifier = Modifier.lazyItemAppear(listState, "e:" + entry.key + ":" + track?.id.orEmpty()).animateItem(),
                )
            } else {
                Surface(shape = shape, color = plateColor(PlateArea.Settings), modifier = Modifier.fillMaxWidth().lazyItemAppear(listState, "e:" + entry.key + ":" + track?.id.orEmpty()).animateItem()) {
                    Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Трек сейчас недоступен", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { PlaylistStore.remove(id, entry.key) }) { Text("Убрать") }
                    }
                }
            }
        }
    }

    menu?.let { TrackMenuSheet(it, playlistId = id, onDismiss = { menu = null }) }

    if (adding && playlist != null) {
        val added = playlist.entries.mapTo(HashSet()) { it.key }
        ModalBottomSheet(onDismissRequest = { adding = false }) {
            Text("Добавить треки", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 24.dp, bottom = 12.dp))
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(SheetGap),
            ) {
                if (library.isEmpty()) item { Text("Пока нет музыки", Modifier.padding(8.dp)) }
                itemsIndexed(library, key = { _, t -> t.id }) { i, t ->
                    SheetAction(
                        t.title, if (t.key in added) Icons.Filled.CheckCircle else Icons.Filled.AddCircleOutline,
                        segmentShape(i, library.size),
                        subtitle = t.artist.ifBlank { null },
                        onClick = { PlaylistStore.toggle(id, t) },
                    )
                }
            }
        }
    }
    if (renaming && playlist != null) {
        PlaylistNameDialog(
            title = "Переименовать", initial = playlist.name, confirm = "Сохранить",
            onConfirm = { PlaylistStore.rename(id, it); renaming = false },
            onDismiss = { renaming = false },
        )
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Удалить плейлист?") },
            text = { Text(name) },
            confirmButton = {
                TextButton(onClick = {
                    deleting = false
                    onBack()
                    PlaylistStore.delete(id)
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("Отмена") } },
        )
    }
}
