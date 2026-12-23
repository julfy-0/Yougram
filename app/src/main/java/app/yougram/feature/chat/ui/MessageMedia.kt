package app.yougram.feature.chat.ui

import app.yougram.core.i18n.tr
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.widget.ImageView
import androidx.compose.ui.viewinterop.AndroidView
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.rememberCoroutineScope
import app.yougram.YougramApp
import app.yougram.core.ui.component.TextButton
import app.yougram.feature.settings.extras.PendingPlugin
import app.yougram.feature.settings.extras.PluginScanDialog
import app.yougram.plugin.SuspiciousPluginException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.filled.Star
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.component.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.core.util.ApkInstaller
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.MediaItem
import app.yougram.feature.chat.data.MediaKind
import java.io.File
import kotlinx.coroutines.flow.flowOf

private const val AnimationAutoLimit = 8L shl 20
private const val VideoAutoLimit = 15L shl 20
private const val PhotoAutoLimit = 15L shl 20

/** Медиа внутри пузыря: фото/видео/GIF/стикер с превью или строка документа. */
@Composable
fun MessageMedia(
    media: MediaItem,
    viewModel: ChatViewModel,
    onOpenPhoto: (MediaItem) -> Unit,
    /** Плитка альбома заполняет выданное место. */
    tile: Boolean = false,
    extra: Int = 0,
    mine: Boolean = false,
    mediaMeta: (@Composable () -> Unit)? = null,
) {
    // Платное медиа, которое ещё не куплено: файлов нет, показываем размытую заглушку с ценой.
    if (media.locked) {
        LockedPaidMedia(media)
        return
    }
    val context = LocalContext.current
    val full by remember(media.fileId) { viewModel.fileState(media.fileId) }.collectAsState(FileState())
    var viewer by remember(media.fileId) { mutableStateOf(false) }
    var stickerSetOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var pluginConfirm by remember { mutableStateOf(false) }
    var pluginPending by remember { mutableStateOf<PendingPlugin?>(null) }
    val isPlugin = media.kind == MediaKind.DOCUMENT && media.name.endsWith(".ygplugin", ignoreCase = true)
    // Установка читает файл TDLib прямо из его кэша: в память устройства (Загрузки и т. п.) ничего не сохраняется.
    fun installPlugin(file: File, allowSuspicious: Boolean) {
        scope.launch {
            val manager = (context.applicationContext as YougramApp).container.plugins
            val result = withContext(Dispatchers.IO) { runCatching { manager.installFromZip(file, allowSuspicious) } }
            val err = result.exceptionOrNull()
            if (err is SuspiciousPluginException) {
                pluginPending = PendingPlugin(file, err.report)
                return@launch
            }
            result
                .onSuccess { Toast.makeText(context, tr("Плагин «{0}» установлен", it.manifest.name), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, tr("Ошибка плагина: {0}", it.message), Toast.LENGTH_LONG).show() }
        }
    }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val onClick: () -> Unit = {
        val path = full.path
        val playable = ((media.kind == MediaKind.VIDEO || media.kind == MediaKind.ANIMATION) &&
                media.mimeType != "image/gif") || isInAppPlayable(media)
        when {
            media.kind == MediaKind.STICKER -> Unit
            // Фото открывается сразу: просмотрщик сам показывает превью и докачивает оригинал.
            media.kind == MediaKind.PHOTO || (tile && media.kind == MediaKind.VIDEO) -> onOpenPhoto(media)
            // Плагин (.ygplugin) ставим прямо в Yougram, не сохраняя файл на устройство.
            path != null && isPlugin -> pluginConfirm = true
            // APK (скачанный) отдаём системному установщику.
            path != null && media.kind == MediaKind.DOCUMENT && ApkInstaller.isApk(media.name, media.mimeType) ->
                ApkInstaller.install(context, path)
            path != null && playable -> viewer = true
            media.kind == MediaKind.VIDEO -> {
                viewer = true
                if (!full.active) viewModel.download(media.fileId, 32)
            }
            path != null -> openFile(context, path, media.mimeType)
            full.active -> viewModel.pauseDownload(media.fileId)
            else -> viewModel.download(media.fileId, 16)
        }
    }
    when (media.kind) {
        MediaKind.DOCUMENT -> DocumentRow(media, full, onClick, mediaMeta)
        MediaKind.VOICE -> VoiceNoteRow(media, viewModel, full, mine, mediaMeta ?: {})
        MediaKind.AUDIO -> AudioFileRow(media, full) { viewModel.download(media.fileId, 16) }
        MediaKind.VIDEO_NOTE -> VideoNoteView(media, viewModel, full)
        MediaKind.STICKER -> Box(Modifier.clip(RoundedCornerShape(16.dp)).clickable {
            // Клавиатуру убираем заранее, иначе лист проседает, пока она закрывается.
            focusManager.clearFocus()
            stickerSetOpen = true
        }) {
            StickerView(media, viewModel, full)
        }
        else -> VisualMedia(media, viewModel, full, onClick, tile, extra)
    }
    val pluginPath = full.path
    if (pluginConfirm && pluginPath != null) {
        AlertDialog(
            onDismissRequest = { pluginConfirm = false },
            title = { Text("Установить плагин?") },
            text = { Text(tr("Файл «{0}» будет установлен прямо в Yougram, без сохранения в память устройства.", media.name)) },
            confirmButton = {
                TextButton(onClick = { pluginConfirm = false; installPlugin(File(pluginPath), false) }) { Text("Установить") }
            },
            dismissButton = { TextButton(onClick = { pluginConfirm = false }) { Text("Отмена") } },
        )
    }
    pluginPending?.let { p ->
        PluginScanDialog(
            p,
            onInstall = { pluginPending = null; installPlugin(p.file, true) },
            onCancel = { pluginPending = null }, // файл принадлежит TDLib, его не удаляем
        )
    }
    if (stickerSetOpen && media.stickerSetId != 0L) StickerSetSheet(media.stickerSetId, viewModel) { stickerSetOpen = false }
    val viewerPath = full.path
    if (viewer && viewerPath == null && media.kind == MediaKind.VIDEO) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { viewer = false }) {
            Box(Modifier.size(76.dp).clip(CircleShape).background(Color.Black.copy(.65f))
                .clickable {
                    viewer = false
                    viewModel.pauseDownload(media.fileId)
                }, contentAlignment = Alignment.Center) {
                DownloadControl(full, Color.White, 52.dp)
            }
        }
    }
    if (viewer && viewerPath != null) {
        VideoViewerDialog(
            path = viewerPath,
            onSave = if (media.kind == MediaKind.VIDEO && media.gallerySaveAllowed)
                gallerySaveAction(media, listOf(media)) { viewerPath } else null,
            onDismiss = { viewer = false },
            // Кодек не поддержан встроенным плеером — отдаём файл внешнему приложению.
            onError = {
                viewer = false
                openFile(context, viewerPath, media.mimeType)
            },
        )
    }
}

private val InAppVideoExt = setOf("mp4", "m4v", "mkv", "webm", "mov", "3gp", "ts")
private val InAppAudioExt = setOf("mp3", "m4a", "aac", "ogg", "oga", "opus", "wav", "flac")

/** Файл, присланный «документом», но проигрываемый встроенным плеером (видео или аудио). */
internal fun isInAppPlayable(media: MediaItem): Boolean {
    if (media.kind != MediaKind.DOCUMENT) return false
    val mime = media.mimeType.lowercase()
    val ext = media.name.substringAfterLast('.', "").lowercase()
    return mime.startsWith("video/") || mime.startsWith("audio/") ||
            ext in InAppVideoExt || ext in InAppAudioExt
}

/** Заглушка платного медиа: размытое превью, замок и цена в звёздах. */
@Composable
private fun LockedPaidMedia(media: MediaItem) {
    val lowTier = app.yougram.core.ui.rememberDeviceTier() == app.yougram.core.ui.DeviceTier.Low
    val mini = remember(media.miniThumb) {
        media.miniThumb?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    val video = media.kind == MediaKind.VIDEO
    val ratio = mediaRatio(media.width, media.height, video)
    Box(
        Modifier
            .width(260.dp)
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        mini?.let { Image(it, null, Modifier.fillMaxSize().then(if (lowTier) Modifier else Modifier.blur(24.dp)), contentScale = ContentScale.Crop) }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFFC107), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("${media.paidStars}", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (media.kind == MediaKind.VIDEO) "Платное видео" else "Платное фото",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun StickerView(media: MediaItem, viewModel: ChatViewModel, full: FileState) {
    val preview by remember(media.previewFileId) {
        media.previewFileId?.let(viewModel::fileState) ?: flowOf(FileState())
    }.collectAsState(FileState())
    LaunchedEffect(media.fileId) { viewModel.autoDownload(media.fileId, 16) }
    LaunchedEffect(media.previewFileId) {
        media.previewFileId?.takeIf { it != media.fileId }?.let { viewModel.autoDownload(it, 16) }
    }
    val ratio = if (media.width > 0 && media.height > 0) {
        (media.width.toFloat() / media.height).coerceIn(0.5f, 2f)
    } else 1f
    val path = full.path
    val isTgs = media.mimeType == "application/x-tgsticker"
    val isWebm = media.mimeType == "video/webm"
    val previewBitmap = rememberFileBitmap(preview.path, 384)
    val staticBitmap = if (!isTgs && !isWebm) rememberFileBitmap(path, 384) else null
    val lowTier = app.yougram.core.ui.rememberDeviceTier() == app.yougram.core.ui.DeviceTier.Low

    // Статичное превью — только пока анимация не показала первый кадр. Стикер прозрачный, и если оставить
    // превью под ним, оно просвечивает «призраком» вокруг анимации.
    var animReady by remember(path) { mutableStateOf(false) }
    val live = rememberLive(path)
    Box(Modifier.width(200.dp).aspectRatio(ratio), contentAlignment = Alignment.Center) {
        val fallback = staticBitmap ?: previewBitmap
        when {
            path != null && isTgs && !lowTier && live -> {
                if (!animReady) fallback?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                TgsSticker(path, Modifier.fillMaxSize(), onReady = { animReady = true })
            }
            path != null && isWebm && !lowTier && live -> {
                if (!animReady) fallback?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                LoopingVideo(path, Modifier.fillMaxSize(), crop = false, onReady = { animReady = true })
            }
            fallback != null -> Image(fallback, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            else -> LoadingIndicator(Modifier.size(24.dp))
        }
    }
}

/** false, пока лента летит: тяжёлый плеер создаём после замедления. Уже созданный не убираем. */
@Composable
private fun rememberLive(key: Any?): Boolean {
    val flinging = LocalListFlinging.current
    var live by remember(key) { mutableStateOf(Snapshot.withoutReadObservation { !flinging.value }) }
    LaunchedEffect(key) {
        if (!live) {
            snapshotFlow { flinging.value }.first { !it }
            live = true
        }
    }
    return live
}

@Composable
private fun VisualMedia(media: MediaItem, viewModel: ChatViewModel, full: FileState, onClick: () -> Unit, tile: Boolean, extra: Int) {
    var revealed by remember(media.fileId, media.spoiler) { mutableStateOf(!media.spoiler) }
    val veil by animateFloatAsState(if (revealed) 0f else 1f, tween(420), label = "spoiler")
    val preview by remember(media.previewFileId) {
        media.previewFileId?.let(viewModel::fileState) ?: flowOf(FileState())
    }.collectAsState(FileState())
    LaunchedEffect(media.previewFileId) {
        media.previewFileId?.let { viewModel.autoDownload(it, 16) }
    }
    // Фото и небольшие видео/анимации скачиваются сами, без нажатия.
    val autoLoad = when (media.kind) {
        MediaKind.PHOTO -> media.size <= PhotoAutoLimit
        MediaKind.ANIMATION -> media.size in 1..AnimationAutoLimit
        MediaKind.VIDEO -> media.size in 1..VideoAutoLimit
        else -> false
    }
    LaunchedEffect(media.fileId, revealed) {
        if (revealed && autoLoad && !media.ephemeral) viewModel.autoDownload(media.fileId, 8, media.size)
    }
    val mini = remember(media.miniThumb) {
        media.miniThumb?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    // Пока файл не скачан, превью декодируем в 1/4 от оригинала (для фото и для видео); после скачивания
    // фото показываем из полного файла, а видео — миниатюру в обычном размере.
    val quarterSide = (maxOf(media.width, media.height) / 4).let { if (it <= 0) 320 else it.coerceIn(96, 640) }
    val downloaded = full.path != null
    val previewBitmap = rememberFileBitmap(preview.path, if (downloaded) 640 else quarterSide)
    val fullPhotoBitmap = if (media.kind == MediaKind.PHOTO && downloaded && revealed) rememberFileBitmap(full.path, 640) else null
    val video = media.kind == MediaKind.VIDEO
    val ratio = mediaRatio(media.width, media.height, video)
    val poster = if (video && downloaded && revealed && previewBitmap == null && media.previewFileId == null)
        rememberVideoPoster(full.path) else null
    val sharp = fullPhotoBitmap ?: poster ?: previewBitmap
    val frameAlpha by animateFloatAsState(if (sharp != null) 1f else 0f, tween(300), label = "mediaFrame")
    val animPath = full.path.takeIf { media.kind == MediaKind.ANIMATION && media.mimeType != "image/gif" }
    val isGif = media.kind == MediaKind.ANIMATION && media.mimeType == "image/gif"
    val lowTier = app.yougram.core.ui.rememberDeviceTier() == app.yougram.core.ui.DeviceTier.Low
    // На слабом железе GIF показываем статичным первым кадром, на остальных — анимированным.
    val gifBitmap = if (isGif && lowTier) rememberFileBitmap(full.path, 640) else null
    val gifPath = full.path.takeIf { isGif && !lowTier }
    // Пока полный файл не скачан, превью размыто. На слабом железе вместо blur показываем только крошечную миниатюру:
    // растянутая, она и так выглядит размытой.
    // Если медиа грузится само и превью уже есть — показываем его чётко, без размытия и значка загрузки.
    val blurred = full.path == null && previewBitmap == null
    val blurMod = if (blurred && !lowTier) Modifier.blur(24.dp) else Modifier

    val live = rememberLive(full.path)
    Box(
        (if (tile) Modifier.fillMaxSize() else Modifier.widthIn(min = 272.dp).fillMaxWidth().aspectRatio(ratio))
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable { if (!revealed) revealed = true else onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (veil > 0f) {
            // Only a blurred miniature can appear before reveal, never the original frame.
            if (mini != null && !lowTier && android.os.Build.VERSION.SDK_INT >= 31) {
                Image(mini, null, Modifier.fillMaxSize().blur(36.dp), contentScale = ContentScale.Crop)
            }
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .24f * veil)))
        } else if (mini != null && (sharp == null || frameAlpha < 1f)) {
            Image(mini, null, Modifier.fillMaxSize().then(blurMod), contentScale = ContentScale.Crop)
        }
        if (revealed && sharp != null) {
            Image(sharp, null, Modifier.fillMaxSize().graphicsLayer { alpha = frameAlpha * (1f - veil) },
                contentScale = ContentScale.Crop)
        }
        if (!revealed) {
            Text(tr("Спойлер"), Modifier.clip(CircleShape).background(Color.Black.copy(alpha = .45f))
                .padding(horizontal = 16.dp, vertical = 8.dp), color = Color.White)
            return@Box
        }
        if (extra > 0) {
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .45f)), contentAlignment = Alignment.Center) {
                Text("+$extra", color = Color.White,
                    style = MaterialTheme.typography.titleLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
            return@Box
        }
        gifBitmap?.let {
            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        if (gifPath != null && live) AnimatedGif(gifPath, Modifier.fillMaxSize())
        if (animPath != null && live) {
            LoopingVideo(animPath, Modifier.fillMaxSize())
        }
        if (video) {
            Box(Modifier.size(if (tile) 52.dp else 56.dp).clip(CircleShape)
                .background(Color.Black.copy(alpha = .45f)), contentAlignment = Alignment.Center) {
                if (full.active && !downloaded && !tile) {
                    DownloadProgress(full, Modifier.size(48.dp), Color.White)
                }
                Icon(Icons.Rounded.PlayArrow, tr("Воспроизвести"), tint = Color.White,
                    modifier = Modifier.size(if (tile) 22.dp else 24.dp))
            }
        } else if (!tile && (blurred || (!downloaded && (!autoLoad || media.ephemeral)))) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                if (full.active || full.partial) {
                    DownloadControl(full, Color.White, 36.dp)
                } else {
                    Icon(Icons.Filled.Download, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
        } else if (media.kind != MediaKind.PHOTO && animPath == null && gifBitmap == null && gifPath == null) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                if (full.active) {
                    DownloadProgress(full, Modifier.size(36.dp), Color.White)
                } else {
                    Icon(Icons.Rounded.PlayArrow, tr("Воспроизвести"), tint = Color.White, modifier = Modifier.size(if (tile) 22.dp else 24.dp))
                }
            }
        }
    }
}

@Composable
private fun DocumentRow(media: MediaItem, full: FileState, onClick: () -> Unit, meta: (@Composable () -> Unit)?) {
    val ink = androidx.compose.material3.LocalContentColor.current
    val context = LocalContext.current
    val sending = full.uploading
    val loading = full.active || full.partial
    Row(
        Modifier
            .padding(horizontal = 6.dp, vertical = 4.dp).width(260.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(ink.copy(alpha = .16f)),
            contentAlignment = Alignment.Center,
        ) {
            when {
                // Отправка: волнистое кольцо вокруг кружка показывает, сколько уже ушло.
                sending -> {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        CircularWavyProgressIndicator(
                            progress = { if (full.total > 0) full.uploaded.toFloat() / full.total else 0f },
                            modifier = Modifier.fillMaxSize(),
                            color = ink,
                        )
                        Icon(Icons.Filled.Upload, null, tint = ink, modifier = Modifier.size(20.dp))
                    }
                }
                loading -> DownloadControl(full, ink, 40.dp)
                full.path != null -> Icon(Icons.Rounded.Description, null, Modifier.size(22.dp), tint = ink)
                else -> Icon(Icons.Rounded.ArrowDownward, tr("Скачать"), Modifier.size(22.dp), tint = ink)
            }
        }
        Column(Modifier.padding(start = 10.dp)) {
            Text(
                media.name.ifEmpty { media.kind.label },
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = ink, overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
            val subtitle = if (sending || loading) {
                val done = if (sending) full.uploaded else full.downloaded
                val total = if (full.total > 0) full.total else media.size
                val left = (total - done).coerceAtLeast(0L)
                tr("{0} · осталось {1}", Formatter.formatShortFileSize(context, done), Formatter.formatShortFileSize(context, left))
            } else {
                Formatter.formatShortFileSize(context, media.size)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(subtitle, Modifier.weight(1f, fill = false), fontSize = 12.sp,
                    color = ink.copy(alpha = .6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (meta != null) {
                    Spacer(Modifier.width(18.dp))
                    meta()
                }
            }
        }
    }
}

/** Файл скачан не до конца (загрузка на паузе). */
private val FileState.partial get() = path == null && downloaded > 0 && total > 0

/** Кольцо прогресса: во время загрузки внутри «пауза», на паузе — «скачать» (тап продолжает). */
@Composable
private fun DownloadControl(state: FileState, color: Color, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        DownloadProgress(state, Modifier.fillMaxSize(), color)
        Icon(
            if (state.active) Icons.Filled.Pause else Icons.Filled.Download,
            contentDescription = if (state.active) "Приостановить" else "Продолжить",
            tint = color,
            modifier = Modifier.size(size / 2),
        )
    }
}

@Composable
private fun DownloadProgress(state: FileState, modifier: Modifier, color: Color) {
    if (state.total > 0) {
        CircularWavyProgressIndicator(
            progress = { (state.downloaded.toFloat() / state.total).coerceIn(0f, 1f) },
            modifier = modifier,
            color = color,
        )
    } else {
        LoadingIndicator(modifier = modifier, color = color)
    }
}

internal fun openFile(context: Context, path: String, mimeType: String) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", File(path))
        val type = mimeType.takeUnless { it.isBlank() || it == "application/octet-stream" }
            ?: android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(File(path).extension.lowercase())
            ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, type)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, tr("Нет приложения для открытия файла"), Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, tr("Не удалось открыть файл"), Toast.LENGTH_SHORT).show()
    }
}

/** Анимированный GIF/WebP через ImageDecoder: декодируем сразу в размер пузыря, чтобы не держать полный кадр в памяти. */
@Composable
private fun AnimatedGif(path: String, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
        update = { view ->
            if (view.tag != path) {
                view.tag = path
                runCatching {
                    val source = ImageDecoder.createSource(File(path))
                    val drawable = ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                        val side = maxOf(info.size.width, info.size.height)
                        if (side > 640) {
                            val k = 640f / side
                            decoder.setTargetSize(
                                (info.size.width * k).toInt().coerceAtLeast(1),
                                (info.size.height * k).toInt().coerceAtLeast(1),
                            )
                        }
                    }
                    view.setImageDrawable(drawable)
                    (drawable as? AnimatedImageDrawable)?.apply {
                        repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                        start()
                    }
                }
            }
        },
        onRelease = { view ->
            (view.drawable as? AnimatedImageDrawable)?.stop()
            view.setImageDrawable(null)
            view.tag = null
        },
    )
}