@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package app.yougram.feature.stories.ui

import android.content.Context
import android.graphics.*
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.*
import androidx.media3.transformer.*
import app.yougram.core.i18n.tr
import app.yougram.feature.chat.ui.Adjust
import app.yougram.feature.chat.ui.BrushStroke
import app.yougram.feature.chat.ui.OverlayText
import app.yougram.feature.chat.ui.drawOverlays
import app.yougram.feature.chat.ui.videoDisplaySize
import app.yougram.feature.chat.ui.videoDurationMs
import app.yougram.feature.chat.ui.videoFrameAt
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt
import kotlinx.coroutines.*

internal const val WIDTH = 720
internal const val HEIGHT = 1280
private const val DAY = 86_400_000L
internal class StoryMediaException(message: String) : IllegalArgumentException(message)
internal fun storyDurationAllowed(ms: Long) = ms in 1..60_000L

internal data class PreparedMedia(
    val path: String, val isVideo: Boolean, val durationMs: Long,
    val width: Int, val height: Int, val top: Int, val bottom: Int,
)
internal data class StoryEdits(
    val crop: StoryCrop = StoryCrop(), val turns: Int = 0, val mirror: Boolean = false,
    val startMs: Long = 0, val endMs: Long = 0, val coverMs: Long = 0,
    val muted: Boolean = false, val soundtrack: String? = null, val musicStart: Long = 0,
    val adjust: Adjust = Adjust(), val strokes: List<BrushStroke> = emptyList(),
    val texts: List<OverlayText> = emptyList(), val link: String = "",
    val recipients: List<Long> = emptyList(),
) {
    val duration get() = endMs - startMs
    fun trim(start: Long, end: Long, total: Long): StoryEdits {
        val min = minOf(total, 500L)
        val a = start.coerceIn(0, total - min)
        val b = end.coerceIn(a + min, minOf(total, a + 60_000L))
        return copy(startMs = a, endMs = b, coverMs = coverMs.coerceIn(a, b - 1))
    }
}
internal fun PreparedMedia.initialEdits() = StoryEdits(endMs = if (isVideo) minOf(durationMs, 60_000) else 10_000)
internal data class StoryFrame(val w: Float, val h: Float, val x: Float, val y: Float) {
    val fillZoom get() = maxOf(1f / w, 1f / h).coerceIn(1f, 4f)
}
internal fun PreparedMedia.frame(edits: StoryEdits): StoryFrame {
    val ratio = if (edits.turns % 2 == 0) width.toFloat() / height else height.toFloat() / width
    val scale = ratio * HEIGHT / WIDTH
    return with(edits.crop) { StoryFrame(minOf(1f, scale) * zoom, minOf(1f, 1f / scale) * zoom, .5f + x, .5f + y) }
}
// Limit each axis separately. A landscape clip can already fit vertically at 2x.
internal fun PreparedMedia.panZoom(edit: StoryEdits, scale: Float, dx: Float, dy: Float): StoryCrop {
    val crop = edit.crop.move(scale, dx, dy)
    val frame = frame(edit.copy(crop = crop))
    val horizontal = ((frame.w - 1f) / 2f).coerceAtLeast(0f)
    val vertical = ((frame.h - 1f) / 2f).coerceAtLeast(0f)
    return crop.copy(x = crop.x.coerceIn(-horizontal, horizontal), y = crop.y.coerceIn(-vertical, vertical))
}

internal fun storyPhotoSize(w: Int, h: Int): Pair<Int, Int> {
    require(w > 0 && h > 0)
    val ratio = minOf(WIDTH.toDouble() / w, HEIGHT.toDouble() / h)
    return (w * ratio).roundToInt().coerceIn(1, WIDTH) to (h * ratio).roundToInt().coerceIn(1, HEIGHT)
}

// Fractions of the 9:16 frame, independent of screen size and keyboard insets.
internal data class StoryCrop(val zoom: Float = 1f, val x: Float = 0f, val y: Float = 0f) {
    fun move(factor: Float, dx: Float, dy: Float): StoryCrop {
        val scale = (zoom * factor).coerceIn(1f, 4f)
        val edge = (scale - 1f) / 2f
        return StoryCrop(scale, (x + dx).coerceIn(-edge, edge), (y + dy).coerceIn(-edge, edge))
    }
}

private fun Bitmap.edgeColor(top: Boolean): Int {
    var red = 0
    var green = 0
    var blue = 0
    for (i in 0 until 16) {
        val px = getPixel(i * width / 16, if (top) height / 10 else height - 1 - height / 10)
        red += android.graphics.Color.red(px)
        green += android.graphics.Color.green(px)
        blue += android.graphics.Color.blue(px)
    }
    return android.graphics.Color.rgb(red / 20, green / 20, blue / 20)
}

private fun Context.storyFile(suffix: String): File {
    val dir = File(cacheDir, "story_uploads").apply { mkdirs() }
    return File(dir, "${UUID.randomUUID()}.$suffix")
}

internal suspend fun importStoryFile(ctx: Context, uri: Uri, audio: Boolean): File = withContext(Dispatchers.IO) {
    val target = ctx.storyFile(if (audio) "audio" else "mp4")
    try {
        val limit = minOf(if (audio) 64L shl 20 else 512L shl 20, target.parentFile!!.usableSpace - (120L shl 20))
        requireNotNull(ctx.contentResolver.openInputStream(uri)).use { input ->
            target.outputStream().use { out ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    ensureActive()
                    val n = input.read(buffer)
                    if (n < 0) break
                    total += n
                    if (total > limit) throw StoryMediaException(tr("Файл слишком большой или на устройстве мало места"))
                    out.write(buffer, 0, n)
                }
            }
        }
        target
    } catch (e: Throwable) { target.delete(); throw e }
}

internal suspend fun prepareStory(context: Context, uri: Uri): PreparedMedia = withContext(Dispatchers.IO) {
    val type = context.contentResolver.getType(uri).orEmpty()
    val video = type.startsWith("video/")
    if (!video && !type.startsWith("image/")) throw StoryMediaException(tr("Выберите фотографию или видео"))
    val cutoff = System.currentTimeMillis() - DAY
    File(context.cacheDir, "story_uploads").listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }
    val target = if (video) importStoryFile(context, uri, false) else context.storyFile("jpg")
    try {
        val duration = if (video) videoDurationMs(target.path) else 0
        if (video && duration <= 0) throw StoryMediaException(tr("Не удалось прочитать видео"))
        val bitmap = if (video) videoFrameAt(target.path, 0) else
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val side = maxOf(info.size.width, info.size.height)
                if (side > 2560) decoder.setTargetSize((info.size.width * 2560L / side).toInt().coerceAtLeast(1),
                    (info.size.height * 2560L / side).toInt().coerceAtLeast(1))
            }
        requireNotNull(bitmap)
        try {
            if (!video) target.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 96, it)) }
            val dims = if (video) videoDisplaySize(target.path) else null
            ensureActive()
            PreparedMedia(target.path, video, duration, dims?.first ?: bitmap.width, dims?.second ?: bitmap.height,
                bitmap.edgeColor(true), bitmap.edgeColor(false))
        } finally { bitmap.recycle() }
    } catch (e: Throwable) { target.delete(); throw e }
}

private fun Canvas.backdrop(media: PreparedMedia) {
    drawPaint(Paint().apply {
        shader = LinearGradient(0f, 0f, 0f, HEIGHT.toFloat(), media.top, media.bottom, Shader.TileMode.CLAMP)
    })
}

internal fun Canvas.storyAnnotations(edit: StoryEdits, w: Float, h: Float) {
    drawOverlays(this, w, h, edit.strokes, edit.texts)
    if (edit.link.isNotEmpty()) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xf5ffffff.toInt() }
        drawRoundRect(.18f*w, .69f*h, .82f*w, .76f*h, .035f*h, .035f*h, p)
        p.color = 0xff225cab.toInt()
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.DEFAULT_BOLD
        p.textSize = .04f * w
        val title = Uri.parse(edit.link).host.orEmpty()
        drawText("↗  " + if (title.length > 20) title.take(19) + "…" else title,
            w/2, h*.725f - (p.ascent()+p.descent())/2, p)
    }
}

private fun renderFrame(source: PreparedMedia, edit: StoryEdits, photo: Bitmap?): Bitmap {
    val frame = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
    val d = source.frame(edit)
    val canvas = Canvas(frame)
    with(canvas) {
        backdrop(source)
        save()
        translate(d.x*WIDTH, d.y*HEIGHT)
        if (edit.mirror) scale(-1f, 1f)
        rotate(edit.turns*90f)
        val halfW = (if (edit.turns%2 == 0) d.w*WIDTH else d.h*HEIGHT) / 2
        val halfH = (if (edit.turns%2 == 0) d.h*HEIGHT else d.w*WIDTH) / 2
        val rect = RectF(-halfW, -halfH, halfW, halfH)
        if (photo != null) drawBitmap(photo, null, rect, Paint(Paint.FILTER_BITMAP_FLAG).apply {
            if (!edit.adjust.isIdentity) colorFilter = ColorMatrixColorFilter(edit.adjust.matrix())
        }) else drawRect(rect, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) })
        restore()
        storyAnnotations(edit, WIDTH.toFloat(), HEIGHT.toFloat())
    }
    return frame
}

internal data class StoryOutput(val file: File, val video: Boolean, val duration: Double, val cover: Double)

internal suspend fun exportStory(ctx: Context, input: PreparedMedia, edit: StoryEdits): StoryOutput = withContext(Dispatchers.IO) {
    val video = input.isVideo || edit.soundtrack != null
    if (video && !storyDurationAllowed(edit.duration)) throw StoryMediaException(tr("Обрежьте ролик до 60 секунд"))
    val out = ctx.storyFile(if (video) "mp4" else "jpg")
    val still = if (!input.isVideo && video) ctx.storyFile("jpg") else null
    var overlay: Bitmap? = null
    try {
        if (input.isVideo) overlay = renderFrame(input, edit, null)
        else {
            val photo = requireNotNull(BitmapFactory.decodeFile(input.path))
            val image = try { renderFrame(input, edit, photo) } finally { photo.recycle() }
            try { (still ?: out).outputStream().use { check(image.compress(Bitmap.CompressFormat.JPEG, 94, it)) } }
            finally { image.recycle() }
        }
        if (video) encodeStory(ctx, still ?: File(input.path), edit, overlay, out)
        val ms = if (video) videoDurationMs(out.path) else 0
        if (video && !storyDurationAllowed(ms)) throw StoryMediaException(tr("Сократите длительность ролика на секунду"))
        StoryOutput(out, video, ms / 1000.0, (edit.coverMs - edit.startMs).coerceIn(0, (ms - 1).coerceAtLeast(0)) / 1000.0)
    } catch (e: Throwable) { out.delete(); throw e }
    finally { overlay?.recycle(); still?.delete() }
}

private suspend fun encodeStory(ctx: Context, source: File, edit: StoryEdits, overlay: Bitmap?, output: File) =
    withContext(Dispatchers.Main.immediate) {
        val item = MediaItem.Builder().setUri(Uri.fromFile(source))
        val effects = mutableListOf<Effect>()
        if (overlay == null) item.setImageDurationMs(edit.duration)
        else {
            item.setClippingConfiguration(MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(edit.startMs).setEndPositionMs(edit.endMs).build())
            if (edit.turns != 0) effects += ScaleAndRotateTransformation.Builder().setRotationDegrees(-90f*edit.turns).build()
            effects += Presentation.createForWidthAndHeight(WIDTH, HEIGHT, Presentation.LAYOUT_SCALE_TO_FIT)
            val transform = Matrix().apply {
                setScale(if (edit.mirror) -edit.crop.zoom else edit.crop.zoom, edit.crop.zoom)
                postTranslate(edit.crop.x*2f, -edit.crop.y*2f)
            }
            effects += MatrixTransformation { transform }
            if (!edit.adjust.isIdentity) {
                val m = edit.adjust.matrix().array
                val gl = FloatArray(16)
                for (i in 0..2) {
                    for (j in 0..2) gl[j*4+i] = m[i*5+j]
                    gl[12+i] = m[i*5+4] / 255f
                }
                gl[15] = 1f
                effects += RgbMatrix { _, _ -> gl }
            }
            effects += OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(overlay)))
        }
        val main = EditedMediaItem.Builder(item.build()).setRemoveAudio(edit.muted || overlay == null)
            .setEffects(Effects(emptyList(), effects)).apply { if (overlay == null) setFrameRate(30) }.build()
        val sequences = mutableListOf(EditedMediaItemSequence.Builder(main).build())
        edit.soundtrack?.let { track ->
            val audio = MediaItem.Builder().setUri(Uri.fromFile(File(track)))
                .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs(edit.musicStart)
                    .setEndPositionMs(edit.musicStart + edit.duration).build()).build()
            sequences += EditedMediaItemSequence.Builder(EditedMediaItem.Builder(audio).setRemoveVideo(true).build())
                .setIsLooping(true).build()
        }
        val composition = Composition.Builder(sequences).build()
        suspendCancellableCoroutine<Unit> { task ->
            val encoder = Transformer.Builder(ctx).setVideoMimeType(MimeTypes.VIDEO_H264).setAudioMimeType(MimeTypes.AUDIO_AAC)
                .setEncoderFactory(DefaultEncoderFactory.Builder(ctx)
                    .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(3_000_000).build()).build())
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (task.isActive) task.resume(Unit)
                    }
                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        if (task.isActive) task.resumeWithException(exportException)
                    }
                }).build()
            encoder.start(composition, output.absolutePath)
            task.invokeOnCancellation { android.os.Handler(ctx.mainLooper).post { encoder.cancel() } }
        }
    }
