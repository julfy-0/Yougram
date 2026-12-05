package app.yougram.feature.chat.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/** Канал кривой: общая яркость или один из цветов. */
internal enum class CurveChannel(val label: String, val color: Color) {
    RGB("RGB", Color.White), R("Красный", Color(0xFFFF5A52)), G("Зелёный", Color(0xFF4CD964)), B("Синий", Color(0xFF4DA3FF)),
}

/** Узлы кривой по x = 0, 0.25, 0.5, 0.75, 1. */
private val CurveXs = floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f)
private val IdentityYs = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)

/** Тоновые кривые: у каждого канала пять узлов (значение выхода от 0 до 1), между ними — монотонный кубический сплайн. */
internal data class Curves(
    val rgb: List<Float> = IdentityYs,
    val r: List<Float> = IdentityYs,
    val g: List<Float> = IdentityYs,
    val b: List<Float> = IdentityYs,
) {
    val isIdentity get() = rgb == IdentityYs && r == IdentityYs && g == IdentityYs && b == IdentityYs

    fun channel(c: CurveChannel): List<Float> = when (c) {
        CurveChannel.RGB -> rgb
        CurveChannel.R -> r
        CurveChannel.G -> g
        CurveChannel.B -> b
    }

    fun with(c: CurveChannel, ys: List<Float>): Curves = when (c) {
        CurveChannel.RGB -> copy(rgb = ys)
        CurveChannel.R -> copy(r = ys)
        CurveChannel.G -> copy(g = ys)
        CurveChannel.B -> copy(b = ys)
    }

    /** Применяет кривые к [src] и возвращает новую картинку (при тождественных кривых — сам [src]). */
    fun applyTo(src: Bitmap): Bitmap {
        if (isIdentity) return src
        val master = curveLut(rgb)
        val lg = curveLut(g).let { l -> IntArray(256) { master[l[it]] } }
        val lb = curveLut(b).let { l -> IntArray(256) { master[l[it]] } }
        val lr = curveLut(r).let { l -> IntArray(256) { master[l[it]] } }
        val w = src.width
        val h = src.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        // Полосами по 128 строк: не держим второй полный массив пикселей (экспорт — до 4096 px).
        val band = 128
        val px = IntArray(w * minOf(band, h))
        var y = 0
        while (y < h) {
            val rows = minOf(band, h - y)
            src.getPixels(px, 0, w, 0, y, w, rows)
            for (i in 0 until w * rows) {
                val p = px[i]
                px[i] = (p and (0xFF shl 24)) or (lr[(p shr 16) and 255] shl 16) or (lg[(p shr 8) and 255] shl 8) or lb[p and 255]
            }
            out.setPixels(px, 0, w, 0, y, w, rows)
            y += rows
        }
        return out
    }
}

/** Таблица 256 значений для одного канала. */
internal fun curveLut(ys: List<Float>): IntArray {
    val f = curveSampler(ys)
    return IntArray(256) { (f(it / 255f) * 255f + 0.5f).toInt().coerceIn(0, 255) }
}

/** Монотонный кубический сплайн (Фритч — Карлсон) через узлы [ys]; возвращает функцию x → y. */
private fun curveSampler(ys: List<Float>): (Float) -> Float {
    val n = CurveXs.size
    val d = FloatArray(n - 1) { (ys[it + 1] - ys[it]) / (CurveXs[it + 1] - CurveXs[it]) }
    val m = FloatArray(n)
    m[0] = d[0]
    m[n - 1] = d[n - 2]
    for (i in 1 until n - 1) m[i] = if (d[i - 1] * d[i] <= 0f) 0f else (d[i - 1] + d[i]) / 2f
    for (i in 0 until n - 1) {
        if (d[i] == 0f) { m[i] = 0f; m[i + 1] = 0f; continue }
        val a = m[i] / d[i]
        val b = m[i + 1] / d[i]
        val s = a * a + b * b
        if (s > 9f) {
            val t = 3f / kotlin.math.sqrt(s)
            m[i] = t * a * d[i]
            m[i + 1] = t * b * d[i]
        }
    }
    return { x ->
        val xc = x.coerceIn(0f, 1f)
        var i = 0
        while (i < n - 2 && xc > CurveXs[i + 1]) i++
        val hh = CurveXs[i + 1] - CurveXs[i]
        val t = (xc - CurveXs[i]) / hh
        val t2 = t * t
        val t3 = t2 * t
        val y = (2 * t3 - 3 * t2 + 1) * ys[i] + (t3 - 2 * t2 + t) * hh * m[i] +
            (-2 * t3 + 3 * t2) * ys[i + 1] + (t3 - t2) * hh * m[i + 1]
        y.coerceIn(0f, 1f)
    }
}

/** Редактор одной кривой: узлы двигаются по вертикали. */
@Composable
internal fun CurveEditor(ys: List<Float>, color: Color, onChange: (List<Float>) -> Unit, modifier: Modifier = Modifier) {
    val cur by rememberUpdatedState(ys)
    var active = -1
    Canvas(
        modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { p ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    active = CurveXs.indices.minByOrNull { (Offset(CurveXs[it] * w, (1f - cur[it]) * h) - p).getDistance() } ?: -1
                },
                onDragEnd = { active = -1 },
                onDragCancel = { active = -1 },
            ) { change, _ ->
                change.consume()
                val i = active
                if (i >= 0) {
                    val y = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                    onChange(cur.toMutableList().also { it[i] = y })
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val grid = Color.White.copy(alpha = 0.18f)
        for (k in 1..3) {
            drawLine(grid, Offset(w * k / 4f, 0f), Offset(w * k / 4f, h))
            drawLine(grid, Offset(0f, h * k / 4f), Offset(w, h * k / 4f))
        }
        drawLine(Color.White.copy(alpha = 0.3f), Offset(0f, h), Offset(w, 0f))
        val f = curveSampler(ys)
        val path = Path()
        val steps = 64
        for (s in 0..steps) {
            val x = s / steps.toFloat()
            val px = x * w
            val py = (1f - f(x)) * h
            if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(path, color, style = Stroke(width = 3.dp.toPx()))
        CurveXs.indices.forEach { i ->
            drawCircle(color, radius = 8.dp.toPx(), center = Offset(CurveXs[i] * w, (1f - ys[i]) * h))
            drawCircle(Color.Black.copy(alpha = 0.5f), radius = 3.dp.toPx(), center = Offset(CurveXs[i] * w, (1f - ys[i]) * h))
        }
    }
}
