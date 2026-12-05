package app.yougram.feature.chat.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.Rect as AndroidRect
import androidx.compose.ui.geometry.Rect
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Максимальная сторона результата GIF: быстрее отправка и меньше память. */
internal enum class GifSize(val label: String, val side: Int) {
    S480("480", 480),
    S320("320", 320),
    S720("720", 720),
}

/** Скорость воспроизведения GIF при сохранении. */
internal enum class GifSpeed(val label: String, val k: Float) {
    SLOW("0,5×", 0.5f),
    NORMAL("1×", 1f),
    FAST("2×", 2f),
}

/** Длительность (мс) и размер GIF; null — не удалось прочитать (или GIF без анимации). */
internal data class GifInfo(val durationMs: Long, val width: Int, val height: Int)

@Suppress("DEPRECATION")
internal suspend fun gifInfo(path: String): GifInfo? = withContext(Dispatchers.IO) {
    runCatching {
        val m = Movie.decodeFile(path) ?: return@runCatching null
        if (m.width() <= 0 || m.height() <= 0 || m.duration() <= 0) null else GifInfo(m.duration().toLong(), m.width(), m.height())
    }.getOrNull()
}

/** Кадр GIF в момент [timeMs] (на прозрачном фоне); null — ошибка. */
@Suppress("DEPRECATION")
internal suspend fun gifFrameAt(path: String, timeMs: Long): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val m = Movie.decodeFile(path) ?: return@runCatching null
        val bmp = Bitmap.createBitmap(m.width(), m.height(), Bitmap.Config.ARGB_8888)
        m.setTime(timeMs.toInt().coerceIn(0, max(m.duration() - 1, 0)))
        m.draw(Canvas(bmp), 0f, 0f)
        bmp
    }.getOrNull()
}

/**
 * Пересобирает GIF: обрезка по времени, кадрирование ([crop] в долях 0..1), скорость, «туда-обратно» ([reverse])
 * и уменьшение до [maxSide]. Кадры берутся из [Movie] с шагом ≥ 50 мс (не больше 200 кадров), цвета — фиксированная
 * палитра 6×7×6 с упорядоченным сглаживанием, прозрачность — один индекс. Возвращает путь к новому файлу или null.
 */
@Suppress("DEPRECATION")
internal suspend fun exportGif(
    path: String, startMs: Long, endMs: Long, crop: Rect?, speed: Float, reverse: Boolean, maxSide: Int,
): String? = withContext(Dispatchers.Default) {
    runCatching {
        val movie = Movie.decodeFile(path) ?: return@runCatching null
        val sw = movie.width()
        val sh = movie.height()
        val dur = movie.duration()
        if (sw <= 0 || sh <= 0 || dur <= 0) return@runCatching null
        val cr = crop ?: Rect(0f, 0f, 1f, 1f)
        val cx = (cr.left * sw).toInt().coerceIn(0, sw - 1)
        val cy = (cr.top * sh).toInt().coerceIn(0, sh - 1)
        val cw = (cr.width * sw).toInt().coerceIn(1, sw - cx)
        val ch = (cr.height * sh).toInt().coerceIn(1, sh - cy)
        val k = min(1f, maxSide.toFloat() / max(cw, ch))
        val ow = (cw * k).roundToInt().coerceAtLeast(1)
        val oh = (ch * k).roundToInt().coerceAtLeast(1)

        val span = (endMs - startMs).coerceAtLeast(50L)
        val outSpan = span / speed
        val step = max(50f, outSpan / 200f) // мс на кадр в результате
        val n = ceil(outSpan / step).toInt().coerceAtLeast(1)
        val delayCs = (step / 10f).roundToInt().coerceAtLeast(2)

        val src = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
        val srcCanvas = Canvas(src)
        val dst = Bitmap.createBitmap(ow, oh, Bitmap.Config.ARGB_8888)
        val dstCanvas = Canvas(dst)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        val from = AndroidRect(cx, cy, cx + cw, cy + ch)
        val to = AndroidRect(0, 0, ow, oh)
        val pixels = IntArray(ow * oh)
        val indices = ByteArray(ow * oh)

        val out = File(File(path).parentFile, "edited_${System.currentTimeMillis()}.gif")
        out.outputStream().buffered().use { os ->
            // Заголовок, логический экран, глобальная палитра 256 цветов, бесконечный повтор.
            os.write("GIF89a".toByteArray())
            os.write(shortLe(ow)); os.write(shortLe(oh))
            os.write(0xF7); os.write(0); os.write(0)
            for (i in 0 until 256) {
                if (i < GifColors) {
                    val b = i % 6
                    val g = (i / 6) % 7
                    val r = i / 42
                    os.write(r * 255 / 5); os.write(g * 255 / 6); os.write(b * 255 / 5)
                } else {
                    os.write(0); os.write(0); os.write(0)
                }
            }
            os.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
            os.write("NETSCAPE2.0".toByteArray())
            os.write(byteArrayOf(3, 1, 0, 0, 0))

            for (i in 0 until n) {
                val idx = if (reverse) n - 1 - i else i
                val t = (startMs + (idx * step * speed).toLong()).coerceIn(0L, (dur - 1).toLong()).toInt()
                src.eraseColor(Color.TRANSPARENT)
                movie.setTime(t)
                movie.draw(srcCanvas, 0f, 0f)
                dst.eraseColor(Color.TRANSPARENT)
                dstCanvas.drawBitmap(src, from, to, paint)
                dst.getPixels(pixels, 0, ow, 0, 0, ow, oh)
                quantize(pixels, indices, ow, oh)

                // Управление графикой: метод удаления 2 (очистить), прозрачный индекс GifTransparent.
                os.write(byteArrayOf(0x21, 0xF9.toByte(), 4, 0x09))
                os.write(shortLe(delayCs))
                os.write(GifTransparent); os.write(0)
                os.write(0x2C)
                os.write(shortLe(0)); os.write(shortLe(0)); os.write(shortLe(ow)); os.write(shortLe(oh))
                os.write(0)
                os.write(8)
                writeSubBlocks(os, lzw(indices))
            }
            os.write(0x3B)
        }
        src.recycle()
        dst.recycle()
        out.absolutePath
    }.getOrNull()
}

private const val GifColors = 252
private const val GifTransparent = 255

private val Bayer4 = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

private fun shortLe(v: Int) = byteArrayOf((v and 0xFF).toByte(), ((v shr 8) and 0xFF).toByte())

/** ARGB → индекс палитры 6×7×6 с упорядоченным сглаживанием 4×4; почти прозрачные пиксели — [GifTransparent]. */
private fun quantize(pixels: IntArray, out: ByteArray, w: Int, h: Int) {
    for (y in 0 until h) {
        for (x in 0 until w) {
            val p = pixels[y * w + x]
            val a = p ushr 24
            if (a < 128) {
                out[y * w + x] = GifTransparent.toByte()
                continue
            }
            val d = Bayer4[(y and 3) * 4 + (x and 3)] / 16f - 0.5f
            val r = ((p shr 16) and 0xFF) + d * 51f
            val g = ((p shr 8) and 0xFF) + d * 42f
            val b = (p and 0xFF) + d * 51f
            val ri = (r / 51f).roundToInt().coerceIn(0, 5)
            val gi = (g / 42.5f).roundToInt().coerceIn(0, 6)
            val bi = (b / 51f).roundToInt().coerceIn(0, 5)
            out[y * w + x] = (ri * 42 + gi * 6 + bi).toByte()
        }
    }
}

/** LZW для GIF (минимальный размер кода 8). */
private fun lzw(data: ByteArray): ByteArray {
    val buf = ByteArrayOutputStream(data.size / 2 + 16)
    val clear = 256
    val eoi = 257
    var codeSize = 9
    var next = 258
    var cur = 0
    var bits = 0
    val dict = HashMap<Int, Int>(8192)
    fun emit(code: Int) {
        cur = cur or (code shl bits)
        bits += codeSize
        while (bits >= 8) {
            buf.write(cur and 0xFF)
            cur = cur ushr 8
            bits -= 8
        }
        // Размер кода растёт после записи кода, когда в словаре уже заняты все значения текущей ширины.
        if (codeSize < 12 && next >= (1 shl codeSize)) codeSize++
    }
    emit(clear)
    var prefix = data[0].toInt() and 0xFF
    for (i in 1 until data.size) {
        val c = data[i].toInt() and 0xFF
        val key = (prefix shl 8) or c
        val e = dict[key]
        if (e != null) {
            prefix = e
        } else {
            emit(prefix)
            if (next < 4096) {
                dict[key] = next++
            } else {
                emit(clear)
                dict.clear()
                next = 258
                codeSize = 9
            }
            prefix = c
        }
    }
    emit(prefix)
    emit(eoi)
    if (bits > 0) buf.write(cur and 0xFF)
    return buf.toByteArray()
}

private fun writeSubBlocks(os: java.io.OutputStream, data: ByteArray) {
    var pos = 0
    while (pos < data.size) {
        val len = min(255, data.size - pos)
        os.write(len)
        os.write(data, pos, len)
        pos += len
    }
    os.write(0)
}
