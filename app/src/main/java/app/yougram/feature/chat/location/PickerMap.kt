package app.yougram.feature.chat.location

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

private const val TILE = 256.0
private const val MIN_ZOOM = 3
private const val MAX_ZOOM = 18

/** Состояние карты выбора точки: центр хранится в «dp-пикселях» мира при текущем масштабе (плитка = 256). */
@Stable
class PickerMapState(lat: Double, lon: Double, zoom: Int = 15) {
    var zoom by mutableIntStateOf(zoom)
        private set
    private var wx by mutableDoubleStateOf(lonToX(lon, zoom))
    private var wy by mutableDoubleStateOf(latToY(lat, zoom))

    /** true, когда пользователь сам двигал карту (тогда она больше не следует за его положением). */
    var userMoved by mutableStateOf(false)

    val latitude: Double get() = yToLat(wy, zoom)
    val longitude: Double get() = xToLon(wx, zoom)

    internal val centerX get() = wx
    internal val centerY get() = wy

    fun panBy(dxDp: Double, dyDp: Double) {
        val world = TILE * 2.0.pow(zoom)
        wx = (wx - dxDp).mod(world)
        wy = (wy - dyDp).coerceIn(0.0, world)
        userMoved = true
    }

    fun zoomBy(delta: Int) {
        val z = (zoom + delta).coerceIn(MIN_ZOOM, MAX_ZOOM)
        if (z == zoom) return
        val lat = latitude
        val lon = longitude
        zoom = z
        wx = lonToX(lon, z)
        wy = latToY(lat, z)
    }

    fun moveTo(lat: Double, lon: Double, resetMoved: Boolean = false) {
        wx = lonToX(lon, zoom)
        wy = latToY(lat, zoom)
        if (resetMoved) userMoved = false
    }
}

internal fun lonToX(lon: Double, z: Int) = (lon + 180.0) / 360.0 * TILE * 2.0.pow(z)

internal fun latToY(lat: Double, z: Int): Double {
    val r = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    return (1.0 - ln(tan(r) + 1.0 / cos(r)) / PI) / 2.0 * TILE * 2.0.pow(z)
}

internal fun xToLon(x: Double, z: Int) = x / (TILE * 2.0.pow(z)) * 360.0 - 180.0

internal fun yToLat(y: Double, z: Int): Double {
    val n = PI * (1.0 - 2.0 * y / (TILE * 2.0.pow(z)))
    return Math.toDegrees(atan(sinh(n)))
}

/**
 * Карта на плитках OpenStreetMap, которую можно двигать и масштабировать щипком. Метка выбора — по центру,
 * синяя точка — положение пользователя [me] (широта, долгота), если оно известно.
 */
@Composable
fun PickerMap(state: PickerMapState, me: Pair<Double, Double>?, modifier: Modifier = Modifier) {
    val density = LocalDensity.current.density
    var size by remember { mutableStateOf(IntSize.Zero) }
    val tiles = remember { mutableStateMapOf<String, Bitmap>() }

    // Какие плитки видны сейчас.
    val visible by remember(size) {
        derivedStateOf {
            if (size == IntSize.Zero) emptyList() else {
                val z = state.zoom
                val n = 1 shl z
                val halfW = size.width / density / 2.0
                val halfH = size.height / density / 2.0
                val x0 = floor((state.centerX - halfW) / TILE).toInt()
                val x1 = floor((state.centerX + halfW) / TILE).toInt()
                val y0 = floor((state.centerY - halfH) / TILE).toInt().coerceAtLeast(0)
                val y1 = floor((state.centerY + halfH) / TILE).toInt().coerceAtMost(n - 1)
                buildList { for (y in y0..y1) for (x in x0..x1) add(Triple(z, x, y)) }
            }
        }
    }

    LaunchedEffect(visible) {
        val missing = visible.filter { (z, x, y) ->
            val n = 1 shl z
            tileKey(z, ((x % n) + n) % n, y) !in tiles
        }
        coroutineScope {
            for ((z, x, y) in missing) {
                async {
                    val n = 1 shl z
                    val wxIdx = ((x % n) + n) % n
                    loadTile(z, x, y)?.let { tiles[tileKey(z, wxIdx, y)] = it }
                }
            }
        }
    }

    Box(
        modifier
            .clipToBounds()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .onSizeChanged { size = it }
            .pointerInput(state) {
                var scale = 1f
                detectTransformGestures { _, pan, zoom, _ ->
                    state.panBy(pan.x / density.toDouble(), pan.y / density.toDouble())
                    scale *= zoom
                    if (scale > 1.6f) { state.zoomBy(1); scale = 1f }
                    if (scale < 0.62f) { state.zoomBy(-1); scale = 1f }
                }
            },
    ) {
        Canvas(Modifier.matchParentSize()) {
            val z = state.zoom
            val n = 1 shl z
            val cx = size.width / 2f
            val cy = size.height / 2f
            val tilePx = (TILE * density).roundToInt() + 1
            for ((tz, tx, ty) in visible) {
                if (tz != z) continue
                val bmp = tiles[tileKey(z, ((tx % n) + n) % n, ty)] ?: continue
                val left = cx + ((tx * TILE - state.centerX) * density).toFloat()
                val top = cy + ((ty * TILE - state.centerY) * density).toFloat()
                drawImage(
                    bmp.asImageBitmap(),
                    dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                    dstSize = IntSize(tilePx, tilePx),
                )
            }
            if (me != null) {
                var dx = lonToX(me.second, z) - state.centerX
                val world = TILE * n
                if (dx > world / 2) dx -= world else if (dx < -world / 2) dx += world
                val dy = latToY(me.first, z) - state.centerY
                val p = Offset(cx + (dx * density).toFloat(), cy + (dy * density).toFloat())
                drawCircle(Color.White, radius = 9.dp.toPx(), center = p)
                drawCircle(Color(0xFF1E88E5), radius = 6.dp.toPx(), center = p)
            }
            drawCircle(Color.White, radius = 11.dp.toPx(), center = Offset(cx, cy))
            drawCircle(Color(0xFFE53935), radius = 8.dp.toPx(), center = Offset(cx, cy))
        }
        Text(
            "© OpenStreetMap",
            fontSize = 9.sp,
            color = Color.Black.copy(alpha = 0.75f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .background(Color.White.copy(alpha = 0.7f))
                .padding(horizontal = 3.dp),
        )
    }
}
