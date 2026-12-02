@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.yougram.feature.settings.player

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.lazyItemAppear
import app.yougram.core.ui.motionBlurVertical
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.settings.component.segmentShape
import app.yougram.feature.settings.extras.EmptyStore
import kotlinx.coroutines.launch

/** Вкладка «На устройстве»: аудиофайлы с телефона — добавить файлы или папку, послушать, очистить список. */
@Composable
fun MusicLocalScreen(repository: ChatRepository, contentPadding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    remember(repository) { MusicPlayer.attach(context, repository); true }

    val library by MusicPlayer.library.collectAsState()
    val current by MusicPlayer.current.collectAsState()
    val playing by MusicPlayer.playing.collectAsState()
    val listLoading by MusicPlayer.listLoading.collectAsState()
    val busy by MusicPlayer.busy.collectAsState()
    var menu by remember { mutableStateOf<MusicTrack?>(null) }

    val query = MusicUi.query
    // «На устройстве» — файлы телефона и музыка из Telegram (чаты, «Избранное»); каталог магазина — на «Главной».
    val local = remember(library) { library.filter { it.source != MusicSource.STORE } }
    val hasDevice = remember(library) { library.any { it.source == MusicSource.DEVICE } }
    val visible = remember(local, query) { local.filter { it.matches(query) } }

    fun report(r: AddResult) {
        val msg = when {
            r.added > 0 && r.skipped > 0 -> tr("Добавлено: {0}, пропущено: {1}", r.added, r.skipped)
            r.added > 0 -> tr("Добавлено треков: {0}", r.added)
            else -> tr("Новых аудиофайлов не найдено")
        }
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
    val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch { report(MusicPlayer.addFiles(uris)) }
    }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) scope.launch { report(MusicPlayer.addFolder(uri)) }
    }

    val listState = rememberLazyListState()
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
        if (query.isBlank()) {
            item("hero") {
                MusicHero(
                    current = current, playing = playing, total = local.size,
                    onToggle = {
                        when {
                            current != null -> MusicPlayer.toggle()
                            local.isNotEmpty() -> MusicPlayer.playFrom(local, local.random().id)
                            else -> Unit
                        }
                    },
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp).animateItem(),
                )
            }
        }
        item("add") {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp).animateItem(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MusicActionButton(
                    text = tr("Добавить файлы"), icon = Icons.Filled.LibraryMusic,
                    onClick = {
                        pickFiles.launch(
                            arrayOf("audio/*", "application/ogg", "application/x-flac", "audio/x-matroska", "application/octet-stream"),
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
                MusicActionButton(
                    text = tr("Добавить папку"), icon = Icons.Filled.CreateNewFolder,
                    onClick = { pickFolder.launch(null) }, tonal = true, modifier = Modifier.weight(1f),
                )
            }
        }
        item("manage") {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 6.dp).animateItem(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MusicActionButton(
                    text = tr("Из Telegram"), icon = Icons.Filled.Refresh, tonal = true,
                    onClick = MusicPlayer::reloadTelegram, modifier = Modifier.weight(1f),
                )
                MusicActionButton(
                    text = tr("Случайный"), icon = Icons.Filled.Shuffle, tonal = true,
                    enabled = visible.size > 1,
                    onClick = { MusicPlayer.playFrom(visible, visible.filter { it.id != current?.id }.random().id) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (hasDevice) {
            item("clear") {
                MusicActionButton(
                    text = tr("Очистить список"), icon = Icons.Filled.DeleteSweep, tonal = true,
                    onClick = MusicPlayer::clearDevice,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp).animateItem(),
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
            if (!listLoading) {
                item("empty") {
                    Box(Modifier.animateItem()) {
                        EmptyStore(tr(if (local.isEmpty()) "Нет файлов на устройстве" else "Ничего не найдено"), Icons.Filled.MusicNote)
                    }
                }
            }
        } else {
            item("header") { MusicSectionHeader(tr("Треки"), visible.size, Modifier.animateItem()) }
            itemsIndexed(visible, key = { _, t -> "t:" + t.id }) { i, t ->
                MusicTrackCard(
                    track = t,
                    shape = segmentShape(i, visible.size),
                    active = current?.id == t.id,
                    playing = playing,
                    onClick = { MusicPlayer.playFrom(visible, t.id) },
                    onMore = { menu = t },
                    modifier = Modifier.lazyItemAppear(listState, "t:" + t.id).animateItem(),
                )
            }
        }
    }

    menu?.let { TrackMenuSheet(it, playlistId = null, onDismiss = { menu = null }) }
}
