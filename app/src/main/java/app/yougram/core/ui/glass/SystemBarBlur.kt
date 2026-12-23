package app.yougram.core.ui.glass

import android.graphics.RenderEffect as PlatformRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.yougram.core.settings.GlassSettings
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.rememberDeviceTier
import kotlin.math.ceil

/** Высота зоны плавного нарастания размытия над системным баром (за пределами самого бара). */
private val FADE = 56.dp

/** Непрозрачность цвета фона у самого края экрана: контент «растворяется» в фон, как на iOS. */
private const val EDGE_FADE_MIN = 0.55f
private const val EDGE_FADE_GAIN = 0.40f
private const val EDGE_FADE_MAX = 0.95f

/** Непрозрачность фона у самого нижнего края экрана (под жестовой полосой): контент там не должен быть виден. */
private const val BOTTOM_EDGE_ALPHA = 1f

/** Во сколько раз уменьшаем копию экрана перед размытием. */
private const val DOWN = 4f

/**
 * Размытие под системным баром (статус-бар при [atTop] = true, иначе панель навигации).
 *
 * Обычный режим — прежнее стекло ровно по высоте бара ([inset]).
 * Жидкое стекло — без линзы и контура: гауссово размытие начинается за [FADE] до бара, нулевое на границе зоны,
 * плавно растёт к краю экрана, и одновременно контент растворяется в цвет фона [tint].
 *
 * Вызывать из [androidx.compose.foundation.layout.Box] вместо блока `Box(...height(inset).glass(..., RectangleShape))`;
 * положение задаётся через [modifier] (`Modifier.align(Alignment.TopCenter)` / `BottomCenter`).
 */
@Composable
fun SystemBarBlur(
    backdrop: BackdropState,
    settings: GlassSettings,
    atTop: Boolean,
    inset: Dp,
    modifier: Modifier = Modifier,
    /** Цвет, в который растворяется контент у края экрана (по умолчанию — фон темы). */
    tint: Color = MaterialTheme.colorScheme.background,
    /** Высота зоны плавного нарастания над [inset]: у нижнего бара растягивается на панель навигации и мини-плеер. */
    fade: Dp = FADE,
) {
    val lowTier = rememberDeviceTier() == DeviceTier.Low
    val shaders = !lowTier && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    if (!atTop) {
        // Нижний бар: плоского размытия нет, вместо него прогрессивное (σ растёт к краю экрана),
        // отдельная сила в настройках. Без шейдеров (Android < 13, слабое железо) — только плавное затемнение.
        val bottomBlur = settings.bottomBarBlur
        if (bottomBlur <= 0.5f) return
        if (shaders) ProgressiveBar(backdrop, settings.copy(blurRadius = bottomBlur), false, inset, tint, fade, modifier)
        else FadeOnlyBar(settings, inset, tint, fade, modifier)
        return
    }
    val liquid = LocalGlass.current.liquid && shaders
    if (!liquid) {
        Box(modifier.fillMaxWidth().height(inset).glass(backdrop, settings, RectangleShape))
        return
    }
    if (settings.blurRadius <= 0.5f) return
    ProgressiveBar(backdrop, settings, atTop, inset, tint, fade, modifier)
}

/** Запасной вариант нижнего бара без шейдеров: контент плавно растворяется в цвет фона, без размытия. */
@Composable
private fun FadeOnlyBar(settings: GlassSettings, inset: Dp, tint: Color, fade: Dp, modifier: Modifier) {
    // Нижний край (жестовая полоса) закрыт фоном полностью: контент сквозь него не просвечивает.
    val edgeAlpha = BOTTOM_EDGE_ALPHA
    Box(
        modifier
            .fillMaxWidth()
            .height(inset + fade)
            .drawBehind {
                val insetPx = inset.toPx()
                val fadePx = fade.toPx()
                val n = 12
                val stops = Array(n + 1) { i ->
                    val f = i / n.toFloat()
                    val dist = (1f - f) * size.height
                    val t = 1f - ((dist - insetPx) / fadePx).coerceIn(0f, 1f)
                    f to tint.copy(alpha = edgeAlpha * t * t * (3f - 2f * t))
                }
                drawRect(Brush.verticalGradient(colorStops = stops))
            },
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun ProgressiveBar(
    backdrop: BackdropState,
    settings: GlassSettings,
    atTop: Boolean,
    inset: Dp,
    tint: Color,
    fade: Dp,
    modifier: Modifier,
) {
    val small = rememberGraphicsLayer()
    val fx = remember { ProgressiveBlurFx() }
    var myOffset by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val maxBlur = settings.blurRadius.coerceIn(1f, 40f)
    val edgeAlpha = if (atTop) (EDGE_FADE_MIN + EDGE_FADE_GAIN * settings.opacity).coerceIn(0f, EDGE_FADE_MAX)
    else BOTTOM_EDGE_ALPHA

    Box(
        modifier
            .fillMaxWidth()
            .height(inset + fade)
            .onGloballyPositioned { myOffset = it.positionInRoot() }
            .drawBehind {
                val src = backdrop.layer
                if (src.isReleased || src.size == IntSize.Zero) return@drawBehind
                val sw = ceil(size.width / DOWN).toInt().coerceAtLeast(1)
                val sh = ceil(size.height / DOWN).toInt().coerceAtLeast(1)
                with(density) {
                    fx.update(
                        layer = small,
                        w = sw.toFloat(),
                        h = sh.toFloat(),
                        solid = inset.toPx() / DOWN,
                        fade = fade.toPx() / DOWN,
                        maxR = maxBlur.dp.toPx() / DOWN,
                        atTop = atTop,
                    )
                }
                val delta = backdrop.sourceOffset - myOffset
                runCatching {
                    small.record(this, layoutDirection, IntSize(sw, sh)) {
                        scale(1f / DOWN, Offset.Zero) { translate(delta.x, delta.y) { drawLayer(src) } }
                    }
                    scale(DOWN, Offset.Zero) { drawLayer(small) }
                }
                // Растворение в цвет фона: непрозрачность идёт по той же кривой, что и размытие (плавный S-образный спад
                // от края экрана к верхней границе зоны), поэтому у края остаётся почти чистый фон.
                val totalH = size.height
                val insetPx = inset.toPx()
                val fadePx = fade.toPx()
                val n = 12
                val stops = Array(n + 1) { i ->
                    val f = i / n.toFloat()
                    val dist = (if (atTop) f else 1f - f) * totalH
                    val t = 1f - ((dist - insetPx) / fadePx).coerceIn(0f, 1f)
                    val e = t * t * (3f - 2f * t)
                    f to tint.copy(alpha = edgeAlpha * e)
                }
                drawRect(Brush.verticalGradient(colorStops = stops))
            },
    )
}

/**
 * Прогрессивное гауссово размытие: σ растёт от 0 (верх зоны) до [maxR] (у края экрана).
 * Два separable-прохода (горизонталь → вертикаль), по 25 выборок с гауссовыми весами и шагом σ/4,
 * то есть ±3σ. Прозрачность тоже нарастает с σ, чтобы не было шва между оригиналом и размытой копией.
 * Работает по уменьшенной копии, так что стоит копейки.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class ProgressiveBlurFx {
    private val hShader = RuntimeShader(gaussianAgsl(horizontal = true))
    private val vShader = RuntimeShader(gaussianAgsl(horizontal = false))
    private var key: List<Any>? = null

    fun update(layer: GraphicsLayer, w: Float, h: Float, solid: Float, fade: Float, maxR: Float, atTop: Boolean) {
        val k = listOf<Any>(w, h, solid, fade, maxR, atTop)
        if (k == key) return
        key = k
        for (sh in arrayOf(hShader, vShader)) {
            sh.setFloatUniform("maxXY", w, h)
            sh.setFloatUniform("h", h)
            sh.setFloatUniform("solid", solid)
            sh.setFloatUniform("fade", fade)
            sh.setFloatUniform("maxR", maxR)
            sh.setFloatUniform("top", if (atTop) 1f else 0f)
        }
        val ph = PlatformRenderEffect.createRuntimeShaderEffect(hShader, "content")
        val pv = PlatformRenderEffect.createRuntimeShaderEffect(vShader, "content")
        // createChainEffect(outer, inner): inner (горизонталь) исполняется первой.
        layer.renderEffect = PlatformRenderEffect.createChainEffect(pv, ph).asComposeRenderEffect()
    }

    private companion object {
        /** Веса exp(-0.5·(i/4)²) для i = -12..12 (шаг = σ/4), нормированные в шейдере. */
        fun gaussianAgsl(horizontal: Boolean): String {
            val axis = if (horizontal) "float2(1.0, 0.0)" else "float2(0.0, 1.0)"
            // Прозрачность применяем только на последнем (вертикальном) проходе.
            val alpha = if (horizontal) "1.0" else "a"
            return """
uniform shader content;
uniform float2 maxXY;
uniform float h;
uniform float solid;
uniform float fade;
uniform float maxR;
uniform float top;

half4 main(float2 c) {
    float d = top > 0.5 ? c.y : h - c.y;
    float t = 1.0 - clamp((d - solid) / fade, 0.0, 1.0);
    t = t * t * (3.0 - 2.0 * t);
    float a = smoothstep(0.0, 0.3, t);
    float sigma = maxR * t;
    float2 lo = float2(0.0);
    if (sigma < 0.3) return content.eval(clamp(c, lo, maxXY)) * $alpha;
    float stp = sigma * 0.25;
    float2 axis = $axis;
    half4 acc = half4(0.0);
    float wsum = 0.0;
    for (int i = -12; i <= 12; i++) {
        float fi = float(i);
        float w = exp(-0.03125 * fi * fi);
        acc += content.eval(clamp(c + axis * (fi * stp), lo, maxXY)) * w;
        wsum += w;
    }
    return (acc / wsum) * $alpha;
}
"""
        }
    }
}