package app.yougram.feature.settings.player

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import kotlin.math.max
import kotlin.math.min

/** Раскладка полного экрана плеера. */
internal enum class PlayerLayoutMode {
    /** Обложка сверху, управление под ней. */
    Portrait,

    /** Обложка слева, название и управление справа. */
    Landscape,

    /** Мало места по высоте: уменьшенные кнопки и обложка. */
    Compact,
}

/**
 * Всё, от чего зависит геометрия плеера. Размеры — в пикселях хоста; отступы уже переведены в «начало/конец»
 * (в RTL они поменяны местами), поэтому геометрия везде считается как для LTR.
 */
internal data class PlayerGeometryInput(
    val width: Float,
    val height: Float,
    val insetStart: Float,
    val insetTop: Float,
    val insetEnd: Float,
    val insetBottom: Float,
    val density: Float,
    /** Предельная ширина свёрнутого плеера; [Float.MAX_VALUE] — без ограничения. */
    val collapsedMaxWidth: Float,
    val horizontalMargin: Float,
    /** Расстояние от нижнего края хоста до нижнего края мини-плеера. */
    val miniBottom: Float,
)

/**
 * Результат [computePlayerGeometry]. Прямоугольники полного экрана заданы в координатах хоста (при прогрессе 1
 * контейнер совпадает с хостом), прямоугольники мини-плеера — внутри свёрнутого контейнера [mini].
 */
@Immutable
internal class PlayerGeometry(
    val mode: PlayerLayoutMode,
    // ---- свёрнутый вид ----
    /** Свёрнутый плеер в координатах хоста. */
    val mini: Rect,
    val miniCover: Rect,
    val miniTextLeft: Float,
    val miniTextWidth: Float,
    val miniPlay: Rect,
    val miniNext: Rect,
    val miniProgress: Rect,
    // ---- полный экран ----
    val collapse: Rect,
    val menu: Rect,
    val cover: Rect,
    val title: Rect,
    val artist: Rect,
    val like: Rect,
    val error: Rect,
    val seek: Rect,
    val shuffle: Rect,
    val prev: Rect,
    val play: Rect,
    val next: Rect,
    val repeat: Rect,
    val speed: Rect,
    val format: Rect,
)

/** Размеры элементов управления полного экрана, px. */
private class Metrics(
    val play: Float,
    val skip: Float,
    val small: Float,
    val seek: Float,
    val titleH: Float,
    val artistH: Float,
    val error: Float,
    val bottom: Float,
) {
    /** Высота колонки «название → нижний ряд» без промежутков. */
    val columnFixed: Float get() = titleH + artistH + error + seek + play + bottom
}

private fun regularMetrics(d: Float) = Metrics(
    play = 76f * d, skip = 56f * d, small = 48f * d, seek = 68f * d,
    titleH = 32f * d, artistH = 24f * d, error = 32f * d, bottom = 40f * d,
)

private fun compactMetrics(d: Float) = Metrics(
    play = 64f * d, skip = 48f * d, small = 40f * d, seek = 60f * d,
    titleH = 32f * d, artistH = 24f * d, error = 28f * d, bottom = 36f * d,
)

/** Колонка «название, исполнитель, «Нравится», ошибка, слайдер, кнопки, скорость/формат». */
private class Column(
    val title: Rect,
    val artist: Rect,
    val like: Rect,
    val error: Rect,
    val seek: Rect,
    val shuffle: Rect,
    val prev: Rect,
    val play: Rect,
    val next: Rect,
    val repeat: Rect,
    val speed: Rect,
    val format: Rect,
)

/**
 * Раскладывает колонку сверху вниз начиная с [y0] между [x0] и [x1].
 * [gapErrSeek], [gapSeekControls], [gapControlsBottom] — промежутки между блоками.
 */
private fun buildColumn(
    x0: Float, x1: Float, y0: Float, m: Metrics, d: Float,
    gapErrSeek: Float, gapSeekControls: Float, gapControlsBottom: Float,
): Column {
    val width = max(x1 - x0, 1f)
    val block = m.titleH + m.artistH
    val titleW = max(width - m.small - 8f * d, 1f)
    val title = Rect(x0, y0, x0 + titleW, y0 + m.titleH)
    val artist = Rect(x0, y0 + m.titleH, x0 + titleW, y0 + block)
    val likeTop = y0 + (block - m.small) / 2f
    val like = Rect(x1 - m.small, likeTop, x1, likeTop + m.small)

    var y = y0 + block
    val error = Rect(x0, y, x1, y + m.error)
    y += m.error + gapErrSeek
    val seek = Rect(x0, y, x1, y + m.seek)
    y += m.seek + gapSeekControls

    // Ряд управления: пять кнопок, крайние прижаты к краям, остальное — поровну (как SpaceBetween).
    val total = m.small * 2f + m.skip * 2f + m.play
    val gap = max((width - total) / 4f, 0f)
    val cy = y + m.play / 2f
    fun slot(x: Float, size: Float) = Rect(x, cy - size / 2f, x + size, cy + size / 2f)
    var x = x0
    val shuffle = slot(x, m.small); x += m.small + gap
    val prev = slot(x, m.skip); x += m.skip + gap
    val play = slot(x, m.play); x += m.play + gap
    val next = slot(x, m.skip); x += m.skip + gap
    val repeat = slot(x, m.small)
    y += m.play + gapControlsBottom

    val chipW = min(96f * d, width / 2f)
    val speed = Rect(x0, y, x0 + chipW, y + m.bottom)
    val format = Rect(x1 - chipW, y, x1, y + m.bottom)
    return Column(title, artist, like, error, seek, shuffle, prev, play, next, repeat, speed, format)
}

/**
 * Чистая функция: геометрия свёрнутого и полного плеера по размеру хоста и системным отступам.
 * Ничего не читает из композиции, поэтому её результат можно кэшировать по [PlayerGeometryInput].
 */
internal fun computePlayerGeometry(i: PlayerGeometryInput): PlayerGeometry {
    val d = i.density
    fun dp(v: Float) = v * d
    val w = i.width
    val h = i.height

    // ---- свёрнутый плеер ----
    val miniH = dp(MiniPlayerHeight.value)
    val miniW = max(min(w - 2f * i.horizontalMargin, i.collapsedMaxWidth), min(dp(160f), w))
    val miniX = (w - miniW) / 2f
    val miniY = h - i.miniBottom - miniH
    val mini = Rect(miniX, miniY, miniX + miniW, miniY + miniH)

    val miniCoverSize = dp(48f)
    val miniCover = Rect(dp(8f), (miniH - miniCoverSize) / 2f, dp(8f) + miniCoverSize, (miniH + miniCoverSize) / 2f)
    val miniButton = dp(44f)
    val btnTop = (miniH - miniButton) / 2f
    val miniNext = Rect(miniW - dp(8f) - miniButton, btnTop, miniW - dp(8f), btnTop + miniButton)
    val miniPlay = Rect(miniNext.left - dp(2f) - miniButton, btnTop, miniNext.left - dp(2f), btnTop + miniButton)
    val miniTextLeft = miniCover.right + dp(12f)
    val miniTextWidth = max(miniPlay.left - dp(8f) - miniTextLeft, dp(40f))
    val miniProgress = Rect(dp(20f), miniH - dp(5f), miniW - dp(20f), miniH - dp(2f))

    // ---- полный экран ----
    val left = i.insetStart + dp(24f)
    val right = w - i.insetEnd - dp(24f)
    val contentW = max(right - left, dp(120f))
    val top = i.insetTop
    val bottom = h - i.insetBottom
    val availH = bottom - top
    val topBar = dp(56f)
    val iconBtn = dp(48f)
    val collapse = Rect(i.insetStart + dp(12f), top + dp(4f), i.insetStart + dp(12f) + iconBtn, top + dp(4f) + iconBtn)
    val menu = Rect(w - i.insetEnd - dp(12f) - iconBtn, top + dp(4f), w - i.insetEnd - dp(12f), top + dp(4f) + iconBtn)

    val availW = w - i.insetStart - i.insetEnd
    val landscape = availW >= availH * 1.15f && availW >= dp(520f)

    val cover: Rect
    val col: Column
    val mode: PlayerLayoutMode

    if (!landscape) {
        // Книжная раскладка: обложка по центру, под ней колонка. Три «растяжимых» промежутка с весами 1 / 0.5 / 1 / 0.5.
        val weights = 3f
        val minGap = dp(6f)
        fun fitCover(m: Metrics): Float = min(
            contentW,
            min(dp(380f), availH - topBar - dp(8f) - m.columnFixed - dp(12f) - weights * minGap),
        )
        var m = regularMetrics(d)
        var c = fitCover(m)
        var compact = false
        if (c < dp(150f)) {
            m = compactMetrics(d)
            c = fitCover(m)
            compact = true
        }
        c = max(c, dp(96f))
        val free = availH - topBar - dp(8f) - c - m.columnFixed - dp(12f)
        val g = (free / weights).coerceIn(minGap, dp(28f))
        val yCover = top + topBar + dp(8f)
        cover = Rect(left + (contentW - c) / 2f, yCover, left + (contentW + c) / 2f, yCover + c)
        col = buildColumn(left, right, yCover + c + g, m, d, g * 0.5f, g, g * 0.5f)
        mode = if (compact) PlayerLayoutMode.Compact else PlayerLayoutMode.Portrait
    } else {
        // Ландшафт: слева обложка, справа колонка по центру высоты.
        val colTop = top + topBar
        val colBottom = bottom - dp(12f)
        val colH = max(colBottom - colTop, dp(120f))
        var m = regularMetrics(d)
        var gap = dp(14f)
        var compact = false
        if (m.columnFixed + 3f * gap > colH) {
            m = compactMetrics(d)
            compact = true
        }
        if (m.columnFixed + 3f * gap > colH) gap = max(dp(4f), (colH - m.columnFixed) / 3f)
        val c = max(min(colH, min(contentW * 0.42f, dp(420f))), dp(96f))
        cover = Rect(left, colTop + (colH - c) / 2f, left + c, colTop + (colH + c) / 2f)
        val xRight = left + c + dp(32f)
        val blockH = m.columnFixed + 3f * gap
        val y0 = colTop + max(0f, (colH - blockH) / 2f)
        col = buildColumn(xRight, max(right, xRight + dp(120f)), y0, m, d, gap, gap, gap)
        mode = if (compact) PlayerLayoutMode.Compact else PlayerLayoutMode.Landscape
    }

    return PlayerGeometry(
        mode = mode,
        mini = mini, miniCover = miniCover, miniTextLeft = miniTextLeft, miniTextWidth = miniTextWidth,
        miniPlay = miniPlay, miniNext = miniNext, miniProgress = miniProgress,
        collapse = collapse, menu = menu, cover = cover,
        title = col.title, artist = col.artist, like = col.like, error = col.error, seek = col.seek,
        shuffle = col.shuffle, prev = col.prev, play = col.play, next = col.next, repeat = col.repeat,
        speed = col.speed, format = col.format,
    )
}

/** Копия геометрии с другим «свёрнутым» видом: раскрытие из произвольного прямоугольника (например, кнопки). */
internal fun PlayerGeometry.withMini(mini: Rect, miniCover: Rect): PlayerGeometry = PlayerGeometry(
    mode = mode,
    mini = mini, miniCover = miniCover, miniTextLeft = miniTextLeft, miniTextWidth = miniTextWidth,
    miniPlay = miniPlay, miniNext = miniNext, miniProgress = miniProgress,
    collapse = collapse, menu = menu, cover = cover,
    title = title, artist = artist, like = like, error = error, seek = seek,
    shuffle = shuffle, prev = prev, play = play, next = next, repeat = repeat,
    speed = speed, format = format,
)
