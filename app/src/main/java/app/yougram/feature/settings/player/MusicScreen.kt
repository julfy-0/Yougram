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
import app.yougram.feature.settings.player.store.MusicStoreApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Страница «Главная»: сверху плейлисты сеткой 4×2, ниже весь каталог магазина одним списком — добавлять ничего не нужно. */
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

private const val HomeGridColumns = 4
private const val HomeGridCells = 8

/** Плитка сетки: [id] == null — плитка «Новый плейлист». */
private class HomeTile(val id: String?, val name: String, val cover: MusicTrack?, val favorite: Boolean)

/** Формы обложек плейлистов (Material 3 Expressive): у каждой плитки своя, по кругу. */
private val TilePolygons = listOf(
    MaterialShapes.Cookie9Sided,
    MaterialShapes.Flower,
    MaterialShapes.SoftBurst,
    MaterialShapes.Cookie6Sided,
    MaterialShapes.Pentagon,
    MaterialShapes.Cookie12Sided,
    MaterialShapes.Clover4Leaf,
)

/** Плейлисты сеткой 4×2: «Понравившиеся», затем свои плейлисты; пустое место занимает плитка «Новый». */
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
            playlists.take(HomeGridCells - 1).forEach { p ->
                add(HomeTile(p.id, p.name, p.entries.firstNotNullOfOrNull { byKey[it.key] }, false))
            }
            if (size < HomeGridCells) add(HomeTile(null, tr("Новый"), null, false))
        }
    }
    Column(modifier.fillMaxWidth().padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.withIndex().chunked(HomeGridColumns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (index, t) ->
                    PlaylistTile(t, index, onClick = { if (t.id == null) onNew() else onOpen(t.id) }, modifier = Modifier.weight(1f))
                }
                repeat(HomeGridColumns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PlaylistTile(tile: HomeTile, index: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // Нажатая плитка «проседает» пружиной, как у выразительных кнопок.
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "tileScale")
    val shape: Shape = if (tile.id == null) CircleShape else TilePolygons[index % TilePolygons.size].toShape()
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

/**
 * Карточка «Сейчас играет» (или «Ваша музыка», пока ничего не играет): крупная обложка-«печенье»,
 * выразительный заголовок и большая кнопка, которая при воспроизведении превращается из круга в квадрат.
 */
@Composable
internal fun MusicHero(
    current: MusicTrack?,
    playing: Boolean,
    total: Int,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val radius by animateDpAsState(if (playing) 22.dp else 36.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "heroButton")
    Surface(
        shape = RoundedCornerShape(36.dp),
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            if (current != null) {
                MusicTrackDisc(current, active = true, playing = playing, size = 96.dp)
            } else {
                TrackCover(null, Modifier.size(96.dp), MaterialShapes.Cookie9Sided.toShape(), iconSize = 40.dp)
            }
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(
                    tr(if (current != null) "Сейчас играет" else "Ваша музыка"),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = scheme.onPrimaryContainer.copy(alpha = 0.75f),
                )
                Text(
                    current?.title ?: tr("Треки: {0}", total),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                val artist = current?.artist.orEmpty()
                if (artist.isNotBlank()) {
                    Text(
                        artist, style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.75f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            FilledIconButton(
                onClick = onToggle,
                modifier = Modifier.size(72.dp),
                shape = RoundedCornerShape(radius),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
            ) {
                Icon(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = tr(if (playing) "Пауза" else "Играть"),
                    modifier = Modifier.size(36.dp),
                )
            }
        }
    }
}

/** Кнопка действия страницы: капсула, которая при нажатии сжимается в скруглённый прямоугольник. */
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
    var reload by remember { mutableIntStateOf(0) }
    var catalogLoading by remember { mutableStateOf(!MusicUi.storeSynced) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf<MusicTrack?>(null) }
    val query = MusicUi.query
    // Каталог магазина подгружается сам и целиком попадает в список; музыка с устройства и из Telegram — на вкладке «На устройстве».
    LaunchedEffect(reload) {
        if (reload == 0 && MusicUi.storeSynced) return@LaunchedEffect
        catalogLoading = true
        catalogError = null
        try {
            MusicPlayer.syncStore(MusicStoreApi.fetchCatalog())
            MusicUi.storeSynced = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            catalogError = e.message ?: tr("Не удалось загрузить каталог")
        }
        catalogLoading = false
    }
    val home = remember(library) { library.filter { it.source == MusicSource.STORE } }
    // Во время поиска карточка и сетка плейлистов прячутся, чтобы результаты были сразу под панелью.
    val showGrid = query.isBlank()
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
                    text = tr("Обновить каталог"), icon = Icons.Filled.Refresh, tonal = true,
                    enabled = !catalogLoading, onClick = { reload++ }, modifier = Modifier.weight(1f),
                )
            }
        }
        catalogError?.let { message ->
            item("catalog-error") {
                Text(
                    message,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).animateItem(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        if (listLoading || busy || catalogLoading) {
            item("loading") {
                Box(Modifier.fillMaxWidth().padding(12.dp).animateItem(), contentAlignment = Alignment.Center) {
                    LoadingIndicator(Modifier.size(48.dp))
                }
            }
        }
        if (visible.isEmpty()) {
            if (!listLoading && !catalogLoading) {
                item("empty") {
                    Box(Modifier.animateItem()) {
                        EmptyStore(tr(if (home.isEmpty()) "Пока нет музыки" else "Ничего не найдено"), Icons.Filled.MusicNote)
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
                    onClick = { MusicPlayer.playFrom(visible, t.id) },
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
