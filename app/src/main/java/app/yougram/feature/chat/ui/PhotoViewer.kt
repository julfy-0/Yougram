package app.yougram.feature.chat.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.yougram.core.i18n.tr
import app.yougram.core.ui.SecureWindowEffect
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.MediaItem
import app.yougram.feature.chat.data.MediaKind
import app.yougram.feature.chat.data.MessageItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

@Composable
internal fun PhotoViewer(
    items: List<MediaItem>,
    startIndex: Int,
    fileState: (Int) -> Flow<FileState>,
    download: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
    allowSave: Boolean = false,
    onDelete: ((MediaItem) -> Unit)? = null,
    gallery: ChatGallery? = null,
    author: (MessageItem) -> String = { "" },
    onJump: ((Long) -> Unit)? = null,
    onPauseDownload: ((Int) -> Unit)? = null,
) {
    if (items.isEmpty()) return
    val pagerState = rememberPagerState(initialPage = startIndex.coerceIn(items.indices)) { items.size }
    val index = pagerState.currentPage.coerceIn(items.indices)
    val current = items[index]
    val page = gallery?.pages?.getOrNull(index)
    val message = page?.message
    val album = remember(gallery, index, current, allowSave) {
        if (allowSave && current.visual && !current.ephemeral) listOf(current)
        else gallery?.savableAlbum(index).orEmpty()
    }
    val onSave = gallerySaveAction(current, album) { item -> awaitFilePath(item.fileId, fileState, download) }
    var chrome by remember { mutableStateOf(true) }
    var zoomed by remember(index) { mutableStateOf(false) }
    var moving by remember(index) { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
            title = { Text(tr("Удалить аватарку?")) },
            text = { Text(tr("Это фото будет удалено из вашего профиля.")) },
            confirmButton = {
                app.yougram.core.ui.component.TextButton(onClick = {
                    confirmDelete = false
                    items.getOrNull(pagerState.currentPage)?.let { onDelete?.invoke(it) }
                }) { Text(tr("Удалить")) }
            },
            dismissButton = {
                app.yougram.core.ui.component.TextButton(onClick = { confirmDelete = false }) { Text(tr("Отмена")) }
            },
        )
    }


    Dialog(onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        SecureWindowEffect()
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(
                state = pagerState, pageSpacing = 16.dp, userScrollEnabled = !zoomed,
                modifier = Modifier.fillMaxSize(),
                key = { i -> "$i-${items[i].fileId}" },
            ) { i ->
                val motion = rememberViewerMotion()
                if (i == index) {
                    LaunchedEffect(motion.zoomed, motion.moving) {
                        zoomed = motion.zoomed
                        moving = motion.moving
                    }
                }
                GalleryImage(items[i], fileState, download, onPauseDownload, i == index, motion,
                    onTap = { chrome = !chrome }, onDismiss = onDismiss, onSave = onSave)
            }
            AnimatedVisibility(chrome && !moving, enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)) {
                val count = page?.count ?: items.size
                val number = page?.number ?: (index + 1)
                val canSave = onSave != null
                val buttons = listOf(canSave, onDelete != null, message != null && onJump != null).count { it }
                Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Black.copy(.64f), Color.Transparent)))
                    .statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp).padding(bottom = 26.dp)) {
                    ViewerButton(Icons.AutoMirrored.Rounded.ArrowBack, tr("Закрыть"), Modifier.align(Alignment.CenterStart), onDismiss)
                    Column(Modifier.align(Alignment.Center).padding(horizontal = 48.dp * maxOf(1, buttons)),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        if (message != null) Text(author(message), color = Color.White, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (count > 1) Text(tr("{0} из {1}", number, count), color = Color.White,
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        if (message != null) Text("${dayLabel(message.date)}, ${timeOf(message.date)}",
                            color = Color.White.copy(.85f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (onDelete != null) ViewerButton(Icons.Rounded.Delete, tr("Удалить")) { confirmDelete = true }
                        if (onSave != null) ViewerButton(Icons.Rounded.Download, tr("Скачать"), onClick = onSave)
                        if (message != null && onJump != null) ViewerButton(Icons.Rounded.ArrowOutward, tr("Открыть в чате")) {
                            onJump(message.id)
                        }
                    }
                }
            }
            AnimatedVisibility(chrome && !moving && !message?.text.isNullOrBlank(), enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)) {
                Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(.62f))))
                    .navigationBarsPadding().padding(horizontal = 18.dp).padding(top = 30.dp, bottom = 14.dp)) {
                    key(index) {
                        Text(message?.text.orEmpty(), Modifier.heightIn(max = 140.dp).verticalScroll(rememberScrollState()),
                            color = Color.White, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerButton(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(.32f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) {
        Icon(icon, label, Modifier.size(24.dp), tint = Color.White)
    }
}

@Composable
private fun GalleryImage(
    media: MediaItem,
    fileState: (Int) -> Flow<FileState>,
    download: (Int, Int) -> Unit,
    pause: ((Int) -> Unit)?,
    current: Boolean,
    motion: ViewerMotion,
    onTap: () -> Unit,
    onSave: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val video = media.kind == MediaKind.VIDEO
    val full by remember(media.fileId) { fileState(media.fileId) }.collectAsState(FileState())
    val preview by remember(media.previewFileId) {
        media.previewFileId?.let(fileState) ?: flowOf(FileState())
    }.collectAsState(FileState())
    LaunchedEffect(current, media.fileId) {
        if (current) {
            if (!video && full.path == null) download(media.fileId, 32)
            media.previewFileId?.let { download(it, 24) }
        }
    }
    val bitmap = if (video) rememberVideoPoster(if (current) full.path else null) else rememberFileBitmap(full.path, 2048)
    val image = bitmap ?: rememberFileBitmap(preview.path, 1024)
    val aspect = image?.let { it.width.toFloat() / it.height } ?: 0f
    var play by remember(current, media.fileId) { mutableStateOf(false) }
    val path = full.path
    val latestTap by rememberUpdatedState(onTap)
    val playVideo = {
        if (full.path == null && full.active && pause != null) {
            play = false
            pause(media.fileId)
        } else {
            if (full.path == null) download(media.fileId, 32)
            play = true
        }
    }
    val latestPlay by rememberUpdatedState(playVideo)
    Box(Modifier.fillMaxSize().then(motion.input(aspect, onDismiss))
        .pointerInput(aspect, video) {
            if (video) detectTapGestures { latestPlay() }
            else detectTapGestures(onTap = { latestTap() }, onDoubleTap = { motion.doubleTap(it, size, aspect) })
        }, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().then(motion.layer()), contentAlignment = Alignment.Center) {
            if (image != null) Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            if (video) {
                Box(Modifier.size(72.dp).clip(CircleShape).background(Color.Black.copy(.45f))
                    .clickable(onClick = playVideo), contentAlignment = Alignment.Center) {
                    if (full.active && path == null) {
                        LoadingIndicator(Modifier.size(54.dp), color = Color.White)
                        Icon(Icons.Rounded.Pause, tr("Пауза"), tint = Color.White)
                    } else Icon(Icons.Rounded.PlayArrow, tr("Воспроизвести"), Modifier.size(30.dp), tint = Color.White)
                }
            } else if (bitmap == null && current) LoadingIndicator(Modifier.size(40.dp), color = Color.White)
        }
    }
    if (video && current && play && path != null) {
        val context = LocalContext.current
        VideoViewerDialog(path, onDismiss = { play = false }, onSave = onSave, onError = {
            play = false
            Toast.makeText(context, tr("Не удалось воспроизвести видео"), Toast.LENGTH_SHORT).show()
        })
    }
}
