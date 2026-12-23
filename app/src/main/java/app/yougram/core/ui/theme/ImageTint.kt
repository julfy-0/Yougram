package app.yougram.core.ui.theme

import androidx.compose.ui.graphics.Color

// Give colourful samples more weight than neutral areas of the same image.
internal fun sampleImageTint(pixels: IntArray): Color? {
    var red = 0f
    var green = 0f
    var blue = 0f
    var total = 0f
    for (argb in pixels) {
        val color = Color(argb)
        val max = maxOf(color.red, color.green, color.blue)
        val min = minOf(color.red, color.green, color.blue)
        val weight = color.alpha * (0.03f + (max - min) * (max - min))
        red += weight * color.red
        green += weight * color.green
        blue += weight * color.blue
        total += weight
    }
    return if (total > 0f) Color(red / total, green / total, blue / total) else null
}
