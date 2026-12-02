package app.yougram.feature.settings.player.store

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.player.MusicPlayer
import app.yougram.feature.settings.player.TrackCover
import kotlinx.coroutines.CancellationException

private const val PAGE = 40

private sealed interface Catalog {
    data object Loading : Catalog
    data class Failed(val message: String) : Catalog
    data class Ready(val items: List<StoreTrack>) : Catalog
}

private fun fmt(ms: Int): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s % 3600 / 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/** Магазин музыки: каталог из music.json, поиск, воспроизведение по сети и добавление в список «Магазин». */
@Composable
fun MusicStoreScreen(contentPadding: PaddingValues, onClose: () -> Unit) {
    var catalog by remember { mutableStateOf<Catalog>(Catalog.Loading) }
    var reload by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var shown by remember(query) { mutableIntStateOf(PAGE) }
    val library by MusicPlayer.storeLibrary.collectAsState()
    val current by MusicPlayer.current.collectAsState()
    val playing by MusicPlayer.playing.collectAsState()
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(reload) {
        catalog = Catalog.Loading
        catalog = try {
            Catalog.Ready(MusicStoreApi.fetchCatalog())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Catalog.Failed(e.message ?: tr("Не удалось загрузить каталог"))
        }
    }

    SettingsPageColumn(contentPadding) {
        SettingGroup {
            item {
                SettingRow(
                    title = "К плееру",
                    subtitle = "Вернуться к списку и управлению воспроизведением",
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    onClick = onClose,
                )
            }
            item {
                SettingRow(
                    title = "Обновить каталог",
                    subtitle = "Загрузить список треков заново",
                    icon = Icons.Filled.Refresh,
                    onClick = { reload++ },
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text(tr("Название или исполнитель")) },
        )

        SectionLabel("Каталог")
        when (val c = catalog) {
            Catalog.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is Catalog.Failed -> {
                Text(
                    c.message,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.error,
                )
                OutlinedButton(
                    onClick = { reload++ },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) { Text(tr("Повторить")) }
            }
            is Catalog.Ready -> {
                val q = query.trim().lowercase()
                val items = remember(c.items, q) {
                    c.items
                        .filter { q.isEmpty() || "${it.title} ${it.artist} ${it.album}".lowercase().contains(q) }
                        .sortedByDescending { it.added }
                }
                if (items.isEmpty()) {
                    Text(
                        if (c.items.isEmpty()) tr("Каталог пока пуст") else tr("Ничего не найдено"),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                } else {
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = scheme.surfaceContainer) {
                        Column(Modifier.padding(vertical = 6.dp)) {
                            items.take(shown).forEach { t ->
                                val trackId = "store:${t.id}"
                                StoreRow(
                                    track = t,
                                    active = current?.id == trackId,
                                    playing = playing,
                                    saved = library.any { it.id == trackId },
                                )
                            }
                        }
                    }
                    if (items.size > shown) {
                        OutlinedButton(
                            onClick = { shown += PAGE },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) { Text(tr("Показать ещё ({0})", items.size - shown)) }
                    }
                }
            }
        }
        SettingsFootnote("Треки играют по сети, в магазине хранятся только ссылки. Значок «+» добавляет трек в ваш список «Магазин».")
    }
}

@Composable
private fun StoreRow(track: StoreTrack, active: Boolean, playing: Boolean, saved: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val music = remember(track.id) { track.toMusicTrack() }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { if (active) MusicPlayer.toggle() else MusicPlayer.playStore(track) }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackCover(music, Modifier.size(46.dp), RoundedCornerShape(14.dp), iconSize = 22.dp)
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    track.title, style = MaterialTheme.typography.bodyLarge,
                    color = if (active) scheme.primary else scheme.onSurface,
                    fontWeight = if (active) FontWeight.SemiBold else null,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
                if (track.verified) {
                    Icon(
                        Icons.Filled.Verified, contentDescription = tr("Доверенный автор"),
                        tint = scheme.primary, modifier = Modifier.size(15.dp),
                    )
                }
            }
            val sub = listOf(track.artist, track.format, track.license).filter { it.isNotBlank() }.joinToString(" · ")
            if (sub.isNotBlank()) {
                Text(
                    sub, style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (active && playing) {
            Icon(Icons.Filled.Pause, null, tint = scheme.primary, modifier = Modifier.size(20.dp))
        } else if (track.durationMs > 0) {
            Text(fmt(track.durationMs), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
        }
        IconButton(
            onClick = { if (saved) MusicPlayer.removeStore("store:${track.id}") else MusicPlayer.addStore(track) },
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                if (saved) Icons.Filled.Check else Icons.Filled.Add,
                contentDescription = tr(if (saved) "Убрать из списка" else "Добавить в список"),
                tint = if (saved) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
