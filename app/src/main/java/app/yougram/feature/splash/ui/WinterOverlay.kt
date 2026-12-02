package app.yougram.feature.splash.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Ледяной голубой — главный цвет зимнего ивента. */
val WinterIce = Color(0xFF7FD3FF)
val WinterBgTop = Color(0xFF0B1A33)
val WinterBgBottom = Color(0xFF050B17)

/**
 * Снежинки для зимнего ивента. В [Faller] флаг isWeb здесь означает «узорная снежинка»,
 * остальные частицы — мягкие круглые хлопья.
 */
internal fun makeSnowFallers(count: Int, seed: Int, big: Boolean): List<Faller> {
    val r = Random(seed)
    return List(count) { i ->
        val crystal = i % 3 == 0
        val scale = if (big) 1.6f else 1f
        Faller(
            x = r.nextFloat(),
            size = scale * (if (crystal) 12f + r.nextFloat() * 10f else 3f + r.nextFloat() * 4f),
            speed = (if (big) 1.6f else 1f) * (if (crystal) 0.05f + r.nextFloat() * 0.04f else 0.06f + r.nextFloat() * 0.07f),
            offset = r.nextFloat(),
            swayAmp = 6f + r.nextFloat() * 14f,
            swayFreq = 0.4f + r.nextFloat() * 0.6f,
            phase = r.nextFloat() * (2f * PI.toFloat()),
            spin = (r.nextFloat() - 0.5f) * 50f,
            isWeb = crystal,
        )
    }
}

/** Рисует одну частицу снега с центром в (0,0). */
internal fun DrawScope.drawSnowParticle(f: Faller, s: Float, color: Color) {
    if (f.isWeb) drawSnowflake(s, color) else drawCircle(color, radius = s / 2f, center = Offset.Zero)
}

/** Узорная шестилучевая снежинка с веточками; центр в (0,0), диаметр [s]. */
internal fun DrawScope.drawSnowflake(s: Float, color: Color = Color.White) {
    val r = s / 2f
    val w = (s / 14f).coerceAtLeast(1.dp.toPx())
    for (i in 0 until 6) {
        val a = (2.0 * PI * i / 6 - PI / 2).toFloat()
        val dx = cos(a)
        val dy = sin(a)
        val tip = Offset(dx * r, dy * r)
        drawLine(color, Offset.Zero, tip, strokeWidth = w, cap = StrokeCap.Round)
        // Две пары веточек на каждом луче.
        for ((at, len) in listOf(0.45f to 0.28f, 0.72f to 0.2f)) {
            val base = Offset(dx * r * at, dy * r * at)
            for (side in listOf(-1f, 1f)) {
                val b = a + side * (PI / 4).toFloat()
                drawLine(
                    color, base, Offset(base.x + cos(b) * r * len, base.y + sin(b) * r * len),
                    strokeWidth = w * 0.85f, cap = StrokeCap.Round,
                )
            }
        }
    }
    drawCircle(color, radius = w * 1.2f, center = Offset.Zero)
}

/** Отрисовывает частицу один раз в битмап: на кадре остаётся только drawImage. */
private fun renderSnowSprite(f: Faller, density: Density, color: Color): ImageBitmap {
    val s = with(density) { f.size.dp.toPx() }
    val side = ceil(s).toInt() + 4
    val bitmap = ImageBitmap(side, side)
    CanvasDrawScope().draw(
        density, LayoutDirection.Ltr, Canvas(bitmap), Size(side.toFloat(), side.toFloat()),
    ) {
        translate(side / 2f, side / 2f) { drawSnowParticle(f, s, color) }
    }
    return bitmap
}

/**
 * Снегопад, нарисованный ПОД содержимым и обрезанный по границам элемента — зимний аналог [halloweenFall].
 * После окончания ивента ([WinterEvent.isActive]) ничего не делает.
 *
 * Частицы заранее рендерятся в битмапы, на кадре только drawImage — без saveLayer и сотен drawLine.
 *
 * @param speedScale ускоряет падение (для низких элементов вроде верхней панели).
 * @param darkBackground тёмный ли фон под снегом: на светлом снежинки голубые, на тёмном — белые.
 *   По умолчанию (null) определяется по теме приложения.
 */
fun Modifier.winterFall(speedScale: Float = 1f, darkBackground: Boolean? = null, density: Int = 14): Modifier {
    if (!WinterEvent.isActive()) return this
    return composed {
        val fallers = remember(density) { makeSnowFallers(density, 53, big = false) }
        var timeSec by remember { mutableFloatStateOf(0f) }
        val dark = darkBackground ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
        val snow = if (dark) Color.White.copy(alpha = 0.85f) else Color(0xFF5AA9E6).copy(alpha = 0.75f)
        val dens = LocalDensity.current
        val opaque = snow.copy(alpha = 1f)
        val sprites = remember(fallers, opaque, dens.density) {
            fallers.map { renderSnowSprite(it, dens, opaque) }
        }
        val drawAlpha = snow.alpha * 0.8f

        LaunchedEffect(Unit) {
            var start = -1L
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (start < 0) start = now
                    // ~30 кадров/с: снег медленный, лишние кадры пропускаем без delay (он давал рваный тайминг).
                    if (now - last >= 32_000_000L) {
                        last = now
                        timeSec = (now - start) / 1_000_000_000f
                    }
                }
            }
        }

        drawBehind {
            val t = timeSec
            clipRect {
                for (i in fallers.indices) {
                    val f = fallers[i]
                    val sprite = sprites[i]
                    val s = f.size.dp.toPx()
                    val travel = size.height + s * 3f
                    val p = (t * f.speed * speedScale + f.offset) % 1f
                    val y = p * travel - s * 1.5f
                    val x = f.x * size.width + sin(t * f.swayFreq + f.phase) * f.swayAmp.dp.toPx()
                    translate(x, y) {
                        rotate(degrees = f.phase * 20f + t * f.spin, pivot = Offset.Zero) {
                            drawImage(
                                sprite,
                                topLeft = Offset(-sprite.width / 2f, -sprite.height / 2f),
                                alpha = drawAlpha,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Частицы текущего ивента: тыквы на Хэллоуин, снег зимой, вне ивентов — ничего.
 * Используется там, где частицы должны жить круглый год (верхняя панель, экран входа).
 */
fun Modifier.eventFall(speedScale: Float = 1f, darkBackground: Boolean? = null): Modifier =
    halloweenFall(speedScale, darkBackground).winterFall(speedScale, darkBackground)
