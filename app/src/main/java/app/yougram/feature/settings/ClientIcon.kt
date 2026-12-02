package app.yougram.feature.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

private const val ClientPlanePath =
    "M55.39,66.53L56.09,66.24L56.76,65.77L57.33,65.08L57.64,64.5L64.38,48.24L64.51,47.66L64.58,47.08L64.46,46.21L64.31,45.75L63.87,45.05L63.43,44.57L62.85,44.14L62.27,43.86L61.69,43.74L61.11,43.7L60.53,43.75L59.99,43.89L43.98,50.47L43.21,50.86L42.82,51.11L42.53,51.37L41.95,52.2L41.66,52.97L41.57,53.47L41.6,54.34L41.87,55.21L42.24,55.81L52.09,65.66L52.4,65.95L52.85,66.24L53.56,66.54L54.43,66.64L55.01,66.61Z"

/**
 * «Настройки клиента»: самолётик из монохромной иконки приложения (ic_launcher_monochrome_plane).
 * Фигура 23×23 из канвы 108 вписана в 28×28, цвет берётся из tint.
 */
internal val ClientIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Client",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 28f,
        viewportHeight = 28f,
    ).apply {
        group(translationX = -39.1f, translationY = -41.2f) {
            addPath(
                pathData = PathParser().parsePathString(ClientPlanePath).toNodes(),
                fill = SolidColor(Color.Black),
            )
        }
    }.build()
}