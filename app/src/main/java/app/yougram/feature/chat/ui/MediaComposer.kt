package app.yougram.feature.chat.ui

import app.yougram.core.ui.theme.selectionChipColors
import app.yougram.core.ui.motionBlurHorizontal
import app.yougram.core.i18n.tr
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.Text
import app.yougram.core.ui.component.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class PendingKind { PHOTO, VIDEO, GIF }

/** Выбранный, но ещё не отправленный файл. */
data class PendingMedia(val path: String, val kind: PendingKind)

private val StickerEmoji = listOf(
    "😀", "😂", "🥰", "😎", "🤔", "😭", "😡", "🥳", "😱", "🙏", "👍", "👎", "👏", "🔥", "❤️", "💔",
    "✨", "⭐", "🎉", "🎁", "💯", "✅", "❌", "❓", "❗", "👀", "💀", "🤝", "🌈", "☀️", "🌙", "🍕",
)

private const val MaxCaption = 1024
private const val ExportMaxSide = 4096
private const val PreviewMaxSide = 2048
private const val MinCrop = 0.1f

/** Нормализованный прямоугольник кадрирования (0..1) в координатах уже повёрнутой картинки. */
private val FullCrop = Rect(0f, 0f, 1f, 1f)

private enum class Handle { NONE, MOVE, TL, TR, BL, BR }

/**
 * Экран перед отправкой: превью, подпись, для фото ещё поворот и обрезка.
 * Для видео и GIF — превью и подпись (без редактирования).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaComposerDialog(
    pending: PendingMedia,
    onDismiss: () -> Unit,
    onSend: (path: String, caption: String) -> Unit,
    /** Не null — долгое нажатие на «Отправить» открывает выбор эффекта (личные чаты). */
    effectPicker: EffectPicker? = null,
    onSendWithEffect: (path: String, caption: String, effectId: Long) -> Unit = { path, caption, _ -> onSend(path, caption) },
) {
    var effectDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var caption by remember { mutableStateOf("") }
    var turns by remember { mutableIntStateOf(0) } // поворот по часовой, в четвертях
    var crop by remember { mutableStateOf(FullCrop) }
    var mode by remember { mutableStateOf(EditMode.NONE) }
    val cropMode = mode == EditMode.CROP
    var mirror by remember { mutableStateOf(false) }
    var adjust by remember { mutableStateOf(Adjust()) }
    var strokes by remember { mutableStateOf<List<BrushStroke>>(emptyList()) }
    var texts by remember { mutableStateOf<List<OverlayText>>(emptyList()) }
    var brushColor by remember { mutableStateOf(Color.White) }
    var brushWidth by remember { mutableStateOf(0.012f) }
    var newTextAt by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    var stickerSize by remember { mutableStateOf(0.15f) }
    var textSize by remember { mutableStateOf(0.06f) }
    var textFont by remember { mutableStateOf(TextFont.SANS) }
    var curves by remember { mutableStateOf(Curves()) }
    var curveChannel by remember { mutableStateOf(CurveChannel.RGB) }
    val context = LocalContext.current
    val hasOverlays = strokes.isNotEmpty() || texts.isNotEmpty()
    val photoEdited = turns != 0 || mirror || crop != FullCrop || !adjust.isIdentity || !curves.isIdentity || hasOverlays

    // Видео: обрезка по времени и отключение звука.
    var videoDuration by remember { mutableStateOf(0L) }
    var trim by remember { mutableStateOf(0f..1f) }
    var mute by remember { mutableStateOf(false) }
    var videoCropRect by remember { mutableStateOf<Rect?>(null) } // null — весь кадр
    var videoLock by remember { mutableStateOf<Float?>(null) } // null — свободная рамка
    var videoPreviewAt by remember { mutableStateOf(0f) } // положение превью в долях длительности
    var videoQuality by remember { mutableStateOf(VideoQuality.ORIGINAL) }
    var videoSize by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // GIF: те же обрезка и рамка, что у видео, плюс скорость, «наоборот» и размер.
    val isGif = pending.kind == PendingKind.GIF
    val isClip = pending.kind == PendingKind.VIDEO || isGif
    var gifSpeed by remember { mutableStateOf(GifSpeed.NORMAL) }
    var gifReverse by remember { mutableStateOf(false) }
    var gifSize by remember { mutableStateOf<GifSize?>(null) } // null — исходный
    LaunchedEffect(pending.path) {
        if (pending.kind == PendingKind.VIDEO) {
            videoDuration = videoDurationMs(pending.path)
            videoSize = videoDisplaySize(pending.path)
        } else if (isGif) {
            // Статичный GIF (одна картинка) не редактируется: ползунок не покажется.
            gifInfo(pending.path)?.let { videoDuration = it.durationMs; videoSize = it.width to it.height }
        }
    }
    val videoCrop = videoCropRect?.takeIf { it != FullCrop }
    val videoEdited = (pending.kind == PendingKind.VIDEO &&
        (trim != 0f..1f || mute || videoCrop != null || videoQuality != VideoQuality.ORIGINAL)) ||
        (isGif && videoDuration > 0L &&
            (trim != 0f..1f || videoCrop != null || gifSpeed != GifSpeed.NORMAL || gifReverse || gifSize != null))
    var ratioLock by remember { mutableStateOf<Float?>(null) }
    var busy by remember { mutableStateOf(false) }
    val editable = pending.kind == PendingKind.PHOTO

    // Экспорт правок и отправка; effectId 0 — без эффекта.
    val sendNow: (Long) -> Unit = { effectId ->
        busy = true
        scope.launch {
            val out = when {
                editable -> withContext(Dispatchers.IO) { exportEdited(pending.path, turns, mirror, crop, adjust, strokes, texts, curves) }
                videoEdited && isGif -> exportGif(
                    pending.path,
                    (trim.start * videoDuration).toLong(), (trim.endInclusive * videoDuration).toLong(),
                    videoCrop, gifSpeed.k, gifReverse, gifSize?.side ?: 4096,
                ) ?: pending.path
                videoEdited -> exportVideo(
                    context, pending.path,
                    (trim.start * videoDuration).toLong(), (trim.endInclusive * videoDuration).toLong(), mute,
                    crop = videoCrop, size = videoSize, quality = videoQuality,
                ) ?: pending.path
                else -> pending.path
            }
            if (effectId != 0L) onSendWithEffect(out, caption.trim(), effectId) else onSend(out, caption.trim())
        }
    }
    if (effectDialog && effectPicker != null) {
        MessageEffectDialog(
            loadEffects = effectPicker.load,
            loadPremium = effectPicker.premium,
            onDismiss = { effectDialog = false },
            onPick = { id -> effectDialog = false; sendNow(id) },
        )
    }

    // Исходник (с учётом EXIF) для превью; полноразмерный декодируется только при экспорте.
    val source by produceState<Bitmap?>(null, pending.path) {
        value = withContext(Dispatchers.IO) {
            when (pending.kind) {
                PendingKind.VIDEO -> runCatching {
                    MediaMetadataRetriever().run {
                        try {
                            setDataSource(pending.path)
                            getFrameAtTime(0)
                        } finally {
                            release()
                        }
                    }
                }.getOrNull()
                else -> loadOriented(pending.path, PreviewMaxSide)
            }
        }
    }
    // Превью видео: кадр в выбранном месте (последняя сдвинутая граница обрезки); пока грузится — прежний кадр.
    val videoFrame by produceState<Bitmap?>(null, pending.path, videoPreviewAt, videoDuration) {
        if (isClip && videoDuration > 0L) {
            kotlinx.coroutines.delay(150) // не дёргать декодер на каждый пиксель движения ползунка
            val t = (videoPreviewAt * videoDuration).toLong()
            value = (if (isGif) gifFrameAt(pending.path, t) else videoFrameAt(pending.path, t)) ?: value
        }
    }
    val shownBase = remember(source, videoFrame, turns, mirror) { (videoFrame ?: source)?.rotated(turns)?.mirrored(mirror) }
    // Кривые в превью считаются на уменьшенной копии (до 1024 px), в экспорте — на полноразмерной.
    val curvedPreview by produceState<Bitmap?>(null, shownBase, curves) {
        value = if (curves.isIdentity) null else shownBase?.let { b -> withContext(Dispatchers.Default) { curves.applyTo(b.fitSide(1024)) } }
    }
    val shown = if (curves.isIdentity) shownBase else (curvedPreview ?: shownBase)
    // Размытая копия для мазков-размытия: считается один раз на картинку.
    val blurredCopy = remember(shown, editable) { if (editable) shown?.let { makeBlurred(it) } else null }
    val androidFilter = remember(adjust) { if (adjust.isIdentity) null else android.graphics.ColorMatrixColorFilter(adjust.matrix()) }

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            Modifier.fillMaxSize().background(Color.Black).systemBarsPadding().imePadding(),
        ) {
            // Верхняя панель.
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss, enabled = !busy) {
                    Icon(Icons.Filled.Close, tr("Закрыть"), tint = Color.White)
                }
                Row(
                    Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                if (editable) {
                    IconButton(onClick = { turns = (turns + 1) % 4; crop = FullCrop }, enabled = !busy && !hasOverlays) {
                        Icon(Icons.Filled.RotateRight, tr("Повернуть"), tint = Color.White)
                    }
                    IconButton(onClick = { mirror = !mirror }, enabled = !busy && !hasOverlays) {
                        Icon(Icons.Filled.Flip, tr("Отразить"), tint = if (mirror) MaterialTheme.colorScheme.primary else Color.White)
                    }
                    fun modeButton(m: EditMode) { mode = if (mode == m) EditMode.NONE else m }
                    IconButton(onClick = { modeButton(EditMode.CROP) }, enabled = !busy) {
                        Icon(Icons.Filled.Crop, tr("Обрезать"), tint = if (mode == EditMode.CROP) MaterialTheme.colorScheme.primary else Color.White)
                    }
                    IconButton(onClick = { modeButton(EditMode.DRAW) }, enabled = !busy) {
                        Icon(Icons.Filled.Brush, tr("Рисовать"), tint = if (mode == EditMode.DRAW) MaterialTheme.colorScheme.primary else Color.White)
                    }
                    IconButton(onClick = { modeButton(EditMode.TEXT) }, enabled = !busy) {
                        Icon(Icons.Filled.TextFields, tr("Текст"), tint = if (mode == EditMode.TEXT) MaterialTheme.colorScheme.primary else Color.White)
                    }
                    IconButton(onClick = { modeButton(EditMode.STICKER) }, enabled = !busy) {
                        Icon(Icons.Filled.EmojiEmotions, tr("Наклейки"), tint = if (mode == EditMode.STICKER) MaterialTheme.colorScheme.primary else Color.White)
                    }
                    IconButton(onClick = { modeButton(EditMode.BLUR) }, enabled = !busy) {
                        Icon(Icons.Filled.BlurOn, tr("Размытие"), tint = if (mode == EditMode.BLUR) MaterialTheme.colorScheme.primary else Color.White)
                    }
                    IconButton(onClick = { modeButton(EditMode.ERASE) }, enabled = !busy && hasOverlays) {
                        Icon(Icons.Filled.CleaningServices, tr("Ластик"), tint = if (mode == EditMode.ERASE) MaterialTheme.colorScheme.primary else Color.White)
                    }
                    IconButton(onClick = { modeButton(EditMode.FILTER) }, enabled = !busy) {
                        Icon(Icons.Filled.Tune, tr("Фильтры"), tint = if (mode == EditMode.FILTER) MaterialTheme.colorScheme.primary else Color.White)
                    }
                    IconButton(onClick = { modeButton(EditMode.CURVES) }, enabled = !busy) {
                        Icon(Icons.Filled.ShowChart, tr("Кривые"), tint = if (mode == EditMode.CURVES) MaterialTheme.colorScheme.primary else Color.White)
                    }
                    IconButton(
                        onClick = {
                            turns = 0; crop = FullCrop; ratioLock = null; mirror = false
                            adjust = Adjust(); curves = Curves(); strokes = emptyList(); texts = emptyList()
                        },
                        enabled = !busy && photoEdited,
                    ) { Icon(Icons.Filled.Refresh, tr("Сбросить"), tint = Color.White) }
                }
                }
            }

            // Область превью.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val bmp = shown
                if (bmp != null) {
                    val density = LocalDensity.current
                    val scale = min(constraints.maxWidth / bmp.width.toFloat(), constraints.maxHeight / bmp.height.toFloat())
                    val w = bmp.width * scale
                    val h = bmp.height * scale
                    Box(Modifier.size(with(density) { w.toDp() }, with(density) { h.toDp() })) {
                        Image(
                            bmp.asImageBitmap(), null,
                            Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds,
                            colorFilter = if (editable && !adjust.isIdentity) ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(adjust.matrix().array)) else null,
                        )
                        if (editable) {
                            EditOverlay(
                                mode = mode, strokes = strokes, texts = texts,
                                brushColor = brushColor, brushWidth = brushWidth,
                                onStrokes = { strokes = it }, onTexts = { texts = it },
                                onAddTextAt = { newTextAt = it },
                                modifier = Modifier.fillMaxSize(),
                                blurred = blurredCopy,
                                filter = androidFilter,
                            )
                        }
                        if (isClip && videoCropRect != null) {
                            // Кадр видео: рамку можно двигать и тянуть за углы; вне рамки — затемнение.
                            CropOverlay(
                                crop = videoCropRect!!,
                                aspect = bmp.width.toFloat() / bmp.height,
                                lock = videoLock,
                                onChange = { if (!busy) videoCropRect = it },
                            )
                        }
                        if (editable && cropMode) {
                            CropOverlay(
                                crop = crop,
                                aspect = bmp.width.toFloat() / bmp.height,
                                lock = ratioLock,
                                onChange = { crop = it },
                            )
                        } else if (editable && crop != FullCrop) {
                            // Вне режима обрезки показываем затемнение вокруг выбранной области.
                            Canvas(Modifier.fillMaxSize()) { drawDim(crop) }
                        }
                    }
                }
            }

            // Пропорции для обрезки.
            if (editable && cropMode) {
                Row(
                    Modifier.fillMaxWidth().motionBlurHorizontal().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val presets = listOf<Pair<String, Float?>>(
                        "Свободно" to null, "1:1" to 1f, "4:3" to 4f / 3, "3:4" to 3f / 4,
                        "16:9" to 16f / 9, "9:16" to 9f / 16,
                    )
                    presets.forEach { (label, r) ->
                        FilterChip(
                            colors = selectionChipColors(),
                            selected = ratioLock == r,
                            onClick = {
                                ratioLock = r
                                val b = shown
                                if (r != null && b != null) crop = centeredCrop(r, b.width.toFloat() / b.height)
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }

            if (editable && mode == EditMode.DRAW) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(Color.White, Color.Black, Color(0xFFFF3B30), Color(0xFFFF9500), Color(0xFFFFCC00), Color(0xFF34C759), Color(0xFF007AFF), Color(0xFFAF52DE))
                        .forEach { c ->
                            Box(
                                Modifier.size(if (c == brushColor) 32.dp else 26.dp).background(c, CircleShape).clickable { brushColor = c },
                            )
                        }
                    Spacer(Modifier.weight(1f))
                    listOf(0.006f, 0.012f, 0.024f).forEach { w ->
                        FilterChip(colors = selectionChipColors(), selected = brushWidth == w, onClick = { brushWidth = w }, label = { Text(if (w < 0.01f) "•" else if (w < 0.02f) "●" else "⬤") })
                    }
                    IconButton(onClick = { val i = strokes.indexOfLast { !it.blur }; if (i >= 0) strokes = strokes.filterIndexed { j, _ -> j != i } }, enabled = strokes.any { !it.blur }) {
                        Icon(Icons.Filled.Undo, tr("Отменить"), tint = Color.White)
                    }
                }
            }
            if (editable && mode == EditMode.TEXT) {
                // Размер, шрифт и цвет меняют последнюю добавленную подпись и становятся настройкой для новых.
                fun editLastText(change: (OverlayText) -> OverlayText) {
                    val i = texts.indexOfLast { !it.sticker }
                    if (i >= 0) texts = texts.toMutableList().also { it[i] = change(it[i]) }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Нажмите на фото, чтобы добавить текст; перетащите, чтобы переместить", color = Color.White.copy(alpha = 0.8f), modifier = Modifier.weight(1f))
                        IconButton(onClick = { val i = texts.indexOfLast { !it.sticker }; if (i >= 0) texts = texts.filterIndexed { j, _ -> j != i } }, enabled = texts.any { !it.sticker }) {
                            Icon(Icons.Filled.Undo, tr("Отменить"), tint = Color.White)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Размер", color = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(width = 110.dp, height = 24.dp))
                        Slider(
                            value = textSize, valueRange = 0.03f..0.2f,
                            onValueChange = { v -> textSize = v; editLastText { it.copy(size = v) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextFont.entries.forEach { f ->
                            FilterChip(colors = selectionChipColors(), selected = textFont == f, onClick = { textFont = f; editLastText { it.copy(font = f) } }, label = { Text(f.label) })
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(Color.White, Color.Black, Color(0xFFFF3B30), Color(0xFFFF9500), Color(0xFFFFCC00), Color(0xFF34C759), Color(0xFF007AFF), Color(0xFFAF52DE))
                            .forEach { c ->
                                Box(
                                    Modifier.size(if (c == brushColor) 32.dp else 26.dp).background(c, CircleShape)
                                        .clickable { brushColor = c; editLastText { it.copy(color = c) } },
                                )
                            }
                    }
                }
            }
            if (editable && mode == EditMode.BLUR) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Проведите пальцем по тому, что надо скрыть", color = Color.White.copy(alpha = 0.8f), modifier = Modifier.weight(1f))
                    listOf(0.006f, 0.012f, 0.024f).forEach { w ->
                        FilterChip(colors = selectionChipColors(), selected = brushWidth == w, onClick = { brushWidth = w }, label = { Text(if (w < 0.01f) "•" else if (w < 0.02f) "●" else "⬤") })
                    }
                    IconButton(onClick = { val i = strokes.indexOfLast { it.blur }; if (i >= 0) strokes = strokes.filterIndexed { j, _ -> j != i } }, enabled = strokes.any { it.blur }) {
                        Icon(Icons.Filled.Undo, tr("Отменить"), tint = Color.White)
                    }
                }
            }
            if (editable && mode == EditMode.ERASE) {
                Text(
                    "Ластик убирает мазок, размытие, подпись или наклейку целиком — проведите пальцем или нажмите на них",
                    color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
            if (editable && mode == EditMode.STICKER) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                        StickerEmoji.forEach { e ->
                            Text(
                                e,
                                fontSize = androidx.compose.ui.unit.TextUnit(30f, androidx.compose.ui.unit.TextUnitType.Sp),
                                modifier = Modifier.clickable {
                                    texts = texts + OverlayText(e, Offset(0.5f, 0.5f), Color.White, stickerSize, sticker = true)
                                }.padding(6.dp),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Размер", color = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(width = 110.dp, height = 24.dp))
                        Slider(
                            value = stickerSize, valueRange = 0.06f..0.4f,
                            onValueChange = { v ->
                                stickerSize = v
                                // Меняем размер последней добавленной наклейки.
                                val i = texts.indexOfLast { it.sticker }
                                if (i >= 0) texts = texts.toMutableList().also { it[i] = it[i].copy(size = v) }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { val i = texts.indexOfLast { it.sticker }; if (i >= 0) texts = texts.filterIndexed { j, _ -> j != i } }, enabled = texts.any { it.sticker }) {
                            Icon(Icons.Filled.Undo, tr("Отменить"), tint = Color.White)
                        }
                    }
                    Text("Нажмите на эмодзи, чтобы добавить; перетащите на фото, чтобы переместить", color = Color.White.copy(alpha = 0.6f))
                }
            }
            if (editable && mode == EditMode.CURVES) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CurveEditor(
                        ys = curves.channel(curveChannel), color = curveChannel.color,
                        onChange = { curves = curves.with(curveChannel, it) },
                        modifier = Modifier.size(170.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CurveChannel.entries.forEach { c ->
                            FilterChip(colors = selectionChipColors(), selected = curveChannel == c, onClick = { curveChannel = c }, label = { Text(c.label) })
                        }
                        TextButton(
                            onClick = { curves = curves.with(curveChannel, Curves().channel(curveChannel)) },
                            enabled = curves.channel(curveChannel) != Curves().channel(curveChannel),
                        ) { Text("Сбросить кривую") }
                    }
                }
            }
            if (editable && mode == EditMode.FILTER) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterPreset.entries.forEach { p ->
                            FilterChip(colors = selectionChipColors(), selected = adjust.preset == p, onClick = { adjust = adjust.copy(preset = p) }, label = { Text(p.label) })
                        }
                    }
                    Column(Modifier.fillMaxWidth().heightIn(max = 200.dp).verticalScroll(rememberScrollState())) {
                        AdjustSlider("Экспозиция", adjust.exposure) { adjust = adjust.copy(exposure = it) }
                        AdjustSlider("Яркость", adjust.brightness) { adjust = adjust.copy(brightness = it) }
                        AdjustSlider("Контраст", adjust.contrast) { adjust = adjust.copy(contrast = it) }
                        AdjustSlider("Насыщенность", adjust.saturation) { adjust = adjust.copy(saturation = it) }
                        AdjustSlider("Температура", adjust.warmth) { adjust = adjust.copy(warmth = it) }
                        AdjustSlider("Оттенок", adjust.tint) { adjust = adjust.copy(tint = it) }
                        AdjustSlider("Выцветание", adjust.fade, 0f..1f) { adjust = adjust.copy(fade = it) }
                    }
                }
            }
            if (isClip && videoDuration > 0L) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    RangeSlider(value = trim, onValueChange = { v ->
                        if (!busy && (v.endInclusive - v.start) * videoDuration >= (if (isGif) 200f else 1000f)) {
                            // Превью — там, где сдвинули границу.
                            videoPreviewAt = if (v.start != trim.start) v.start else (v.endInclusive - 0.01f).coerceAtLeast(v.start)
                            trim = v
                        }
                    }, enabled = !busy)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${fmtMs((trim.start * videoDuration).toLong())} – ${fmtMs((trim.endInclusive * videoDuration).toLong())}",
                            color = Color.White.copy(alpha = 0.8f), modifier = Modifier.weight(1f),
                        )
                        if (!isGif) {
                            IconButton(onClick = { mute = !mute }, enabled = !busy) {
                                Icon(if (mute) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp, tr("Звук"), tint = if (mute) MaterialTheme.colorScheme.primary else Color.White)
                            }
                        }
                    }
                    if (videoSize != null) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                colors = selectionChipColors(),
                                selected = videoCropRect == null,
                                onClick = { if (!busy) { videoCropRect = null; videoLock = null } },
                                label = { Text("Кадр: весь") },
                            )
                            FilterChip(
                                colors = selectionChipColors(),
                                selected = videoCropRect != null && videoLock == null,
                                onClick = { if (!busy) { videoLock = null; if (videoCropRect == null) videoCropRect = Rect(0.1f, 0.1f, 0.9f, 0.9f) } },
                                label = { Text("Свободно") },
                            )
                            listOf<Pair<String, Float>>(
                                "1:1" to 1f, "4:3" to 4f / 3, "3:4" to 3f / 4, "16:9" to 16f / 9, "9:16" to 9f / 16,
                            ).forEach { (label, r) ->
                                FilterChip(
                                    colors = selectionChipColors(),
                                    selected = videoLock == r && videoCropRect != null,
                                    onClick = {
                                        val sz = videoSize
                                        if (!busy && sz != null) {
                                            videoLock = r
                                            videoCropRect = centeredCrop(r, sz.first.toFloat() / sz.second)
                                        }
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                        if (isGif) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GifSpeed.entries.forEach { sp ->
                                    FilterChip(colors = selectionChipColors(), selected = gifSpeed == sp, onClick = { if (!busy) gifSpeed = sp }, label = { Text("Скорость ${sp.label}") })
                                }
                                FilterChip(colors = selectionChipColors(), selected = gifReverse, onClick = { if (!busy) gifReverse = !gifReverse }, label = { Text("Наоборот") })
                            }
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(colors = selectionChipColors(), selected = gifSize == null, onClick = { if (!busy) gifSize = null }, label = { Text("Размер: исходный") })
                                GifSize.entries.sortedByDescending { it.side }.forEach { gs ->
                                    FilterChip(colors = selectionChipColors(), selected = gifSize == gs, onClick = { if (!busy) gifSize = gs }, label = { Text("до ${gs.label} px") })
                                }
                            }
                        } else {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VideoQuality.entries.forEach { q ->
                                    FilterChip(colors = selectionChipColors(), selected = videoQuality == q, onClick = { if (!busy) videoQuality = q }, label = { Text(if (q == VideoQuality.ORIGINAL) "Качество: исходное" else q.label) })
                                }
                            }
                        }
                    }
                }
            }

            // Подпись и отправка.
            Row(
                Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextField(
                    value = caption,
                    onValueChange = { caption = it.take(MaxCaption) },
                    placeholder = { Text("Добавить подпись…") },
                    maxLines = 5,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                )
                Box(
                    Modifier
                        .size(52.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .combinedClickable(
                            enabled = !busy && (source != null || !editable),
                            onLongClick = if (effectPicker != null) ({ effectDialog = true }) else null,
                        ) { sendNow(0L) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, tr("Отправить"), tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
            newTextAt?.let { at ->
                var value by remember { mutableStateOf("") }
                AlertDialog(
                    onDismissRequest = { newTextAt = null },
                    title = { Text("Текст") },
                    text = { TextField(value = value, onValueChange = { value = it.take(60) }, singleLine = true) },
                    confirmButton = {
                        TextButton(
                            enabled = value.isNotBlank(),
                            onClick = {
                                texts = texts + OverlayText(value.trim(), at, brushColor, textSize, font = textFont)
                                newTextAt = null
                            },
                        ) { Text("Добавить") }
                    },
                    dismissButton = { TextButton(onClick = { newTextAt = null }) { Text("Отмена") } },
                )
            }
        }
    }
}

/** Рамка обрезки: тянем углы или двигаем всю область. */
@Composable
private fun CropOverlay(crop: Rect, aspect: Float, lock: Float?, onChange: (Rect) -> Unit) {
    val density = LocalDensity.current
    val grab = with(density) { 36.dp.toPx() }
    var active by remember { mutableStateOf(Handle.NONE) }
    val cur by rememberUpdatedState(crop)
    val accent = MaterialTheme.colorScheme.primary

    Canvas(
        Modifier
            .fillMaxSize()
            .pointerInput(aspect, lock) {
                detectDragGestures(
                    onDragStart = { p ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val r = cur
                        fun near(cx: Float, cy: Float) = abs(p.x - cx * w) < grab && abs(p.y - cy * h) < grab
                        active = when {
                            near(r.left, r.top) -> Handle.TL
                            near(r.right, r.top) -> Handle.TR
                            near(r.left, r.bottom) -> Handle.BL
                            near(r.right, r.bottom) -> Handle.BR
                            p.x in r.left * w..r.right * w && p.y in r.top * h..r.bottom * h -> Handle.MOVE
                            else -> Handle.NONE
                        }
                    },
                    onDragEnd = { active = Handle.NONE },
                    onDragCancel = { active = Handle.NONE },
                ) { change, drag ->
                    change.consume()
                    val dx = drag.x / size.width
                    val dy = drag.y / size.height
                    onChange(applyDrag(cur, active, dx, dy, lock, aspect))
                }
            },
    ) {
        drawDim(crop)
        val tl = Offset(crop.left * size.width, crop.top * size.height)
        val sz = Size(crop.width * size.width, crop.height * size.height)
        drawRect(Color.White, tl, sz, style = Stroke(2f))
        // Сетка 3×3.
        for (i in 1..2) {
            val x = tl.x + sz.width * i / 3
            val y = tl.y + sz.height * i / 3
            drawLine(Color.White.copy(alpha = 0.4f), Offset(x, tl.y), Offset(x, tl.y + sz.height), 1f)
            drawLine(Color.White.copy(alpha = 0.4f), Offset(tl.x, y), Offset(tl.x + sz.width, y), 1f)
        }
        listOf(
            tl, Offset(tl.x + sz.width, tl.y), Offset(tl.x, tl.y + sz.height), Offset(tl.x + sz.width, tl.y + sz.height),
        ).forEach { drawCircle(accent, 11f, it); drawCircle(Color.White, 11f, it, style = Stroke(2f)) }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDim(crop: Rect) {
    val dim = Color.Black.copy(alpha = 0.6f)
    val l = crop.left * size.width
    val t = crop.top * size.height
    val r = crop.right * size.width
    val b = crop.bottom * size.height
    drawRect(dim, Offset.Zero, Size(size.width, t))
    drawRect(dim, Offset(0f, b), Size(size.width, size.height - b))
    drawRect(dim, Offset(0f, t), Size(l, b - t))
    drawRect(dim, Offset(r, t), Size(size.width - r, b - t))
}

/** Максимальная центрированная область с пропорцией [ratio] (ширина/высота в пикселях). */
private fun centeredCrop(ratio: Float, imageAspect: Float): Rect {
    // В нормализованных координатах: nw/nh = ratio / imageAspect.
    val k = ratio / imageAspect
    val (nw, nh) = if (k >= 1f) 1f to 1f / k else k to 1f
    return Rect((1f - nw) / 2, (1f - nh) / 2, (1f + nw) / 2, (1f + nh) / 2)
}

private fun applyDrag(r: Rect, handle: Handle, dx: Float, dy: Float, lock: Float?, aspect: Float): Rect {
    if (handle == Handle.NONE) return r
    if (handle == Handle.MOVE) {
        val mx = dx.coerceIn(-r.left, 1f - r.right)
        val my = dy.coerceIn(-r.top, 1f - r.bottom)
        return r.translate(mx, my)
    }
    var l = r.left
    var t = r.top
    var rr = r.right
    var b = r.bottom
    when (handle) {
        Handle.TL -> { l += dx; t += dy }
        Handle.TR -> { rr += dx; t += dy }
        Handle.BL -> { l += dx; b += dy }
        Handle.BR -> { rr += dx; b += dy }
        else -> Unit
    }
    l = l.coerceIn(0f, rr - MinCrop)
    rr = rr.coerceIn(l + MinCrop, 1f)
    t = t.coerceIn(0f, b - MinCrop)
    b = b.coerceIn(t + MinCrop, 1f)
    if (lock != null) {
        // Ширина ведущая; высота выводится из пропорции, якорь — противоположный угол.
        val k = lock / aspect // nw / nh
        var nw = rr - l
        var nh = nw / k
        val anchorBottom = handle == Handle.TL || handle == Handle.TR
        val maxH = if (anchorBottom) b else 1f - t
        if (nh > maxH) { nh = maxH; nw = nh * k }
        val anchorRight = handle == Handle.TL || handle == Handle.BL
        if (anchorRight) l = rr - nw else rr = l + nw
        if (anchorBottom) t = b - nh else b = t + nh
        if (l < 0f || rr > 1f || t < 0f || b > 1f) return r
    }
    return Rect(l, t, rr, b)
}

private fun Bitmap.rotated(turns: Int): Bitmap {
    if (turns % 4 == 0) return this
    val m = Matrix().apply { postRotate(90f * (turns % 4)) }
    return Bitmap.createBitmap(this, 0, 0, width, height, m, true)
}

/** Декодирует картинку с уменьшением до [maxSide] и применяет EXIF-ориентацию. */
internal fun loadOriented(path: String, maxSide: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
    val bmp = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
    val m = Matrix()
    when (runCatching { ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> { m.postRotate(90f); m.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_TRANSVERSE -> { m.postRotate(270f); m.postScale(-1f, 1f) }
    }
    return if (m.isIdentity) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
}

@Composable
private fun AdjustSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float> = -1f..1f, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(width = 110.dp, height = 24.dp))
        Slider(value = value, onValueChange = onChange, valueRange = range, modifier = Modifier.weight(1f))
    }
}

private fun fmtMs(ms: Long): String {
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}

/** Применяет поворот, отражение, цвет, рисунок, текст и кадрирование к полноразмерной картинке. Без правок возвращает исходный путь. */
private fun exportEdited(
    path: String, turns: Int, mirror: Boolean, crop: Rect,
    adjust: Adjust, strokes: List<BrushStroke>, texts: List<OverlayText>, curves: Curves,
): String {
    if (turns % 4 == 0 && !mirror && crop == FullCrop && adjust.isIdentity && curves.isIdentity && strokes.isEmpty() && texts.isEmpty()) return path
    return runCatching {
        val base = loadOriented(path, ExportMaxSide) ?: return path
        val rot = renderEdits(base.rotated(turns).mirrored(mirror), adjust, strokes, texts, curves)
        val x = (crop.left * rot.width).toInt().coerceIn(0, rot.width - 1)
        val y = (crop.top * rot.height).toInt().coerceIn(0, rot.height - 1)
        val w = (crop.width * rot.width).toInt().coerceIn(1, rot.width - x)
        val h = (crop.height * rot.height).toInt().coerceIn(1, rot.height - y)
        val out = Bitmap.createBitmap(rot, x, y, w, h)
        val file = File(File(path).parentFile, "edited_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        file.absolutePath
    }.getOrDefault(path)
}

/** Уменьшенная копия с большей стороной не больше [max] px (для превью кривых). */
private fun Bitmap.fitSide(max: Int): Bitmap {
    val side = maxOf(width, height)
    if (side <= max) return this
    val k = max / side.toFloat()
    return Bitmap.createScaledBitmap(this, (width * k).toInt().coerceAtLeast(1), (height * k).toInt().coerceAtLeast(1), true)
}
