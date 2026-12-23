@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.core.ui.wallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.ScaleFactor
import androidx.core.graphics.PathParser
import androidx.graphics.shapes.toPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class DoodleDesign(
    val title: String, val base: Color, val top: Color, val bottom: Color, val side: Color, val ink: Color,
) {
    Flow("Вираж", Color(0xFF112B44), Color(0xFF006965), Color(0xFF12364B), Color(0xFF005953), Color(0xFF92FDE0)),
    Orbit("Орбита", Color(0xFF101A3A), Color(0xFF35436B), Color(0xFF372A62), Color(0xFF104775), Color(0xFFBDE1FF)),
    Shapes("Формы", Color(0xFFEDD3F5), Color(0xFFAB98F4), Color(0xFF9BBFFC), Color(0xFFFFB8DF), Color(0xFF523080)),
    Sketch("Скетч", Color(0xFFFFE9BE), Color(0xFFF9AA88), Color(0xFFF7B7B6), Color(0xFFFFD084), Color(0xFF8A341F)),
}

private fun glyph(data: String): Path = PathParser.createPathFromPathData(data)

private val spark = "M0 -12 Q1 -1 10 0 Q1 1 0 12 Q-1 1 -10 0 Q-1 -1 0 -12Z"
private val smile = "M-5 -3v2 M5 -3v2 M-5 4Q0 10 5 4"

// Keep each illustration in its own local coordinates. The packing pass normalizes
// their sizes, then strokes them in screen units so small and large motifs match.
private fun illustrations(design: DoodleDesign): List<Path> {
    val shapes = with(MaterialShapes) {
        listOf(Flower, SoftBurst, Clover4Leaf, Cookie9Sided, Puffy, Heart, Sunny, Diamond,
            Cookie6Sided, Gem, Clover8Leaf, VerySunny, Triangle, Cookie4Sided)
    }.map { polygon ->
        polygon.toPath().apply { transform(Matrix().apply { setScale(32f, 32f) }) }
    }
    fun badge(index: Int, detail: String): Path {
        val path = Path(shapes[index])
        val rect = RectF()
        path.computeBounds(rect, true)
        path.addPath(glyph(detail), rect.centerX(), rect.centerY())
        return path
    }
    val badges = listOf(badge(0, smile), badge(3, smile), badge(2, "M-3 -3L3 3 M-3 3L3 -3"),
        badge(6, "M-4 0H4 M0 -4V4"), badge(1, "M0 -3a3 3 0 1 0 .1 0"))
    val arrows = listOf(
        "M-14 3L13 -12 Q16 -13 15 -10 L6 14 Q5 16 3 14 L-2 6 L-13 5Q-16 5 -14 3Z M-2 6L9 -6 M-2 6L-2 12L2 10",
        "M-15 9C-8 9 -3 -12 3 -5C10 2 -6 9 -7 0Q-8 -10 15 -10M9 -15L15 -10L10 -5",
        "M-15 4L-4 4L-4 10Q-4 13 -1 11L13 1Q15 0 13 -2L-1 -12Q-4 -14 -4 -11V-5H-15Z",
        "M-12 8L0 -4L12 8L12 1L0 -11L-12 1Z M-8 11L0 3L8 11",
        "M-12 9V-3Q-12 -13 -3 -13H1Q11 -13 11 -3V11M4 5L11 12L18 5M-16 4L-12 9L-8 4",
        "M-13 8Q0 6 0 -6L-6 -6L4 -16L14 -6H8Q9 9 -13 8Z",
        "M-14 5L14 -14L-5 14L-6 6Z M-6 6L6 -6 M-14 12L-11 9 M-10 15L-7 12",
        "M-14 12L-5 3L0 8L14 -10 M4 -10H14V0 M-12 4L-5 -3L0 2L5 -3",
        "M-9 10L11 -10M1 -10H11V0M-4 10H-9V5M-14 4L-4 -6M-2 13L3 8",
    ).map(::glyph)
    val space = listOf(
        "M-10 0a10 10 0 1 0 20 0a10 10 0 1 0 -20 0 M-10 -1C-27 16 26 -6 9 -5 M-7 -4L-5 -6M4 5L5 4",
        "M6 -12A13 13 0 1 0 13 6A12 12 0 0 1 6 -12Z M6 -6v6M3 -3h6 M-8 3l2 3",
        "M-6 7Q-8 -6 0 -15Q8 -6 6 7Z M-6 0Q-12 4 -11 11L-5 7M6 0Q12 4 11 11L5 7M-2 9Q-2 14 0 16Q2 14 2 9 M-2 -2a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
        "M-9 -2C-8 -14 8 -14 9 -2 M-14 1C-14 -4 14 -4 14 1C14 7 -14 7 -14 1Z M-8 8L-11 12M0 8V13M8 8L11 12 M-6 1h1M0 1h1M6 1h1",
        "M0 -13L4 -5L13 -4L6 3L8 12L0 7L-8 12L-6 3L-13 -4L-4 -5Z M-5 15L-11 21 M-11 12L-17 18",
        "M1 -1C6 -7 11 4 3 7C-9 12 -14 -4 -5 -10C0 -14 9 -14 14 -9 M-1 1C-6 7 -11 -4 -3 -7C9 -12 14 4 5 10C0 14 -9 14 -14 9",
        "M-11 -7H11Q15 -7 15 -3V3Q15 7 11 7H-11Q-15 7 -15 3V-3Q-15 -7 -11 -7Z M-10 7V11M10 7V11M-8 -3H-4M-6 -5V-1M7 -3h1M10 0h1",
        "M-9 -5A9 9 0 1 1 9 -5V4Q9 12 0 12Q-9 12 -9 4Z M-7 -3Q-7 -8 -2 -8H2Q7 -8 7 -3Q7 2 2 2H-2Q-7 2 -7 -3Z M-5 -4L-3 -6 M-4 7H4",
    ).map(::glyph)
    val notes = listOf(
        "M-7 7V-9L9 -13V3M-7 -5L9 -9 M-7 7a4 3 0 1 0 -8 0a4 3 0 1 0 8 0M9 3a4 3 0 1 0 -8 0a4 3 0 1 0 8 0",
        "M-11 -5H8V2Q8 11 0 11H-3Q-11 11 -11 2Z M8 -3C17 -5 16 6 8 5 M-6 -9Q-3 -11 -6 -15M1 -9Q4 -11 1 -15",
        "M-12 -5L-11 -14L-4 -9Q0 -10 4 -9L11 -14L12 -5C20 16 -20 16 -12 -5Z M-6 -2v2M6 -2v2M-4 3Q-2 6 0 3Q2 6 4 3 M-10 1h-6M10 1h6",
        "M-12 7C-20 7 -19 -4 -12 -4C-10 -16 5 -15 7 -6C18 -8 18 7 11 7Z M-7 10L-9 14 M0 10L-2 14M7 10L5 14",
        "M-12 -7H-6L-4 -11H4L6 -7H12Q14 -7 14 -5V8Q14 10 12 10H-12Q-14 10 -14 8V-5Q-14 -7 -12 -7Z M5 1a5 5 0 1 0 -10 0a5 5 0 1 0 10 0 M9 -3h1",
        "M-10 0L-10 -5C-10 -17 10 -17 10 -5V0 M-12 0H-6V10H-12Q-16 5 -12 0Z M12 0H6V10H12Q16 5 12 0Z",
        "M-12 0C-12 -11 12 -11 12 0C12 8 3 10 -2 9L-9 13L-8 7Q-12 5 -12 0Z M-6 1h1M0 1h1M6 1h1",
        "M-10 -13H9V12H-10Z M-13 -7h6M-13 0h6M-13 7h6 M-3 -7h8M-3 -2h6",
    ).map(::glyph)
    return when (design) {
        DoodleDesign.Flow -> arrows + badges.take(2) + arrows + shapes.take(6)
        DoodleDesign.Orbit -> space + badges.take(2) + space + listOf(shapes[1], shapes[6], arrows[0])
        DoodleDesign.Shapes -> shapes + badges + badges + arrows.take(3)
        DoodleDesign.Sketch -> notes + badges.take(2) + notes + listOf(shapes[5], shapes[0], arrows[0])
    }
}

// A fixed seed keeps each backdrop stable between chat, thumbnails and app restarts.
private data class Spot(val x: Float, val y: Float, val radius: Float)

private fun drawMask(design: DoodleDesign): ImageBitmap {
    val bitmap = Bitmap.createBitmap(1080, 2220, Bitmap.Config.ALPHA_8)
    val canvas = Canvas(bitmap).apply { scale(3f, 3f) }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val motifs = illustrations(design)
    val accents = listOf(spark, spark, "M-5 0H5 M0 -5V5", "M-4 0a4 4 0 1 0 8 0a4 4 0 1 0 -8 0",
        "M-8 2 Q-4 -5 0 0 T8 -2", "M-4 5L-1 -5 M2 5L5 -5").map(::glyph)
    val random = Random(731 + design.ordinal)
    // A 48-unit cell is wider than two maximum radii plus the margin (22 + 22 + 1.7).
    // Only the adjacent cells can overlap. Pad the grid on each side to avoid edge cases.
    val columns = 380 / 48 + 3
    val rows = 760 / 48 + 3
    val occupied = Array(columns * rows) { mutableListOf<Spot>() }
    fun reserve(x: Float, y: Float, radius: Float): Boolean {
        val col = ((x + 10f) / 48f).toInt() + 1
        val row = ((y + 10f) / 48f).toInt() + 1
        for (dy in -1..1) for (dx in -1..1) {
            for (spot in occupied[(row + dy) * columns + col + dx]) {
                val d = radius + spot.radius + 1.7f
                if ((x - spot.x) * (x - spot.x) + (y - spot.y) * (y - spot.y) < d * d) return false
            }
        }
        occupied[row * columns + col].add(Spot(x, y, radius))
        return true
    }
    val bounds = RectF()
    fun pack(count: Int, attempts: Int, min: Float, max: Float, paths: List<Path>) {
        var placed = 0
        for (i in 0 until attempts) {
            if (placed >= count) break
            val radius = min + random.nextFloat() * (max - min)
            val x = random.nextFloat() * 380f - 10
            val y = random.nextFloat() * 760f - 10
            if (!reserve(x, y, radius)) continue
            placed++
            paint.alpha = random.nextInt(175, 256)
            if (paths.isEmpty()) {
                canvas.drawPoint(x, y, paint.apply { strokeWidth = radius * 2f })
                continue
            }
            val path = paths.random(random)
            path.computeBounds(bounds, true)
            val scale = radius * 1.78f / maxOf(bounds.width(), bounds.height())
            paint.strokeWidth = (if (radius < 8f) 0.68f else 0.82f) / scale
            canvas.save()
            canvas.translate(x, y)
            val angle = if (design == DoodleDesign.Flow && paths === motifs) 360 else 68
            canvas.rotate(random.nextFloat() * angle - angle / 2f)
            canvas.scale(scale, scale)
            canvas.translate(-bounds.centerX(), -bounds.centerY())
            canvas.drawPath(path, paint)
            canvas.restore()
        }
    }
    pack(65, 900, 15f, 22f, motifs)
    pack(155, 2900, 9.5f, 15.5f, motifs)
    pack(175, 3000, 3.5f, 7.5f, accents)
    pack(145, 2300, 0.7f, 1.6f, emptyList())
    return bitmap.asImageBitmap()
}

// Shared between the settings preview and chats. Four alpha-only masks use < 10 MiB.
private object DoodleMasks {
    private val cache = mutableMapOf<DoodleDesign, ImageBitmap>()

    @Synchronized
    fun load(design: DoodleDesign): ImageBitmap = cache.getOrPut(design) { drawMask(design) }
}

@Composable
internal fun DoodleWallpaper(palette: DoodleDesign, intensity: Float, modifier: Modifier, zoom: Float) {
    // Crop the cached mask independently of the gradient. Dragging the slider never repacks the motifs.
    val crop = remember(zoom) {
        object : ContentScale {
            override fun computeScaleFactor(srcSize: Size, dstSize: Size): ScaleFactor {
                val fill = maxOf(dstSize.width / srcSize.width, dstSize.height / srcSize.height)
                val scale = fill * zoom.coerceIn(1f, 2f)
                return ScaleFactor(scale, scale)
            }
        }
    }
    val mask by produceState<ImageBitmap?>(null, palette) {
        value = withContext(Dispatchers.Default) { DoodleMasks.load(palette) }
    }
    Box(modifier.drawBehind {
        drawRect(palette.base)
        fun spot(color: Color, x: Float, y: Float, radius: Float) {
            drawRect(Brush.radialGradient(
                listOf(color, color.copy(alpha = 0f)),
                Offset(size.width * x, size.height * y), size.maxDimension * radius,
            ))
        }
        spot(palette.top, 1f, 0.15f, 0.75f)
        spot(palette.side, 0f, 0.8f, 0.65f)
        spot(palette.bottom, 0.9f, 0.95f, 0.55f)
    }) {
        mask?.let {
            Image(
                bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(),
                contentScale = crop, colorFilter = ColorFilter.tint(palette.ink),
                alpha = (intensity * 1.7f).coerceIn(0.04f, 0.7f),
            )
        }
    }
}
