package app.yougram.feature.groupadmin.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.feature.groupadmin.data.StatGraph
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * График статистики: линии, столбцы (в том числе друг на друге), круговая диаграмма. Касание или движение пальцем
 * выбирает точку и показывает значения рядов; если у графика есть [StatGraph.zoomToken] и задан [onZoom], в подсказке
 * появляется «Подробнее» — загружается график по часам выбранного дня (кнопка «Назад» возвращает исходный).
 */
@Composable
internal fun StatGraphView(graph: StatGraph, onZoom: (suspend (StatGraph, Long) -> StatGraph?)? = null) {
    var zoomed by remember(graph) { mutableStateOf<StatGraph?>(null) }
    var loading by remember(graph) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val g = zoomed ?: graph
    var selected by remember(g) { mutableStateOf<Int?>(null) }

    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (zoomed != null) TextButton(onClick = { zoomed = null }) { Text("← Назад") }
            Text(tr(graph.title), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        }
        if (g.pie) {
            PieBody(g)
        } else {
            ChartBody(g, selected) { selected = it }
            val sel = selected
            if (sel != null && sel in g.xs.indices) {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(xLabel(g, sel), style = MaterialTheme.typography.labelLarge)
                        g.series.forEach { s ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.size(8.dp).background(Color(s.color), CircleShape)) {}
                                Text(s.name + ": " + fmt(s.values.getOrElse(sel) { 0.0 }), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (onZoom != null && g.zoomToken.isNotEmpty() && zoomed == null && !loading) {
                            TextButton(onClick = {
                                loading = true
                                scope.launch {
                                    val z = try {
                                        onZoom(g, g.xs[sel])
                                    } catch (e: kotlinx.coroutines.CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        null
                                    }
                                    loading = false
                                    if (z != null) zoomed = z
                                }
                            }) { Text("Подробнее") }
                        }
                    }
                }
            }
            val first = g.xs.firstOrNull()
            val last = g.xs.lastOrNull()
            if (first != null && last != null && first > 1_000_000_000L) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(xLabel(g, 0), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(xLabel(g, g.xs.lastIndex), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (!g.pie) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                g.series.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.size(10.dp).background(Color(s.color), CircleShape)) {}
                        Text(s.name, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartBody(g: StatGraph, selected: Int?, onSelect: (Int?) -> Unit) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    val marker = MaterialTheme.colorScheme.onSurfaceVariant
    val n = g.xs.size
    // Масштаб: у столбцов друг на друге — максимум суммы; при двух шкалах у каждого ряда свой максимум.
    val stackedMax = if (g.stacked && g.isBar) (0 until n).maxOfOrNull { i -> g.series.sumOf { it.values.getOrElse(i) { 0.0 } } } ?: 0.0 else 0.0
    val globalMax = (if (g.stacked && g.isBar) stackedMax else g.series.maxOfOrNull { s -> s.values.maxOrNull() ?: 0.0 } ?: 0.0).coerceAtLeast(1.0)
    fun scaleOf(si: Int): Double = if (g.yScaled) (g.series[si].values.maxOrNull() ?: 0.0).coerceAtLeast(1.0) else globalMax
    var widthPx by remember { mutableFloatStateOf(0f) }
    fun indexAt(x: Float): Int? {
        if (n == 0 || widthPx <= 0f) return null
        val i = if (g.isBar) (x / (widthPx / n)).toInt() else if (n > 1) Math.round(x / (widthPx / (n - 1))) else 0
        return i.coerceIn(0, n - 1)
    }
    Canvas(
        Modifier.fillMaxWidth().height(140.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(g) { detectTapGestures(onTap = { onSelect(indexAt(it.x)) }) }
            .pointerInput(g) { detectHorizontalDragGestures(onDragStart = { onSelect(indexAt(it.x)) }) { change, _ -> onSelect(indexAt(change.position.x)) } },
    ) {
        val w = size.width
        val h = size.height
        for (k in 0..2) {
            val y = h * k / 2f
            drawLine(grid, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }
        if (n == 0) return@Canvas
        val step = if (n > 1) w / (n - 1) else w
        if (g.isBar) {
            val bar = (w / n).coerceAtLeast(1f)
            if (g.stacked) {
                for (i in 0 until n) {
                    var top = h
                    g.series.forEach { s ->
                        val bh = (s.values.getOrElse(i) { 0.0 } / globalMax).toFloat() * h
                        top -= bh
                        drawRect(Color(s.color), Offset(i * bar, top), Size((bar * 0.85f).coerceAtLeast(1f), bh))
                    }
                }
            } else {
                val per = bar / g.series.size
                g.series.forEachIndexed { si, s ->
                    s.values.forEachIndexed { i, v ->
                        val bh = (v / scaleOf(si)).toFloat() * h
                        drawRect(Color(s.color), Offset(i * bar + si * per, h - bh), Size((per * 0.85f).coerceAtLeast(1f), bh))
                    }
                }
            }
            selected?.takeIf { it in 0 until n }?.let { i ->
                drawLine(marker, Offset((i + 0.425f) * bar, 0f), Offset((i + 0.425f) * bar, h), strokeWidth = 2f)
            }
        } else {
            g.series.forEachIndexed { si, s ->
                val path = Path()
                s.values.forEachIndexed { i, v ->
                    val x = if (n > 1) i * step else w / 2f
                    val y = h - (v / scaleOf(si)).toFloat() * h
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, Color(s.color), style = Stroke(width = 3f))
            }
            selected?.takeIf { it in 0 until n }?.let { i ->
                val x = if (n > 1) i * step else w / 2f
                drawLine(marker, Offset(x, 0f), Offset(x, h), strokeWidth = 2f)
                g.series.forEachIndexed { si, s ->
                    val y = h - (s.values.getOrElse(i) { 0.0 } / scaleOf(si)).toFloat() * h
                    drawCircle(Color(s.color), 6f, Offset(x, y))
                }
            }
        }
    }
}

/** Круговая диаграмма: доли рядов от суммы всех их значений, под ней — список с процентами. */
@Composable
private fun PieBody(g: StatGraph) {
    val totals = g.series.map { s -> s.values.sum() }
    val sum = totals.sum().coerceAtLeast(1.0)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Canvas(Modifier.size(140.dp)) {
            var start = -90f
            totals.forEachIndexed { i, t ->
                val sweep = (t / sum * 360.0).toFloat()
                drawArc(Color(g.series[i].color), start, sweep, useCenter = true)
                start += sweep
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        g.series.forEachIndexed { i, s ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.size(10.dp).background(Color(s.color), CircleShape)) {}
                Text(s.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text("%.1f%%".format(totals[i] / sum * 100.0), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private fun fmt(v: Double): String = if (v == v.toLong().toDouble()) "%,d".format(v.toLong()) else "%.1f".format(v)

/** Подпись точки: дата (у подробного графика — ещё и время) либо номер, если оси x не времена. */
private fun xLabel(g: StatGraph, i: Int): String {
    val x = g.xs.getOrNull(i) ?: return ""
    if (x <= 1_000_000_000L) return "№ ${i + 1}"
    val date = Date(x)
    return if (g.zoomed) DateFormat.getTimeInstance(DateFormat.SHORT).format(date)
    else DateFormat.getDateInstance(DateFormat.MEDIUM).format(date)
}
