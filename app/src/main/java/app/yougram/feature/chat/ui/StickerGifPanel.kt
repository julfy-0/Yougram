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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import app.yougram.core.ui.motionBlurHorizontal
import app.yougram.core.ui.motionBlurVertical
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.GifItem
import app.yougram.feature.chat.data.StickerFmt
import app.yougram.feature.chat.data.StickerItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf

/** Миниатюра стикера: без подложки и фона, только сам стикер; пружинное нажатие. */
@Composable
fun StickerThumb(sticker: StickerItem, viewModel: ChatViewModel, size: Dp, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val fileId = sticker.thumbFileId ?: sticker.fileId
    val state by viewModel.fileState(fileId).collectAsState(FileState())
    LaunchedEffect(fileId) { viewModel.download(fileId, 8) }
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
private fun SetChip(selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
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

@Composable
fun StickerTab(
    viewModel: ChatViewModel,
    query: String,
    onQueryChange: (String) -> Unit,
    onPickFile: () -> Unit,
    onSent: () -> Unit,
    /** Долгое нажатие на стикер (выбор эффекта); null — в этом чате эффектов нет. */
    onStickerLongPress: ((StickerItem) -> Unit)? = null,
) {
    val stickers by viewModel.stickers.collectAsState()
    val sets by viewModel.stickerSets.collectAsState()
    var selected by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) { viewModel.loadStickerSets() }
    LaunchedEffect(selected, query) {
        if (query.isNotBlank()) {
            delay(300)
            viewModel.loadStickers(query)
        } else {
            viewModel.openStickerSet(selected)
        }
    }

    Column(Modifier.fillMaxWidth()) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            singleLine = true,
            placeholder = { Text("Поиск стикеров или эмодзи") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }
            },
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = pickerChipColor(false),
                unfocusedContainerColor = pickerChipColor(false),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
        )
        LazyRow(
            Modifier.fillMaxWidth().padding(vertical = 6.dp).motionBlurHorizontal(),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item {
                SetChip(selected = selected == 0L, onClick = { selected = 0L }) {
                    Icon(
                        Icons.Filled.History,
                        contentDescription = null,
                        tint = if (selected == 0L) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(sets, key = { it.id }) { set ->
                SetChip(selected = selected == set.id, onClick = { selected = set.id }) {
                    val cover = set.cover
                    if (cover != null) {
                        StickerThumb(cover, viewModel, 36.dp) { selected = set.id }
                    } else {
                        Text(set.title.take(2), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            item {
                SetChip(selected = false, onClick = onPickFile) {
                    Icon(
                        Icons.Filled.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (stickers.isEmpty()) {
            PickerEmpty(
                icon = Icons.Filled.StickyNote2,
                message = if (query.isNotBlank()) "По этому запросу стикеры не найдены"
                else "Нет недавних стикеров. Выберите набор выше.",
                modifier = Modifier.height(240.dp),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(76.dp),
                modifier = Modifier.fillMaxWidth().height(260.dp).motionBlurVertical(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                items(stickers, key = { it.fileId }) { sticker ->
                    StickerThumb(sticker, viewModel, 76.dp, onLongClick = onStickerLongPress?.let { f -> { f(sticker) } }) {
                        viewModel.sendSticker(sticker)
                        onSent()
                    }
                }
            }
        }
    }
}

@Composable
private fun GifThumb(gif: GifItem, viewModel: ChatViewModel, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val fileId = gif.thumbFileId
    val state by (fileId?.let(viewModel::fileState) ?: flowOf(FileState()))
        .collectAsState(FileState())
    LaunchedEffect(fileId) { fileId?.let { viewModel.download(it, 8) } }
    val bitmap = rememberFileBitmap(state.path, 384)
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
    val gifs by viewModel.gifs.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadGifs() }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.height(44.dp).pickerPressable(CircleShape, onClick = onPickFile),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(
                        "Выбрать GIF / MP4",
                        modifier = Modifier.padding(start = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
        if (gifs.isEmpty()) {
            PickerEmpty(
                icon = Icons.Filled.Gif,
                message = "Сохранённых GIF пока нет. Добавьте GIF в избранное в Telegram или выберите файл с устройства.",
                modifier = Modifier.height(240.dp),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(110.dp),
                modifier = Modifier.fillMaxWidth().height(280.dp).motionBlurVertical(),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(gifs, key = { it.fileId }) { gif ->
                    GifThumb(gif, viewModel, onLongClick = onGifLongPress?.let { f -> { f(gif) } }) {
                        viewModel.sendGif(gif)
                        onSent()
                    }
                }
            }
        }
    }
}
