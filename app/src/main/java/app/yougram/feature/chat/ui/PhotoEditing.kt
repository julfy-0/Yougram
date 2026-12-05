package app.yougram.feature.chat.ui

import android.graphics.Bitmap
import android.graphics.ColorFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.pow

/** Режим редактора фото. */
internal enum class EditMode { NONE, CROP, DRAW, TEXT, FILTER, STICKER, BLUR, ERASE, CURVES }

/** Мазок кисти: точки и ширина в долях ширины картинки. [blur] — мазок размывает то, что под ним, цвет не используется. */
internal data class BrushStroke(val points: List<Offset>, val color: Color, val width: Float, val blur: Boolean = false)

/** Подпись на фото: центр в долях размера картинки, высота букв — доля высоты картинки. */
/** [sticker] — наклейка-эмодзи: рисуется без обводки, [text] — сам эмодзи. */
internal data class OverlayText(
    val text: String, val pos: Offset, val color: Color, val size: Float, val sticker: Boolean = false,
    /** Шрифт подписи; у наклеек не используется. */
    val font: TextFont = TextFont.SANS,
)

/** Шрифты подписи — системные семейства Android (их набор зависит от прошивки). */
internal enum class TextFont(val label: String, private val family: String, private val style: Int) {
    SANS("Обычный", "sans-serif", Typeface.BOLD),
    CONDENSED("Узкий", "sans-serif-condensed", Typeface.BOLD),
    SERIF("С засечками", "serif", Typeface.BOLD),
    MONO("Моно", "monospace", Typeface.BOLD),
    CURSIVE("Рукописный", "cursive", Typeface.NORMAL),
    CASUAL("Небрежный", "casual", Typeface.NORMAL);

    val typeface: Typeface by lazy { Typeface.create(family, style) }
}

internal enum class FilterPreset(val label: String) {
    ORIGINAL("Оригинал"), BW("Ч/Б"), SEPIA("Сепия"), WARM("Тёплый"), COOL("Холодный"), VIVID("Яркий"), FADE("Выцветший"),
}

/** Фильтр и ручная коррекция; ползунки — от −1 до 1. */
internal data class Adjust(
    val preset: FilterPreset = FilterPreset.ORIGINAL,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    /** Экспозиция: −1…1 даёт множитель яркости от 0,5 до 2. */
    val exposure: Float = 0f,
    /** Температура: плюс — теплее (жёлтый), минус — холоднее (синий). */
    val warmth: Float = 0f,
    /** Оттенок: плюс — к пурпурному, минус — к зелёному. */
    val tint: Float = 0f,
    /** Выцветание: 0…1 поднимает чёрный. */
    val fade: Float = 0f,
) {
    val isIdentity get() = preset == FilterPreset.ORIGINAL && brightness == 0f && contrast == 0f && saturation == 0f &&
        exposure == 0f && warmth == 0f && tint == 0f && fade == 0f

    fun matrix(): ColorMatrix {
        val m = when (preset) {
            FilterPreset.ORIGINAL -> ColorMatrix()
            FilterPreset.BW -> ColorMatrix().apply { setSaturation(0f) }
            FilterPreset.SEPIA -> ColorMatrix(floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ))
            FilterPreset.WARM -> scaleRgb(1.10f, 1.0f, 0.88f)
            FilterPreset.COOL -> scaleRgb(0.9f, 1.0f, 1.10f)
            FilterPreset.VIVID -> ColorMatrix().apply { setSaturation(1.5f); postConcat(contrastMatrix(0.1f)) }
            FilterPreset.FADE -> ColorMatrix().apply {
                setSaturation(0.8f)
                postConcat(contrastMatrix(-0.15f))
                postConcat(translate(20f))
            }
        }
        if (saturation != 0f) m.postConcat(ColorMatrix().apply { setSaturation((1f + saturation).coerceAtLeast(0f)) })
        if (contrast != 0f) m.postConcat(contrastMatrix(contrast))
        if (exposure != 0f) {
            val k = 2f.pow(exposure)
            m.postConcat(scaleRgb(k, k, k))
        }
        if (warmth != 0f || tint != 0f) {
            m.postConcat(scaleRgb(1f + 0.15f * warmth + 0.04f * tint, 1f - 0.12f * tint, 1f - 0.15f * warmth + 0.04f * tint))
        }
        if (fade != 0f) {
            val a = 0.3f * fade
            val t = a * 255f * 0.4f
            m.postConcat(ColorMatrix(floatArrayOf(
                1f - a, 0f, 0f, 0f, t,
                0f, 1f - a, 0f, 0f, t,
                0f, 0f, 1f - a, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            )))
        }
        if (brightness != 0f) m.postConcat(translate(brightness * 255f))
        return m
    }

    private fun scaleRgb(r: Float, g: Float, b: Float) = ColorMatrix().apply { setScale(r, g, b, 1f) }

    private fun translate(t: Float) = ColorMatrix(floatArrayOf(
        1f, 0f, 0f, 0f, t,
        0f, 1f, 0f, 0f, t,
        0f, 0f, 1f, 0f, t,
        0f, 0f, 0f, 1f, 0f,
    ))

    private fun contrastMatrix(c: Float): ColorMatrix {
        val s = 1f + c
        val t = 128f * (1f - s)
        return ColorMatrix(floatArrayOf(
            s, 0f, 0f, 0f, t,
            0f, s, 0f, 0f, t,
            0f, 0f, s, 0f, t,
            0f, 0f, 0f, 1f, 0f,
        ))
    }
}

internal fun Bitmap.mirrored(on: Boolean): Bitmap {
    if (!on) return this
    val m = Matrix().apply { postScale(-1f, 1f) }
    return Bitmap.createBitmap(this, 0, 0, width, height, m, true)
}

/** Рисует мазки и подписи на [canvas] размера w×h; координаты — доли размера, так превью и экспорт совпадают. */
internal fun drawOverlays(
    canvas: android.graphics.Canvas, w: Float, h: Float, strokes: List<BrushStroke>, texts: List<OverlayText>,
    /** Размытая копия картинки для мазков-размытия; null — такие мазки пропускаются. */
    blurred: Bitmap? = null,
    /** Цветокоррекция, которую надо применить и к размытой копии (превью рисует её отдельно от картинки). */
    filter: ColorFilter? = null,
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val blurPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = filter }
    val dst = android.graphics.RectF(0f, 0f, w, h)
    strokes.forEach { s ->
        if (s.blur) {
            val src = blurred ?: return@forEach
            val outline = android.graphics.Path()
            if (s.points.size == 1) {
                outline.addCircle(s.points[0].x * w, s.points[0].y * h, s.width * w / 2f, android.graphics.Path.Direction.CW)
            } else {
                val line = android.graphics.Path()
                s.points.forEachIndexed { i, p -> if (i == 0) line.moveTo(p.x * w, p.y * h) else line.lineTo(p.x * w, p.y * h) }
                paint.strokeWidth = s.width * w
                paint.getFillPath(line, outline)
            }
            canvas.save()
            canvas.clipPath(outline)
            canvas.drawBitmap(src, null, dst, blurPaint)
            canvas.restore()
            return@forEach
        }
        paint.color = s.color.toArgb()
        paint.strokeWidth = s.width * w
        if (s.points.size == 1) {
            paint.style = Paint.Style.FILL
            canvas.drawCircle(s.points[0].x * w, s.points[0].y * h, s.width * w / 2f, paint)
            paint.style = Paint.Style.STROKE
        } else {
            val path = android.graphics.Path()
            s.points.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x * w, p.y * h) else path.lineTo(p.x * w, p.y * h) }
            canvas.drawPath(path, paint)
        }
    }
    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    texts.forEach { t ->
        tp.typeface = if (t.sticker) Typeface.DEFAULT_BOLD else t.font.typeface
        tp.textSize = t.size * h
        val y = t.pos.y * h - (tp.ascent() + tp.descent()) / 2f
        if (t.sticker) {
            tp.style = Paint.Style.FILL
            tp.color = 0xFFFFFFFF.toInt()
            canvas.drawText(t.text, t.pos.x * w, y, tp)
            return@forEach
        }
        tp.style = Paint.Style.STROKE
        tp.strokeWidth = tp.textSize / 8f
        tp.color = if (t.color.luminance() > 0.5f) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        canvas.drawText(t.text, t.pos.x * w, y, tp)
        tp.style = Paint.Style.FILL
        tp.color = t.color.toArgb()
        canvas.drawText(t.text, t.pos.x * w, y, tp)
    }
}

/** Сильно размытая копия картинки (уменьшение и растяжение с фильтрацией) для мазков-размытия. */
internal fun makeBlurred(src: Bitmap): Bitmap {
    val side = maxOf(src.width, src.height)
    val k = (side / 32f).coerceAtLeast(1f)
    val small = Bitmap.createScaledBitmap(src, (src.width / k).toInt().coerceAtLeast(1), (src.height / k).toInt().coerceAtLeast(1), true)
    return Bitmap.createScaledBitmap(small, src.width, src.height, true)
}

private fun Color.luminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

/**
 * Слой поверх превью: показывает мазки и подписи; в режиме рисования принимает мазки,
 * в режиме текста — перетаскивание подписей и тап для новой подписи.
 */
@Composable
internal fun EditOverlay(
    mode: EditMode,
    strokes: List<BrushStroke>,
    texts: List<OverlayText>,
    brushColor: Color,
    brushWidth: Float,
    onStrokes: (List<BrushStroke>) -> Unit,
    onTexts: (List<OverlayText>) -> Unit,
    onAddTextAt: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    blurred: Bitmap? = null,
    filter: ColorFilter? = null,
) {
    var live by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var dragIndex by remember { mutableStateOf(-1) }
    val curStrokes by rememberUpdatedState(strokes)
    val curTexts by rememberUpdatedState(texts)

    Canvas(
        modifier
            .pointerInput(mode, brushColor, brushWidth) {
                if (mode != EditMode.DRAW && mode != EditMode.BLUR) return@pointerInput
                val blur = mode == EditMode.BLUR
                val width = if (blur) brushWidth * 3f else brushWidth
                detectDragGestures(
                    onDragStart = { p -> live = listOf(Offset(p.x / size.width, p.y / size.height)) },
                    onDragEnd = {
                        if (live.isNotEmpty()) onStrokes(curStrokes + BrushStroke(live, brushColor, width, blur))
                        live = emptyList()
                    },
                    onDragCancel = { live = emptyList() },
                ) { change, _ ->
                    change.consume()
                    live = live + Offset(change.position.x / size.width, change.position.y / size.height)
                }
            }
            .pointerInput(mode) {
                if (mode != EditMode.TEXT) return@pointerInput
                detectTapGestures { p -> onAddTextAt(Offset(p.x / size.width, p.y / size.height)) }
            }
            .pointerInput(mode) {
                // Ластик: стирает целиком мазки и подписи/наклейки, которых коснулся палец.
                if (mode != EditMode.ERASE) return@pointerInput
                detectDragGestures(
                    onDragStart = { p -> eraseAt(p, size.width.toFloat(), size.height.toFloat(), curStrokes, curTexts, onStrokes, onTexts) },
                ) { change, _ ->
                    change.consume()
                    eraseAt(change.position, size.width.toFloat(), size.height.toFloat(), curStrokes, curTexts, onStrokes, onTexts)
                }
            }
            .pointerInput(mode) {
                if (mode != EditMode.ERASE) return@pointerInput
                detectTapGestures { p -> eraseAt(p, size.width.toFloat(), size.height.toFloat(), curStrokes, curTexts, onStrokes, onTexts) }
            }
            .pointerInput(mode) {
                if (mode != EditMode.TEXT && mode != EditMode.STICKER) return@pointerInput
                val stickers = mode == EditMode.STICKER
                detectDragGestures(
                    onDragStart = { p ->
                        val n = Offset(p.x / size.width, p.y / size.height)
                        val cand = curTexts.indices.filter { curTexts[it].sticker == stickers }
                        dragIndex = cand.minByOrNull { (curTexts[it].pos - n).getDistance() }
                            ?.takeIf { (curTexts[it].pos - n).getDistance() < 0.12f } ?: -1
                    },
                    onDragEnd = { dragIndex = -1 },
                    onDragCancel = { dragIndex = -1 },
                ) { change, drag ->
                    val i = dragIndex
                    if (i >= 0) {
                        change.consume()
                        val t = curTexts[i]
                        val np = Offset(
                            (t.pos.x + drag.x / size.width).coerceIn(0f, 1f),
                            (t.pos.y + drag.y / size.height).coerceIn(0f, 1f),
                        )
                        onTexts(curTexts.toMutableList().also { it[i] = t.copy(pos = np) })
                    }
                }
            },
    ) {
        drawIntoCanvas { c ->
            val blur = mode == EditMode.BLUR
            val all = if (live.isEmpty()) strokes else strokes + BrushStroke(live, brushColor, if (blur) brushWidth * 3f else brushWidth, blur)
            drawOverlays(c.nativeCanvas, size.width, size.height, all, texts, blurred, filter)
        }
    }
}

private fun eraseAt(
    p: Offset, w: Float, h: Float,
    strokes: List<BrushStroke>, texts: List<OverlayText>,
    onStrokes: (List<BrushStroke>) -> Unit, onTexts: (List<OverlayText>) -> Unit,
) {
    val reach = 0.05f * w
    val keepS = strokes.filter { st ->
        st.points.none { (Offset(it.x * w, it.y * h) - p).getDistance() < reach + st.width * w / 2f }
    }
    if (keepS.size != strokes.size) onStrokes(keepS)
    val keepT = texts.filter { t -> (Offset(t.pos.x * w, t.pos.y * h) - p).getDistance() >= reach + t.size * h * 0.5f }
    if (keepT.size != texts.size) onTexts(keepT)
}

/** Применяет коррекцию цвета, мазки и подписи к [rot] и возвращает новую картинку. */
internal fun renderEdits(
    rot0: Bitmap, adjust: Adjust, strokes: List<BrushStroke>, texts: List<OverlayText>, curves: Curves = Curves(),
): Bitmap {
    if (adjust.isIdentity && strokes.isEmpty() && texts.isEmpty() && curves.isIdentity) return rot0
    // Кривые — первыми, на исходных пикселях; матрица цвета, размытие и подписи — поверх.
    val rot = curves.applyTo(rot0)
    val out = Bitmap.createBitmap(rot.width, rot.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    val filter = if (adjust.isIdentity) null else ColorMatrixColorFilter(adjust.matrix())
    paint.colorFilter = filter
    canvas.drawBitmap(rot, 0f, 0f, paint)
    val blurred = if (strokes.any { it.blur }) makeBlurred(rot) else null
    drawOverlays(canvas, out.width.toFloat(), out.height.toFloat(), strokes, texts, blurred, filter)
    return out
}
