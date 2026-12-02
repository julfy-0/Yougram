package app.yougram.feature.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private fun PathBuilder.roundRect(x: Float, y: Float, w: Float, h: Float, r: Float) {
    moveTo(x + r, y)
    horizontalLineTo(x + w - r)
    arcTo(r, r, 0f, false, true, x + w, y + r)
    verticalLineTo(y + h - r)
    arcTo(r, r, 0f, false, true, x + w - r, y + h)
    horizontalLineTo(x + r)
    arcTo(r, r, 0f, false, true, x, y + h - r)
    verticalLineTo(y + r)
    arcTo(r, r, 0f, false, true, x + r, y)
    close()
}

/** «Внешний вид и чаты»: «Dashboard» со скруглёнными панелями разных размеров. */
internal val AppearanceChatsIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "AppearanceChats",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            roundRect(3f, 3f, 8f, 10f, 2.5f)
            roundRect(13f, 3f, 8f, 6f, 2.5f)
            roundRect(3f, 15f, 8f, 6f, 2.5f)
            roundRect(13f, 11f, 8f, 10f, 2.5f)
        }
    }.build()
}