package app.yougram.plugin

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import app.yougram.core.i18n.tr
import dev.g000sha256.tdl.dto.TextEntity
import dev.g000sha256.tdl.dto.TextEntityType
import dev.g000sha256.tdl.dto.TextEntityTypeBlockQuote
import dev.g000sha256.tdl.dto.TextEntityTypeBold
import dev.g000sha256.tdl.dto.TextEntityTypeCode
import dev.g000sha256.tdl.dto.TextEntityTypeCustomEmoji
import dev.g000sha256.tdl.dto.TextEntityTypeExpandableBlockQuote
import dev.g000sha256.tdl.dto.TextEntityTypeItalic
import dev.g000sha256.tdl.dto.TextEntityTypeMentionName
import dev.g000sha256.tdl.dto.TextEntityTypePre
import dev.g000sha256.tdl.dto.TextEntityTypePreCode
import dev.g000sha256.tdl.dto.TextEntityTypeSpoiler
import dev.g000sha256.tdl.dto.TextEntityTypeStrikethrough
import dev.g000sha256.tdl.dto.TextEntityTypeTextUrl
import dev.g000sha256.tdl.dto.TextEntityTypeUnderline
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

// ============================ API 2.4 ============================

/**
 * Цвета пузырей, заданные плагином (theme_set: bubble_out / bubble_in). Это Compose-состояние:
 * [app.yougram.core.ui.theme.bubbleStyle] читает его при композиции, поэтому чат перерисовывается сам.
 */
object PluginTheme {
    var outgoingBubble: Color? by mutableStateOf(null)
    var incomingBubble: Color? by mutableStateOf(null)

    fun parseColor(value: String): Int = try {
        AColor.parseColor(value.trim())
    } catch (_: IllegalArgumentException) {
        throw IllegalArgumentException(tr("Цвет: #RRGGBB или #AARRGGBB"))
    }
}

/** Поле собственного окна плагина (show_dialog). type: label | divider | text | number | switch | choice | slider. */
data class PluginDialogField(
    val key: String,
    val type: String,
    val title: String,
    val subtitle: String = "",
    val default: String = "",
    val options: List<PluginSettingOption> = emptyList(),
    val min: Double = 0.0,
    val max: Double = 100.0,
    val multiline: Boolean = false,
)

data class PluginDialogButton(val id: String, val title: String, val primary: Boolean = false, val danger: Boolean = false)

/** Собственное окно плагина: диалог или нижняя панель, которую рисует приложение по описанию. */
data class PluginDialog(
    val pluginId: String,
    val id: String,
    val title: String,
    val message: String,
    val sheet: Boolean,
    val cancelable: Boolean,
    val fields: List<PluginDialogField>,
    val buttons: List<PluginDialogButton>,
)

object PluginText {
    private const val MAX_ENTITIES = 100

    /** Явные сущности форматирования: [{type, offset, length, url?, user_id?, custom_emoji_id?, language?}]. */
    fun entities(arr: JSONArray?): Array<TextEntity> {
        if (arr == null) return emptyArray()
        require(arr.length() <= MAX_ENTITIES) { tr("Не больше {0} сущностей", MAX_ENTITIES) }
        return Array(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val type: TextEntityType = when (val t = o.getString("type")) {
                "bold" -> TextEntityTypeBold()
                "italic" -> TextEntityTypeItalic()
                "underline" -> TextEntityTypeUnderline()
                "strikethrough" -> TextEntityTypeStrikethrough()
                "code" -> TextEntityTypeCode()
                "pre" -> TextEntityTypePre()
                "pre_code" -> TextEntityTypePreCode(language = o.optString("language", ""))
                "spoiler" -> TextEntityTypeSpoiler()
                "blockquote" -> TextEntityTypeBlockQuote()
                "expandable_blockquote" -> TextEntityTypeExpandableBlockQuote()
                "text_url" -> TextEntityTypeTextUrl(url = o.getString("url"))
                "mention_name" -> TextEntityTypeMentionName(userId = o.getLong("user_id"))
                "custom_emoji" -> TextEntityTypeCustomEmoji(customEmojiId = o.getLong("custom_emoji_id"))
                else -> throw IllegalArgumentException(tr("Неизвестный тип сущности: {0}", t))
            }
            TextEntity(offset = o.getInt("offset"), length = o.getInt("length"), type = type)
        }
    }
}

/** Рисует картинки (стикеры, карточки, баннеры) по JSON-описанию: Canvas из Android, без внешних движков. */
object PluginRender {
    private const val MAX_SIDE = 4096
    private const val MAX_PIXELS = 16_000_000L
    private const val MAX_ITEMS = 200
    private val NAME = Regex("[A-Za-z0-9._-]{1,80}")

    /**
     * a = {path?, width, height, format?, quality?, background?: "#RRGGBB" | {colors:[..], angle?},
     *      items:[{type:"text"|"rect"|"circle"|"image"|"line", ...}]}
     * Результат: {path, width, height, size}. Файл лежит в data_dir/render/.
     */
    fun render(dir: File, a: JSONObject): Map<String, Any?> {
        val w = a.optInt("width", 512).coerceIn(16, MAX_SIDE)
        val h = a.optInt("height", 512).coerceIn(16, MAX_SIDE)
        require(w.toLong() * h <= MAX_PIXELS) { tr("Картинка слишком большая") }
        val name = a.optString("path", "render.png").substringAfterLast('/')
        require(NAME.matches(name)) { tr("Имя файла: A-Z, a-z, 0-9, ., _, - (до 80 символов)") }
        val outDir = File(dir, "render").apply { mkdirs() }
        val out = File(outDir, name)
        val ext = name.substringAfterLast('.', "png").lowercase()

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        try {
            val c = Canvas(bmp)
            drawBackground(c, w, h, a.opt("background"))
            val items = a.optJSONArray("items") ?: JSONArray()
            require(items.length() <= MAX_ITEMS) { tr("Слишком много элементов") }
            for (i in 0 until items.length()) drawItem(c, dir, items.getJSONObject(i))

            val quality = a.optInt("quality", 90).coerceIn(1, 100)
            out.outputStream().use { os ->
                when (ext) {
                    "jpg", "jpeg" -> bmp.compress(Bitmap.CompressFormat.JPEG, quality, os)
                    "webp" -> {
                        val fmt = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
                        bmp.compress(fmt, quality, os)
                    }
                    else -> bmp.compress(Bitmap.CompressFormat.PNG, 100, os)
                }
            }
        } finally {
            bmp.recycle()
        }
        return linkedMapOf("path" to out.absolutePath, "width" to w, "height" to h, "size" to out.length())
    }

    private fun drawBackground(c: Canvas, w: Int, h: Int, bg: Any?) {
        when (bg) {
            null, JSONObject.NULL -> Unit
            is String -> c.drawColor(PluginTheme.parseColor(bg))
            is JSONObject -> {
                val arr = bg.getJSONArray("colors")
                val colors = IntArray(arr.length()) { PluginTheme.parseColor(arr.getString(it)) }
                if (colors.size == 1) { c.drawColor(colors[0]); return }
                val rad = Math.toRadians(bg.optDouble("angle", 135.0))
                val cx = w / 2f; val cy = h / 2f
                val dx = (Math.cos(rad) * w / 2).toFloat(); val dy = (Math.sin(rad) * h / 2).toFloat()
                val p = Paint(Paint.ANTI_ALIAS_FLAG)
                p.shader = LinearGradient(cx - dx, cy - dy, cx + dx, cy + dy, colors, null, Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            else -> throw IllegalArgumentException("background")
        }
    }

    private fun drawItem(c: Canvas, dir: File, o: JSONObject) {
        val x = o.optDouble("x", 0.0).toFloat()
        val y = o.optDouble("y", 0.0).toFloat()
        when (val type = o.getString("type")) {
            "rect", "circle" -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PluginTheme.parseColor(o.optString("color", "#FFFFFFFF")) }
                val rw = o.optDouble("w", 100.0).toFloat(); val rh = o.optDouble("h", 100.0).toFloat()
                if (type == "circle") c.drawOval(RectF(x, y, x + rw, y + rh), p)
                else {
                    val r = o.optDouble("radius", 0.0).toFloat()
                    c.drawRoundRect(RectF(x, y, x + rw, y + rh), r, r, p)
                }
            }
            "line" -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = PluginTheme.parseColor(o.optString("color", "#FFFFFFFF"))
                    strokeWidth = o.optDouble("width", 2.0).toFloat()
                    strokeCap = Paint.Cap.ROUND
                }
                c.drawLine(x, y, o.getDouble("x2").toFloat(), o.getDouble("y2").toFloat(), p)
            }
            "image" -> {
                val file = PluginPaths.inside(dir, o.getString("path"))
                val src = BitmapFactory.decodeFile(file.absolutePath) ?: error(tr("Не удалось прочитать картинку"))
                try {
                    val dw = o.optDouble("w", src.width.toDouble()).toFloat()
                    val dh = o.optDouble("h", src.height.toDouble()).toFloat()
                    val dst = RectF(x, y, x + dw, y + dh)
                    val r = o.optDouble("radius", 0.0).toFloat()
                    c.save()
                    if (r > 0f) c.clipPath(Path().apply { addRoundRect(dst, r, r, Path.Direction.CW) })
                    c.drawBitmap(src, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                    c.restore()
                } finally {
                    src.recycle()
                }
            }
            "text" -> drawText(c, dir, o, x, y)
            else -> throw IllegalArgumentException(tr("Неизвестный тип элемента: {0}", type))
        }
    }

    private fun drawText(c: Canvas, dir: File, o: JSONObject, x: Float, y: Float) {
        val text = o.getString("text")
        require(text.length <= 2000) { tr("Текст слишком длинный") }
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = o.optDouble("size", 32.0).toFloat().coerceIn(4f, 600f)
            color = PluginTheme.parseColor(o.optString("color", "#FFFFFFFF"))
            val style = when {
                o.optBoolean("bold") && o.optBoolean("italic") -> Typeface.BOLD_ITALIC
                o.optBoolean("bold") -> Typeface.BOLD
                o.optBoolean("italic") -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            val fontPath = o.optString("font_path", "")
            typeface = if (fontPath.isNotEmpty()) Typeface.create(Typeface.createFromFile(PluginPaths.inside(dir, fontPath)), style)
            else Typeface.create(o.optString("font", "sans-serif"), style)
        }
        val maxW = o.optDouble("max_width", 1000.0).toFloat().coerceIn(8f, MAX_SIDE.toFloat()).toInt()
        val align = when (o.optString("align", "left")) {
            "center" -> Layout.Alignment.ALIGN_CENTER
            "right" -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_NORMAL
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxW).setAlignment(align).build()
        c.save()
        c.translate(x, y)
        val strokeW = o.optDouble("stroke_width", 0.0).toFloat()
        if (strokeW > 0f) {
            val fill = paint.color
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = strokeW
            paint.color = PluginTheme.parseColor(o.optString("stroke_color", "#FF000000"))
            layout.draw(c)
            paint.style = Paint.Style.FILL
            paint.color = fill
        }
        layout.draw(c)
        c.restore()
    }
}
