@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.yougram.feature.settings.player

import app.yougram.core.ui.lazyItemAppear
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.IconButton
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.motionBlurVertical
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.settings.component.segmentShape
import app.yougram.feature.settings.extras.EmptyStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Музыка из Telegram и с устройства. Плеер и очередь живут независимо от экрана. */
@Composable
fun MusicScreen(repository: ChatRepository, contentPadding: PaddingValues) {
    val context = LocalContext.current
    remember(repository) { MusicPlayer.attach(context, repository); true }

    BackHandler(enabled = MusicUi.homePlaylist != null && !MusicUi.playerExpanded) {
        MusicUi.homePlaylist = null
        MusicUi.query = ""
    }

    // Что открыто на «Главной»: плейлист из сетки или корень страницы.
    MusicDrillDeep(
        target = MusicUi.homePlaylist,
        depth = { playlist -> if (playlist != null) 1 else 0 },
    ) { playlist ->
        if (playlist != null) {
            PlaylistDetail(playlist, contentPadding, onBack = { MusicUi.homePlaylist = null })
        } else {
            AllMusic(contentPadding)
        }
    }
}


/** Плитка сетки: [id] == null — плитка «Новый плейлист». */
private class HomeTile(val id: String?, val name: String, val cover: MusicTrack?, val favorite: Boolean)

@Composable
private fun HomePlaylistGrid(
    playlists: List<Playlist>,
    library: List<MusicTrack>,
    favorites: Set<String>,
    onOpen: (String) -> Unit,
    onNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tiles = remember(playlists, library, favorites) {
        val byKey = library.associateBy { it.key }
        buildList {
            add(HomeTile(FAVORITES_ID, tr("Понравившиеся"), library.firstOrNull { it.id in favorites }, true))
            playlists.forEach { p ->
                add(HomeTile(p.id, p.name, p.entries.firstNotNullOfOrNull { byKey[it.key] }, false))
            }
            add(HomeTile(null, tr("Новый"), null, false))
        }
    }
    LazyRow(modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(tiles, key = { _, tile -> tile.id ?: "create" }) { _, tile ->
            PlaylistTile(tile, onClick = { if (tile.id == null) onNew() else onOpen(tile.id) }, modifier = Modifier.width(96.dp))
        }
    }
}

@Composable
private fun PlaylistTile(tile: HomeTile, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // Нажатая плитка «проседает» пружиной, как у выразительных кнопок.
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "tileScale")
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(20.dp))
            .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val coverModifier = Modifier.fillMaxWidth().aspectRatio(1f)
        if (tile.id == null) {
            Surface(coverModifier, shape = shape, color = scheme.tertiaryContainer) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = scheme.onTertiaryContainer)
                }
            }
        } else {
            PlaylistCover(tile.cover, tile.favorite, coverModifier, shape)
        }
        Text(
            tile.name, style = MaterialTheme.typography.labelMedium, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun MusicHero(
    current: MusicTrack?,
    playing: Boolean,
    total: Int,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val favorites by MusicPlayer.favorites.collectAsState()
    Surface(
        modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainerHigh, contentColor = scheme.onSurface,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrackCover(current, Modifier.size(72.dp), RoundedCornerShape(18.dp), iconSize = 32.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(if (current == null) "Моя музыка" else if (playing) "Сейчас играет" else "На паузе",
                        style = MaterialTheme.typography.labelMedium, color = scheme.primary)
                    Text(current?.title ?: tr("Треков · {0}", total), style = MaterialTheme.typography.titleLargeEmphasized,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(current?.artist?.takeIf { it.isNotBlank() } ?: "YouGram и устройство",
                        color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (current != null) {
                    val liked = current.id in favorites
                    IconButton(onClick = { MusicPlayer.toggleFavorite(current.id) }) {
                        Icon(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            tr(if (liked) "Убрать из избранного" else "В избранное"), tint = scheme.primary)
                    }
                } else FilledIconButton(onClick = onToggle, enabled = total > 0) {
                    Icon(Icons.Filled.PlayArrow, tr("Играть"))
                }
            }
            if (current != null) {
                PlaybackProgress()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { MusicPlayer.prev() }) { Icon(Icons.Filled.SkipPrevious, tr("Предыдущий трек")) }
                    FilledIconButton(onClick = onToggle, modifier = Modifier.width(88.dp).height(48.dp),
                        shape = RoundedCornerShape(if (playing) 16.dp else 24.dp)) {
                        Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, tr(if (playing) "Пауза" else "Играть"))
                    }
                    IconButton(onClick = { MusicPlayer.next() }) { Icon(Icons.Filled.SkipNext, tr("Следующий трек")) }
                }
            }
        }
    }
}

@Composable
private fun PlaybackProgress() {
    val position by MusicPlayer.position.collectAsState()
    val duration by MusicPlayer.duration.collectAsState()
    if (duration <= 0) return
    var drag by remember { mutableStateOf<Float?>(null) }
    val fraction = drag ?: (position.toFloat() / duration).coerceIn(0f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(formatDuration((duration * fraction).toInt()), style = MaterialTheme.typography.labelSmall)
        androidx.compose.material3.Slider(value = fraction, onValueChange = { drag = it },
            onValueChangeFinished = { drag?.let(MusicPlayer::seekTo); drag = null },
            modifier = Modifier.weight(1f).height(32.dp))
        Text(formatDuration(duration), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
internal fun MusicActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tonal: Boolean = false,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val radius by animateDpAsState(if (pressed) 12.dp else 28.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "actionRadius")
    val shape = RoundedCornerShape(radius)
    val padding = PaddingValues(horizontal = 20.dp)
    val content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (tonal) {
        FilledTonalButton(onClick, modifier.height(56.dp), enabled = enabled, shape = shape, contentPadding = padding, interactionSource = source, content = content)
    } else {
        Button(onClick, modifier.height(56.dp), enabled = enabled, shape = shape, contentPadding = padding, interactionSource = source, content = content)
    }
}

@Composable
private fun AllMusic(contentPadding: PaddingValues) {
    val library by MusicPlayer.library.collectAsState()
    val current by MusicPlayer.current.collectAsState()
    val playing by MusicPlayer.playing.collectAsState()
    val listLoading by MusicPlayer.listLoading.collectAsState()
    val busy by MusicPlayer.busy.collectAsState()
    val playlists by PlaylistStore.playlists.collectAsState()
    val favorites by MusicPlayer.favorites.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf<MusicTrack?>(null) }
    val query = MusicUi.query
    val showGrid = query.isBlank()
    val home = library
    val listened by MusicHistory.listened.collectAsState()
    val recent = remember(listened, library) {
        val byKey = library.associateBy { it.key }
        listened.mapNotNull { byKey[it.key] }.distinctBy { it.id }.take(12)
    }
    val visible = remember(home, query) { home.filter { it.matches(query) } }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().motionBlurVertical(),
        contentPadding = PaddingValues(
            start = 12.dp, end = 12.dp,
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (showGrid) {
            item("hero") {
                MusicHero(
                    current = current, playing = playing, total = home.size,
                    onToggle = {
                        when {
                            current != null -> MusicPlayer.toggle()
                            visible.isNotEmpty() -> MusicPlayer.playFrom(visible, visible.random().id)
                            else -> Unit
                        }
                    },
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp).animateItem(),
                )
            }
            if (recent.isNotEmpty()) item("recent") {
                Column {
                    MusicSectionHeader(tr("Недавно слушали"))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(recent, key = { _, track -> track.id }) { _, track ->
                            Column(Modifier.width(110.dp).clip(RoundedCornerShape(20.dp))
                                .clickable { MusicPlayer.playFrom(recent, track.id) }) {
                                TrackCover(track, Modifier.size(110.dp), RoundedCornerShape(20.dp))
                                Text(track.title, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item("playlists-header") { MusicSectionHeader(tr("Плейлисты"), modifier = Modifier.animateItem()) }
            item("playlists") {
                HomePlaylistGrid(
                    playlists = playlists, library = library, favorites = favorites,
                    onOpen = { MusicUi.query = ""; MusicUi.homePlaylist = it },
                    onNew = { creating = true },
                    modifier = Modifier.animateItem(),
                )
            }
        }
        item("actions") {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp).animateItem(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MusicActionButton(
                    text = tr("Случайный"), icon = Icons.Filled.Shuffle,
                    enabled = visible.size > 1,
                    onClick = { MusicPlayer.playFrom(visible, visible.filter { it.id != current?.id }.random().id) },
                    modifier = Modifier.weight(1f),
                )
                MusicActionButton(
                    text = tr("Обновить"), icon = Icons.Filled.Refresh, tonal = true,
                    enabled = !listLoading, onClick = { MusicPlayer.reloadStore() }, modifier = Modifier.weight(1f),
                )
            }
        }
        if (listLoading || busy) {
            item("loading") {
                Box(Modifier.fillMaxWidth().padding(12.dp).animateItem(), contentAlignment = Alignment.Center) {
                    LoadingIndicator(Modifier.size(48.dp))
                }
            }
        }
        if (visible.isEmpty()) {
            if (!listLoading && !busy) {
                item("empty") {
                    Box(Modifier.animateItem()) {
                        EmptyStore(tr(if (home.isEmpty()) "Музыки пока нет. Потяните «Обновить» или добавьте файлы на вкладке «Файлы»" else "Ничего не найдено"), Icons.Filled.MusicNote)
                    }
                }
            }
        } else {
            item("header") { MusicSectionHeader(tr("Треки"), visible.size, Modifier.animateItem()) }
            itemsIndexed(visible, key = { _, t -> "t:" + t.id }) { i, t ->
                val active = current?.id == t.id
                MusicTrackCard(
                    track = t,
                    shape = segmentShape(i, visible.size),
                    active = active,
                    playing = playing,
                    onClick = { if (active) MusicPlayer.toggle() else MusicPlayer.playFrom(visible, t.id) },
                    onMore = { menu = t },
                    modifier = Modifier.lazyItemAppear(listState, "t:" + t.id).animateItem(),
                )
            }
        }
    }

    menu?.let { TrackMenuSheet(it, playlistId = null, onDismiss = { menu = null }) }

    if (creating) {
        PlaylistNameDialog(
            title = "Новый плейлист", initial = "", confirm = "Создать",
            onConfirm = { creating = false; MusicUi.query = ""; MusicUi.homePlaylist = PlaylistStore.create(it) },
            onDismiss = { creating = false },
        )
    }
}
