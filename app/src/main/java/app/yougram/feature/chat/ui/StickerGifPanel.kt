package app.yougram.feature.chat.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.Text
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.core.ui.motionBlurVertical
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.GifItem
import app.yougram.feature.chat.data.StickerFmt
import app.yougram.feature.chat.data.StickerItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import app.yougram.core.i18n.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Миниатюра стикера: без подложки и фона, только сам стикер; пружинное нажатие. */
@Composable
fun StickerThumb(sticker: StickerItem, viewModel: ChatViewModel, size: Dp, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val fileId = sticker.thumbFileId ?: sticker.fileId
    val state by viewModel.fileState(fileId).collectAsState(FileState())
    LaunchedEffect(fileId) { viewModel.autoDownload(fileId, 8) }
    val bitmap = rememberFileBitmap(state.path, 256)
    val needsFull = sticker.thumbFileId == null && sticker.format != StickerFmt.STATIC
    Box(
        Modifier.size(size).pickerPressable(RoundedCornerShape(20.dp), onLongClick = onLongClick, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            bitmap != null -> Image(bitmap, null, Modifier.fillMaxSize().padding(4.dp), contentScale = ContentScale.Fit)
            needsFull -> Text(sticker.emoji, fontSize = 28.sp)
            else -> LoadingIndicator(Modifier.size(24.dp))
        }
    }
}

/** Круглая кнопка-иконка ряда наборов; выбранная морфится в скруглённый квадрат primaryContainer. */
@Composable
internal fun SetChip(selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val corner by animateDpAsState(
        targetValue = if (selected) 16.dp else 22.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "setCorner",
    )
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "setColor",
    )
    val shape = RoundedCornerShape(corner)
    Surface(
        modifier = Modifier.size(44.dp).pickerPressable(shape, onClick = onClick),
        shape = shape,
        color = container,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

/** Пустое состояние: фигура Expressive с иконкой и пояснением. */
@Composable
private fun PickerEmpty(icon: ImageVector, message: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = MaterialShapes.Cookie6Sided.toShape(),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {}
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(32.dp),
            )
        }
        Text(
            message,
            modifier = Modifier.padding(top = 12.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

/** Прячет поиск при листании вниз и возвращает при листании вверх. */
@Stable
private class SearchHider : NestedScrollConnection {
    var visible by mutableStateOf(true)
        private set
    private var travel = 0f

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        // Потянули список у самого верха: поиск нужен, даже если прокручивать уже нечего.
        if (available.y > 0f) visible = true
        val y = consumed.y
        if (y * travel < 0f) travel = 0f
        travel += y
        if (travel < -48f) visible = false
        if (travel > 32f) visible = true
        return Offset.Zero
    }
}

/** Невысокое поле поиска панели. */
@Composable
private fun CompactSearch(query: String, onQueryChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
        cursorBrush = SolidColor(scheme.primary),
        decorationBox = { field ->
            Row(
                Modifier.fillMaxWidth().height(36.dp).background(pickerChipColor(false), CircleShape)
                    .padding(start = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Search, null, Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
                Box(Modifier.weight(1f).padding(start = 8.dp)) {
                    if (query.isEmpty()) {
                        Text(hint, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = 1)
                    }
                    field()
                }
                if (query.isNotEmpty()) {
                    Box(Modifier.size(28.dp).clip(CircleShape).clickable { onQueryChange("") }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Close, tr("Очистить"), Modifier.size(18.dp))
                    }
                }
            }
        },
    )
}

@Composable
fun StickerTab(
    viewModel: ChatViewModel,
    query: String,
    onQueryChange: (String) -> Unit,
    onPickFile: () -> Unit,
    onSend: (StickerItem) -> Unit,
    /** Долгое нажатие на стикер (выбор эффекта); null — в этом чате эффектов нет. */
    onStickerLongPress: ((StickerItem) -> Unit)? = null,
) {
    val stickers by viewModel.stickers.collectAsState()
    val sets by viewModel.stickerSets.collectAsState()
    val repository = viewModel.emojiRepository
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var recent by remember(viewModel) { mutableStateOf<List<StickerItem>?>(null) }
    var pinned by remember(viewModel) { mutableStateOf<List<StickerItem>?>(null) }
    LaunchedEffect(viewModel) { viewModel.loadStickerSets() }
    LaunchedEffect(viewModel) {
        pinned = runCatching { viewModel.loadFavoriteStickers() }.getOrDefault(emptyList())
        recent = runCatching { viewModel.loadRecentOnlyStickers() }.getOrDefault(emptyList())
    }
    LaunchedEffect(query) {
        if (query.isNotBlank()) {
            delay(300)
            viewModel.loadStickers(query)
        }
    }

    fun change(action: suspend () -> Unit) {
        scope.launch {
            runCatching {
                action()
                pinned = viewModel.loadFavoriteStickers()
                recent = viewModel.loadRecentOnlyStickers()
            }.onFailure { Toast.makeText(context, tr("Не удалось изменить стикеры"), Toast.LENGTH_SHORT).show() }
        }
    }

    // Стикер с меню по долгому нажатию.
    val cell: @Composable (StickerItem) -> Unit = { sticker ->
        var menu by remember { mutableStateOf(false) }
        val isPinned = pinned.orEmpty().any { it.fileId == sticker.fileId }
        val isRecent = recent.orEmpty().any { it.fileId == sticker.fileId }
        Box {
            StickerThumb(sticker, viewModel, 76.dp, onLongClick = { menu = true }) { onSend(sticker) }
            if (menu) DropdownMenu(expanded = true, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(if (isPinned) "Открепить" else "Закрепить") },
                    leadingIcon = { Icon(Icons.Filled.PushPin, null) },
                    onClick = { menu = false; change { viewModel.setStickerFavorite(sticker.fileId, !isPinned) } },
                )
                if (isRecent) DropdownMenuItem(
                    text = { Text("Удалить из недавних") },
                    leadingIcon = { Icon(Icons.Filled.Delete, null) },
                    onClick = { menu = false; change { viewModel.removeRecentSticker(sticker.fileId) } },
                )
                if (onStickerLongPress != null) DropdownMenuItem(
                    text = { Text("Отправить с эффектом") },
                    leadingIcon = { Icon(Icons.Filled.AutoAwesome, null) },
                    onClick = { menu = false; onStickerLongPress(sticker) },
                )
            }
        }
    }

    val hider = remember { SearchHider() }
    Column(Modifier.fillMaxSize().nestedScroll(hider)) {
        AnimatedVisibility(
            visible = hider.visible || query.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            CompactSearch(query, onQueryChange, "Поиск стикеров или эмодзи",
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp))
        }
        val pinnedNow = pinned
        val recentNow = recent
        if (query.isBlank() && (pinnedNow == null || recentNow == null)) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { LoadingIndicator() }
        } else if (query.isBlank()) {
            val groups = remember(sets, repository, pinnedNow, recentNow) {
                buildList<PickerSection<StickerItem>> {
                    if (!pinnedNow.isNullOrEmpty()) {
                        add(PickerSection("pinned", "Закреплённые", initial = pinnedNow) {
                            Icon(Icons.Filled.PushPin, "Закреплённые")
                        })
                    }
                    add(PickerSection("recent", "Недавние", initial = recentNow) {
                        Icon(Icons.Filled.History, "Недавние")
                    })
                    sets.forEach { set ->
                        add(PickerSection("set:${set.id}", set.title, load = {
                            repository.loadStickerSetStickers(set.id)
                        }) { jump ->
                            val cover = set.cover
                            if (cover == null) Text(set.title.take(2))
                            else StickerThumb(cover, viewModel, 36.dp, onClick = jump)
                        })
                    }
                }
            }
            PickerSections(groups, 76.dp, Modifier.fillMaxWidth().weight(1f), trailing = {
                SetChip(false, onPickFile) { Icon(Icons.Filled.AddPhotoAlternate, "Из файла") }
            }) { sticker -> cell(sticker) }
        } else if (stickers.isEmpty()) {
            PickerEmpty(
                icon = Icons.Filled.StickyNote2,
                message = "По этому запросу стикеры не найдены",
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(76.dp),
                modifier = Modifier.fillMaxWidth().weight(1f).motionBlurVertical(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                items(stickers, key = { it.fileId }) { sticker -> cell(sticker) }
            }
        }
    }
}

@Composable
private fun GifThumb(gif: GifItem, viewModel: ChatViewModel, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val fileId = gif.thumbFileId
    val state by remember(fileId) { fileId?.let(viewModel::fileState) ?: flowOf(FileState()) }
        .collectAsState(FileState())
    LaunchedEffect(fileId) { fileId?.let { viewModel.autoDownload(it, 8) } }
    // У найденных GIF миниатюра часто сама является видео — берём из неё кадр.
    val videoThumb = state.path?.takeIf { it.endsWith(".mp4", ignoreCase = true) }
    val bitmap = if (videoThumb != null) rememberVideoPoster(videoThumb) else rememberFileBitmap(state.path, 384)
    Surface(
        modifier = Modifier.size(110.dp).pickerPressable(RoundedCornerShape(24.dp), onLongClick = onLongClick, onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                bitmap != null -> Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                fileId != null && state.active -> LoadingIndicator(Modifier.size(24.dp))
                else -> Icon(
                    Icons.Filled.Gif,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
            }
        }
    }
}

@Composable
fun GifTab(
    viewModel: ChatViewModel,
    onPickFile: () -> Unit,
    onSent: () -> Unit,
    /** Долгое нажатие на GIF (выбор эффекта); null — в этом чате эффектов нет. */
    onGifLongPress: ((GifItem) -> Unit)? = null,
) {
    val saved by viewModel.gifs.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadGifs() }
    var query by rememberSaveable { mutableStateOf("") }
    // null — идёт поиск.
    var found by remember { mutableStateOf<List<GifItem>?>(null) }
    var next by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val grid = rememberLazyGridState()

    LaunchedEffect(query, attempt) {
        found = null
        next = ""
        failed = false
        val text = query.trim()
        if (text.isEmpty()) return@LaunchedEffect
        delay(400)
        try {
            val (items, offset) = viewModel.searchGifs(text, "")
            found = items.distinctBy { it.fileId }
            next = offset
            grid.scrollToItem(0)
            // Следующие страницы — по мере прокрутки к концу.
            while (next.isNotEmpty()) {
                snapshotFlow { grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
                    .first { it >= found.orEmpty().size - 9 }
                val (more, after) = viewModel.searchGifs(text, next)
                found = (found.orEmpty() + more).distinctBy { it.fileId }
                next = if (more.isEmpty()) "" else after
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }

    val hider = remember { SearchHider() }
    Column(Modifier.fillMaxSize().nestedScroll(hider)) {
        AnimatedVisibility(
            visible = hider.visible || query.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                CompactSearch(query, { query = it }, "Поиск GIF", Modifier.weight(1f))
                IconButton(onClick = onPickFile, modifier = Modifier.padding(start = 4.dp).size(36.dp)) {
                    Icon(Icons.Filled.AddPhotoAlternate, tr("Выбрать GIF / MP4"))
                }
            }
        }
        val searching = query.isNotBlank()
        val shown = if (searching) found.orEmpty() else saved
        when {
            searching && failed && shown.isEmpty() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                TextButton(onClick = { attempt++ }) { Text("Повторить") }
            }
            searching && found == null -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                LoadingIndicator()
            }
            shown.isEmpty() -> PickerEmpty(
                icon = Icons.Filled.Gif,
                message = if (searching) "По этому запросу GIF не найдены"
                else "Сохранённых GIF пока нет. Добавьте GIF в избранное в Telegram или выберите файл с устройства.",
                modifier = Modifier.weight(1f),
            )
            else -> LazyVerticalGrid(
                state = grid,
                columns = GridCells.Adaptive(110.dp),
                modifier = Modifier.fillMaxWidth().weight(1f).motionBlurVertical(),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(shown, key = { it.fileId }) { gif ->
                    GifThumb(gif, viewModel, onLongClick = onGifLongPress?.let { f -> { f(gif) } }) {
                        viewModel.sendGif(gif)
                        onSent()
                    }
                }
            }
        }
    }
}
