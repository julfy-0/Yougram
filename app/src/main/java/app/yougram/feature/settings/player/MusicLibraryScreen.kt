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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.glass.plateColor
import app.yougram.core.ui.motionBlurVertical
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.settings.component.segmentShape
import app.yougram.feature.settings.extras.EmptyStore
import app.yougram.feature.settings.extras.StoreHeader

/** Альбом: треки библиотеки с одинаковым тегом альбома и исполнителем. */
internal data class AlbumGroup(val key: String, val title: String, val artist: String, val tracks: List<MusicTrack>)

/** Альбомы из библиотеки. Треки без тега альбома (например, из Telegram) в альбомы не попадают. */
internal fun List<MusicTrack>.albums(): List<AlbumGroup> =
    filter { it.album.isNotBlank() }
        .groupBy { it.album.trim().lowercase() + "|" + it.artist.trim().lowercase() }
        .map { (key, tracks) -> AlbumGroup(key, tracks.first().album.trim(), tracks.first().artist.trim(), tracks) }
        .sortedBy { it.title.lowercase() }

/** Куда сейчас открыта «Библиотека»; [depth] выбирает направление анимации перехода. */
private data class LibDest(val view: LibraryView?, val playlist: String?, val album: String?) {
    val depth: Int get() = if (playlist != null || album != null) 2 else if (view != null) 1 else 0
}

/**
 * Страница «Библиотека»: список категорий (Понравившиеся, Плейлисты, Альбомы, Просмотренные, Прослушанные)
 * и экран выбранной категории с возможностью открыть плейлист или альбом.
 */
@Composable
fun MusicLibraryScreen(repository: ChatRepository, contentPadding: PaddingValues) {
    val context = LocalContext.current
    remember(repository) { MusicPlayer.attach(context, repository); true }

    val dest = LibDest(MusicUi.libraryView, MusicUi.openedPlaylist, MusicUi.openedAlbum)

    BackHandler(enabled = dest.depth > 0 && !MusicUi.playerExpanded) {
        MusicUi.query = ""
        when {
            MusicUi.openedPlaylist != null -> MusicUi.openedPlaylist = null
            MusicUi.openedAlbum != null -> MusicUi.openedAlbum = null
            else -> MusicUi.libraryView = null
        }
    }

    MusicDrillDeep(dest, depth = { it.depth }) { d ->
        when {
            d.playlist != null -> PlaylistDetail(d.playlist, contentPadding, onBack = { MusicUi.openedPlaylist = null })
            d.album != null -> AlbumDetail(d.album, contentPadding, onBack = { MusicUi.openedAlbum = null })
            else -> when (d.view) {
                null -> LibraryRoot(contentPadding)
                LibraryView.Liked -> PlaylistDetail(FAVORITES_ID, contentPadding, onBack = { MusicUi.libraryView = null })
                LibraryView.Playlists -> PlaylistList(contentPadding, onOpen = { MusicUi.query = ""; MusicUi.openedPlaylist = it })
                LibraryView.Albums -> AlbumList(contentPadding)
                LibraryView.Viewed -> ViewedList(contentPadding)
                LibraryView.Listened -> ListenedList(contentPadding)
            }
        }
    }
}

private class LibraryRow(val view: LibraryView, val title: String, val icon: ImageVector, val count: Int)

@Composable
private fun LibraryRoot(contentPadding: PaddingValues) {
    val library by MusicPlayer.library.collectAsState()
    val favorites by MusicPlayer.favorites.collectAsState()
    val playlists by PlaylistStore.playlists.collectAsState()
    val listened by MusicHistory.listened.collectAsState()
    val viewed by MusicHistory.viewed.collectAsState()
    val liked = remember(library, favorites) { library.count { it.id in favorites } }
    val albumCount = remember(library) { library.albums().size }
    val rows = listOf(
        LibraryRow(LibraryView.Liked, tr("Понравившиеся"), Icons.Filled.Favorite, liked),
        LibraryRow(LibraryView.Playlists, tr("Плейлисты"), Icons.Filled.QueueMusic, playlists.size),
        LibraryRow(LibraryView.Albums, tr("Альбомы"), Icons.Filled.Album, albumCount),
        LibraryRow(LibraryView.Viewed, tr("Просмотренные"), Icons.Filled.Visibility, viewed.size),
        LibraryRow(LibraryView.Listened, tr("Прослушанные"), Icons.Filled.Headphones, listened.size),
    )
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().motionBlurVertical(),
        contentPadding = listPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        itemsIndexed(rows, key = { _, r -> "cat:" + r.view.name }) { i, r ->
            LibraryRowCard(
                row = r, shape = segmentShape(i, rows.size),
                onClick = { MusicUi.query = ""; MusicUi.libraryView = r.view },
                modifier = Modifier.lazyItemAppear(listState, "cat:" + r.view.name).animateItem(),
            )
        }
    }
}

@Composable
private fun LibraryRowCard(row: LibraryRow, shape: androidx.compose.ui.graphics.Shape, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = shape, color = plateColor(PlateArea.Settings), modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(18.dp), color = scheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(row.icon, contentDescription = null, tint = scheme.onPrimaryContainer)
                }
            }
            Text(
                row.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 16.dp),
            )
            Text(row.count.toString(), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant)
        }
    }
}

// ───────────────────────── Альбомы ─────────────────────────

@Composable
private fun AlbumList(contentPadding: PaddingValues) {
    val library by MusicPlayer.library.collectAsState()
    val query = MusicUi.query.trim()
    val albums = remember(library) { library.albums() }
    val visible = remember(albums, query) {
        albums.filter { query.isEmpty() || it.title.contains(query, true) || it.artist.contains(query, true) }
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().motionBlurVertical(),
        contentPadding = listPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (visible.isEmpty()) {
            item("empty") {
                Box(Modifier.animateItem()) {
                    EmptyStore(tr(if (albums.isEmpty()) "Альбомов пока нет" else "Ничего не найдено"), Icons.Filled.Album)
                }
            }
        } else {
            item("header") { Box(Modifier.animateItem()) { StoreHeader(tr("Альбомы: {0}", visible.size)) } }
            itemsIndexed(visible, key = { _, a -> "a:" + a.key }) { i, a ->
                PlaylistCard(
                    name = a.title, count = a.tracks.size, cover = a.tracks.first(), favorite = false,
                    shape = segmentShape(i, visible.size),
                    onClick = { MusicUi.query = ""; MusicUi.openedAlbum = a.key },
                    modifier = Modifier.lazyItemAppear(listState, "a:" + a.key).animateItem(),
                    subtitle = listOf(a.artist, tr("Треки: {0}", a.tracks.size)).filter { it.isNotBlank() }.joinToString(" · "),
                )
            }
        }
    }
}

@Composable
private fun AlbumDetail(key: String, contentPadding: PaddingValues, onBack: () -> Unit) {
    val library by MusicPlayer.library.collectAsState()
    val current by MusicPlayer.current.collectAsState()
    val playing by MusicPlayer.playing.collectAsState()
    val shuffle by MusicPlayer.shuffle.collectAsState()
    var menu by remember { mutableStateOf<MusicTrack?>(null) }
    val album = remember(library, key) { library.albums().firstOrNull { it.key == key } }
    if (album == null) {
        // Треков альбома больше нет в библиотеке: возвращаемся назад.
        LaunchedEffect(key) { onBack() }
        return
    }
    LaunchedEffect(key) { MusicHistory.opened(ViewedKind.ALBUM, key, album.title) }
    val tracks = album.tracks
    val query = MusicUi.query.trim()
    val visible = tracks.filter { it.matches(query) }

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
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlaylistCover(tracks.first(), false, Modifier.size(96.dp), RoundedCornerShape(28.dp))
                    Column(Modifier.weight(1f).padding(start = 16.dp)) {
                        Text(album.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (album.artist.isNotBlank()) {
                            Text(album.artist, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(
                            tr("Треки: {0}", tracks.size), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val start = tracks.firstOrNull { it.id == current?.id } ?: tracks.first()
                            MusicPlayer.playFrom(tracks, start.id)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Слушать")
                    }
                    FilledTonalButton(
                        onClick = {
                            if (!shuffle) MusicPlayer.toggleShuffle()
                            val others = tracks.filter { it.id != current?.id }
                            MusicPlayer.playFrom(tracks, (others.ifEmpty { tracks }).random().id)
                        },
                        enabled = tracks.size > 1, modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Перемешать")
                    }
                }
            }
        }
        if (visible.isEmpty()) {
            item("empty") { Box(Modifier.animateItem()) { EmptyStore(tr("Ничего не найдено"), Icons.Filled.Album) } }
        }
        itemsIndexed(visible, key = { _, t -> "t:" + t.id }) { i, t ->
            MusicTrackCard(
                track = t, shape = segmentShape(i, visible.size),
                active = current?.id == t.id, playing = playing,
                onClick = { MusicPlayer.playFrom(tracks, t.id) },
                onMore = { menu = t },
                modifier = Modifier.lazyItemAppear(listState, "t:" + t.id).animateItem(),
            )
        }
    }

    menu?.let { TrackMenuSheet(it, playlistId = null, onDismiss = { menu = null }) }
}

// ───────────────────────── Просмотренные ─────────────────────────

private class ViewedRow(val item: ViewedItem, val name: String, val count: Int, val cover: MusicTrack?, val subtitle: String?)

@Composable
private fun ViewedList(contentPadding: PaddingValues) {
    val viewed by MusicHistory.viewed.collectAsState()
    val playlists by PlaylistStore.playlists.collectAsState()
    val library by MusicPlayer.library.collectAsState()
    val favorites by MusicPlayer.favorites.collectAsState()
    val query = MusicUi.query.trim()

    val rows = remember(viewed, playlists, library, favorites) {
        val byKey = library.associateBy { it.key }
        val albums = library.albums().associateBy { it.key }
        viewed.mapNotNull { v ->
            when (v.kind) {
                ViewedKind.PLAYLIST ->
                    if (v.id == FAVORITES_ID) {
                        val liked = library.filter { it.id in favorites }
                        ViewedRow(v, tr("Понравившиеся"), liked.size, liked.firstOrNull(), null)
                    } else {
                        playlists.firstOrNull { it.id == v.id }?.let { p ->
                            ViewedRow(v, p.name, p.entries.size, p.entries.firstNotNullOfOrNull { byKey[it.key] }, null)
                        }
                    }
                ViewedKind.ALBUM ->
                    albums[v.id]?.let { a ->
                        ViewedRow(
                            v, a.title, a.tracks.size, a.tracks.first(),
                            listOf(tr("Альбом"), a.artist).filter { it.isNotBlank() }.joinToString(" · "),
                        )
                    }
            }
        }
    }
    val visible = rows.filter { query.isEmpty() || it.name.contains(query, true) }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().motionBlurVertical(),
        contentPadding = listPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item("actions") {
            ClearHistoryButton(enabled = viewed.isNotEmpty(), onClick = MusicHistory::clearViewed, modifier = Modifier.animateItem())
        }
        if (visible.isEmpty()) {
            item("empty") {
                Box(Modifier.animateItem()) {
                    EmptyStore(tr(if (rows.isEmpty()) "Вы пока ничего не открывали" else "Ничего не найдено"), Icons.Filled.Visibility)
                }
            }
        } else {
            itemsIndexed(visible, key = { _, r -> "v:" + r.item.kind.name + ":" + r.item.id }) { i, r ->
                PlaylistCard(
                    name = r.name, count = r.count, cover = r.cover,
                    favorite = r.item.kind == ViewedKind.PLAYLIST && r.item.id == FAVORITES_ID,
                    shape = segmentShape(i, visible.size),
                    onClick = {
                        MusicUi.query = ""
                        if (r.item.kind == ViewedKind.ALBUM) MusicUi.openedAlbum = r.item.id
                        else MusicUi.openedPlaylist = r.item.id
                    },
                    modifier = Modifier.lazyItemAppear(listState, "v:" + r.item.kind.name + ":" + r.item.id).animateItem(),
                    subtitle = r.subtitle,
                )
            }
        }
    }
}

// ───────────────────────── Прослушанные ─────────────────────────

@Composable
private fun ListenedList(contentPadding: PaddingValues) {
    val listened by MusicHistory.listened.collectAsState()
    val library by MusicPlayer.library.collectAsState()
    val current by MusicPlayer.current.collectAsState()
    val playing by MusicPlayer.playing.collectAsState()
    var menu by remember { mutableStateOf<MusicTrack?>(null) }
    val query = MusicUi.query.trim()

    // В истории показываем только то, что сейчас есть в библиотеке и может играть.
    val tracks = remember(listened, library) {
        val byKey = library.associateBy { it.key }
        listened.mapNotNull { byKey[it.key] }.distinctBy { it.id }
    }
    val visible = remember(tracks, query) { tracks.filter { it.matches(query) } }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().motionBlurVertical(),
        contentPadding = listPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item("actions") {
            ClearHistoryButton(enabled = listened.isNotEmpty(), onClick = MusicHistory::clearListened, modifier = Modifier.animateItem())
        }
        if (visible.isEmpty()) {
            item("empty") {
                Box(Modifier.animateItem()) {
                    EmptyStore(tr(if (tracks.isEmpty()) "Вы пока ничего не слушали" else "Ничего не найдено"), Icons.Filled.Headphones)
                }
            }
        } else {
            item("header") { Box(Modifier.animateItem()) { StoreHeader(tr("Треки: {0}", visible.size)) } }
            itemsIndexed(visible, key = { _, t -> "l:" + t.id }) { i, t ->
                MusicTrackCard(
                    track = t, shape = segmentShape(i, visible.size),
                    active = current?.id == t.id, playing = playing,
                    onClick = { MusicPlayer.playFrom(visible, t.id) },
                    onMore = { menu = t },
                    modifier = Modifier.lazyItemAppear(listState, "l:" + t.id).animateItem(),
                )
            }
        }
    }

    menu?.let { TrackMenuSheet(it, playlistId = null, onDismiss = { menu = null }) }
}

@Composable
private fun ClearHistoryButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Очистить историю")
    }
}
